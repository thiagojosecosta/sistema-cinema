package com.mycompany.cinemasistema.visao.componentes;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Barra com as etapas de um processo: "1 Sessão › 2 Poltronas › ...".
 * A etapa atual fica azul; as concluídas ficam em verde. Clicar numa etapa avisa quem usa a barra.
 */
public class BarraEtapas extends JPanel {

    private final List<JButton> botoes = new ArrayList<>();
    private IntConsumer aoClicar = indice -> { };
    private int atual;
    private boolean[] concluidas = new boolean[0];

    public BarraEtapas() {
        super(new FlowLayout(FlowLayout.LEFT, 4, 0));
    }

    /** Define os nomes das etapas, na ordem. */
    public void setEtapas(String... nomes) {
        removeAll();
        botoes.clear();
        concluidas = new boolean[nomes.length];
        for (int i = 0; i < nomes.length; i++) {
            if (i > 0) {
                JLabel separador = new JLabel("›");
                Tema.suave(separador);
                add(separador);
            }
            int indice = i;
            JButton botao = new JButton((i + 1) + "  " + nomes[i]);
            botao.setFocusable(false);
            botao.setToolTipText("Ir para a etapa " + (i + 1) + ": " + nomes[i]);
            botao.addActionListener(e -> aoClicar.accept(indice));
            botoes.add(botao);
            add(botao);
        }
        atualizarEstilos();
    }

    public void aoClicar(IntConsumer acao) {
        aoClicar = acao;
    }

    public void setAtual(int indice) {
        atual = indice;
        atualizarEstilos();
    }

    /** Marca quais etapas já estão feitas (ex.: sessão escolhida, poltronas escolhidas). */
    public void setConcluidas(boolean... feitas) {
        concluidas = feitas.clone();
        atualizarEstilos();
    }

    private void atualizarEstilos() {
        for (int i = 0; i < botoes.size(); i++) {
            JButton botao = botoes.get(i);
            if (i == atual) {
                botao.putClientProperty(FlatClientProperties.STYLE,
                        "background: $Component.accentColor; foreground: #FFFFFF; borderWidth: 0; font: bold;"
                        + "hoverBackground: darken($Component.accentColor,8%); margin: 6,14,6,14");
            } else if (i < concluidas.length && concluidas[i]) {
                botao.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
                botao.putClientProperty(FlatClientProperties.STYLE, "foreground: " + hex(Tema.cor(Tema.Tom.SUCESSO))
                        + "; font: bold; margin: 6,14,6,14");
            } else {
                botao.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
                botao.putClientProperty(FlatClientProperties.STYLE, "foreground: $Label.disabledForeground; margin: 6,14,6,14");
            }
            if (i == atual) {
                botao.putClientProperty(FlatClientProperties.BUTTON_TYPE, null);
            }
        }
        revalidate();
        repaint();
    }

    @Override
    public void updateUI() {
        super.updateUI();
        if (botoes != null) {
            atualizarEstilos(); // a cor de "concluída" muda entre o tema claro e o escuro
        }
    }

    private static String hex(java.awt.Color cor) {
        return String.format("#%02X%02X%02X", cor.getRed(), cor.getGreen(), cor.getBlue());
    }
}
