-- 04: dados de exemplo
-- Todas as datas são relativas ao dia em que o script roda (CURRENT_DATE):
--   * sessões dos últimos 5 dias, já exibidas, com vendas: histórico para os relatórios;
--   * sessões de amanhã e depois, ainda à venda: aparecem na tela de venda.
-- Assim o banco de exemplo funciona em qualquer dia em que for recriado.
--
-- Logins de teste (senha guardada como hash PBKDF2-SHA256, formato iteracoes:salt:hash):
--   Gerente   -> matrícula G001, senha gerente123
--   Atendente -> matrícula A001, senha atendente123
--   Atendente -> matrícula A002, senha atendente123
SET search_path TO cinema;

-- Clientes primeiro (ids 1 a 4), depois os funcionários (ids 5 a 7)
INSERT INTO pessoa (tipo, nome, cpf, telefone, email, data_nascimento, estudante) VALUES
('CLIENTE', 'Carlos Eduardo Silva', '86288366757', '(46) 98800-2001', 'carlos.silva@email.com', '1990-04-12', FALSE),
('CLIENTE', 'Ana Beatriz Rocha',    '74682489070', '(46) 98800-2002', 'ana.rocha@email.com', '2005-09-30', TRUE),
('CLIENTE', 'Pedro Henrique Alves', '15350946056', '(46) 98800-2003', NULL, '2012-01-18', FALSE),
('CLIENTE', 'Fernanda Kowalski',    '48767846041', '(46) 98800-2004', 'fernanda.k@email.com', '1978-11-05', FALSE);

INSERT INTO pessoa (tipo, nome, cpf, telefone, email, matricula, senha_hash, turno) VALUES
('GERENTE',   'Mariana Lopes',  '52998224725', '(46) 99901-1001', 'mariana.lopes@cinema.local', 'G001', '120000:MGuXb1MKJcIblP639lURPA==:g4LphRpQsRtJPI4xf+3ItN+SCKbFWHbXpl1eQezU5RE=', 'Tarde'),
('ATENDENTE', 'Rafael Moreira', '11144477735', '(46) 99901-1002', 'rafael.moreira@cinema.local', 'A001', '120000:kFTynQCzRo9vp/ZhdD+bxg==:TnMutcuT+Xk3BTW1OgTeLjD7lTqm4dKiTz/CUA5FN6M=', 'Tarde'),
('ATENDENTE', 'Juliana Prado',  '39053344705', '(46) 99901-1003', 'juliana.prado@cinema.local', 'A002', '120000:kFTynQCzRo9vp/ZhdD+bxg==:TnMutcuT+Xk3BTW1OgTeLjD7lTqm4dKiTz/CUA5FN6M=', 'Noite');

INSERT INTO filme (titulo, genero, duracao_minutos, classificacao, sinopse, situacao) VALUES
('Rota Estelar',          'Ficção científica', 128, 'DOZE',      'Uma tripulação perdida tenta voltar para casa atravessando um setor desconhecido da galáxia.', 'EM_CARTAZ'),
('O Segredo da Araucária','Aventura',          102, 'LIVRE',     'Três amigos descobrem um mapa antigo escondido numa floresta de araucárias.', 'EM_CARTAZ'),
('Noite Sem Fim',         'Terror',             95, 'DEZESSEIS', 'Uma família fica presa numa casa de campo durante um apagão que não termina.', 'EM_CARTAZ'),
('Contas a Acertar',      'Comédia',           110, 'QUATORZE',  'Dois irmãos brigados precisam dividir a herança de uma pizzaria falida.', 'FORA_DE_CARTAZ');

INSERT INTO sala (numero, tipo, fileiras, poltronas_por_fileira) VALUES
(1, '2D',  10, 12),
(2, '3D',   8, 10),
(3, 'VIP',  5,  8);

-- Sessões 1 a 6: futuras (à venda)
INSERT INTO sessao (id_filme, id_sala, data_hora, preco) VALUES
(1, 1, CURRENT_DATE + 1 + TIME '14:00', 28.00),
(1, 1, CURRENT_DATE + 1 + TIME '19:30', 32.00),
(2, 2, CURRENT_DATE + 1 + TIME '15:00', 36.00),
(3, 3, CURRENT_DATE + 1 + TIME '21:00', 45.00),
(2, 1, CURRENT_DATE + 2 + TIME '16:30', 28.00),
(3, 2, CURRENT_DATE + 2 + TIME '22:00', 36.00);

-- Sessões 7 a 13: já exibidas (histórico)
-- "Contas a Acertar" saiu de cartaz, mas teve sessões nos últimos dias.
INSERT INTO sessao (id_filme, id_sala, data_hora, preco) VALUES
(1, 1, CURRENT_DATE - 5 + TIME '19:30', 32.00),
(2, 2, CURRENT_DATE - 4 + TIME '15:00', 36.00),
(4, 1, CURRENT_DATE - 4 + TIME '20:00', 28.00),
(3, 3, CURRENT_DATE - 3 + TIME '21:00', 45.00),
(1, 2, CURRENT_DATE - 2 + TIME '18:00', 36.00),
(2, 1, CURRENT_DATE - 1 + TIME '14:00', 28.00),
(4, 3, CURRENT_DATE - 1 + TIME '20:00', 45.00);

INSERT INTO produto (nome, categoria, preco, estoque) VALUES
('Combo Casal (pipoca G + 2 refri)', 'COMBO',  52.00, 40),
('Combo Individual',                 'COMBO',  32.00, 60),
('Pipoca média',                     'PIPOCA', 22.00, 80),
('Pipoca grande',                    'PIPOCA', 28.00, 80),
('Refrigerante 500 ml',              'BEBIDA', 12.00, 120),
('Água 500 ml',                      'BEBIDA',  6.00, 100),
('Chocolate',                        'DOCE',    9.00, 50);

-- Vendas. O total começa em 0 e é calculado no fim, a partir dos ingressos e da bomboniere.
-- Vendas 1 a 10: dos últimos dias (feitas um pouco antes de cada sessão)
INSERT INTO venda (id_cliente, id_funcionario, data_hora, forma_pagamento) VALUES
(1, 6, CURRENT_DATE - 5 + TIME '19:00', 'PIX'),             --  1: sessão 7
(4, 7, CURRENT_DATE - 5 + TIME '19:10', 'DINHEIRO'),        --  2: sessão 7
(2, 6, CURRENT_DATE - 4 + TIME '14:20', 'CARTAO_DEBITO'),   --  3: sessão 8
(3, 6, CURRENT_DATE - 4 + TIME '14:30', 'PIX'),             --  4: sessão 8
(1, 7, CURRENT_DATE - 4 + TIME '19:40', 'CARTAO_CREDITO'),  --  5: sessão 9
(4, 7, CURRENT_DATE - 3 + TIME '20:30', 'PIX'),             --  6: sessão 10
(2, 6, CURRENT_DATE - 2 + TIME '17:30', 'PIX'),             --  7: sessão 11
(1, 6, CURRENT_DATE - 1 + TIME '13:30', 'DINHEIRO'),        --  8: sessão 12
(4, 7, CURRENT_DATE - 1 + TIME '19:30', 'CARTAO_DEBITO'),   --  9: sessão 13
(3, 6, CURRENT_DATE - 2 + TIME '17:00', 'PIX');             -- 10: sessão 11 (será cancelada)

-- Vendas 11 a 14: de hoje, para as sessões futuras
INSERT INTO venda (id_cliente, id_funcionario, forma_pagamento) VALUES
(1, 6, 'PIX'),            -- 11: sessão 2
(2, 6, 'CARTAO_DEBITO'),  -- 12: sessão 3
(4, 7, 'DINHEIRO'),       -- 13: sessão 4
(3, 7, 'PIX');            -- 14: sessão 1 (será cancelada)

-- Meia-entrada = metade do preço da sessão
INSERT INTO ingresso (id_venda, id_sessao, poltrona, tipo, preco) VALUES
( 1,  7, 'E6', 'INTEIRA', 32.00), ( 1,  7, 'E7', 'INTEIRA', 32.00),
( 2,  7, 'F1', 'INTEIRA', 32.00),
( 3,  8, 'D5', 'MEIA',    18.00),
( 4,  8, 'D6', 'INTEIRA', 36.00), ( 4,  8, 'D7', 'MEIA',    18.00),
( 5,  9, 'C3', 'INTEIRA', 28.00), ( 5,  9, 'C4', 'INTEIRA', 28.00),
( 6, 10, 'B4', 'INTEIRA', 45.00), ( 6, 10, 'B5', 'INTEIRA', 45.00),
( 7, 11, 'E5', 'MEIA',    18.00),
( 8, 12, 'G6', 'INTEIRA', 28.00), ( 8, 12, 'G7', 'INTEIRA', 28.00), ( 8, 12, 'G8', 'MEIA', 14.00),
( 9, 13, 'A3', 'INTEIRA', 45.00), ( 9, 13, 'A4', 'INTEIRA', 45.00),
(10, 11, 'H1', 'INTEIRA', 36.00),
(11,  2, 'E6', 'INTEIRA', 32.00), (11,  2, 'E7', 'INTEIRA', 32.00),
(12,  3, 'D5', 'MEIA',    18.00),
(13,  4, 'B4', 'INTEIRA', 45.00), (13,  4, 'B5', 'INTEIRA', 45.00),
(14,  1, 'A1', 'INTEIRA', 28.00);

-- Produtos: 1 Combo Casal, 2 Combo Individual, 3 Pipoca média, 4 Pipoca grande,
--           5 Refrigerante, 6 Água, 7 Chocolate
INSERT INTO item_bomboniere (id_venda, id_produto, quantidade, preco_unitario) VALUES
( 1, 1, 1, 52.00),
( 2, 6, 1,  6.00),
( 3, 3, 1, 22.00),
( 4, 2, 2, 32.00),
( 5, 4, 1, 28.00), ( 5, 5, 2, 12.00),
( 6, 7, 2,  9.00),
( 7, 5, 1, 12.00),
( 8, 1, 1, 52.00), ( 8, 3, 1, 22.00),
( 9, 1, 1, 52.00),
(11, 1, 1, 52.00),
(12, 5, 1, 12.00);

-- Total de cada venda = ingressos + bomboniere
UPDATE venda v SET total =
      (SELECT COALESCE(sum(i.preco), 0) FROM ingresso i WHERE i.id_venda = v.id_venda)
    + (SELECT COALESCE(sum(ib.quantidade * ib.preco_unitario), 0) FROM item_bomboniere ib WHERE ib.id_venda = v.id_venda);

-- Estoque já descontado do que foi vendido
UPDATE produto p SET estoque = estoque -
    (SELECT COALESCE(sum(ib.quantidade), 0) FROM item_bomboniere ib WHERE ib.id_produto = p.id_produto);

-- Cancelamentos: a poltrona volta a ficar livre e a venda sai do faturamento
UPDATE ingresso SET cancelado = TRUE WHERE id_venda IN (10, 14);
UPDATE venda SET situacao = 'CANCELADA', cancelada_em = CURRENT_DATE - 2 + TIME '17:20' WHERE id_venda = 10;
UPDATE venda SET situacao = 'CANCELADA' WHERE id_venda = 14;
