package br.com.java.nexus.service.devolucao;

import br.com.java.nexus.model.devolucao.Devolucao;
import br.com.java.nexus.model.devolucao.ItemDevolucao;
import br.com.java.nexus.model.devolucao.enums.MotivoDevolucao;
import br.com.java.nexus.model.pedido.ItemPedido;
import br.com.java.nexus.model.pedido.enums.StatusPedido;
import br.com.java.nexus.service.exception.ValidacaoException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

/**
 * Fluxo de troca do DRS (RF0041-RF0045, RN0041-RN0043) usando um pedido
 * ENTREGUE do banco local. Cada teste roda em transação e é desfeito no fim.
 */
@SpringBootTest
@Transactional
class DevolucaoFluxoTrocaTest {

    @Autowired
    private DevolucaoService devolucaoService;

    @Autowired
    private EntityManager em;

    @Autowired
    private WebApplicationContext contexto;

    private ItemPedido itemComVariasUnidades() {
        List<ItemPedido> itens = em.createQuery("""
                SELECT i FROM ItemPedido i
                WHERE i.pedido.status = :status AND i.quantidade >= 2
                AND NOT EXISTS (SELECT d.id FROM Devolucao d WHERE d.pedido = i.pedido)
                ORDER BY i.id
                """, ItemPedido.class)
                .setParameter("status", StatusPedido.ENTREGUE)
                .setMaxResults(1)
                .getResultList();

        assumeFalse(itens.isEmpty(), "O banco local não tem pedido ENTREGUE com item de 2+ unidades sem troca.");
        return itens.get(0);
    }

    @Test
    void trocaParcialSegueStatusDoDrsEGeraCupomDoValorDaUnidade() {
        ItemPedido item = itemComVariasUnidades();
        Long pedidoId = item.getPedido().getId();
        Long clienteId = item.getPedido().getCliente().getId();
        int estoqueAntes = item.getProduto().getEstoque();

        Devolucao devolucao = devolucaoService.solicitarDevolucao(
                pedidoId, clienteId, Map.of(item.getId(), 1), MotivoDevolucao.ARREPENDIMENTO, null);

        assertEquals(StatusPedido.EM_TROCA, devolucao.getPedido().getStatus());
        ItemDevolucao itemTroca = devolucao.getItens().get(0);
        assertEquals(1, itemTroca.getQuantidade());

        devolucaoService.autorizarDevolucao(devolucao.getId(), null, null);
        assertEquals(StatusPedido.TROCA_AUTORIZADA, devolucao.getPedido().getStatus());

        Devolucao recebida = devolucaoService.confirmarRecebimento(
                devolucao.getId(), Map.of(itemTroca.getId(), true));

        assertEquals(StatusPedido.TROCADO, recebida.getPedido().getStatus());
        assertNotNull(recebida.getCupomGerado());
        assertEquals(0, recebida.getValorSolicitado().compareTo(recebida.getCupomGerado().getValor()));
        assertEquals(estoqueAntes + 1, item.getProduto().getEstoque());

        BigDecimal valorUnidade = item.getPrecoUnitario();
        BigDecimal valorPedidoInteiro = item.getPrecoTotal();
        BigDecimal valorCupom = recebida.getCupomGerado().getValor();
        assertTrue(valorCupom.compareTo(valorUnidade) >= 0,
                "O cupom cobre a unidade trocada (mais a parcela proporcional do frete).");
        assertTrue(valorCupom.compareTo(valorPedidoInteiro) < 0,
                "O cupom não pode valer todas as unidades do item.");
    }

    @Test
    void naoPermiteTrocarMaisUnidadesQueAsCompradas() {
        ItemPedido item = itemComVariasUnidades();

        assertThrows(ValidacaoException.class, () -> devolucaoService.solicitarDevolucao(
                item.getPedido().getId(), item.getPedido().getCliente().getId(),
                Map.of(item.getId(), item.getQuantidade() + 1), MotivoDevolucao.ARREPENDIMENTO, null));
    }

    @Test
    void recebimentoSemAutorizacaoEhRecusado() {
        ItemPedido item = itemComVariasUnidades();

        Devolucao devolucao = devolucaoService.solicitarDevolucao(
                item.getPedido().getId(), item.getPedido().getCliente().getId(),
                Map.of(item.getId(), 1), MotivoDevolucao.ARREPENDIMENTO, null);

        assertThrows(ValidacaoException.class,
                () -> devolucaoService.confirmarRecebimento(devolucao.getId(), Map.of()));
    }

    @Test
    void itemNaoMarcadoNaoVoltaAoEstoque() {
        ItemPedido item = itemComVariasUnidades();
        int estoqueAntes = item.getProduto().getEstoque();

        Devolucao devolucao = devolucaoService.solicitarDevolucao(
                item.getPedido().getId(), item.getPedido().getCliente().getId(),
                Map.of(item.getId(), 1), MotivoDevolucao.DEFEITO_IMPRESSAO, null);
        devolucaoService.autorizarDevolucao(devolucao.getId(), null, null);

        Long itemTrocaId = devolucao.getItens().get(0).getId();
        devolucaoService.confirmarRecebimento(devolucao.getId(), Map.of(itemTrocaId, false));

        assertEquals(estoqueAntes, item.getProduto().getEstoque());
    }

    @Test
    void telasEnviamQuantidadeParcialEDecisaoDeEstoque() throws Exception {
        ItemPedido item = itemComVariasUnidades();
        Long pedidoId = item.getPedido().getId();
        int estoqueAntes = item.getProduto().getEstoque();
        MockMvc mvc = webAppContextSetup(contexto).build();

        mvc.perform(post("/devolucoes/solicitar")
                        .sessionAttr("clienteAtual", item.getPedido().getCliente().getId())
                        .param("pedidoId", pedidoId.toString())
                        .param("itensIds", item.getId().toString())
                        .param("quantidade-" + item.getId(), "1")
                        .param("motivo", MotivoDevolucao.ARREPENDIMENTO.name()))
                .andExpect(status().is3xxRedirection());

        Devolucao devolucao = em.createQuery("SELECT d FROM Devolucao d WHERE d.pedido.id = :pedido", Devolucao.class)
                .setParameter("pedido", pedidoId)
                .getSingleResult();
        assertEquals(1, devolucao.getItens().get(0).getQuantidade());

        devolucaoService.autorizarDevolucao(devolucao.getId(), null, null);

        // Checkbox "Devolver ao estoque" desmarcado: só o id do item é enviado.
        mvc.perform(post("/admin/devolucoes/" + devolucao.getId() + "/receber")
                        .param("itensRecebidos", devolucao.getItens().get(0).getId().toString()))
                .andExpect(status().is3xxRedirection());

        assertEquals(StatusPedido.TROCADO, devolucao.getPedido().getStatus());
        assertEquals(estoqueAntes, item.getProduto().getEstoque());
    }
}
