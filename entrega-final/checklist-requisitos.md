# BookNexus · Checklist preliminar de requisitos (DRS LES 2/2026)

Levantamento feito pela leitura do código na branch `chatbot-rnf0044` em 01/12/2026.
Atualizado no mesmo dia com os cortes de escopo confirmados pelo professor e o novo fluxo de troca.
Itens marcados **(confirmar)** dependem de um teste na interface antes de irem para o PPT.

Legenda: ✅ Implementado · 🟡 Parcial · ❌ Não implementado · ❌ Fora do escopo = não implementado por acordo com o professor (CRUD de livros, controle de estoque, senha do cliente e bloqueio de carrinho)

## Requisitos funcionais

| Código | Descrição resumida | Situação | Observação |
|---|---|---|---|
| RF0011 | Cadastrar livro | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RF0012 | Inativar livro | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RF0013 | Inativação automática de livro | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RF0014 | Alterar livro | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RF0015 | Consulta de livros com filtros | 🟡 | O CRUD de livros está fora do escopo; a vitrine tem só um campo de busca (sem filtros combinados). |
| RF0016 | Ativar livro | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RF0021 | Cadastrar cliente | ✅ | `/admin/clientes/novo` |
| RF0022 | Alterar cliente | ✅ | |
| RF0023 | Inativar cliente | ✅ | Também permite reativar. |
| RF0024 | Consulta de clientes com filtros | 🟡 | Filtra por um campo de cada vez, mais gênero e situação. Não combina todos os campos. |
| RF0025 | Consulta de transações do cliente | ❌ (confirmar) | A tela de detalhes do cliente não lista os pedidos dele. |
| RF0026 | Vários endereços de entrega com apelido | ✅ | Campo `apelido` em `Endereco`. |
| RF0027 | Vários cartões, um preferencial | ✅ | Campo `preferencial` em `CartaoCredito`. |
| RF0028 | Alterar somente a senha | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RF0031 | Gerenciar carrinho | ✅ | |
| RF0032 | Definir quantidade no carrinho | ✅ | |
| RF0033 | Realizar compra | ✅ | |
| RF0034 | Calcular frete | ✅ (confirmar) | `FreteService` usa tarifa por UF. Falta conferir se considera os itens. |
| RF0035 | Selecionar ou cadastrar endereço na compra | ✅ (confirmar) | `/carrinho/api/enderecos`. Falta conferir a opção de salvar no perfil. |
| RF0036 | Selecionar forma de pagamento | 🟡 (confirmar) | Cartões cadastrados e cupons funcionam. Falta conferir o cadastro de cartão novo durante a compra. |
| RF0037 | Pagar com cupons e cartões | ✅ | |
| RF0038 | Finalizar compra em EM PROCESSAMENTO | ✅ | `PedidoService.criarPedido` |
| RF0039 | Despachar (EM TRANSPORTE) | ✅ | |
| RF0040 | Confirmar entrega (ENTREGUE) | ✅ | |
| RF0041 | Solicitar troca de item | ✅ | Por item e por quantidade: é possível trocar 1 de 4 unidades (`quantidade-{item}` na tela, validado em `DevolucaoService`). |
| RF0042 | Autorizar troca | ✅ | EM TROCA → TROCA AUTORIZADA. |
| RF0043 | Visualizar trocas | ✅ | `/admin/devolucoes` |
| RF0044 | Confirmar recebimento e decidir retorno ao estoque | ✅ | Confirma o recebimento a partir de TROCA AUTORIZADA e decide item a item se volta ao estoque (`aplicarDecisaoEstoque`). |
| RF0045 | Gerar cupom de troca após recebimento | ✅ | `CupomService.gerarCupomTrocaPorDevolucao` |
| RF0051 | Entrada em estoque | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RF0052 | Calcular valor de venda (custo + grupo) | ❌ Fora do escopo | Depende da entrada de estoque e do grupo de precificação, que estão fora do escopo acordado. O preço é fixo no cadastro. |
| RF0053 | Dar baixa em estoque na venda | ❌ Fora do escopo | Controle de estoque fora do escopo acordado com o professor: a compra valida a disponibilidade, mas não decrementa o estoque. |
| RF0054 | Reentrada em estoque por troca | ✅ | |
| RF0055 | Histórico de vendas por categoria e período | ✅ | |
| RF0056 | Data fim não anterior à data início | ✅ | `AnaliseVendasService.validarFiltros` |
| RF0057 | Comparar várias categorias | ✅ | |
| RF0058 | Exportar dados do gráfico em planilha | ❌ | |

## Requisitos não funcionais

| Código | Descrição resumida | Situação | Observação |
|---|---|---|---|
| RNF0011 | Consulta em até 1 s | ❌ Não medido | Sem medição. O chat (IA local) não se encaixa nesse limite. |
| RNF0012 | Log de transação (data, hora, usuário, dados) | ❌ | Só há log de aplicação no console, sem tabela de auditoria nem usuário. |
| RNF0021 | Código único de livro | ✅ | ID e ISBN `unique`. |
| RNF0013 | Script de domínios | 🟡 | Será entregue nos scripts `.txt`. Não existem tabelas de domínio (grupo de precificação, editora, fornecedor). |
| RNF0031 | Senha forte | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RNF0032 | Confirmação de senha | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RNF0033 | Senha criptografada | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RNF0034 | Alterar só endereços | 🟡 (confirmar) | Ver se a edição de endereço é feita fora do formulário completo. |
| RNF0035 | Código único de cliente | ✅ | ID, com CPF e e-mail `unique`. |
| RNF0042 | Mostrar itens retirados do carrinho por prazo | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RNF0043 | Gráfico de linhas mês/ano × R$ | ✅ | Chart.js `type: 'line'` |
| RNF0044 (Análise) | Eixo Y em R$ com escala automática | ✅ | `Intl.NumberFormat('pt-BR', BRL)` |
| RNF0045 | Legenda na parte inferior | 🟡 | A legenda está em `position: 'top'`. Ajuste de uma linha. |
| RNF0046 | Tooltip com valor exato | ✅ | |
| RNF0044 (IA) | Recomendação com IA generativa | ✅ | Qwen2.5-1.5B + LoRA, com feedback e retreino. O DRS repete o ID RNF0044; cite os dois pelo nome. |

## Regras de negócio

| Código | Descrição resumida | Situação | Observação |
|---|---|---|---|
| RN0011 | Dados obrigatórios do livro | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RN0012 | Livro em várias categorias | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RN0013 | Valor por grupo de precificação | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RN0014 | Validar margem / autorização de gerente | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RN0015 | Motivo de inativação manual | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RN0016 | Inativação automática FORA DE MERCADO | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RN0017 | Motivo de ativação | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RN0021 | Endereço de cobrança obrigatório | ✅ | `ClienteService` linha 281 |
| RN0022 | Endereço de entrega obrigatório | ✅ | `ClienteService` linha 277 |
| RN0023 | Campos obrigatórios do endereço | 🟡 | Falta "tipo de residência". |
| RN0024 | Campos do cartão | ✅ | |
| RN0025 | Bandeiras registradas | ✅ | Enum `BandeiraCartao` |
| RN0026 | Dados obrigatórios do cliente | 🟡 | Atende todos os campos, exceto a senha (fora do escopo acordado). |
| RN0027 | Ranking do cliente | 🟡 | O campo existe, mas fica sempre 0. |
| RN0028 | Baixa só após aprovação; liberar se reprovada | ❌ Fora do escopo | Controle de estoque e bloqueio de itens fora do escopo acordado com o professor. |
| RN0031 | Validar estoque ao adicionar ao carrinho | ✅ | `CarrinhoService.validarEstoque` |
| RN0032 | Estoque alterado antes da compra | 🟡 (confirmar) | Bloqueia com mensagem. Falta conferir se ajusta ou remove o item automaticamente. |
| RN0033 | Só um cupom promocional por compra | ✅ | |
| RN0034 | Mínimo de R$ 10,00 por cartão | ✅ | `PagamentoService.validarValorMinimoCartoes` |
| RN0035 | Com cupom, o cartão pode ficar abaixo de R$ 10 | 🟡 | Com vários cartões o mínimo vale mesmo havendo cupom. Com um cartão só, não há mínimo. |
| RN0036 | Cupom de troca pelo excedente, sem cupons desnecessários | ✅ | `selecionarCuponsTrocaNecessarios` e `gerarCupomTrocaPorExcedente` |
| RN0037 | Validar cupons e operadora | 🟡 | Valida os cupons. A operadora não é simulada: a aprovação é manual pelo admin. |
| RN0038 | APROVADA / REPROVADA | 🟡 | A aprovação é manual. Não existe o status REPROVADA (há CANCELADO). |
| RN0039 | EM TRANSPORTE ao despachar | ✅ | |
| RN0040 | ENTREGUE ao confirmar | ✅ | |
| RN0041 | Pedido de troca EM TROCA | ✅ | |
| RN0042 | Status TROCADO após recebimento | ✅ | Ao confirmar o recebimento, o pedido passa para **TROCADO** (`DevolucaoService.confirmarRecebimento`). |
| RN0043 | Troca só de pedido ENTREGUE | ✅ | `validarPedidoEntregue` |
| RN0044 | Bloqueio temporário no carrinho | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RN0045 | Retirar item desbloqueado do carrinho | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RN0046 | Notificar cliente da troca autorizada | ❌ (confirmar) | |
| RN0050 | Dados obrigatórios da entrada em estoque | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RN0051 | Maior custo define o preço | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RN0061 | Entrada com quantidade zero | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RN0062 | Valor de custo obrigatório | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RNF0064 | Data de entrada obrigatória | ❌ Fora do escopo | Fora do escopo acordado com o professor. |
| RN0071 | Agrupar por mês | ✅ | |
| RN0072 | Período de 1 a 24 meses | ✅ | |
| RN0073 | Mês sem venda = R$ 0,00 | ✅ (confirmar) | |
| RN0074 | Contar APROVADA, EM TRANSPORTE e ENTREGUE | ✅ | Decisão de projeto: o gráfico considera somente pedidos ENTREGUE. |

## Fluxo de troca (conforme o DRS)

`ENTREGUE` → cliente solicita (1 ou mais unidades) → **EM TROCA** → admin autoriza → **TROCA AUTORIZADA** → admin confirma o recebimento → **TROCADO** + cupom de troca + reentrada opcional no estoque.
Alternativas: admin recusa → **TROCA RECUSADA**; cliente cancela enquanto está EM TROCA → volta para ENTREGUE.
Bancos criados antes da mudança precisam rodar `entrega-final/sql/migracao-status-trocado.sql` uma vez (constraint de status).

## Tecnologias: planejado (DVP) × utilizado

| Camada | Planejado no início | Utilizado de fato | Motivo da mudança |
|---|---|---|---|
| Frontend | JSF / Struts + Ajax + JSP (o DVP cita os dois) | Thymeleaf + HTML/CSS/JavaScript (fetch) | Integração nativa com o Spring Boot e menos configuração. |
| Backend | Java (JDK 21) + Spring + EJB Command em servidor de aplicação | Java 21 + Spring Boot 4.1 (Spring MVC) | O Spring Boot dispensa servidor de aplicação e EJB, porque já traz o Tomcat embutido. |
| Banco de dados | PostgreSQL + Hibernate | PostgreSQL + Spring Data JPA (Hibernate) | Sem mudança de SGBD. O JPA reduz o código de DAO. |
| Gráfico de análise | Não definido | Chart.js | Leve, com gráfico de linhas, tooltip e legenda prontos. |
| IA de recomendação | "IA generativa" (sem modelo definido) | Qwen2.5-1.5B-Instruct local (llama.cpp) + ajuste fino LoRA | Roda offline, sem custo de API, e permite treinar com vendas e feedback. |
| Testes | Não definido | JUnit 5 (chatbot) + **Selenium (a fazer)** | |
| Deploy | Hospedagem 24×7 em servidor de aplicação | **A definir** (hoje só local) | |

## Inconsistências no DVP para corrigir antes de entregar

- O título está como **"ImoX"** (linhas iniciais e "Documento de Visão de Projeto: ImoX").
- Há sobras de outro projeto: "SISCAD", "Oracle", "BD MySQL", "Cadastrar Comarca", "pat nunmber" e "sistema xxxx".
- A camada de apresentação cita **JSF** e **Struts** ao mesmo tempo, e o projeto usa Thymeleaf.
- Fala em EJB Command, JSP e Actions do Struts, nenhum dos quais existe no código.
- A tabela "Classe | Entidade" está vazia.
- Os browsers listados incluem IE.
- Cita "Leonardo e Guilherme" nos fatores críticos, mas só Leonardo aparece como stakeholder.
- "Gerar Relatórios" e "Processar Pagamento via gateway externo" não correspondem ao que foi construído.
