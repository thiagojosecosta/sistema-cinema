package com.mycompany.cinemasistema.visao;

import com.formdev.flatlaf.FlatClientProperties;
import com.mycompany.cinemasistema.controle.FilmeControle;
import com.mycompany.cinemasistema.controle.PessoaControle;
import com.mycompany.cinemasistema.controle.ProdutoControle;
import com.mycompany.cinemasistema.controle.SessaoControle;
import com.mycompany.cinemasistema.controle.VendaControle;
import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import com.mycompany.cinemasistema.visao.componentes.BarraStatus;
import com.mycompany.cinemasistema.visao.componentes.BordaLinha;
import com.mycompany.cinemasistema.visao.componentes.Formato;
import com.mycompany.cinemasistema.visao.componentes.Painel;
import com.mycompany.cinemasistema.visao.componentes.Tema;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import javax.swing.BorderFactory;
import javax.swing.Scrollable;
import javax.swing.JScrollPane;
import java.awt.Rectangle;
import java.awt.KeyboardFocusManager;
import java.awt.KeyEventDispatcher;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * Janela principal: menu lateral, a tela escolhida no centro e a barra de status embaixo
 * (mesmo molde da TelaPrincipal do sistema-biblioteca). O menu mostra só as telas que o
 * cargo do funcionário permite: o atendente vende e cadastra clientes; o gerente vê tudo.
 */
public class TelaPrincipal extends JFrame {

    public static final String INICIO = "inicio";
    public static final String VENDER = "vender";
    public static final String VENDAS = "vendas";
    public static final String FILMES = "filmes";
    public static final String SESSOES = "sessoes";
    public static final String PESSOAS = "pessoas";
    public static final String BOMBONIERE = "bomboniere";
    public static final String RELATORIOS = "relatorios";

    private final Funcionario logado;
    private final Runnable aoSair;

    private final CardLayout cartoes = new CardLayout();
    private final JPanel conteudo = new JPanel(cartoes);
    private final JPanel itensMenu = new JPanel();
    private final ButtonGroup grupoMenu = new ButtonGroup();
    private final Map<String, JToggleButton> botoesMenu = new LinkedHashMap<>();
    private final Map<String, Painel> paineis = new LinkedHashMap<>();
    private final List<Runnable> recarregar = new ArrayList<>();
    private final BarraStatus barraStatus = new BarraStatus();
    private String telaAtual = INICIO;

    // As telas pedem tudo aos controladores; nenhuma acessa o banco.
    private final FilmeControle filmeControle;
    private final SessaoControle sessaoControle;
    private final PessoaControle pessoaControle;
    private final ProdutoControle produtoControle;
    private final VendaControle vendaControle;

    private final PainelInicio painelInicio;
    private final PainelVenda painelVenda;
    private final PainelVendas painelVendas;

    public TelaPrincipal(Funcionario logado, Runnable aoSair) {
        super("Cinema");
        this.logado = logado;
        this.aoSair = aoSair;
        filmeControle = new FilmeControle(logado);
        sessaoControle = new SessaoControle(logado);
        pessoaControle = new PessoaControle(logado);
        produtoControle = new ProdutoControle(logado);
        vendaControle = new VendaControle(logado);

        boolean gerente = logado.getCargo() == Funcionario.Cargo.GERENTE;
        itensMenu.setLayout(new BoxLayout(itensMenu, BoxLayout.Y_AXIS));

        painelInicio = new PainelInicio(this, vendaControle, sessaoControle);
        adicionarTela(INICIO, "Início", painelInicio, painelInicio::atualizar);
        painelVenda = new PainelVenda(this, vendaControle, sessaoControle, pessoaControle, produtoControle);
        adicionarTela(VENDER, "Vender", painelVenda, painelVenda::atualizar);
        painelVendas = new PainelVendas(this, vendaControle);
        adicionarTela(VENDAS, "Vendas", painelVendas, painelVendas::atualizar);
        PainelPessoas painelPessoas = new PainelPessoas(this, pessoaControle);
        adicionarTela(PESSOAS, gerente ? "Pessoas" : "Clientes", painelPessoas, painelPessoas::atualizar);
        if (gerente) {
            PainelFilmes painelFilmes = new PainelFilmes(this, filmeControle);
            adicionarTela(FILMES, "Filmes", painelFilmes, painelFilmes::atualizar);
            PainelSessoes painelSessoes = new PainelSessoes(this, sessaoControle, filmeControle);
            adicionarTela(SESSOES, "Sessões e salas", painelSessoes, painelSessoes::atualizar);
            PainelBomboniere painelBomboniere = new PainelBomboniere(this, produtoControle);
            adicionarTela(BOMBONIERE, "Bomboniere", painelBomboniere, painelBomboniere::atualizar);
            PainelRelatorios painelRelatorios = new PainelRelatorios(vendaControle);
            adicionarTela(RELATORIOS, "Relatórios", painelRelatorios, painelRelatorios::atualizar);
        }

        AreaRolavel area = new AreaRolavel();
        area.add(criarMenuLateral(), BorderLayout.WEST);
        area.add(conteudo, BorderLayout.CENTER);
        JScrollPane rolagem = new JScrollPane(area);
        rolagem.setBorder(BorderFactory.createEmptyBorder());
        rolagem.getVerticalScrollBar().setUnitIncrement(16);
        rolagem.getHorizontalScrollBar().setUnitIncrement(16);

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(rolagem, BorderLayout.CENTER);
        raiz.add(barraStatus, BorderLayout.SOUTH);
        setContentPane(raiz);

        // F5 vem antes de qualquer componente (tabela, campo de busca...), sempre que esta janela estiver ativa.
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(teclaAtualizar);
        atalho(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK), "novo",
                () -> paineis.get(telaAtual).acionarPrincipal());
        atalho(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK), "buscar",
                () -> paineis.get(telaAtual).focarBusca());

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 700));
        setSize(1280, 800);
        setLocationRelativeTo(null);
        mostrar(INICIO);
    }

    private JPanel criarMenuLateral() {
        JLabel nome = new JLabel("Cinema");
        Tema.fonte(nome, "h2");
        JLabel subtitulo = new JLabel("Bilheteria e bomboniere");
        Tema.suave(subtitulo);
        JPanel marca = new JPanel();
        marca.setOpaque(false);
        marca.setLayout(new BoxLayout(marca, BoxLayout.Y_AXIS));
        marca.add(nome);
        marca.add(subtitulo);
        marca.add(Box.createVerticalStrut(24));
        itensMenu.setOpaque(false);

        JPanel topo = new JPanel(new BorderLayout());
        topo.setOpaque(false);
        topo.add(marca, BorderLayout.NORTH);
        topo.add(itensMenu, BorderLayout.CENTER);

        JLabel usuario = new JLabel(logado.getNome());
        JLabel cargo = new JLabel(logado.getTipo() + " · " + logado.getMatricula());
        Tema.suave(cargo);
        usuario.setAlignmentX(Component.LEFT_ALIGNMENT);
        cargo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton atualizar = new JButton("Atualizar dados");
        atualizar.setToolTipText("Buscar os dados de novo no banco (F5)");
        atualizar.addActionListener(e -> atualizarComAviso());
        JToggleButton temaEscuro = new JToggleButton("Tema escuro", Tema.isEscuro());
        temaEscuro.setToolTipText("Alternar entre tema claro e escuro");
        Tema.destacarQuandoLigado(temaEscuro);
        temaEscuro.addActionListener(e -> {
            Tema.alternar();
            atualizarTudo();
        });
        JButton sair = new JButton("Sair");
        sair.setToolTipText("Encerrar a sessão e voltar para o login");
        sair.addActionListener(e -> {
            dispose();
            aoSair.run();
        });

        JPanel rodape = new JPanel();
        rodape.setOpaque(false);
        rodape.setLayout(new BoxLayout(rodape, BoxLayout.Y_AXIS));
        for (AbstractButton botao : new AbstractButton[]{atualizar, temaEscuro}) {
            estiloRodape(botao);
            rodape.add(botao);
            rodape.add(Box.createVerticalStrut(6));
        }
        rodape.add(Box.createVerticalStrut(12));
        JPanel quem = new JPanel();
        quem.setOpaque(false);
        quem.setLayout(new BoxLayout(quem, BoxLayout.Y_AXIS));
        quem.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 12, 6, 0));
        quem.setAlignmentX(Component.LEFT_ALIGNMENT);
        quem.add(usuario);
        quem.add(cargo);
        rodape.add(quem);
        estiloRodape(sair);
        // Vermelho ao passar o mouse: avisa que o botão encerra a sessão.
        sair.putClientProperty(FlatClientProperties.STYLE, "hoverBackground: #DC2626; hoverForeground: #FFFFFF;"
                + "hoverBorderColor: #DC2626; pressedBackground: #B91C1C; pressedForeground: #FFFFFF");
        rodape.add(sair);

        JPanel lateral = new JPanel(new BorderLayout());
        lateral.putClientProperty(FlatClientProperties.STYLE, "background: darken($Panel.background,3%)");
        lateral.setBorder(new BordaLinha(BordaLinha.Lado.DIREITA, 24, 16, 16, 16));
        lateral.setPreferredSize(new Dimension(220, 0));
        lateral.add(topo, BorderLayout.NORTH);
        lateral.add(rodape, BorderLayout.SOUTH);
        return lateral;
    }

    private void adicionarTela(String chave, String rotulo, JComponent painel, Runnable atualizar) {
        int numero = paineis.size() + 1;
        conteudo.add(painel, chave);
        paineis.put(chave, (Painel) painel);
        recarregar.add(atualizar);

        JToggleButton botao = new JToggleButton(rotulo);
        botao.setToolTipText(rotulo + " (Ctrl+" + numero + ")");
        botao.addActionListener(e -> mostrar(chave));
        estiloMenu(botao);
        botao.putClientProperty(FlatClientProperties.STYLE, "margin: 8,12,8,12; font: +1");
        grupoMenu.add(botao);
        botoesMenu.put(chave, botao);
        itensMenu.add(botao);
        itensMenu.add(Box.createVerticalStrut(4));

        atalho(KeyStroke.getKeyStroke(KeyEvent.VK_0 + numero, InputEvent.CTRL_DOWN_MASK), "tela" + numero,
                () -> mostrar(chave));
    }

    private static void estiloMenu(AbstractButton botao) {
        botao.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        botao.putClientProperty(FlatClientProperties.STYLE, "margin: 6,12,6,12");
        botao.setHorizontalAlignment(SwingConstants.LEFT);
        botao.setAlignmentX(Component.LEFT_ALIGNMENT);
        botao.setFocusable(false);
        botao.setMaximumSize(new Dimension(Integer.MAX_VALUE, botao.getPreferredSize().height + 8));
    }

    /** F5 atualiza os dados. Fica fora dos atalhos normais para não depender de qual componente está com o foco. */
    private final KeyEventDispatcher teclaAtualizar = evento -> {
        if (evento.getID() == KeyEvent.KEY_PRESSED && evento.getKeyCode() == KeyEvent.VK_F5 && isActive()) {
            atualizarComAviso();
            return true;
        }
        return false;
    };

    @Override
    public void dispose() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(teclaAtualizar);
        super.dispose();
    }

    /**
     * Tudo o que fica acima da barra de status. Com a janela maior que o tamanho mínimo, acompanha a
     * janela (as telas se esticam); com a janela menor, ganha barras de rolagem em vez de espremer os
     * componentes uns por cima dos outros (alguns gerenciadores de janela ignoram o tamanho mínimo).
     */
    private static final class AreaRolavel extends JPanel implements Scrollable {

        private static final Dimension MINIMO = new Dimension(1100, 640);

        AreaRolavel() {
            super(new BorderLayout());
        }

        @Override
        public Dimension getPreferredSize() {
            return MINIMO;
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return MINIMO;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return getParent() == null || getParent().getWidth() >= MINIMO.width;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() == null || getParent().getHeight() >= MINIMO.height;
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visivel, int orientacao, int direcao) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visivel, int orientacao, int direcao) {
            return orientacao == SwingConstants.VERTICAL ? visivel.height : visivel.width;
        }
    }

    /** Botões do rodapé do menu: com borda, para não se confundirem com os itens do menu. */
    private static void estiloRodape(AbstractButton botao) {
        botao.setHorizontalAlignment(SwingConstants.CENTER);
        botao.setAlignmentX(Component.LEFT_ALIGNMENT);
        botao.setFocusable(false);
        botao.setMaximumSize(new Dimension(Integer.MAX_VALUE, botao.getPreferredSize().height));
    }

    private void atalho(KeyStroke tecla, String nome, Runnable acao) {
        JComponent raiz = getRootPane();
        raiz.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(tecla, nome);
        raiz.getActionMap().put(nome, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                acao.run();
            }
        });
    }

    public void mostrar(String chave) {
        if (!paineis.containsKey(chave)) {
            return;
        }
        telaAtual = chave;
        cartoes.show(conteudo, chave);
        botoesMenu.get(chave).setSelected(true);
        SwingUtilities.invokeLater(() -> paineis.get(chave).focarBusca());
    }

    /** Recarrega todas as telas a partir dos controladores. Devolve false se o banco falhou. */
    public boolean atualizarTudo() {
        try {
            recarregar.forEach(Runnable::run);
            barraStatus.marcarAtualizado();
            return true;
        } catch (RuntimeException e) {
            mostrarErro(e.getMessage());
            return false;
        }
    }

    private void atualizarComAviso() {
        if (atualizarTudo()) {
            informar("Dados atualizados.");
        }
    }

    /**
     * Executa um pedido ao controlador mostrando qualquer problema de forma amigável:
     * regra de negócio vira aviso; falha de banco vira erro. Devolve true se deu certo.
     */
    public boolean executar(Runnable acao) {
        try {
            acao.run();
            return true;
        } catch (RegraNegocioException e) {
            mostrarAviso(e.getMessage());
        } catch (RuntimeException e) {
            mostrarErro(e.getMessage());
        }
        return false;
    }

    public Funcionario getLogado() {
        return logado;
    }

    /** Leva para a tela de venda já com a sessão escolhida (usado pelo Início). */
    public void venderSessao(com.mycompany.cinemasistema.modelo.Sessao sessao) {
        mostrar(VENDER);
        painelVenda.selecionarSessao(sessao);
    }

    /** Confirma na barra de status o que acabou de acontecer. */
    public void informar(String mensagem) {
        barraStatus.mostrar(mensagem);
    }

    /** Uma regra impediu a ação: explica o motivo. */
    public void mostrarAviso(String mensagem) {
        JOptionPane.showMessageDialog(this, Formato.html(mensagem, 380), "Não foi possível concluir",
                JOptionPane.WARNING_MESSAGE);
    }

    public void mostrarErro(String mensagem) {
        JOptionPane.showMessageDialog(this, Formato.html(mensagem, 420), "Erro", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Pede confirmação com botões que dizem o que vai acontecer (ex.: "Excluir"
     * e "Cancelar"), em vez de "Sim" e "Não". Cancelar é o padrão.
     */
    public boolean confirmar(String titulo, String mensagem, String textoAcao, boolean destrutivo) {
        Object[] opcoes = {textoAcao, "Cancelar"};
        int escolha = JOptionPane.showOptionDialog(this, Formato.html(mensagem, 380), titulo,
                JOptionPane.DEFAULT_OPTION,
                destrutivo ? JOptionPane.WARNING_MESSAGE : JOptionPane.QUESTION_MESSAGE,
                null, opcoes, opcoes[1]);
        return escolha == 0;
    }
}
