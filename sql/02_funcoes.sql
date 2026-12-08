-- 02: funções e triggers
-- A regra de negócio principal fica no Java (pacote controle). Os triggers
-- abaixo são uma segunda proteção: mesmo que algo passe pelo sistema, o banco
-- não aceita dados que não fazem sentido.
SET search_path TO cinema;

-- Poltronas já vendidas de uma sessão (usado para pintar o mapa de poltronas)
CREATE OR REPLACE FUNCTION fn_poltronas_ocupadas(p_sessao INT)
RETURNS SETOF VARCHAR LANGUAGE sql STABLE AS $$
    SELECT poltrona FROM ingresso WHERE id_sessao = p_sessao AND NOT cancelado ORDER BY poltrona;
$$;

-- Horário em que a sessão termina (início + duração do filme + 15 min de limpeza da sala)
CREATE OR REPLACE FUNCTION fn_fim_sessao(p_filme INT, p_inicio TIMESTAMP)
RETURNS TIMESTAMP LANGUAGE sql STABLE AS $$
    SELECT p_inicio + make_interval(mins => duracao_minutos + 15) FROM filme WHERE id_filme = p_filme;
$$;

-- A poltrona precisa existir na sala da sessão (ex.: "K3" não existe numa sala de 8 fileiras)
CREATE OR REPLACE FUNCTION trg_valida_poltrona() RETURNS TRIGGER LANGUAGE plpgsql AS $$
DECLARE
    v_fileiras  INT;
    v_por_fila  INT;
    v_fileira   INT := ascii(substr(NEW.poltrona, 1, 1)) - ascii('A') + 1;
    v_numero    INT := substr(NEW.poltrona, 2)::INT;
BEGIN
    SELECT s.fileiras, s.poltronas_por_fileira INTO v_fileiras, v_por_fila
    FROM sessao se JOIN sala s ON s.id_sala = se.id_sala
    WHERE se.id_sessao = NEW.id_sessao;

    IF v_fileira > v_fileiras OR v_numero > v_por_fila THEN
        RAISE EXCEPTION 'Poltrona % não existe nesta sala (% fileiras x % poltronas)',
            NEW.poltrona, v_fileiras, v_por_fila;
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER trg_ingresso_poltrona BEFORE INSERT OR UPDATE OF poltrona, id_sessao ON ingresso
FOR EACH ROW EXECUTE FUNCTION trg_valida_poltrona();

-- Duas sessões não podem ocupar a mesma sala no mesmo horário
CREATE OR REPLACE FUNCTION trg_conflito_sessao() RETURNS TRIGGER LANGUAGE plpgsql AS $$
DECLARE v_conflito INT;
BEGIN
    SELECT se.id_sessao INTO v_conflito
    FROM sessao se
    WHERE se.id_sala = NEW.id_sala
      AND se.id_sessao <> COALESCE(NEW.id_sessao, 0)
      AND NEW.data_hora < fn_fim_sessao(se.id_filme, se.data_hora)
      AND se.data_hora  < fn_fim_sessao(NEW.id_filme, NEW.data_hora)
    LIMIT 1;

    IF FOUND THEN
        RAISE EXCEPTION 'A sala já tem a sessão % nesse horário', v_conflito;
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER trg_sessao_conflito BEFORE INSERT OR UPDATE OF id_sala, id_filme, data_hora ON sessao
FOR EACH ROW EXECUTE FUNCTION trg_conflito_sessao();

-- Venda cancelada não muda mais; ao cancelar, registra quando (agora, se não for informado)
CREATE OR REPLACE FUNCTION trg_situacao_venda() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF OLD.situacao = 'CANCELADA' THEN
        RAISE EXCEPTION 'Venda % está cancelada e não pode ser alterada', OLD.id_venda;
    END IF;
    IF NEW.situacao = 'CANCELADA' THEN
        NEW.cancelada_em := COALESCE(NEW.cancelada_em, now());
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER trg_venda_situacao BEFORE UPDATE ON venda
FOR EACH ROW EXECUTE FUNCTION trg_situacao_venda();

-- Na venda, o cliente (se houver) precisa ser CLIENTE e quem vende precisa ser ATENDENTE ou GERENTE
-- (as duas colunas apontam para a mesma tabela pessoa). Sem cliente = venda sem identificação.
CREATE OR REPLACE FUNCTION trg_valida_pessoas_venda() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.id_cliente IS NOT NULL
       AND NOT EXISTS (SELECT 1 FROM pessoa WHERE id_pessoa = NEW.id_cliente AND tipo = 'CLIENTE') THEN
        RAISE EXCEPTION 'A pessoa % não é um cliente', NEW.id_cliente;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pessoa WHERE id_pessoa = NEW.id_funcionario AND tipo <> 'CLIENTE') THEN
        RAISE EXCEPTION 'A pessoa % não é um funcionário', NEW.id_funcionario;
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER trg_venda_pessoas BEFORE INSERT OR UPDATE OF id_cliente, id_funcionario ON venda
FOR EACH ROW EXECUTE FUNCTION trg_valida_pessoas_venda();
