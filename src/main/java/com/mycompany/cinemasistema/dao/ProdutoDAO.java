package com.mycompany.cinemasistema.dao;

import com.mycompany.cinemasistema.modelo.Produto;
import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ProdutoDAO {

    private static final String COLUNAS = "p.id_produto, p.nome, p.categoria, p.preco, p.estoque";

    public void inserir(Produto produto) {
        String sql = "INSERT INTO produto (nome, categoria, preco, estoque) VALUES (?, ?::categoria_produto, ?, ?)";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, produto);
            ps.executeUpdate();
            try (ResultSet chaves = ps.getGeneratedKeys()) {
                if (chaves.next()) {
                    produto.setId(chaves.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw traduzir("cadastrar o produto", e);
        }
    }

    public void atualizar(Produto produto) {
        String sql = "UPDATE produto SET nome = ?, categoria = ?::categoria_produto, preco = ?, estoque = ? "
                + "WHERE id_produto = ?";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql)) {
            preencher(ps, produto);
            ps.setInt(5, produto.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw traduzir("salvar o produto", e);
        }
    }

    /** Produtos ativos, agrupados por categoria. */
    public List<Produto> listar() {
        String sql = "SELECT " + COLUNAS + " FROM produto p WHERE p.ativo ORDER BY p.categoria, p.nome";
        List<Produto> produtos = new ArrayList<>();
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                produtos.add(montar(rs));
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("carregar os produtos", e);
        }
        return produtos;
    }

    public Produto buscarPorId(int id) {
        String sql = "SELECT " + COLUNAS + " FROM produto p WHERE p.id_produto = ?";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? montar(rs) : null;
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("buscar o produto", e);
        }
    }

    /**
     * Remove o produto. Se ele já foi vendido, só sai do cardápio (fica inativo)
     * para não apagar o histórico das vendas.
     */
    public void excluir(Produto produto) {
        try (Connection conexao = ConexaoBanco.obterConexao()) {
            try (PreparedStatement ps = conexao.prepareStatement("DELETE FROM produto WHERE id_produto = ?")) {
                ps.setInt(1, produto.getId());
                ps.executeUpdate();
            } catch (SQLException e) {
                if (!ConexaoBanco.VIOLACAO_CHAVE_ESTRANGEIRA.equals(e.getSQLState())) {
                    throw e;
                }
                try (PreparedStatement ps = conexao.prepareStatement(
                        "UPDATE produto SET ativo = FALSE WHERE id_produto = ?")) {
                    ps.setInt(1, produto.getId());
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("excluir o produto", e);
        }
    }

    private void preencher(PreparedStatement ps, Produto produto) throws SQLException {
        ps.setString(1, produto.getNome());
        ps.setString(2, produto.getCategoria().name());
        ps.setBigDecimal(3, produto.getPreco());
        ps.setInt(4, produto.getEstoque());
    }

    private RuntimeException traduzir(String acao, SQLException e) {
        if (ConexaoBanco.VIOLACAO_UNICA.equals(e.getSQLState())) {
            return new RegraNegocioException("Já existe um produto com esse nome.");
        }
        return ConexaoBanco.falha(acao, e);
    }

    /** Monta o produto a partir de uma linha com as COLUNAS (usado também pelo VendaDAO). */
    static Produto montar(ResultSet rs) throws SQLException {
        Produto produto = new Produto(rs.getString("nome"), Produto.Categoria.valueOf(rs.getString("categoria")),
                rs.getBigDecimal("preco"), rs.getInt("estoque"));
        produto.setId(rs.getInt("id_produto"));
        return produto;
    }
}
