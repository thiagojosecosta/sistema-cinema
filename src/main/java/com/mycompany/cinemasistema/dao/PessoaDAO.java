package com.mycompany.cinemasistema.dao;

import com.mycompany.cinemasistema.modelo.Cliente;
import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.modelo.Pessoa;
import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Clientes e funcionários ficam na mesma tabela "pessoa", separados pela coluna tipo:
 * CLIENTE vira Cliente; ATENDENTE e GERENTE viram Funcionario com o cargo.
 */
public class PessoaDAO {

    private static final String COLUNAS = "p.id_pessoa, p.tipo, p.nome, p.cpf, p.telefone, p.data_nascimento, "
            + "p.estudante, p.matricula, p.senha_hash, p.turno, p.email";

    /** Insere o cliente ou o funcionário (com a senha já em hash) e preenche o id. */
    public void inserir(Pessoa pessoa) {
        String sql = "INSERT INTO pessoa (tipo, nome, cpf, telefone, data_nascimento, estudante, matricula, turno, senha_hash, email) "
                + "VALUES (?::tipo_pessoa, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, pessoa);
            ps.executeUpdate();
            try (ResultSet chaves = ps.getGeneratedKeys()) {
                if (chaves.next()) {
                    pessoa.setId(chaves.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw traduzir("cadastrar " + pessoa.getNome(), e);
        }
    }

    /** Atualiza os dados. A senha do funcionário só muda se vier um hash novo (senão fica a atual). */
    public void atualizar(Pessoa pessoa) {
        String sql = "UPDATE pessoa SET tipo = ?::tipo_pessoa, nome = ?, cpf = ?, telefone = ?, data_nascimento = ?, "
                + "estudante = ?, matricula = ?, turno = ?, senha_hash = COALESCE(?, senha_hash), email = ? WHERE id_pessoa = ?";
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql)) {
            preencher(ps, pessoa);
            ps.setInt(11, pessoa.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw traduzir("salvar " + pessoa.getNome(), e);
        }
    }

    /** Clientes e funcionários ativos juntos, em ordem de nome. */
    public List<Pessoa> listar() {
        return consultar("SELECT " + COLUNAS + " FROM pessoa p WHERE p.ativo ORDER BY p.nome");
    }

    /** Só os clientes. */
    public List<Pessoa> listarClientes() {
        return consultar("SELECT " + COLUNAS + " FROM pessoa p WHERE p.tipo = 'CLIENTE' ORDER BY p.nome");
    }

    /** Busca o cliente pelo CPF (só números), no balcão. Devolve null se não achar. */
    public Cliente buscarClientePorCpf(String cpf) {
        String sql = "SELECT " + COLUNAS + " FROM pessoa p WHERE p.cpf = ? AND p.tipo = 'CLIENTE'";
        return (Cliente) buscarUm(sql, cpf);
    }

    /** Usado no login. Devolve null se não existe funcionário ativo com essa matrícula. */
    public Funcionario buscarFuncionarioPorMatricula(String matricula) {
        String sql = "SELECT " + COLUNAS + " FROM pessoa p WHERE p.matricula = ? AND p.tipo <> 'CLIENTE' AND p.ativo";
        return (Funcionario) buscarUm(sql, matricula);
    }

    /**
     * Remove a pessoa. Quem já tem vendas (comprou ou vendeu) não pode sumir do histórico:
     * o cliente não é excluído, e o funcionário é só desativado (não aparece mais e não entra no sistema).
     */
    public void excluir(Pessoa pessoa) {
        try (Connection conexao = ConexaoBanco.obterConexao()) {
            try (PreparedStatement ps = conexao.prepareStatement("DELETE FROM pessoa WHERE id_pessoa = ?")) {
                ps.setInt(1, pessoa.getId());
                ps.executeUpdate();
            } catch (SQLException e) {
                if (!ConexaoBanco.VIOLACAO_CHAVE_ESTRANGEIRA.equals(e.getSQLState())) {
                    throw e;
                }
                if (pessoa instanceof Cliente) {
                    throw new RegraNegocioException(pessoa.getNome() + " já tem compras registradas e não pode ser excluído.");
                }
                try (PreparedStatement ps = conexao.prepareStatement("UPDATE pessoa SET ativo = FALSE WHERE id_pessoa = ?")) {
                    ps.setInt(1, pessoa.getId());
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("excluir " + pessoa.getNome(), e);
        }
    }

    /** Preenche as colunas de acordo com o tipo: o que não é do tipo fica NULL. */
    private void preencher(PreparedStatement ps, Pessoa pessoa) throws SQLException {
        ps.setString(2, pessoa.getNome());
        ps.setString(3, pessoa.getCpf());
        ps.setString(4, pessoa.getTelefone());
        ps.setString(10, pessoa.getEmail());
        if (pessoa instanceof Cliente cliente) {
            ps.setString(1, "CLIENTE");
            ps.setDate(5, Date.valueOf(cliente.getDataNascimento()));
            ps.setBoolean(6, cliente.isEstudante());
            ps.setNull(7, Types.VARCHAR);
            ps.setNull(8, Types.VARCHAR);
            ps.setNull(9, Types.VARCHAR);
        } else if (pessoa instanceof Funcionario funcionario) {
            ps.setString(1, funcionario.getCargo().name());
            ps.setNull(5, Types.DATE);
            ps.setNull(6, Types.BOOLEAN);
            ps.setString(7, funcionario.getMatricula());
            ps.setString(8, funcionario.getTurno());
            ps.setString(9, funcionario.getSenhaHash());
        }
    }

    private List<Pessoa> consultar(String sql) {
        List<Pessoa> pessoas = new ArrayList<>();
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                pessoas.add(montar(rs));
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("carregar as pessoas", e);
        }
        return pessoas;
    }

    private Pessoa buscarUm(String sql, String valor) {
        try (Connection conexao = ConexaoBanco.obterConexao();
                PreparedStatement ps = conexao.prepareStatement(sql)) {
            ps.setString(1, valor);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? montar(rs) : null;
            }
        } catch (SQLException e) {
            throw ConexaoBanco.falha("buscar a pessoa", e);
        }
    }

    private RuntimeException traduzir(String acao, SQLException e) {
        if (ConexaoBanco.VIOLACAO_UNICA.equals(e.getSQLState())) {
            return new RegraNegocioException("Já existe uma pessoa com esse CPF ou essa matrícula.");
        }
        return ConexaoBanco.falha(acao, e);
    }

    /** A coluna tipo decide qual subclasse de Pessoa é criada (usado também pelo VendaDAO). */
    static Pessoa montar(ResultSet rs) throws SQLException {
        String tipo = rs.getString("tipo");
        Pessoa pessoa;
        if ("CLIENTE".equals(tipo)) {
            pessoa = new Cliente(rs.getString("nome"), rs.getString("cpf"), rs.getString("telefone"),
                    rs.getDate("data_nascimento").toLocalDate(), rs.getBoolean("estudante"));
        } else {
            Funcionario funcionario = new Funcionario(rs.getString("nome"), rs.getString("cpf"), rs.getString("telefone"),
                    rs.getString("matricula"), rs.getString("turno"), Funcionario.Cargo.valueOf(tipo));
            funcionario.setSenhaHash(rs.getString("senha_hash"));
            pessoa = funcionario;
        }
        pessoa.setId(rs.getInt("id_pessoa"));
        pessoa.setEmail(rs.getString("email"));
        return pessoa;
    }
}
