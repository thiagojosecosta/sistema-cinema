package com.mycompany.cinemasistema.dao;

import io.github.cdimascio.dotenv.Dotenv;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import org.postgresql.util.PSQLException;

public class ConexaoBanco {

    private static final Dotenv DOTENV = Dotenv.configure().ignoreIfMissing().load();

    private static final String URL = valor("CINEMA_DB_URL", "jdbc:postgresql://localhost:5432/cinema?currentSchema=cinema");
    private static final String USUARIO = valor("CINEMA_DB_USUARIO", "cinema_user");

    static final String VIOLACAO_UNICA = "23505";
    static final String VIOLACAO_CHAVE_ESTRANGEIRA = "23503";
    static final String VIOLACAO_CHECK = "23514";
    static final String ERRO_TRIGGER = "P0001";

    private ConexaoBanco() {
    }

    public static Connection obterConexao() throws SQLException {
        String senha = DOTENV.get("CINEMA_DB_SENHA");
        if (senha == null || senha.isEmpty()) {
            throw new SQLException("defina CINEMA_DB_SENHA no arquivo .env ou nas variáveis de ambiente");
        }
        return DriverManager.getConnection(URL, USUARIO, senha);
    }

    static RuntimeException falha(String acao, SQLException e) {
        return new RuntimeException("Não foi possível " + acao + ".\n"
                + "Confira se o banco de dados está ligado e tente de novo.\n\n"
                + "Detalhe: " + e.getMessage(), e);
    }

    static String mensagemTrigger(SQLException e) {
        if (e instanceof PSQLException erro && erro.getServerErrorMessage() != null) {
            return erro.getServerErrorMessage().getMessage();
        }
        return e.getMessage();
    }

    private static String valor(String variavel, String padrao) {
        String valor = DOTENV.get(variavel);
        return valor == null || valor.isEmpty() ? padrao : valor;
    }
}
