CREATE TABLE auditoria_operacoes (
    id BIGSERIAL PRIMARY KEY,
    usuario VARCHAR(150) NOT NULL,
    metodo VARCHAR(10) NOT NULL,
    recurso VARCHAR(255) NOT NULL,
    status_http INTEGER NOT NULL,
    data_hora TIMESTAMP NOT NULL
);

CREATE INDEX idx_auditoria_operacoes_data_hora
    ON auditoria_operacoes (data_hora DESC);

CREATE INDEX idx_auditoria_operacoes_usuario
    ON auditoria_operacoes (usuario);
