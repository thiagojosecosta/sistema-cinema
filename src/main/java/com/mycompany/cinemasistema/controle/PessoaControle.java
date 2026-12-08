package com.mycompany.cinemasistema.controle;

import com.mycompany.cinemasistema.modelo.Cliente;
import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.modelo.Pessoa;
import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import com.mycompany.cinemasistema.dao.PessoaDAO;
import java.time.LocalDate;
import java.util.List;

/** Clientes e funcionários: os dois tipos de Pessoa. */
public class PessoaControle {

    /** Turnos aceitos (iguais ao CHECK do banco). */
    public static final String[] TURNOS = {"Manhã", "Tarde", "Noite"};

    private final Funcionario logado;
    private final PessoaDAO pessoaDAO = new PessoaDAO();

    public PessoaControle(Funcionario logado) {
        this.logado = logado;
    }

    /**
     * Clientes e funcionários juntos numa lista só. A tela mostra cada um com
     * getTipo() e getDetalhes(), que cada subclasse responde do seu jeito (polimorfismo).
     * O atendente vê só os clientes.
     */
    public List<Pessoa> listarTodas() {
        if (logado.getCargo() == Funcionario.Cargo.GERENTE) {
            return pessoaDAO.listar();
        }
        return pessoaDAO.listarClientes();
    }

    /** Busca no balcão pelo CPF (com ou sem pontuação). Devolve null se ainda não for cliente. */
    public Cliente buscarClientePorCpf(String cpf) {
        return pessoaDAO.buscarClientePorCpf(limparCpf(cpf));
    }

    /** Cadastra ou atualiza a pessoa. Na edição de funcionário, deixe a senha vazia para manter a atual. */
    public void salvar(Pessoa pessoa, String senhaNova) {
        if (pessoa.getNome() == null || pessoa.getNome().isBlank()) {
            throw new RegraNegocioException("Informe o nome.");
        }
        pessoa.setNome(pessoa.getNome().strip().replaceAll("\\s+", " "));
        if (!pessoa.getNome().matches("[\\p{L} '.-]+") || pessoa.getNome().length() < 3) {
            throw new RegraNegocioException("O nome deve ter só letras (e espaços, apóstrofo ou hífen).");
        }
        pessoa.setCpf(limparCpf(pessoa.getCpf()));
        pessoa.setTelefone(formatarTelefone(pessoa.getTelefone()));
        pessoa.setEmail(validarEmail(pessoa.getEmail()));

        if (pessoa instanceof Cliente cliente) {
            // Atendente e gerente cadastram clientes: é feito no balcão, na hora da venda.
            if (cliente.getDataNascimento() == null || cliente.getDataNascimento().isAfter(LocalDate.now())) {
                throw new RegraNegocioException("Informe uma data de nascimento válida.");
            }
        } else if (pessoa instanceof Funcionario funcionario) {
            logado.exigirGerente("cadastrar funcionários");
            validarFuncionario(funcionario, senhaNova);
        }

        if (pessoa.getId() == 0) {
            pessoaDAO.inserir(pessoa);
        } else {
            pessoaDAO.atualizar(pessoa);
        }
    }

    /** Cliente com compras não é excluído; funcionário com vendas é só desativado (veja PessoaDAO.excluir). */
    public void excluir(Pessoa pessoa) {
        logado.exigirGerente("excluir cadastros de pessoas");
        if (pessoa.getId() == logado.getId()) {
            throw new RegraNegocioException("Você não pode excluir o seu próprio cadastro.");
        }
        pessoaDAO.excluir(pessoa);
    }

    private void validarFuncionario(Funcionario funcionario, String senhaNova) {
        if (funcionario.getMatricula() == null || funcionario.getMatricula().isBlank()) {
            throw new RegraNegocioException("Informe a matrícula.");
        }
        funcionario.setMatricula(funcionario.getMatricula().trim().toUpperCase());
        if (!List.of(TURNOS).contains(funcionario.getTurno())) {
            throw new RegraNegocioException("Escolha o turno: Manhã, Tarde ou Noite.");
        }
        if (funcionario.getCargo() == null) {
            throw new RegraNegocioException("Escolha o cargo.");
        }
        if (funcionario.getId() == logado.getId() && funcionario.getCargo() != logado.getCargo()) {
            throw new RegraNegocioException("Você não pode mudar o seu próprio cargo.");
        }
        boolean semSenha = senhaNova == null || senhaNova.isBlank();
        if (funcionario.getId() == 0 && semSenha) {
            throw new RegraNegocioException("Defina uma senha para o novo funcionário.");
        }
        if (!semSenha && senhaNova.length() < 6) {
            throw new RegraNegocioException("A senha precisa ter pelo menos 6 caracteres.");
        }
        // Sem senha nova, o hash fica null e o banco mantém a senha atual.
        funcionario.setSenhaHash(semSenha ? null : LoginControle.gerarHash(senhaNova));
    }

    /** Telefone é opcional; se vier, precisa ter DDD + 8 ou 9 dígitos. Volta no formato (46) 99999-9999. */
    private static String formatarTelefone(String valor) {
        String numeros = valor == null ? "" : valor.replaceAll("\\D", "");
        if (numeros.isEmpty()) {
            return null;
        }
        if (numeros.length() != 10 && numeros.length() != 11) {
            throw new RegraNegocioException("Telefone inválido: informe o DDD e o número, ex.: (46) 99999-9999.");
        }
        int meio = numeros.length() - 4;
        return "(" + numeros.substring(0, 2) + ") " + numeros.substring(2, meio) + "-" + numeros.substring(meio);
    }

    /** E-mail é opcional; se vier, precisa ter o formato nome@dominio.com. */
    private static String validarEmail(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String email = valor.strip().toLowerCase();
        if (!email.matches("[a-z0-9._%+-]+@[a-z0-9-]+(\\.[a-z0-9-]+)*\\.[a-z]{2,}")) {
            throw new RegraNegocioException("E-mail inválido, ex.: nome@email.com.");
        }
        return email;
    }

    /** Aceita CPF com ou sem pontuação, confere os dígitos verificadores e devolve só os números. */
    private static String limparCpf(String valor) {
        String cpf = valor == null ? "" : valor.replaceAll("\\D", "");
        if (!cpf.matches("\\d{11}") || cpf.chars().distinct().count() == 1) {
            throw new RegraNegocioException("CPF inválido.");
        }
        for (int digito = 9; digito <= 10; digito++) {
            int soma = 0;
            for (int i = 0; i < digito; i++) {
                soma += (cpf.charAt(i) - '0') * (digito + 1 - i);
            }
            if ((soma * 10) % 11 % 10 != cpf.charAt(digito) - '0') {
                throw new RegraNegocioException("CPF inválido.");
            }
        }
        return cpf;
    }
}
