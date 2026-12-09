/*
 * Componente visual reaproveitado do projeto sistema-biblioteca, desenvolvido em sala
 * na disciplina de Programação de Computadores III (IFPR Palmas):
 * https://github.com/thiagojosecosta/sistema-biblioteca
 * Adaptado para o cinema: todos os botões com a mesma margem do botão destacado (mesma altura);
 * a escolha do tema é gravada na hora (flush), para valer na próxima vez que o sistema abrir.
 */
package com.mycompany.cinemasistema.visao.componentes;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.Color;
import java.awt.Dimension;
import java.util.Map;
import java.util.prefs.Preferences;
import javax.swing.JButton;
import javax.swing.UIManager;

/** Aparência do sistema (FlatLaf), tema claro/escuro e cores de situação. */
public final class Tema {

    /** Significado de uma cor; o texto ao lado sempre diz a mesma coisa (não dependemos só da cor). */
    public enum Tom {
        SUCESSO, ALERTA, PERIGO, NEUTRO
    }

    private static final Preferences PREFERENCIAS = Preferences.userNodeForPackage(Tema.class);
    private static boolean escuro;

    private Tema() {
    }

    public static void aplicar() {
        escuro = PREFERENCIAS.getBoolean("escuro", false);
        configurar();
    }

    public static void alternar() {
        escuro = !escuro;
        PREFERENCIAS.putBoolean("escuro", escuro);
        try {
            PREFERENCIAS.flush(); // grava já, sem esperar o Java gravar sozinho mais tarde
        } catch (java.util.prefs.BackingStoreException e) {
            // Se não der para gravar, o tema só não fica salvo para a próxima vez.
        }
        configurar();
        FlatLaf.updateUI();
    }

    public static boolean isEscuro() {
        return escuro;
    }

    /** Texto do botão de trocar o tema: diz para qual tema ele leva. */
    public static String rotuloAlternar() {
        return escuro ? "Tema claro" : "Tema escuro";
    }

    private static void configurar() {
        FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#2563EB"));
        if (escuro) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }
        UIManager.put("Component.arc", 8);
        UIManager.put("Button.arc", 8);
        // Mesma margem do botão destacado: assim todos os botões têm a mesma altura.
        UIManager.put("Button.margin", new java.awt.Insets(6, 14, 6, 14));
        UIManager.put("ToggleButton.margin", new java.awt.Insets(6, 14, 6, 14));
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Table.rowHeight", 34);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
        UIManager.put("TableHeader.height", 34);
        UIManager.put("ScrollPane.smoothScrolling", true);
    }

    public static Color cor(Tom tom) {
        return switch (tom) {
            case SUCESSO -> escuro ? new Color(0x4ADE80) : new Color(0x15803D);
            case ALERTA -> escuro ? new Color(0xFBBF24) : new Color(0xB45309);
            case PERIGO -> escuro ? new Color(0xF87171) : new Color(0xB91C1C);
            case NEUTRO -> UIManager.getColor("Label.disabledForeground");
        };
    }

    /** Destaca o botão da ação mais importante da tela. */
    public static void destacar(JButton botao) {
        botao.putClientProperty(FlatClientProperties.STYLE,
                "background: $Component.accentColor; foreground: #FFFFFF; borderWidth: 0; focusedBorderColor: #FFFFFF;"
                + "hoverBackground: darken($Component.accentColor,8%); pressedBackground: darken($Component.accentColor,15%);"
                + "disabledBackground: fade($Component.accentColor,40%); disabledText: #FFFFFF;"
                + "font: bold; margin: 6,14,6,14");
    }

    /** Botão de alternar (ex.: item do menu): ligado, fica azul como o botão principal; desligado, é um botão comum. */
    public static void destacarQuandoLigado(javax.swing.JToggleButton botao) {
        destacarQuandoLigado(botao, "");
    }

    /** Igual ao de cima, com estilo a mais (ex.: "font: +2; margin: 14,12,14,12"). */
    public static void destacarQuandoLigado(javax.swing.JToggleButton botao, String estiloExtra) {
        botao.putClientProperty(FlatClientProperties.STYLE,
                "selectedBackground: $Component.accentColor; selectedForeground: #FFFFFF;"
                + "pressedBackground: darken($Component.accentColor,15%);" + estiloExtra);
    }

    /** Texto secundário, em cinza. */
    public static void suave(javax.swing.JComponent componente) {
        componente.putClientProperty(FlatClientProperties.STYLE, "foreground: $Label.disabledForeground");
    }

    /** Aplica um estilo de fonte do FlatLaf: "h1", "h2", "h3", "h00", "large", "small"... */
    public static void fonte(javax.swing.JComponent componente, String estilo) {
        componente.putClientProperty(FlatClientProperties.STYLE_CLASS, estilo);
    }
}
