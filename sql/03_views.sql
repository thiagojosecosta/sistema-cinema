-- 03: views (consultas prontas para as telas e relatórios)
SET search_path TO cinema;

-- Tela de venda: sessões com filme, sala e quantos lugares ainda estão livres
CREATE OR REPLACE VIEW vw_sessoes_disponiveis AS
SELECT se.id_sessao,
       f.titulo,
       f.classificacao,
       s.numero AS sala,
       s.tipo   AS tipo_sala,
       se.data_hora,
       se.preco,
       s.fileiras * s.poltronas_por_fileira                         AS capacidade,
       count(i.id_ingresso)                                         AS vendidos,
       s.fileiras * s.poltronas_por_fileira - count(i.id_ingresso)  AS livres
FROM sessao se
JOIN filme f ON f.id_filme = se.id_filme
JOIN sala  s ON s.id_sala  = se.id_sala
LEFT JOIN ingresso i ON i.id_sessao = se.id_sessao AND NOT i.cancelado
WHERE se.data_hora > now()
GROUP BY se.id_sessao, f.titulo, f.classificacao, s.numero, s.tipo, s.fileiras, s.poltronas_por_fileira;

-- Histórico de vendas (tela de cancelamento e consulta)
CREATE OR REPLACE VIEW vw_vendas_detalhado AS
SELECT v.id_venda,
       v.data_hora,
       COALESCE(c.nome, 'Não identificado') AS cliente,
       c.cpf,
       fu.nome AS funcionario,
       v.forma_pagamento,
       v.situacao,
       (SELECT count(*) FROM ingresso i WHERE i.id_venda = v.id_venda)                 AS qtd_ingressos,
       (SELECT COALESCE(sum(ib.quantidade), 0) FROM item_bomboniere ib WHERE ib.id_venda = v.id_venda) AS qtd_itens_bomboniere,
       v.total
FROM venda v
LEFT JOIN pessoa c ON c.id_pessoa = v.id_cliente
JOIN pessoa fu ON fu.id_pessoa = v.id_funcionario;

-- Relatórios do gerente: as três views têm a coluna "dia" (data da venda), para o
-- sistema filtrar por período (hoje, últimos 7 dias, este mês...) somando os dias.
-- Só vendas finalizadas entram.

-- Faturamento de ingressos por filme e dia
CREATE OR REPLACE VIEW vw_faturamento_filme AS
SELECT f.titulo,
       v.data_hora::DATE                                     AS dia,
       count(i.id_ingresso)                                  AS ingressos,
       count(*) FILTER (WHERE i.tipo = 'MEIA')               AS meias,
       COALESCE(sum(i.preco), 0)                             AS faturamento
FROM filme f
JOIN sessao   se ON se.id_filme = f.id_filme
JOIN ingresso i  ON i.id_sessao = se.id_sessao AND NOT i.cancelado
JOIN venda    v  ON v.id_venda  = i.id_venda   AND v.situacao = 'FINALIZADA'
GROUP BY f.titulo, v.data_hora::DATE;

-- Faturamento da bomboniere por produto e dia
CREATE OR REPLACE VIEW vw_faturamento_bomboniere AS
SELECT p.nome,
       p.categoria,
       v.data_hora::DATE                      AS dia,
       sum(ib.quantidade)                     AS quantidade,
       sum(ib.quantidade * ib.preco_unitario) AS faturamento,
       p.estoque                              AS estoque_atual
FROM produto p
JOIN item_bomboniere ib ON ib.id_produto = p.id_produto
JOIN venda v            ON v.id_venda    = ib.id_venda AND v.situacao = 'FINALIZADA'
GROUP BY p.id_produto, p.nome, p.categoria, p.estoque, v.data_hora::DATE;

-- Faturamento por dia (ingressos + bomboniere)
CREATE OR REPLACE VIEW vw_faturamento_diario AS
SELECT v.data_hora::DATE AS dia,
       count(*)          AS vendas,
       sum(v.total)      AS faturamento
FROM venda v
WHERE v.situacao = 'FINALIZADA'
GROUP BY v.data_hora::DATE;
