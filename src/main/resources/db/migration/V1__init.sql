-- ============================================================================
-- MagaLift WMS - MVP Movimentação de Caixas (Mezanino) & Operador Empilhadeira
-- Migration V1: Estrutura inicial, índices operacionais e seeds para teste
-- ============================================================================

CREATE TABLE usuarios (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    matricula   VARCHAR(30)  NOT NULL,
    nome        VARCHAR(120) NOT NULL,
    senha_hash  VARCHAR(255) NOT NULL,
    role        VARCHAR(30)  NOT NULL,
    ativo       BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em   TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_usuarios PRIMARY KEY (id),
    CONSTRAINT uk_usuarios_matricula UNIQUE (matricula),
    CONSTRAINT ck_usuarios_role CHECK (role IN ('MOVIMENTADOR', 'OPERADOR_EMPILHADEIRA'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_usuarios_role_ativo ON usuarios (role, ativo);

CREATE TABLE operador_sessao (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    operador_id   BIGINT       NOT NULL,
    status_atual  VARCHAR(20)  NOT NULL DEFAULT 'OFFLINE',
    atualizado_em TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version       BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_operador_sessao PRIMARY KEY (id),
    CONSTRAINT uk_operador_sessao_operador UNIQUE (operador_id),
    CONSTRAINT fk_operador_sessao_usuario FOREIGN KEY (operador_id) REFERENCES usuarios (id),
    CONSTRAINT ck_operador_sessao_status CHECK (status_atual IN ('ONLINE', 'BANHEIRO', 'OFFLINE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_operador_sessao_status ON operador_sessao (status_atual);

CREATE TABLE operador_status_log (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    operador_id     BIGINT       NOT NULL,
    matricula       VARCHAR(30)  NOT NULL,
    status_anterior VARCHAR(20)  NOT NULL,
    status_novo     VARCHAR(20)  NOT NULL,
    timestamp_utc   TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_operador_status_log PRIMARY KEY (id),
    CONSTRAINT fk_operador_status_log_usuario FOREIGN KEY (operador_id) REFERENCES usuarios (id),
    CONSTRAINT ck_op_log_status_anterior CHECK (status_anterior IN ('ONLINE', 'BANHEIRO', 'OFFLINE')),
    CONSTRAINT ck_op_log_status_novo CHECK (status_novo IN ('ONLINE', 'BANHEIRO', 'OFFLINE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_op_status_log_matricula_ts ON operador_status_log (matricula, timestamp_utc);
CREATE INDEX idx_op_status_log_operador_ts ON operador_status_log (operador_id, timestamp_utc);

CREATE TABLE solicitacoes_caixa (
    id                    BIGINT       NOT NULL AUTO_INCREMENT,
    andar                 VARCHAR(20)  NOT NULL,
    quantidade_aproximada INT          NULL,
    observacao            VARCHAR(255) NULL,
    status                VARCHAR(20)  NOT NULL DEFAULT 'PENDENTE',
    movimentador_id       BIGINT       NOT NULL,
    operador_id           BIGINT       NULL,
    criado_em             TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    iniciado_em           TIMESTAMP(6) NULL,
    concluido_em          TIMESTAMP(6) NULL,
    cancelado_em          TIMESTAMP(6) NULL,
    version               BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_solicitacoes_caixa PRIMARY KEY (id),
    CONSTRAINT fk_solicitacoes_movimentador FOREIGN KEY (movimentador_id) REFERENCES usuarios (id),
    CONSTRAINT fk_solicitacoes_operador FOREIGN KEY (operador_id) REFERENCES usuarios (id),
    CONSTRAINT ck_solicitacoes_andar CHECK (andar IN ('ANDAR_1', 'ANDAR_2', 'ANDAR_3', 'ANDAR_4')),
    CONSTRAINT ck_solicitacoes_status CHECK (status IN ('PENDENTE', 'EM_ATENDIMENTO', 'CONCLUIDA', 'CANCELADA')),
    CONSTRAINT ck_solicitacoes_quantidade CHECK (quantidade_aproximada IS NULL OR quantidade_aproximada > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_solicitacoes_status_criado ON solicitacoes_caixa (status, criado_em, id);
CREATE INDEX idx_solicitacoes_andar_status ON solicitacoes_caixa (andar, status);
CREATE INDEX idx_solicitacoes_movimentador ON solicitacoes_caixa (movimentador_id, status);
CREATE INDEX idx_solicitacoes_operador ON solicitacoes_caixa (operador_id, status);

-- ============================================================================
-- Seeds iniciais para teste imediato (senha padrão em BCrypt strength 10: 123456)
-- ============================================================================
INSERT INTO usuarios (matricula, nome, senha_hash, role, ativo, criado_em) VALUES
    ('OP001',  'Carlos Empilhadeira', '$2a$10$sWEsg068jFMzuselB34zZe/LkJnuGzuIdzTRtAMLitqAomUQzruiK', 'OPERADOR_EMPILHADEIRA', TRUE, CURRENT_TIMESTAMP(6)),
    ('MOV001', 'Ana Movimentadora',   '$2a$10$aDdWGw0Yp0diCGsLySqHMuvAJMXOfptXGQV1FDHapz9585FhrzUGG', 'MOVIMENTADOR',          TRUE, CURRENT_TIMESTAMP(6)),
    ('MOV002', 'Bruno Movimentador',  '$2a$10$uRJZBqLHFsA9hdfaIx7u.eDHWMmVrYqzgkl8N6GYsboo8xYEmXcaq', 'MOVIMENTADOR',          TRUE, CURRENT_TIMESTAMP(6));

-- Sessão inicial do operador OP001 iniciando como OFFLINE (operador muda para ONLINE ao iniciar turno)
INSERT INTO operador_sessao (operador_id, status_atual, atualizado_em, version)
SELECT id, 'OFFLINE', CURRENT_TIMESTAMP(6), 0
FROM usuarios
WHERE matricula = 'OP001';
