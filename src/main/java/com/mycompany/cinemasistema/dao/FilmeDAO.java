package com.mycompany.cinemasistema.dao;

import com.mycompany.cinemasistema.modelo.Filme;
import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class FilmeDAO {

    private static final String COLUNAS = "f.id_filme, f.titulo, f.genero, f.duracao_minutos, f.classificacao, f.sinopse, f.situacao";

    /** Insere o filme e preenche o id. */
    public void inserir(Filme filme) {
        String sql = "INSERT INTO filme (titulo, genero, duracao_minutos, classificacao, sinopse, situacao) "
                + "VALUES (?, ?, ?, ?::classificacao, ?, ?::situacao_filme)";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, filme);
            ps.executeUpdate();
            try (ResultSet chaves = ps.getGeneratedKeys()) {
                if (chaves.next()) {
                    filme.setId(chaves.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("cadastrar o filme", e);
        }
    }

    public void atualizar(Filme filme) {
        String sql = "UPDATE filme SET titulo = ?, genero = ?, duracao_minutos = ?, classificacao = ?::classificacao, "
                + "sinopse = ?, situacao = ?::situacao_filme WHERE id_filme = ?";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql)) {
            preencher(ps, filme);
            ps.setInt(7, filme.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBanco.falha("salvar o filme", e);
        }
    }

    public List<Filme> listar() {
        String sql = "SELECT " + COLUNAS + " FROM filme f ORDER BY f.situacao, f.titulo";
        List<Filme> filmes = new ArrayList<>();
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filmes.add(montar(rs));
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("carregar os filmes", e);
        }
        return filmes;
    }

    /** Devolve o filme com esse id, ou null se não existir. */
    public Filme buscarPorId(int id) {
        String sql = "SELECT " + COLUNAS + " FROM filme f WHERE f.id_filme = ?";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? montar(rs) : null;
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("buscar o filme", e);
        }
    }

    public void excluir(Filme filme) {
        String sql = "DELETE FROM filme WHERE id_filme = ?";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql)) {
            ps.setInt(1, filme.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            if (ConexaoBanco.VIOLACAO_CHAVE_ESTRANGEIRA.equals(e.getSQLState())) {
                throw new RegraNegocioException("“" + filme.getTitulo() + "” já tem sessões e não pode ser excluído.\n"
                        + "Se ele não vai mais passar, marque como “Fora de cartaz”.");
            }
            throw ConexaoBanco.falha("excluir o filme", e);
        }
    }

    private void preencher(PreparedStatement ps, Filme filme) throws SQLException {
        ps.setString(1, filme.getTitulo());
        ps.setString(2, filme.getGenero());
        ps.setInt(3, filme.getDuracaoMinutos());
        ps.setString(4, filme.getClassificacao().name());
        ps.setString(5, filme.getSinopse());
        ps.setString(6, filme.getSituacao().name());
    }

    /** Monta o filme a partir de uma linha com as COLUNAS (usado também pelo SessaoDAO). */
    static Filme montar(ResultSet rs) throws SQLException {
        Filme filme = new Filme(rs.getString("titulo"), rs.getString("genero"), rs.getInt("duracao_minutos"),
                Filme.Classificacao.valueOf(rs.getString("classificacao")));
        filme.setId(rs.getInt("id_filme"));
        filme.setSinopse(rs.getString("sinopse"));
        filme.setSituacao(Filme.Situacao.valueOf(rs.getString("situacao")));
        return filme;
    }
}
