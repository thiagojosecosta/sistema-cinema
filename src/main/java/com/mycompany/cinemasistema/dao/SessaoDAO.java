package com.mycompany.cinemasistema.dao;

import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import com.mycompany.cinemasistema.modelo.Sessao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class SessaoDAO {

    /** Colunas da sessão, do filme e da sala: a sessão já vem com o filme e a sala montados. */
    static final String COLUNAS = "se.id_sessao, se.data_hora, se.preco, "
            + "f.id_filme, f.titulo, f.genero, f.duracao_minutos, f.classificacao, f.sinopse, f.situacao, "
            + "s.id_sala, s.numero, s.tipo, s.fileiras, s.poltronas_por_fileira";
    static final String JUNCAO = "sessao se JOIN filme f ON f.id_filme = se.id_filme JOIN sala s ON s.id_sala = se.id_sala";
    private static final String SELECT = "SELECT " + COLUNAS + " FROM " + JUNCAO + " ";

    public void inserir(Sessao sessao) {
        String sql = "INSERT INTO sessao (id_filme, id_sala, data_hora, preco) VALUES (?, ?, ?, ?)";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, sessao);
            ps.executeUpdate();
            try (ResultSet chaves = ps.getGeneratedKeys()) {
                if (chaves.next()) {
                    sessao.setId(chaves.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw traduzir("cadastrar a sessão", e);
        }
    }

    public void atualizar(Sessao sessao) {
        String sql = "UPDATE sessao SET id_filme = ?, id_sala = ?, data_hora = ?, preco = ? WHERE id_sessao = ?";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql)) {
            preencher(ps, sessao);
            ps.setInt(5, sessao.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw traduzir("salvar a sessão", e);
        }
    }

    /** Todas as sessões, das mais novas para as mais antigas. */
    public List<Sessao> listar() {
        return consultar(SELECT + "ORDER BY se.data_hora DESC", "carregar as sessões");
    }

    /** Sessões que ainda não começaram (as que podem vender ingresso), da mais próxima para a mais distante. */
    public List<Sessao> listarAbertas() {
        return consultar(SELECT + "WHERE se.data_hora > now() ORDER BY se.data_hora", "carregar as sessões à venda");
    }

    public Sessao buscarPorId(int id) {
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(SELECT + "WHERE se.id_sessao = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? montar(rs) : null;
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("buscar a sessão", e);
        }
    }

    /** Poltronas já vendidas (ingressos cancelados não contam). Usa a função do banco fn_poltronas_ocupadas. */
    public Set<String> poltronasOcupadas(Sessao sessao) {
        String sql = "SELECT * FROM fn_poltronas_ocupadas(?)";
        Set<String> ocupadas = new LinkedHashSet<>();
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql)) {
            ps.setInt(1, sessao.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ocupadas.add(rs.getString(1));
                }
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("carregar o mapa de poltronas", e);
        }
        return ocupadas;
    }

    public void excluir(Sessao sessao) {
        String sql = "DELETE FROM sessao WHERE id_sessao = ?";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql)) {
            ps.setInt(1, sessao.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            if (ConexaoBanco.VIOLACAO_CHAVE_ESTRANGEIRA.equals(e.getSQLState())) {
                throw new RegraNegocioException("Essa sessão já tem ingressos vendidos e não pode ser excluída.");
            }
            throw ConexaoBanco.falha("excluir a sessão", e);
        }
    }

    private List<Sessao> consultar(String sql, String acao) {
        List<Sessao> sessoes = new ArrayList<>();
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                sessoes.add(montar(rs));
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha(acao, e);
        }
        return sessoes;
    }

    private void preencher(PreparedStatement ps, Sessao sessao) throws SQLException {
        ps.setInt(1, sessao.getFilme().getId());
        ps.setInt(2, sessao.getSala().getId());
        ps.setTimestamp(3, Timestamp.valueOf(sessao.getDataHora()));
        ps.setBigDecimal(4, sessao.getPreco());
    }

    /** O trigger trg_sessao_conflito avisa quando a sala já está ocupada nesse horário. */
    private RuntimeException traduzir(String acao, SQLException e) {
        if (ConexaoBanco.ERRO_TRIGGER.equals(e.getSQLState())) {
            return new RegraNegocioException(ConexaoBanco.mensagemTrigger(e) + ".");
        }
        return ConexaoBanco.falha(acao, e);
    }

    /** Monta a sessão (com filme e sala) a partir de uma linha do SELECT (usado também pelo VendaDAO). */
    static Sessao montar(ResultSet rs) throws SQLException {
        Sessao sessao = new Sessao(FilmeDAO.montar(rs), SalaDAO.montar(rs),
                rs.getTimestamp("data_hora").toLocalDateTime(), rs.getBigDecimal("preco"));
        sessao.setId(rs.getInt("id_sessao"));
        return sessao;
    }
}
