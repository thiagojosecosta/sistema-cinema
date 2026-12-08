package com.mycompany.cinemasistema.visao.componentes;

import com.formdev.flatlaf.FlatClientProperties;
import com.mycompany.cinemasistema.modelo.Sala;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Mapa de poltronas de uma sessão (componente novo, criado para o cinema).
 * A tela do cinema fica no alto; cada fileira (A, B, C...) é uma linha de botões.
 * Livre: botão normal · Ocupada: vermelho e desligado · Escolhida nesta venda: azul.
 */
public class MapaPoltronas extends JPanel {

    private final JLabel telaCinema = new JLabel("TELA", SwingConstants.CENTER);
    private final JPanel grade = new JPanel(new GridBagLayout());
    private final JLabel aviso = new JLabel("", SwingConstants.CENTER);
    private Consumer<String> aoClicar = poltrona -> {
    };

    public MapaPoltronas() {
        super(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        telaCinema.putClientProperty(FlatClientProperties.STYLE,
                "font: bold; foreground: $Label.disabledForeground; background: darken($Panel.background,8%);"
                + "border: 6,0,6,0");
        telaCinema.setOpaque(true);
        Tema.suave(aviso);
        JPanel centro = new JPanel(new GridBagLayout());
        centro.add(grade);
        add(telaCinema, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);
        limpar("Escolha uma sessão para ver as poltronas.");
    }

    public void aoClicar(Consumer<String> acao) {
        this.aoClicar = acao;
    }

    /** Mostra só uma mensagem no lugar das poltronas. */
    public void limpar(String mensagem) {
        grade.removeAll();
        aviso.setText(mensagem);
        grade.add(aviso);
        revalidate();
        repaint();
    }

    /** Desenha as poltronas da sala com a situação de cada uma. */
    public void mostrar(Sala sala, Set<String> ocupadas, Set<String> escolhidas) {
        grade.removeAll();
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(2, 2, 2, 2);
        for (int fila = 0; fila < sala.getFileiras(); fila++) {
            char letra = (char) ('A' + fila);
            g.gridy = fila;
            g.gridx = 0;
            JLabel rotulo = new JLabel(String.valueOf(letra));
            Tema.suave(rotulo);
            rotulo.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
            grade.add(rotulo, g);
            for (int numero = 1; numero <= sala.getPoltronasPorFileira(); numero++) {
                String poltrona = letra + String.valueOf(numero);
                g.gridx = numero;
                // Corredor no meio da fileira
                if (numero == sala.getPoltronasPorFileira() / 2 + 1 && sala.getPoltronasPorFileira() > 6) {
                    g.insets = new Insets(2, 18, 2, 2);
                }
                grade.add(criarBotao(poltrona, ocupadas.contains(poltrona), escolhidas.contains(poltrona)), g);
                g.insets = new Insets(2, 2, 2, 2);
            }
        }
        revalidate();
        repaint();
    }

    private JButton criarBotao(String poltrona, boolean ocupada, boolean escolhida) {
        JButton botao = new JButton(poltrona.substring(1));
        botao.setPreferredSize(new Dimension(36, 28));
        botao.setFocusable(false);
        botao.putClientProperty(FlatClientProperties.STYLE, "margin: 0,0,0,0; arc: 8; font: -1");
        if (ocupada) {
            botao.setEnabled(false);
            botao.setToolTipText("Poltrona " + poltrona + " · ocupada");
            botao.putClientProperty(FlatClientProperties.STYLE,
                    "margin: 0,0,0,0; arc: 8; font: -1; disabledBackground: fade(#DC2626,35%); disabledText: fade(#7F1D1D,80%)");
        } else if (escolhida) {
            botao.setToolTipText("Poltrona " + poltrona + " · nesta venda (clique para tirar)");
            botao.putClientProperty(FlatClientProperties.STYLE,
                    "margin: 0,0,0,0; arc: 8; font: -1 bold; background: $Component.accentColor; foreground: #FFFFFF;"
                    + "borderWidth: 0");
        } else {
            botao.setToolTipText("Poltrona " + poltrona + " · livre (clique para escolher)");
        }
        botao.addActionListener(e -> aoClicar.accept(poltrona));
        return botao;
    }
}
