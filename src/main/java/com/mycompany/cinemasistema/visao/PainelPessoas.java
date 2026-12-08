package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.controle.PessoaControle;
import com.mycompany.cinemasistema.modelo.Cliente;
import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.modelo.Pessoa;
import com.mycompany.cinemasistema.visao.componentes.Formato;
import com.mycompany.cinemasistema.visao.componentes.PainelLista;
import com.mycompany.cinemasistema.visao.componentes.TabelaPadrao.Coluna;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;

/**
 * Clientes e funcionários juntos numa tabela só (como a tela de Usuários da biblioteca).
 * As colunas "Tipo" e "Dados do tipo" chamam getTipo() e getDetalhes(): cada subclasse
 * de Pessoa responde do seu jeito (polimorfismo).
 */
public class PainelPessoas extends PainelLista<Pessoa> {

    private static final String TODOS = "Todas as pessoas";
    private static final String CLIENTES = "Só clientes";
    private static final String FUNCIONARIOS = "Só funcionários";

    private final TelaPrincipal tela;
    private final PessoaControle controle;
    private final boolean gerente;

    public PainelPessoas(TelaPrincipal tela, PessoaControle controle) {
        super(tela.getLogado().getCargo() == Funcionario.Cargo.GERENTE ? "Pessoas" : "Clientes",
                "Buscar por nome ou CPF", List.of(
                Coluna.<Pessoa>numero("ID", 50, Pessoa::getId),
                Coluna.<Pessoa>texto("Nome", 200, Pessoa::getNome),
                Coluna.<Pessoa>texto("Tipo", 90, Pessoa::getTipo),
                Coluna.<Pessoa>texto("CPF", 130, p -> formatarCpf(p.getCpf())),
                Coluna.<Pessoa>texto("Telefone", 120, p -> p.getTelefone() == null ? "—" : p.getTelefone()),
                Coluna.<Pessoa>texto("E-mail", 200, p -> p.getEmail() == null ? "—" : p.getEmail()),
                Coluna.<Pessoa>texto("Dados do tipo", 300, Pessoa::getDetalhes)),
                Pessoa::getId,
                p -> p.getNome() + " " + p.getCpf() + " " + formatarCpf(p.getCpf()) + " " + p.getEmail());
        this.tela = tela;
        this.controle = controle;
        this.gerente = tela.getLogado().getCargo() == Funcionario.Cargo.GERENTE;

        definirAcaoPrincipal(gerente ? "+ Nova pessoa" : "+ Novo cliente",
                gerente ? "Cadastrar cliente ou funcionário (Ctrl+N)" : "Cadastrar um cliente (Ctrl+N)");
        aoNovo(this::nova);
        tabela.setMensagemVazia("Nenhuma pessoa cadastrada.");

        if (gerente) {
            JComboBox<String> filtro = new JComboBox<>(new String[]{TODOS, CLIENTES, FUNCIONARIOS});
            filtro.setToolTipText("Mostrar todos ou só um tipo");
            filtro.addActionListener(e -> setFiltroExtra(switch ((String) filtro.getSelectedItem()) {
                case CLIENTES -> p -> p instanceof Cliente;
                case FUNCIONARIOS -> p -> p instanceof Funcionario;
                default -> p -> true;
            }));
            adicionarFiltro(filtro);
        }

        Acao editar = criarAcao("Editar", "Editar a pessoa selecionada (Enter ou duplo clique)",
                p -> gerente || p instanceof Cliente);
        editar.aoExecutar(this::editar);
        tabela.aoAbrir(this::editar);
        if (gerente) {
            Acao excluir = criarAcao("Excluir", "Excluir a pessoa selecionada (Delete). "
                    + "Funcionários com vendas são desativados.", p -> p.getId() != tela.getLogado().getId());
            excluir.aoExecutar(this::excluir);
            tabela.aoExcluir(this::excluir);
        }
    }

    public void atualizar() {
        mostrar(controle.listarTodas());
    }

    @Override
    protected String resumir(List<Pessoa> pessoas) {
        long clientes = pessoas.stream().filter(p -> p instanceof Cliente).count();
        if (!gerente) {
            return Formato.plural(clientes, "cliente cadastrado", "clientes cadastrados");
        }
        return Formato.plural(clientes, "cliente", "clientes") + "  ·  "
                + Formato.plural(pessoas.size() - clientes, "funcionário", "funcionários");
    }

    private void nova() {
        if (!gerente) {
            abrirCliente(null);
            return;
        }
        Object[] opcoes = {"Cliente", "Funcionário", "Cancelar"};
        int escolha = JOptionPane.showOptionDialog(tela, "Que tipo de pessoa você quer cadastrar?", "Nova pessoa",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opcoes, opcoes[0]);
        if (escolha == 0) {
            abrirCliente(null);
        } else if (escolha == 1) {
            abrirFuncionario(null);
        }
    }

    /** Cada tipo de pessoa abre o seu formulário. */
    private void editar(Pessoa pessoa) {
        if (pessoa instanceof Cliente cliente) {
            abrirCliente(cliente);
        } else if (pessoa instanceof Funcionario funcionario && gerente) {
            abrirFuncionario(funcionario);
        }
    }

    private void abrirCliente(Cliente existente) {
        DialogoCliente dialogo = new DialogoCliente(tela, existente, null, c -> controle.salvar(c, null));
        if (dialogo.exibir()) {
            String nome = dialogo.getResultado().getNome();
            tela.informar(existente == null ? "Cliente “" + nome + "” cadastrado." : "Cliente “" + nome + "” salvo.");
            tela.atualizarTudo();
        }
    }

    private void abrirFuncionario(Funcionario existente) {
        DialogoFuncionario dialogo = new DialogoFuncionario(tela, existente, controle::salvar);
        if (dialogo.exibir()) {
            String nome = dialogo.getResultado().getNome();
            tela.informar(existente == null ? "Funcionário “" + nome + "” cadastrado." : "Funcionário “" + nome + "” salvo.");
            tela.atualizarTudo();
        }
    }

    private void excluir(Pessoa pessoa) {
        String aviso = pessoa instanceof Funcionario
                ? "\nSe ele já fez vendas, o cadastro é só desativado (não entra mais no sistema)." : "";
        boolean confirmado = tela.confirmar("Excluir " + pessoa.getTipo().toLowerCase(),
                "Excluir " + pessoa.getNome() + "?" + aviso, "Excluir", true);
        if (confirmado && tela.executar(() -> controle.excluir(pessoa))) {
            tela.informar(pessoa.getNome() + " excluído.");
            tela.atualizarTudo();
        }
    }

    static String formatarCpf(String cpf) {
        if (cpf == null || cpf.length() != 11) {
            return cpf;
        }
        return cpf.substring(0, 3) + "." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-" + cpf.substring(9);
    }
}
