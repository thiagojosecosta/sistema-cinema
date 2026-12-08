-- 01: schema, tipos, tabelas, restrições e índices
-- Recria o schema "cinema" do zero: pode ser reexecutado quando quiser.

DROP SCHEMA IF EXISTS cinema CASCADE;
CREATE SCHEMA cinema;
SET search_path TO cinema;

-- O usuário do sistema (criado no 00) usa o schema e lê/grava os dados,
-- mas não pode criar nem apagar tabelas.
GRANT USAGE ON SCHEMA cinema TO cinema_user;
ALTER DEFAULT PRIVILEGES IN SCHEMA cinema GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO cinema_user;
ALTER DEFAULT PRIVILEGES IN SCHEMA cinema GRANT USAGE, SELECT ON SEQUENCES TO cinema_user;

-- Tipos: os mesmos valores dos enums do pacote modelo (Java)
CREATE TYPE tipo_pessoa       AS ENUM ('CLIENTE', 'ATENDENTE', 'GERENTE');
CREATE TYPE classificacao     AS ENUM ('LIVRE', 'DEZ', 'DOZE', 'QUATORZE', 'DEZESSEIS', 'DEZOITO');
CREATE TYPE situacao_filme    AS ENUM ('EM_CARTAZ', 'FORA_DE_CARTAZ');
CREATE TYPE tipo_ingresso     AS ENUM ('INTEIRA', 'MEIA');
CREATE TYPE categoria_produto AS ENUM ('COMBO', 'PIPOCA', 'BEBIDA', 'DOCE');
CREATE TYPE forma_pagamento   AS ENUM ('DINHEIRO', 'PIX', 'CARTAO_DEBITO', 'CARTAO_CREDITO');
CREATE TYPE situacao_venda    AS ENUM ('FINALIZADA', 'CANCELADA');

-- Hierarquia de pessoas numa tabela só, separada pela coluna "tipo":
--   CLIENTE             -> Cliente no Java (usa data_nascimento e estudante)
--   ATENDENTE / GERENTE -> Funcionario no Java, com o cargo (usa matricula, senha_hash e turno)
-- Os CHECKs garantem que cada tipo tenha os campos dele preenchidos.
CREATE TABLE pessoa (
    id_pessoa       SERIAL PRIMARY KEY,
    tipo            tipo_pessoa  NOT NULL,
    nome            VARCHAR(120) NOT NULL,
    cpf             CHAR(11)     NOT NULL UNIQUE CHECK (cpf ~ '^[0-9]{11}$'),
    telefone        VARCHAR(20)  CHECK (telefone ~ '^\([0-9]{2}\) [0-9]{4,5}-[0-9]{4}$'),
    email           VARCHAR(120) CHECK (email ~* '^[a-z0-9._%+-]+@[a-z0-9-]+(\.[a-z0-9-]+)*\.[a-z]{2,}$'),
    -- só cliente
    data_nascimento DATE CHECK (data_nascimento <= CURRENT_DATE),
    estudante       BOOLEAN,
    -- só funcionário
    matricula       VARCHAR(20) UNIQUE,
    senha_hash      VARCHAR(200),
    turno           VARCHAR(20) CHECK (turno IN ('Manhã', 'Tarde', 'Noite')),
    ativo           BOOLEAN NOT NULL DEFAULT TRUE,
    CHECK (tipo <> 'CLIENTE' OR (data_nascimento IS NOT NULL AND estudante IS NOT NULL AND matricula IS NULL)),
    CHECK (tipo =  'CLIENTE' OR (matricula IS NOT NULL AND senha_hash IS NOT NULL AND turno IS NOT NULL))
);

CREATE TABLE filme (
    id_filme        SERIAL PRIMARY KEY,
    titulo          VARCHAR(150) NOT NULL,
    genero          VARCHAR(50)  NOT NULL,
    duracao_minutos INT          NOT NULL CHECK (duracao_minutos BETWEEN 1 AND 600),
    classificacao   classificacao  NOT NULL,
    sinopse         TEXT,
    situacao        situacao_filme NOT NULL DEFAULT 'EM_CARTAZ'
);

-- Fileiras vão de A a Z (máx. 26). A poltrona "C7" é a fileira C, lugar 7.
CREATE TABLE sala (
    id_sala               SERIAL PRIMARY KEY,
    numero                INT         NOT NULL UNIQUE CHECK (numero > 0),
    tipo                  VARCHAR(20) NOT NULL CHECK (tipo IN ('2D', '3D', 'VIP')),
    fileiras              INT         NOT NULL CHECK (fileiras BETWEEN 1 AND 26),
    poltronas_por_fileira INT         NOT NULL CHECK (poltronas_por_fileira BETWEEN 1 AND 30)
);

CREATE TABLE sessao (
    id_sessao SERIAL PRIMARY KEY,
    id_filme  INT           NOT NULL REFERENCES filme(id_filme),
    id_sala   INT           NOT NULL REFERENCES sala(id_sala),
    data_hora TIMESTAMP     NOT NULL,
    preco     NUMERIC(10,2) NOT NULL CHECK (preco > 0)
);

CREATE TABLE produto (
    id_produto SERIAL PRIMARY KEY,
    nome       VARCHAR(80)   NOT NULL UNIQUE,
    categoria  categoria_produto NOT NULL,
    preco      NUMERIC(10,2) NOT NULL CHECK (preco > 0),
    estoque    INT           NOT NULL DEFAULT 0 CHECK (estoque >= 0),
    ativo      BOOLEAN       NOT NULL DEFAULT TRUE
);

CREATE TABLE venda (
    id_venda        SERIAL PRIMARY KEY,
    id_cliente      INT             REFERENCES pessoa(id_pessoa),  -- vazio: cliente não identificado
    id_funcionario  INT             NOT NULL REFERENCES pessoa(id_pessoa),
    data_hora       TIMESTAMP       NOT NULL DEFAULT now(),
    forma_pagamento forma_pagamento NOT NULL,
    situacao        situacao_venda  NOT NULL DEFAULT 'FINALIZADA',
    total           NUMERIC(10,2)   NOT NULL DEFAULT 0 CHECK (total >= 0),
    cancelada_em    TIMESTAMP,
    CHECK ((situacao = 'CANCELADA') = (cancelada_em IS NOT NULL))
);

-- "cancelado" libera a poltrona quando a venda é cancelada, sem apagar o histórico.
CREATE TABLE ingresso (
    id_ingresso SERIAL PRIMARY KEY,
    id_venda    INT           NOT NULL REFERENCES venda(id_venda) ON DELETE CASCADE,
    id_sessao   INT           NOT NULL REFERENCES sessao(id_sessao),
    poltrona    VARCHAR(3)    NOT NULL CHECK (poltrona ~ '^[A-Z][1-9][0-9]?$'),
    tipo        tipo_ingresso NOT NULL,
    preco       NUMERIC(10,2) NOT NULL CHECK (preco > 0),
    cancelado   BOOLEAN       NOT NULL DEFAULT FALSE
);

CREATE TABLE item_bomboniere (
    id_item        SERIAL PRIMARY KEY,
    id_venda       INT           NOT NULL REFERENCES venda(id_venda) ON DELETE CASCADE,
    id_produto     INT           NOT NULL REFERENCES produto(id_produto),
    quantidade     INT           NOT NULL CHECK (quantidade > 0),
    preco_unitario NUMERIC(10,2) NOT NULL CHECK (preco_unitario > 0)
);

-- A mesma poltrona não pode ser vendida duas vezes na mesma sessão
-- (ingressos cancelados não contam: a poltrona volta a ficar livre).
CREATE UNIQUE INDEX uq_poltrona_sessao ON ingresso(id_sessao, poltrona) WHERE NOT cancelado;

CREATE INDEX idx_sessao_filme     ON sessao(id_filme);
CREATE INDEX idx_sessao_sala_data ON sessao(id_sala, data_hora);
CREATE INDEX idx_pessoa_tipo      ON pessoa(tipo);
CREATE INDEX idx_venda_cliente    ON venda(id_cliente);
CREATE INDEX idx_venda_data       ON venda(data_hora);
CREATE INDEX idx_ingresso_venda   ON ingresso(id_venda);
CREATE INDEX idx_item_venda       ON item_bomboniere(id_venda);
