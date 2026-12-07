CREATE TABLE sala (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome text NOT NULL,
    localizacao text NOT NULL,
    capacidade integer NOT NULL CHECK (capacidade > 0),
    ativa boolean NOT NULL
);
