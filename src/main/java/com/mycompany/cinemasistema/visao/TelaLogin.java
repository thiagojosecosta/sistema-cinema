package com.mycompany.cinemasistema.visao;

import com.formdev.flatlaf.FlatClientProperties;
import com.mycompany.cinemasistema.controle.LoginControle;
import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import com.mycompany.cinemasistema.visao.componentes.CampoMascara;
import com.mycompany.cinemasistema.visao.componentes.Formato;
import com.mycompany.cinemasistema.visao.componentes.Tema;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.KeyStroke;

/** Entrada no sistema: matrícula e senha. O cargo de quem entra define o que aparece no menu. */
public class TelaLogin extends JDialog {

    private final LoginControle controle = new LoginControle();
    private final CampoMascara matricula = new CampoMascara(CampoMascara.Tipo.MATRICULA);
    private final JPasswordField senha = new JPasswordField(18);
    private final JLabel erro = new JLabel(" ");
    private Funcionario funcionario;

    public TelaLogin() {
        super((java.awt.Frame) null, "Cinema — Entrar", true);

        JLabel titulo = new JLabel("Cinema");
        Tema.fonte(titulo, "h1");
        JLabel subtitulo = new JLabel("Entre com a sua matrícula e senha.");
        Tema.suave(subtitulo);

        matricula.setColumns(18);
        senha.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true");
        erro.setForeground(Tema.cor(Tema.Tom.PERIGO));

        JButton entrar = new JButton("Entrar");
        Tema.destacar(entrar);
        entrar.addActionListener(e -> entrar());
        getRootPane().setDefaultButton(entrar);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        JPanel formulario = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.insets = new Insets(0, 0, 4, 0);
        formulario.add(titulo, g);
        g.insets = new Insets(0, 0, 20, 0);
        formulario.add(subtitulo, g);
        g.insets = new Insets(0, 0, 4, 0);
        formulario.add(new JLabel("Matrícula"), g);
        g.insets = new Insets(0, 0, 12, 0);
        formulario.add(matricula, g);
        g.insets = new Insets(0, 0, 4, 0);
        formulario.add(new JLabel("Senha"), g);
        g.insets = new Insets(0, 0, 8, 0);
        formulario.add(senha, g);
        g.insets = new Insets(0, 0, 12, 0);
        formulario.add(erro, g);
        formulario.add(entrar, g);

        JPanel conteudo = new JPanel(new BorderLayout());
        conteudo.setBorder(BorderFactory.createEmptyBorder(28, 32, 20, 32));
        conteudo.add(formulario, BorderLayout.CENTER);
        setContentPane(conteudo);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        pack();
        setMinimumSize(new Dimension(380, getHeight()));
        setLocationRelativeTo(null);
    }

    private void entrar() {
        erro.setText(" ");
        try {
            funcionario = controle.entrar(matricula.getText(), new String(senha.getPassword()));
            dispose();
        } catch (RegraNegocioException e) {
            erro.setText(e.getMessage());
            senha.setText("");
            senha.requestFocusInWindow();
        } catch (RuntimeException e) {
            erro.setText(Formato.html(e.getMessage(), 300));
            pack();
        }
    }

    /** Abre a janela e espera. Devolve quem entrou, ou null se a janela foi fechada. */
    public Funcionario exibir() {
        setVisible(true);
        return funcionario;
    }
}
