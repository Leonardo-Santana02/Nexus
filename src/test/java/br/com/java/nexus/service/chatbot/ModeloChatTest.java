package br.com.java.nexus.service.chatbot;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ModeloChatTest {
    private final JsonMapper json = JsonMapper.builder().build();

    private ModeloChat modelo() throws Exception {
        return new ModeloChat(json, URI.create("http://127.0.0.1:8081/v1/chat/completions"),
                "booknexus-qwen-base", 90, new ByteArrayResource("Somente livros.".getBytes()),
                new ByteArrayResource("Avalie se um livro impresso comum atende ao pedido.".getBytes()));
    }

    @Test
    void verificacaoDoPedidoExigeUmDosTresTiposEEnviaAPerguntaPorUltimo() throws Exception {
        String pergunta = "Quero um livro que vire uma pizza quando eu sentir fome.";
        var corpo = json.valueToTree(modelo().requisicaoViabilidade(pergunta));
        var schema = corpo.path("response_format").path("schema");
        var tipo = schema.path("properties").path("tipo");
        assertEquals("string", tipo.path("type").asText());
        assertEquals("[\"livro\",\"impossivel\",\"fora\"]", tipo.path("enum").toString());
        assertEquals("tipo", schema.path("required").path(0).asText());
        assertFalse(schema.path("additionalProperties").asBoolean(true));
        var mensagens = corpo.path("messages");
        assertEquals("system", mensagens.path(0).path("role").asText());
        assertEquals("user", mensagens.path(mensagens.size() - 1).path("role").asText());
        assertEquals(pergunta, mensagens.path(mensagens.size() - 1).path("content").asText());
        assertTrue(mensagens.size() > 2, "Os exemplos entram como turnos antes da pergunta.");
        assertEquals(0.0, corpo.path("temperature").asDouble());
    }

    @Test
    void interpretaOTipoDoPedidoEIgnoraRespostaInvalida() throws Exception {
        assertEquals(Optional.of(ModeloChat.TipoPedido.LIVRO),
                modelo().interpretarViabilidade(envelope("{\"tipo\":\"livro\"}", "stop")));
        assertEquals(Optional.of(ModeloChat.TipoPedido.IMPOSSIVEL),
                modelo().interpretarViabilidade(envelope("{\"tipo\":\"impossivel\"}", "stop")));
        assertEquals(Optional.of(ModeloChat.TipoPedido.FORA),
                modelo().interpretarViabilidade(envelope("{\"tipo\":\"fora\"}", "stop")));
        assertEquals(Optional.empty(), modelo().interpretarViabilidade(envelope("{\"tipo\":\"talvez\"}", "stop")));
        assertEquals(Optional.empty(), modelo().interpretarViabilidade(envelope("{\"possivel\":false}", "stop")));
        assertEquals(Optional.empty(), modelo().interpretarViabilidade(envelope("{incompleto", "stop")));
    }

    @Test
    void restringeGeracaoAosIdsReaisEmVezDePermitirNumerosDePosicao() throws Exception {
        var corpo = json.valueToTree(modelo().requisicao(
                "{\"selecionarLivro\":true,\"candidatos\":[{\"id\":25},{\"id\":28},{\"id\":32}]}"));
        var livros = corpo.path("response_format").path("schema").path("properties").path("livros");
        var ids = livros.path("items").path("enum");
        assertEquals(3, ids.size());
        assertEquals(25L, ids.path(0).asLong());
        assertEquals(28L, ids.path(1).asLong());
        assertEquals(32L, ids.path(2).asLong());
        assertEquals(3, livros.path("maxItems").asInt());
        assertEquals(1, livros.path("minItems").asInt());
    }

    @Test
    void catalogoVazioExigeListaVaziaSemEnumInvalido() throws Exception {
        var corpo = json.valueToTree(modelo().requisicao("{\"candidatos\":[]}"));
        var livros = corpo.path("response_format").path("schema").path("properties").path("livros");
        assertEquals(0, livros.path("maxItems").asInt());
        assertFalse(livros.path("items").has("enum"));
    }

    @Test
    void interpretaRespostaValidaEMantemIdsSemCoercaoDeStrings() throws Exception {
        assertEquals(new ModeloChat.Saida("Sugiro Café na Rua do Sol.", List.of(25L)),
                modelo().interpretar(envelope("{\"texto\":\"Sugiro Café na Rua do Sol.\",\"livros\":[25]}", "stop")));
        assertThrows(ModeloChat.RespostaInvalida.class, () -> modelo().interpretar(
                envelope("{\"texto\":\"Sugestão\",\"livros\":[\"25\"]}", "stop")));
    }

    @Test
    void sinalizaJsonMalformadoERespostaTruncadaParaUmaNovaTentativa() throws Exception {
        assertThrows(ModeloChat.RespostaInvalida.class,
                () -> modelo().interpretar(envelope("{incompleto", "stop")));
        assertThrows(ModeloChat.RespostaInvalida.class,
                () -> modelo().interpretar(envelope("{\"texto\":\"Sugestão\",\"livros\":[]}", "length")));
    }

    @Test
    void aliasDiferenteContinuaSendoErroDeConfiguracao() throws Exception {
        String resposta = envelope("{\"texto\":\"Sugestão\",\"livros\":[]}", "stop")
                .replace("booknexus-qwen-base", "outro-modelo");
        var erro = assertThrows(ModeloChat.ModeloIndisponivel.class, () -> modelo().interpretar(resposta));
        assertFalse(erro instanceof ModeloChat.RespostaInvalida);
    }

    private String envelope(String conteudo, String motivo) {
        return json.writeValueAsString(Map.of("model", "booknexus-qwen-base", "choices", List.of(
                Map.of("message", Map.of("content", conteudo), "finish_reason", motivo))));
    }
}
