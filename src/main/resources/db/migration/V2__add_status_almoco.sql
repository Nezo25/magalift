-- ============================================================================
-- Migration V2: Adiciona status operacional ALMOCO para operadores
-- ============================================================================

ALTER TABLE operador_sessao
    DROP CONSTRAINT ck_operador_sessao_status;

ALTER TABLE operador_sessao
    ADD CONSTRAINT ck_operador_sessao_status
        CHECK (status_atual IN ('ONLINE', 'BANHEIRO', 'ALMOCO', 'OFFLINE'));

ALTER TABLE operador_status_log
    DROP CONSTRAINT ck_op_log_status_anterior;

ALTER TABLE operador_status_log
    ADD CONSTRAINT ck_op_log_status_anterior
        CHECK (status_anterior IN ('ONLINE', 'BANHEIRO', 'ALMOCO', 'OFFLINE'));

ALTER TABLE operador_status_log
    DROP CONSTRAINT ck_op_log_status_novo;

ALTER TABLE operador_status_log
    ADD CONSTRAINT ck_op_log_status_novo
        CHECK (status_novo IN ('ONLINE', 'BANHEIRO', 'ALMOCO', 'OFFLINE'));
