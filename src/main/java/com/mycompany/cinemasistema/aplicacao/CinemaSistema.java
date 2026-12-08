package com.mycompany.cinemasistema.aplicacao;

import com.mycompany.cinemasistema.controle.FilmeControle;
import com.mycompany.cinemasistema.controle.LoginControle;
import com.mycompany.cinemasistema.controle.PessoaControle;
import com.mycompany.cinemasistema.controle.ProdutoControle;
import com.mycompany.cinemasistema.controle.SessaoControle;
import com.mycompany.cinemasistema.controle.VendaControle;
import com.mycompany.cinemasistema.modelo.Cliente;
import com.mycompany.cinemasistema.modelo.Filme;
import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.modelo.Ingresso;
import com.mycompany.cinemasistema.modelo.Pessoa;
import com.mycompany.cinemasistema.modelo.Produto;
import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import com.mycompany.cinemasistema.modelo.Sessao;
import com.mycompany.cinemasistema.modelo.Venda;
import com.mycompany.cinemasistema.visao.TelaLogin;
import com.mycompany.cinemasistema.visao.TelaPrincipal;
import com.mycompany.cinemasistema.visao.componentes.Tema;
import java.util.Arrays;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.SwingUtilities;

/**
 * Ponto de entrada do sistema: abre a tela de login e, depois, a janela principal.
 *
 * Rodando com o argumento --console, faz o teste das camadas sem telas (etapa 3 do trabalho:
 * modelo, DAO e controlador testados no console): um cadastro completo de filme, uma venda e o
 * cancelamento dela, mostrando as regras de negócio recusando o que não pode. Rode o teste com o
 * banco recém-criado (scripts 01 a 04): ao final o banco fica com uma venda cancelada a mais.
 */
public class CinemaSistema {

    private static int passou = 0;
    private static int falhou = 0;

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--console")) {
            testarNoConsole();
        } else {
            SwingUtilities.invokeLater(() -> {
                Tema.aplicar();
                entrar();
            });
        }
    }

    /** Login; ao sair da janela principal, volta para o login. Fechar o login encerra o sistema. */
    private static void entrar() {
        Funcionario funcionario = new TelaLogin().exibir();
        if (funcionario == null) {
            System.exit(0);
        }
        TelaPrincipal tela = new TelaPrincipal(funcionario, CinemaSistema::entrar);
        tela.setVisible(true);
        tela.atualizarTudo();
    }

    private static void testarNoConsole() {
        titulo("1. Login");
        LoginControle login = new LoginControle();
        esperaErro("senha errada", () -> login.entrar("G001", "errada"));
        esperaErro("matrícula vazia", () -> login.entrar("", "x"));
        Funcionario gerente = login.entrar("G001", "gerente123");
        Funcionario atendente = login.entrar("a001", "atendente123");
        confere("gerente entrou", gerente.getCargo() == Funcionario.Cargo.GERENTE);
        confere("atendente entrou (matrícula em minúscula)", atendente.getCargo() == Funcionario.Cargo.ATENDENTE);

        titulo("2. Pessoas juntas (polimorfismo: getTipo e getDetalhes de cada subclasse)");
        List<Pessoa> pessoas = new PessoaControle(gerente).listarTodas();
        for (Pessoa pessoa : pessoas) {
            System.out.printf("   %-22s %-10s %s%n", pessoa.getNome(), pessoa.getTipo(), pessoa.getDetalhes());
        }
        confere("gerente vê clientes e funcionários", pessoas.size() == 7);
        confere("atendente vê só clientes", new PessoaControle(atendente).listarTodas().size() == 4);

        titulo("3. CRUD de filme");
        FilmeControle filmesGerente = new FilmeControle(gerente);
        Filme novo = new Filme("Filme de Teste", "Drama", 100, Filme.Classificacao.DEZ);
        esperaErro("atendente não cadastra filme", () -> new FilmeControle(atendente).salvar(novo));
        esperaErro("duração inválida", () -> filmesGerente.salvar(new Filme("X", "Drama", 0, Filme.Classificacao.LIVRE)));
        filmesGerente.salvar(novo);
        confere("inserir (id gerado " + novo.getId() + ")", novo.getId() > 0);
        novo.setTitulo("Filme de Teste (editado)");
        filmesGerente.salvar(novo);
        confere("atualizar", filmesGerente.listar().stream().anyMatch(f -> f.getTitulo().endsWith("(editado)")));
        Filme comSessoes = filmesGerente.listar().stream().filter(f -> f.getTitulo().equals("Rota Estelar")).findFirst().get();
        esperaErro("excluir filme com sessões", () -> filmesGerente.excluir(comSessoes));
        filmesGerente.excluir(novo);
        confere("remover", filmesGerente.listar().stream().noneMatch(f -> f.getId() == novo.getId()));

        titulo("4. Sessões à venda e mapa de poltronas");
        SessaoControle sessoes = new SessaoControle(atendente);
        List<Sessao> abertas = sessoes.listarAbertas();
        for (Sessao sessao : abertas) {
            System.out.println("   " + sessao + " · ocupadas: " + sessoes.poltronasOcupadas(sessao));
        }
        confere("6 sessões futuras", abertas.size() == 6);
        Sessao rotaEstelar = abertas.stream().filter(s -> s.getFilme().getTitulo().equals("Rota Estelar")
                && sessoes.poltronasOcupadas(s).contains("E6")).findFirst().get();
        Sessao terror = abertas.stream().filter(s -> s.getFilme().getTitulo().equals("Noite Sem Fim")).findFirst().get();

        titulo("5. Venda (etapas: poltronas → cliente → bomboniere → pagamento)");
        VendaControle vendas = new VendaControle(atendente);
        PessoaControle pessoasAtendente = new PessoaControle(atendente);
        Venda venda = vendas.iniciarVenda();
        esperaErro("poltrona já vendida (E6)", () -> vendas.adicionarIngresso(venda, rotaEstelar, "E6", Ingresso.Tipo.INTEIRA));
        esperaErro("poltrona que não existe (Z99)", () -> vendas.adicionarIngresso(venda, rotaEstelar, "Z99", Ingresso.Tipo.INTEIRA));
        vendas.adicionarIngresso(venda, rotaEstelar, "f5", Ingresso.Tipo.MEIA);
        vendas.adicionarIngresso(venda, rotaEstelar, "F6", Ingresso.Tipo.INTEIRA);
        esperaErro("mesma poltrona duas vezes na venda", () -> vendas.adicionarIngresso(venda, rotaEstelar, "F6", Ingresso.Tipo.INTEIRA));
        esperaErro("CPF inválido", () -> pessoasAtendente.buscarClientePorCpf("111.111.111-11"));

        Cliente carlos = pessoasAtendente.buscarClientePorCpf("862.883.667-57");
        vendas.definirCliente(venda, carlos);
        esperaErro("meia para quem não tem direito", () -> vendas.finalizar(venda, Venda.FormaPagamento.PIX, false));

        Cliente ana = pessoasAtendente.buscarClientePorCpf("74682489070");
        vendas.definirCliente(venda, ana);
        List<Produto> produtos = new ProdutoControle(atendente).listar();
        Produto combo = produtos.stream().filter(p -> p.getNome().startsWith("Combo Casal")).findFirst().get();
        esperaErro("quantidade maior que o estoque", () -> vendas.adicionarItem(venda, combo, 999));
        vendas.adicionarItem(venda, combo, 1);
        vendas.adicionarItem(venda, combo, 1);
        confere("mesmo produto soma a quantidade", venda.getItensBomboniere().size() == 1
                && venda.getItensBomboniere().get(0).getQuantidade() == 2);
        esperaErro("sem forma de pagamento", () -> vendas.finalizar(venda, null, false));

        vendas.finalizar(venda, Venda.FormaPagamento.CARTAO_CREDITO, false);
        System.out.println("   Venda " + venda.getId() + ": " + venda.getIngressos() + " + " + venda.getItensBomboniere()
                + " = R$ " + venda.getTotal());
        confere("venda gravada", venda.getId() > 0);
        confere("total = 16 (meia) + 32 + 2 x 52 = 152", venda.getTotal().compareTo(new java.math.BigDecimal("152.00")) == 0);
        confere("F5 e F6 agora ocupadas", sessoes.poltronasOcupadas(rotaEstelar).containsAll(List.of("F5", "F6")));

        Venda menor = vendas.iniciarVenda();
        vendas.adicionarIngresso(menor, terror, "A1", Ingresso.Tipo.INTEIRA);
        vendas.definirCliente(menor, pessoasAtendente.buscarClientePorCpf("15350946056"));
        esperaErro("classificação indicativa (14 anos, filme 16)", () -> vendas.finalizar(menor, Venda.FormaPagamento.PIX, false));

        titulo("5b. Venda sem cliente identificado");
        Venda vazia = vendas.iniciarVenda();
        esperaErro("venda sem nenhum item", () -> vendas.finalizar(vazia, Venda.FormaPagamento.PIX, false));
        Venda pipoca = vendas.iniciarVenda();
        vendas.adicionarItem(pipoca, combo, 2);
        vendas.diminuirItem(pipoca, combo);
        confere("botão − da bomboniere tira uma unidade", pipoca.getItensBomboniere().get(0).getQuantidade() == 1);
        vendas.finalizar(pipoca, Venda.FormaPagamento.DINHEIRO, false);
        Venda pipocaGravada = vendas.listar().stream().filter(v -> v.getId() == pipoca.getId()).findFirst().get();
        confere("só bomboniere, sem cliente: gravada", pipoca.getId() > 0 && pipocaGravada.getCliente() == null
                && pipocaGravada.getNomeCliente().equals("Não identificado"));
        Venda semCpf = vendas.iniciarVenda();
        vendas.adicionarIngresso(semCpf, terror, "A2", Ingresso.Tipo.MEIA);
        esperaErro("meia sem cliente identificado", () -> vendas.finalizar(semCpf, Venda.FormaPagamento.PIX, true));
        vendas.removerIngresso(semCpf, semCpf.getIngressos().get(0));
        vendas.adicionarIngresso(semCpf, terror, "A2", Ingresso.Tipo.INTEIRA);
        confere("filme 16 sem cliente pede conferir o documento", vendas.filmesParaConferirIdade(semCpf).size() == 1);
        esperaErro("filme 16 sem conferir o documento", () -> vendas.finalizar(semCpf, Venda.FormaPagamento.PIX, false));
        vendas.finalizar(semCpf, Venda.FormaPagamento.PIX, true);
        confere("ingresso sem cliente, documento conferido: gravado", semCpf.getId() > 0);
        // Desfaz as duas vendas de teste (devolve o combo e libera a A2).
        new VendaControle(gerente).cancelar(pipocaGravada);
        new VendaControle(gerente).cancelar(vendas.listar().stream().filter(v -> v.getId() == semCpf.getId()).findFirst().get());

        titulo("6. Cancelamento (encerramento da operação)");
        Venda gravada = vendas.listar().stream().filter(v -> v.getId() == venda.getId()).findFirst().get();
        esperaErro("atendente não cancela", () -> vendas.cancelar(gravada));
        int estoqueAntes = estoque(atendente, combo.getId());
        new VendaControle(gerente).cancelar(gravada);
        confere("venda cancelada", gravada.isCancelada());
        confere("poltronas F5 e F6 liberadas", !sessoes.poltronasOcupadas(rotaEstelar).contains("F5"));
        confere("combos voltaram ao estoque", estoque(atendente, combo.getId()) == estoqueAntes + 2);
        esperaErro("cancelar de novo", () -> new VendaControle(gerente).cancelar(gravada));
        Venda antiga = vendas.listar().stream().filter(v -> !v.isCancelada()
                && v.getDataHora().isBefore(java.time.LocalDate.now().atStartOfDay())).findFirst().get();
        esperaErro("cancelar venda de sessão que já passou", () -> new VendaControle(gerente).cancelar(antiga));

        titulo("7. Relatórios");
        VendaControle relatorios = new VendaControle(gerente);
        System.out.println("   Hoje (sessões restantes, ingressos, faturamento): " + Arrays.toString(relatorios.resumoDeHoje()));
        for (Object[] linha : relatorios.faturamentoPorFilme(VendaControle.Periodo.TUDO)) {
            System.out.println("   " + Arrays.toString(linha));
        }
        BigDecimal hoje = soma(relatorios.faturamentoDiario(VendaControle.Periodo.HOJE), 2);
        BigDecimal mes = soma(relatorios.faturamentoDiario(VendaControle.Periodo.MES), 2);
        BigDecimal tudo = soma(relatorios.faturamentoDiario(VendaControle.Periodo.TUDO), 2);
        System.out.println("   Faturamento hoje / mês / tudo: " + hoje + " / " + mes + " / " + tudo);
        confere("período: hoje <= mês <= tudo", hoje.compareTo(mes) <= 0 && mes.compareTo(tudo) <= 0);
        confere("vendas canceladas no período", ((Number) relatorios.canceladas(VendaControle.Periodo.HOJE)[0]).intValue() >= 3);
        esperaErro("atendente não vê relatórios",
                () -> new VendaControle(atendente).faturamentoDiario(VendaControle.Periodo.TUDO));

        System.out.println();
        System.out.println("Resultado: " + passou + " verificações ok, " + falhou + " falharam.");
        if (falhou > 0) {
            System.exit(1);
        }
    }

    private static BigDecimal soma(List<Object[]> linhas, int coluna) {
        return linhas.stream().map(l -> (BigDecimal) l[coluna]).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static int estoque(Funcionario logado, int idProduto) {
        return new ProdutoControle(logado).listar().stream().filter(p -> p.getId() == idProduto).findFirst().get().getEstoque();
    }

    private static void titulo(String texto) {
        System.out.println();
        System.out.println("== " + texto);
    }

    private static void confere(String descricao, boolean ok) {
        System.out.println((ok ? "   [ok]    " : "   [FALHA] ") + descricao);
        if (ok) {
            passou++;
        } else {
            falhou++;
        }
    }

    /** A ação precisa ser recusada por uma regra de negócio; mostra a mensagem que a tela vai exibir. */
    private static void esperaErro(String descricao, Runnable acao) {
        try {
            acao.run();
            confere(descricao + " → deveria ter sido recusado", false);
        } catch (RegraNegocioException e) {
            confere(descricao + " → \"" + e.getMessage().replace("\n", " ") + "\"", true);
        }
    }
}
