package com.mycompany.cinemasistema.visao;

import com.formdev.flatlaf.FlatClientProperties;
import com.mycompany.cinemasistema.controle.LoginControle;
import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import com.mycompany.cinemasistema.visao.componentes.CampoMascara;
import com.mycompany.cinemasistema.visao.componentes.Formato;
import com.mycompany.cinemasistema.visao.componentes.Tema;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.prefs.Preferences;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;

/**
 * Entrada no sistema: matrícula e senha. O cargo de quem entra define o que aparece no menu.
 * À esquerda, um painel com a identidade do cinema; à direita, o formulário.
 */
public class TelaLogin extends JDialog {

    /** Só a matrícula fica salva no computador (mesmo lugar do tema escuro); a senha nunca é guardada. */
    private static final Preferences PREFERENCIAS = Preferences.userNodeForPackage(TelaLogin.class);
    private static final String CHAVE_MATRICULA = "matriculaLembrada";

    private final LoginControle controle = new LoginControle();
    private final CampoMascara matricula = new CampoMascara(CampoMascara.Tipo.MATRICULA);
    private final JPasswordField senha = new JPasswordField();
    private final JLabel erro = new JLabel(" ");
    private final JCheckBox lembrar = new JCheckBox("Lembrar minha matrícula");
    private Funcionario funcionario;

    public TelaLogin() {
        super((java.awt.Frame) null, "Cinema — Entrar", true);

        JPanel conteudo = new JPanel(new GridLayout(1, 2));
        conteudo.add(new PainelMarca());
        conteudo.add(criarFormulario());
        setContentPane(conteudo);

        getRootPane().registerKeyboardAction(e -> cancelar(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(860, 540);
        setResizable(false);
        setLocationRelativeTo(null);

        String salva = PREFERENCIAS.get(CHAVE_MATRICULA, "");
        if (!salva.isEmpty()) {
            matricula.setText(salva);
            lembrar.setSelected(true);
            // Com a matrícula já preenchida, o cursor começa na senha.
            addWindowListener(new WindowAdapter() {
                @Override
                public void windowOpened(WindowEvent e) {
                    senha.requestFocusInWindow();
                }
            });
        }
    }

    private JPanel criarFormulario() {
        JToggleButton temaEscuro = new JToggleButton("Tema escuro", Tema.isEscuro());
        temaEscuro.setToolTipText("Alternar entre tema claro e escuro (fica salvo para a próxima vez)");
        temaEscuro.setFocusable(false);
        Tema.destacarQuandoLigado(temaEscuro);
        temaEscuro.addActionListener(e -> {
            Tema.alternar();
            erro.setForeground(Tema.cor(Tema.Tom.PERIGO));
        });
        JPanel topo = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topo.add(temaEscuro);

        JLabel titulo = new JLabel("Entrar");
        Tema.fonte(titulo, "h1");
        JLabel subtitulo = new JLabel("Use a sua matrícula e senha de funcionário.");
        Tema.suave(subtitulo);

        matricula.setColumns(18);
        matricula.putClientProperty(FlatClientProperties.STYLE, "margin: 6,10,6,10");
        senha.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Sua senha");
        senha.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true; margin: 6,10,6,10");
        erro.setForeground(Tema.cor(Tema.Tom.PERIGO));

        JButton cancelar = new JButton("Cancelar");
        cancelar.setToolTipText("Fechar sem entrar (Esc)");
        cancelar.addActionListener(e -> cancelar());
        JButton entrar = new JButton("Entrar");
        Tema.destacar(entrar);
        entrar.addActionListener(e -> entrar());
        getRootPane().setDefaultButton(entrar);
        JPanel botoes = new JPanel(new GridLayout(1, 2, 12, 0));
        botoes.add(cancelar);
        botoes.add(entrar);

        JPanel campos = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.insets = new Insets(0, 0, 6, 0);
        campos.add(titulo, g);
        g.insets = new Insets(0, 0, 28, 0);
        campos.add(subtitulo, g);
        g.insets = new Insets(0, 0, 6, 0);
        campos.add(new JLabel("Matrícula"), g);
        g.insets = new Insets(0, 0, 16, 0);
        campos.add(matricula, g);
        g.insets = new Insets(0, 0, 6, 0);
        campos.add(new JLabel("Senha"), g);
        g.insets = new Insets(0, 0, 10, 0);
        campos.add(senha, g);
        lembrar.setFocusable(false);
        lembrar.setToolTipText("Guarda só a matrícula neste computador; a senha sempre precisa ser digitada");
        g.insets = new Insets(0, 0, 4, 0);
        campos.add(lembrar, g);
        g.insets = new Insets(0, 0, 16, 0);
        campos.add(erro, g);
        g.insets = new Insets(0, 0, 0, 0);
        campos.add(botoes, g);

        JPanel formulario = new JPanel(new BorderLayout());
        formulario.setBorder(BorderFactory.createEmptyBorder(16, 48, 40, 48));
        formulario.add(topo, BorderLayout.NORTH);
        formulario.add(campos, BorderLayout.CENTER);
        return formulario;
    }

    private void entrar() {
        erro.setText(" ");
        try {
            funcionario = controle.entrar(matricula.getText(), new String(senha.getPassword()));
            lembrarMatricula();
            dispose();
        } catch (RegraNegocioException e) {
            erro.setText(e.getMessage());
            senha.setText("");
            senha.requestFocusInWindow();
        } catch (RuntimeException e) {
            erro.setText(Formato.html(e.getMessage(), 320));
        }
    }

    /** Grava ou apaga a matrícula conforme a caixa "Lembrar minha matrícula". */
    private void lembrarMatricula() {
        if (lembrar.isSelected()) {
            PREFERENCIAS.put(CHAVE_MATRICULA, matricula.getText().trim());
        } else {
            PREFERENCIAS.remove(CHAVE_MATRICULA);
        }
        try {
            PREFERENCIAS.flush();
        } catch (java.util.prefs.BackingStoreException e) {
            // Se não der para gravar, a matrícula só não aparece preenchida na próxima vez.
        }
    }

    private void cancelar() {
        funcionario = null;
        dispose();
    }

    /** Abre a janela e espera. Devolve quem entrou, ou null se a pessoa cancelou ou fechou a janela. */
    public Funcionario exibir() {
        setVisible(true);
        return funcionario;
    }

    /** Lado esquerdo: fundo azul com o nome do sistema e um desenho simples de poltronas de cinema. */
    private static final class PainelMarca extends JPanel {

        PainelMarca() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(56, 48, 40, 40));

            JLabel nome = branco(new JLabel("Cinema"), 34f, Font.BOLD);
            JLabel slogan = branco(new JLabel("Bilheteria e bomboniere"), 16f, Font.PLAIN);
            JLabel descricao = branco(new JLabel(Formato.html(
                    "Apaguem as luzes: a sessão já vai começar.", 320)), 13f, Font.PLAIN);
            descricao.setForeground(new Color(255, 255, 255, 200));
            JLabel rodape = branco(new JLabel("Programação de Computadores III · IFPR Palmas"), 11f, Font.PLAIN);
            rodape.setForeground(new Color(255, 255, 255, 160));

            add(nome);
            add(Box.createVerticalStrut(4));
            add(slogan);
            add(Box.createVerticalStrut(20));
            add(descricao);
            add(Box.createVerticalGlue());
            add(rodape);
        }

        private static JLabel branco(JLabel rotulo, float tamanho, int estilo) {
            rotulo.setForeground(Color.WHITE);
            rotulo.setFont(rotulo.getFont().deriveFont(estilo, tamanho));
            rotulo.setAlignmentX(LEFT_ALIGNMENT);
            return rotulo;
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(430, 540);
        }

        @Override
        protected void paintComponent(Graphics grafico) {
            Graphics2D g = (Graphics2D) grafico.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g.setPaint(new GradientPaint(0, 0, new Color(0x1E3A8A), w, h, new Color(0x2563EB)));
            g.fillRect(0, 0, w, h);

            // A tela do cinema e algumas fileiras de poltronas, bem discretas, na parte de baixo.
            int base = h - 250;
            g.setColor(new Color(255, 255, 255, 60));
            g.fillRoundRect(48, base, w - 96, 8, 8, 8);
            int lado = 18;
            int espaco = 8;
            int colunas = (w - 96 + espaco) / (lado + espaco);
            int inicio = (w - (colunas * (lado + espaco) - espaco)) / 2;
            for (int fileira = 0; fileira < 4; fileira++) {
                for (int coluna = 0; coluna < colunas; coluna++) {
                    boolean destaque = fileira == 2 && (coluna == colunas / 2 - 1 || coluna == colunas / 2);
                    g.setColor(destaque ? new Color(255, 255, 255, 210) : new Color(255, 255, 255, 45));
                    g.fillRoundRect(inicio + coluna * (lado + espaco), base + 36 + fileira * (lado + espaco),
                            lado, lado, 6, 6);
                }
            }
            g.dispose();
        }
    }
}
