package com.mycompany.cinemasistema.dao;

import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import com.mycompany.cinemasistema.modelo.Sala;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class SalaDAO {

    private static final String COLUNAS = "s.id_sala, s.numero, s.tipo, s.fileiras, s.poltronas_por_fileira";

    public void inserir(Sala sala) {
        String sql = "INSERT INTO sala (numero, tipo, fileiras, poltronas_por_fileira) VALUES (?, ?, ?, ?)";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, sala);
            ps.executeUpdate();
            try (ResultSet chaves = ps.getGeneratedKeys()) {
                if (chaves.next()) {
                    sala.setId(chaves.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw traduzir("cadastrar a sala", sala, e);
        }
    }

    public void atualizar(Sala sala) {
        String sql = "UPDATE sala SET numero = ?, tipo = ?, fileiras = ?, poltronas_por_fileira = ? WHERE id_sala = ?";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql)) {
            preencher(ps, sala);
            ps.setInt(5, sala.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw traduzir("salvar a sala", sala, e);
        }
    }

    public List<Sala> listar() {
        String sql = "SELECT " + COLUNAS + " FROM sala s ORDER BY s.numero";
        List<Sala> salas = new ArrayList<>();
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                salas.add(montar(rs));
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("carregar as salas", e);
        }
        return salas;
    }

    public Sala buscarPorId(int id) {
        String sql = "SELECT " + COLUNAS + " FROM sala s WHERE s.id_sala = ?";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? montar(rs) : null;
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("buscar a sala", e);
        }
    }

    public void excluir(Sala sala) {
        String sql = "DELETE FROM sala WHERE id_sala = ?";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql)) {
            ps.setInt(1, sala.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            if (ConexaoBanco.VIOLACAO_CHAVE_ESTRANGEIRA.equals(e.getSQLState())) {
                throw new RegraNegocioException("A sala " + sala.getNumero() + " já tem sessões e não pode ser excluída.");
            }
            throw ConexaoBanco.falha("excluir a sala", e);
        }
    }

    private void preencher(PreparedStatement ps, Sala sala) throws SQLException {
        ps.setInt(1, sala.getNumero());
        ps.setString(2, sala.getTipo());
        ps.setInt(3, sala.getFileiras());
        ps.setInt(4, sala.getPoltronasPorFileira());
    }

    private RuntimeException traduzir(String acao, Sala sala, SQLException e) {
        if (ConexaoBanco.VIOLACAO_UNICA.equals(e.getSQLState())) {
            return new RegraNegocioException("Já existe a sala número " + sala.getNumero() + ".");
        }
        return ConexaoBanco.falha(acao, e);
    }

    /** Monta a sala a partir de uma linha com as COLUNAS (usado também pelo SessaoDAO). */
    static Sala montar(ResultSet rs) throws SQLException {
        Sala sala = new Sala(rs.getInt("numero"), rs.getString("tipo"), rs.getInt("fileiras"),
                rs.getInt("poltronas_por_fileira"));
        sala.setId(rs.getInt("id_sala"));
        return sala;
    }
}
