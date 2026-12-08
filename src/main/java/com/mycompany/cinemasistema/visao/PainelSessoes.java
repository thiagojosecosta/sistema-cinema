package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.controle.FilmeControle;
import com.mycompany.cinemasistema.controle.SessaoControle;
import com.mycompany.cinemasistema.modelo.Filme;
import com.mycompany.cinemasistema.modelo.Sessao;
import com.mycompany.cinemasistema.visao.componentes.Formato;
import com.mycompany.cinemasistema.visao.componentes.PainelLista;
import com.mycompany.cinemasistema.visao.componentes.TabelaPadrao.Coluna;
import com.mycompany.cinemasistema.visao.componentes.Tema;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;

/** Programação: sessões de cada filme, com acesso ao cadastro de salas. */
public class PainelSessoes extends PainelLista<Sessao> {

    private static final String PROXIMAS = "Só as próximas";
    private static final String TODAS = "Todas as sessões";
    private static final String EXIBIDAS = "Só as já exibidas";

    private final TelaPrincipal tela;
    private final SessaoControle controle;
    private final FilmeControle filmeControle;
    private final JComboBox<String> filtro = new JComboBox<>(new String[]{PROXIMAS, TODAS, EXIBIDAS});

    public PainelSessoes(TelaPrincipal tela, SessaoControle controle, FilmeControle filmeControle) {
        super("Sessões", "Buscar por filme", List.of(
                Coluna.<Sessao>numero("ID", 50, Sessao::getId),
                Coluna.<Sessao>texto("Filme", 240, s -> s.getFilme().getTitulo()),
                Coluna.<Sessao>texto("Sala", 120, s -> s.getSala().toString()),
                Coluna.<Sessao>dataHora("Início", 150, Sessao::getDataHora),
                Coluna.<Sessao>dataHora("Término", 150, Sessao::getTermino),
                Coluna.<Sessao>moeda("Inteira", 90, Sessao::getPreco),
                Coluna.<Sessao>situacao("Situação", 120, s -> s.estaAberta() ? "À venda" : "Já exibida",
                        texto -> texto.equals("À venda") ? Tema.Tom.SUCESSO : Tema.Tom.NEUTRO)),
                Sessao::getId,
                s -> s.getFilme().getTitulo());
        this.tela = tela;
        this.controle = controle;
        this.filmeControle = filmeControle;

        definirAcaoPrincipal("+ Nova sessão", "Programar uma sessão (Ctrl+N)");
        aoNovo(() -> abrir(null));
        tabela.setMensagemVazia("Nenhuma sessão. Clique em “+ Nova sessão” para programar.");

        filtro.setToolTipText("Mostrar as próximas, todas ou só as já exibidas");
        filtro.addActionListener(e -> aplicarFiltro());
        adicionarFiltro(filtro);
        JButton salas = new JButton("Salas…");
        salas.setToolTipText("Cadastrar e editar as salas do cinema");
        salas.addActionListener(e -> new DialogoSalas(tela, controle).setVisible(true));
        adicionarFiltro(salas);
        aplicarFiltro();

        Acao editar = criarAcao("Editar", "Editar a sessão selecionada (Enter ou duplo clique)", Sessao::estaAberta);
        editar.aoExecutar(this::abrir);
        tabela.aoAbrir(s -> {
            if (s.estaAberta()) {
                abrir(s);
            }
        });
        Acao excluir = criarAcao("Excluir", "Excluir a sessão selecionada (Delete). "
                + "Sessões com ingressos vendidos não podem ser excluídas.", s -> true);
        excluir.aoExecutar(this::excluir);
        tabela.aoExcluir(this::excluir);
    }

    private void aplicarFiltro() {
        setFiltroExtra(switch ((String) filtro.getSelectedItem()) {
            case PROXIMAS -> Sessao::estaAberta;
            case EXIBIDAS -> s -> !s.estaAberta();
            default -> s -> true;
        });
    }

    public void atualizar() {
        mostrar(controle.listar());
    }

    @Override
    protected String resumir(List<Sessao> sessoes) {
        long aVenda = sessoes.stream().filter(Sessao::estaAberta).count();
        return Formato.plural(sessoes.size(), "sessão", "sessões") + "  ·  " + aVenda + " à venda";
    }

    private void abrir(Sessao existente) {
        List<Filme> emCartaz = filmeControle.listar().stream()
                .filter(f -> f.getSituacao() == Filme.Situacao.EM_CARTAZ).toList();
        DialogoSessao dialogo = new DialogoSessao(tela, existente, emCartaz, controle.listarSalas(), controle::salvar);
        if (dialogo.exibir()) {
            tela.informar(existente == null ? "Sessão programada." : "Sessão salva.");
            tela.atualizarTudo();
        }
    }

    private void excluir(Sessao sessao) {
        boolean confirmado = tela.confirmar("Excluir sessão", "Excluir a sessão de “" + sessao.getFilme().getTitulo()
                + "” em " + Formato.diaHora(sessao.getDataHora()) + "?", "Excluir", true);
        if (confirmado && tela.executar(() -> controle.excluir(sessao))) {
            tela.informar("Sessão excluída.");
            tela.atualizarTudo();
        }
    }
}
