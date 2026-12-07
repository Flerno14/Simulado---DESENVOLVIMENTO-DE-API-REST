CREATE TABLE reserva (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sala_id bigint NOT NULL REFERENCES sala(id),
    responsavel text NOT NULL,
    email_responsavel text NOT NULL,
    quantidade_participantes integer NOT NULL CHECK (quantidade_participantes > 0),
    data_hora_inicio timestamp NOT NULL,
    data_hora_fim timestamp NOT NULL,
    finalidade text NOT NULL,
    status varchar(16) NOT NULL CHECK (status IN ('AGENDADA', 'CANCELADA', 'CONCLUIDA')),
    CHECK (data_hora_inicio < data_hora_fim)
);

CREATE INDEX reserva_sala_status_inicio ON reserva (sala_id, status, data_hora_inicio);
