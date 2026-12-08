package com.mycompany.cinemasistema.dao;

import com.mycompany.cinemasistema.modelo.Cliente;
import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.modelo.Ingresso;
import com.mycompany.cinemasistema.modelo.ItemBomboniere;
import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import com.mycompany.cinemasistema.modelo.Venda;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class VendaDAO {

    /** Venda com o cliente (LEFT JOIN: pode não ter) e o funcionário (as colunas do funcionário têm apelido para não repetir nome/cpf). */
    private static final String SELECT = "SELECT v.id_venda, v.data_hora, v.forma_pagamento, v.situacao, v.total, "
            + "c.id_pessoa, c.tipo, c.nome, c.cpf, c.telefone, c.email, c.data_nascimento, c.estudante, "
            + "c.matricula, c.senha_hash, c.turno, "
            + "fu.id_pessoa AS fu_id, fu.nome AS fu_nome, fu.matricula AS fu_matricula, fu.tipo AS fu_cargo "
            + "FROM venda v LEFT JOIN pessoa c ON c.id_pessoa = v.id_cliente "
            + "JOIN pessoa fu ON fu.id_pessoa = v.id_funcionario ";

    /**
     * Grava a venda inteira numa transação: a venda, os ingressos, os itens da
     * bomboniere e a baixa no estoque. Se qualquer parte falhar, nada é gravado (ROLLBACK).
     */
    public void registrar(Venda venda) {
        try (Connection conexao = ConexaoBanco.obterConexao()) {
            conexao.setAutoCommit(false);
            try {
                inserirVenda(conexao, venda);
                inserirIngressos(conexao, venda);
                inserirItensEBaixarEstoque(conexao, venda);
                conexao.commit();
            } catch (SQLException | RuntimeException e) {
                conexao.rollback();
                venda.setId(0);
                throw e;
            }
        } catch (SQLException e) {
            if (ConexaoBanco.VIOLACAO_UNICA.equals(e.getSQLState())) {
                throw new RegraNegocioException("Uma das poltronas escolhidas acabou de ser vendida em outro caixa.\n"
                        + "Atualize o mapa e escolha de novo.");
            }
            if (ConexaoBanco.ERRO_TRIGGER.equals(e.getSQLState())) {
                throw new RegraNegocioException(ConexaoBanco.mensagemTrigger(e) + ".");
            }
            throw ConexaoBanco.falha("registrar a venda", e);
        }
    }

    private void inserirVenda(Connection conexao, Venda venda) throws SQLException {
        String sql = "INSERT INTO venda (id_cliente, id_funcionario, data_hora, forma_pagamento, total) "
                + "VALUES (?, ?, ?, ?::forma_pagamento, ?)";
        try (PreparedStatement ps = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (venda.getCliente() == null) {
                ps.setNull(1, java.sql.Types.INTEGER); // venda sem cliente identificado
            } else {
                ps.setInt(1, venda.getCliente().getId());
            }
            ps.setInt(2, venda.getFuncionario().getId());
            ps.setTimestamp(3, Timestamp.valueOf(venda.getDataHora()));
            ps.setString(4, venda.getFormaPagamento().name());
            ps.setBigDecimal(5, venda.getTotal());
            ps.executeUpdate();
            try (ResultSet chaves = ps.getGeneratedKeys()) {
                chaves.next();
                venda.setId(chaves.getInt(1));
            }
        }
    }

    private void inserirIngressos(Connection conexao, Venda venda) throws SQLException {
        String sql = "INSERT INTO ingresso (id_venda, id_sessao, poltrona, tipo, preco) VALUES (?, ?, ?, ?::tipo_ingresso, ?)";
        try (PreparedStatement ps = conexao.prepareStatement(sql)) {
            for (Ingresso ingresso : venda.getIngressos()) {
                ps.setInt(1, venda.getId());
                ps.setInt(2, ingresso.getSessao().getId());
                ps.setString(3, ingresso.getPoltrona());
                ps.setString(4, ingresso.getTipo().name());
                ps.setBigDecimal(5, ingresso.getPreco());
                ps.executeUpdate();
            }
        }
    }

    private void inserirItensEBaixarEstoque(Connection conexao, Venda venda) throws SQLException {
        String inserir = "INSERT INTO item_bomboniere (id_venda, id_produto, quantidade, preco_unitario) VALUES (?, ?, ?, ?)";
        // Só baixa se tiver estoque suficiente: se não tiver, nenhuma linha é alterada.
        String baixar = "UPDATE produto SET estoque = estoque - ? WHERE id_produto = ? AND estoque >= ?";
        try (PreparedStatement psItem = conexao.prepareStatement(inserir);
                PreparedStatement psEstoque = conexao.prepareStatement(baixar)) {
            for (ItemBomboniere item : venda.getItensBomboniere()) {
                psEstoque.setInt(1, item.getQuantidade());
                psEstoque.setInt(2, item.getProduto().getId());
                psEstoque.setInt(3, item.getQuantidade());
                if (psEstoque.executeUpdate() == 0) {
                    throw new RegraNegocioException("Não há estoque suficiente de “" + item.getProduto().getNome() + "”.");
                }
                psItem.setInt(1, venda.getId());
                psItem.setInt(2, item.getProduto().getId());
                psItem.setInt(3, item.getQuantidade());
                psItem.setBigDecimal(4, item.getPrecoUnitario());
                psItem.executeUpdate();
            }
        }
    }

    /**
     * Cancela a venda numa transação: libera as poltronas, devolve os produtos ao
     * estoque e marca a venda como CANCELADA (o trigger registra a hora).
     */
    public void cancelar(Venda venda) {
        try (Connection conexao = ConexaoBanco.obterConexao()) {
            conexao.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conexao.prepareStatement(
                        "UPDATE ingresso SET cancelado = TRUE WHERE id_venda = ?")) {
                    ps.setInt(1, venda.getId());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conexao.prepareStatement(
                        "UPDATE produto p SET estoque = p.estoque + ib.quantidade FROM item_bomboniere ib "
                        + "WHERE ib.id_produto = p.id_produto AND ib.id_venda = ?")) {
                    ps.setInt(1, venda.getId());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conexao.prepareStatement(
                        "UPDATE venda SET situacao = 'CANCELADA' WHERE id_venda = ?")) {
                    ps.setInt(1, venda.getId());
                    ps.executeUpdate();
                }
                conexao.commit();
                venda.setSituacao(Venda.Situacao.CANCELADA);
            } catch (SQLException e) {
                conexao.rollback();
                throw e;
            }
        } catch (SQLException e) {
            if (ConexaoBanco.ERRO_TRIGGER.equals(e.getSQLState())) {
                throw new RegraNegocioException(ConexaoBanco.mensagemTrigger(e) + ".");
            }
            throw ConexaoBanco.falha("cancelar a venda", e);
        }
    }

    /** Todas as vendas, da mais recente para a mais antiga (sem os itens: veja carregarItens). */
    public List<Venda> listar() {
        List<Venda> vendas = new ArrayList<>();
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(SELECT + "ORDER BY v.data_hora DESC, v.id_venda DESC");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                vendas.add(montar(rs));
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("carregar as vendas", e);
        }
        return vendas;
    }

    public Venda buscarPorId(int id) {
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(SELECT + "WHERE v.id_venda = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? montar(rs) : null;
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("buscar a venda", e);
        }
    }

    /** Preenche a venda com os ingressos (e suas sessões) e os itens da bomboniere. */
    public void carregarItens(Venda venda) {
        String sqlIngressos = "SELECT i.id_ingresso, i.poltrona, i.tipo AS tipo_ingresso, i.preco AS preco_ingresso, " + SessaoDAO.COLUNAS
                + " FROM ingresso i JOIN " + SessaoDAO.JUNCAO + " ON se.id_sessao = i.id_sessao"
                + " WHERE i.id_venda = ? ORDER BY i.poltrona";
        String sqlItens = "SELECT ib.id_item, ib.quantidade, ib.preco_unitario, p.id_produto, p.nome, p.categoria, "
                + "p.preco, p.estoque FROM item_bomboniere ib JOIN produto p ON p.id_produto = ib.id_produto "
                + "WHERE ib.id_venda = ? ORDER BY ib.id_item";
        venda.getIngressos().clear();
        venda.getItensBomboniere().clear();
        try (Connection conexao = ConexaoBanco.obterConexao()) {
            try (PreparedStatement ps = conexao.prepareStatement(sqlIngressos)) {
                ps.setInt(1, venda.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Ingresso ingresso = new Ingresso(SessaoDAO.montar(rs), rs.getString("poltrona"),
                                Ingresso.Tipo.valueOf(rs.getString("tipo_ingresso")), rs.getBigDecimal("preco_ingresso"));
                        ingresso.setId(rs.getInt("id_ingresso"));
                        venda.getIngressos().add(ingresso);
                    }
                }
            }
            try (PreparedStatement ps = conexao.prepareStatement(sqlItens)) {
                ps.setInt(1, venda.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ItemBomboniere item = new ItemBomboniere(ProdutoDAO.montar(rs), rs.getInt("quantidade"),
                                rs.getBigDecimal("preco_unitario"));
                        item.setId(rs.getInt("id_item"));
                        venda.getItensBomboniere().add(item);
                    }
                }
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("carregar os itens da venda", e);
        }
    }

    // ---------- Relatórios: consultas sobre as views do banco (03_views.sql) ----------
    // Cada linha volta como Object[] na ordem das colunas, pronta para uma JTable.

    // O período vai de "inicio" a "fim" (os dois dias entram); as views têm uma linha por dia.

    /** Título, ingressos, meias, faturamento. */
    public List<Object[]> faturamentoPorFilme(LocalDate inicio, LocalDate fim) {
        return consultarRelatorio("SELECT titulo, sum(ingressos), sum(meias), sum(faturamento) FROM vw_faturamento_filme "
                + "WHERE dia BETWEEN ? AND ? GROUP BY titulo ORDER BY 4 DESC", "o faturamento por filme", inicio, fim);
    }

    /** Produto, categoria, quantidade vendida, faturamento, estoque atual. */
    public List<Object[]> faturamentoBomboniere(LocalDate inicio, LocalDate fim) {
        return consultarRelatorio("SELECT nome, categoria::text, sum(quantidade), sum(faturamento), max(estoque_atual) "
                + "FROM vw_faturamento_bomboniere WHERE dia BETWEEN ? AND ? GROUP BY nome, categoria ORDER BY 4 DESC",
                "o faturamento da bomboniere", inicio, fim);
    }

    /** Dia, quantidade de vendas, faturamento (do mais recente para o mais antigo). */
    public List<Object[]> faturamentoDiario(LocalDate inicio, LocalDate fim) {
        return consultarRelatorio("SELECT dia, vendas, faturamento FROM vw_faturamento_diario "
                + "WHERE dia BETWEEN ? AND ? ORDER BY dia DESC", "o faturamento diário", inicio, fim);
    }

    /** Quantidade e valor das vendas canceladas no período (pela data da venda). */
    public Object[] canceladas(LocalDate inicio, LocalDate fim) {
        return consultarRelatorio("SELECT count(*), COALESCE(sum(total), 0) FROM venda "
                + "WHERE situacao = 'CANCELADA' AND data_hora::date BETWEEN ? AND ?", "as vendas canceladas", inicio, fim)
                .get(0);
    }

    /**
     * Números do dia para a tela inicial: sessões que ainda vão começar hoje,
     * ingressos vendidos hoje e faturamento de hoje (só vendas finalizadas).
     */
    public Object[] resumoDeHoje() {
        String sql = "SELECT "
                + "(SELECT count(*) FROM sessao WHERE data_hora::date = CURRENT_DATE AND data_hora > now()), "
                + "(SELECT count(*) FROM ingresso i JOIN venda v ON v.id_venda = i.id_venda "
                + "   WHERE v.data_hora::date = CURRENT_DATE AND v.situacao = 'FINALIZADA'), "
                + "(SELECT COALESCE(sum(total), 0) FROM venda "
                + "   WHERE data_hora::date = CURRENT_DATE AND situacao = 'FINALIZADA')";
        List<Object[]> linhas = consultarRelatorio(sql, "o resumo do dia");
        return linhas.get(0);
    }

    private List<Object[]> consultarRelatorio(String sql, String descricao, LocalDate... datas) {
        List<Object[]> linhas = new ArrayList<>();
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql)) {
            for (int i = 0; i < datas.length; i++) {
                ps.setDate(i + 1, java.sql.Date.valueOf(datas[i]));
            }
            try (ResultSet rs = ps.executeQuery()) {
                int colunas = rs.getMetaData().getColumnCount();
                while (rs.next()) {
                    Object[] linha = new Object[colunas];
                    for (int i = 0; i < colunas; i++) {
                        linha[i] = rs.getObject(i + 1);
                    }
                    linhas.add(linha);
                }
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("carregar " + descricao, e);
        }
        return linhas;
    }

    private static Venda montar(ResultSet rs) throws SQLException {
        Funcionario funcionario = new Funcionario();
        funcionario.setId(rs.getInt("fu_id"));
        funcionario.setNome(rs.getString("fu_nome"));
        funcionario.setMatricula(rs.getString("fu_matricula"));
        funcionario.setCargo(Funcionario.Cargo.valueOf(rs.getString("fu_cargo")));

        rs.getInt("id_pessoa");
        Cliente cliente = rs.wasNull() ? null : (Cliente) PessoaDAO.montar(rs);
        Venda venda = new Venda(cliente, funcionario, rs.getTimestamp("data_hora").toLocalDateTime());
        venda.setId(rs.getInt("id_venda"));
        venda.setFormaPagamento(Venda.FormaPagamento.valueOf(rs.getString("forma_pagamento")));
        venda.setSituacao(Venda.Situacao.valueOf(rs.getString("situacao")));
        venda.setTotal(rs.getBigDecimal("total"));
        return venda;
    }
}
