-- Inclui o status TROCADO (DRS RN0042) na constraint de status dos pedidos.
-- O Hibernate (ddl-auto=update) não altera constraints já existentes,
-- então bancos criados antes desta mudança precisam rodar este script uma vez.
BEGIN;

ALTER TABLE pedidos DROP CONSTRAINT IF EXISTS pedidos_status_check;

ALTER TABLE pedidos ADD CONSTRAINT pedidos_status_check CHECK (status IN (
    'EM_PROCESSAMENTO', 'APROVADO', 'EM_TRANSPORTE', 'ENTREGUE',
    'EM_TROCA', 'TROCA_AUTORIZADA', 'TROCA_RECUSADA', 'TROCADO', 'CANCELADO'
));

COMMIT;

-- Opcional: trocas antigas já recebidas ficaram como ENTREGUE no fluxo anterior.
-- Atenção: o gráfico de análise só conta ENTREGUE, então esses pedidos sairiam dele.
-- UPDATE pedidos p
-- SET status = 'TROCADO'
-- WHERE p.status = 'ENTREGUE'
--   AND EXISTS (
--       SELECT 1 FROM devolucoes d
--       WHERE d.pedido_id = p.id AND d.data_recebimento IS NOT NULL
--   );
