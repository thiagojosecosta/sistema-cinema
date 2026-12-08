package com.mycompany.cinemasistema.controle;

import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import com.mycompany.cinemasistema.dao.PessoaDAO;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Entrada no sistema: confere matrícula e senha e devolve quem entrou.
 *
 * A senha nunca é guardada no banco: só um "hash" dela (PBKDF2 com SHA-256),
 * no formato iteracoes:sal:hash. No login, a senha digitada passa pelo mesmo
 * cálculo e o resultado é comparado com o que está no banco.
 */
public class LoginControle {

    private static final int ITERACOES = 120_000;

    private final PessoaDAO pessoaDAO = new PessoaDAO();

    public Funcionario entrar(String matricula, String senha) {
        if (matricula == null || matricula.isBlank() || senha == null || senha.isBlank()) {
            throw new RegraNegocioException("Informe a matrícula e a senha.");
        }
        Funcionario funcionario = pessoaDAO.buscarFuncionarioPorMatricula(matricula.trim().toUpperCase());
        // A mesma mensagem nos dois casos, para não revelar quais matrículas existem.
        if (funcionario == null || !senhaConfere(senha, funcionario.getSenhaHash())) {
            throw new RegraNegocioException("Matrícula ou senha incorreta.");
        }
        return funcionario;
    }

    /** Gera o hash para guardar no banco (usado no cadastro de funcionário). */
    public static String gerarHash(String senha) {
        byte[] sal = new byte[16];
        new SecureRandom().nextBytes(sal);
        Base64.Encoder base64 = Base64.getEncoder();
        return ITERACOES + ":" + base64.encodeToString(sal) + ":" + base64.encodeToString(calcular(senha, sal, ITERACOES));
    }

    private static boolean senhaConfere(String senha, String hashGuardado) {
        String[] partes = hashGuardado == null ? new String[0] : hashGuardado.split(":");
        if (partes.length != 3) {
            return false;
        }
        byte[] sal = Base64.getDecoder().decode(partes[1]);
        byte[] esperado = Base64.getDecoder().decode(partes[2]);
        return MessageDigest.isEqual(esperado, calcular(senha, sal, Integer.parseInt(partes[0])));
    }

    private static byte[] calcular(String senha, byte[] sal, int iteracoes) {
        try {
            PBEKeySpec especificacao = new PBEKeySpec(senha.toCharArray(), sal, iteracoes, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(especificacao).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 não disponível nesta JVM", e);
        }
    }
}
