package com.mycompany.cinemasistema.visao.componentes;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.Toolkit;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Locale;
import javax.swing.JTextField;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/**
 * Campo de texto com máscara (componente novo, feito para o cinema).
 *
 * A cada tecla, um DocumentFilter refaz o texto no formato do tipo escolhido: o usuário digita
 * só os números e a pontuação aparece sozinha (CPF, data, hora, telefone, dinheiro), ou o campo
 * recusa o que não cabe ali (letras no nome, espaços no e-mail...).
 * As regras de verdade continuam no controlador; a máscara só evita erro de digitação.
 */
public class CampoMascara extends JTextField {

    public enum Tipo {
        CPF("###.###.###-##", "000.000.000-00", 14),
        DATA("##/##/####", "dd/mm/aaaa", 10),
        HORA("##:##", "hh:mm", 6),
        TELEFONE(null, "(00) 00000-0000", 14),
        DINHEIRO(null, "0,00", 8),
        MATRICULA(null, "Ex.: A001", 8),
        NOME(null, null, 28),
        EMAIL(null, "nome@email.com", 28);

        private final String mascara;
        private final String exemplo;
        private final int colunas;

        Tipo(String mascara, String exemplo, int colunas) {
            this.mascara = mascara;
            this.exemplo = exemplo;
            this.colunas = colunas;
        }

        /** Tipos em que só os números contam (o resto é pontuação da máscara). */
        private boolean numerico() {
            return this == CPF || this == DATA || this == HORA || this == TELEFONE || this == DINHEIRO;
        }
    }

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final List<String> MINUSCULAS_NO_NOME = List.of("da", "de", "do", "das", "dos", "e");
    private static final String EMAIL_VALIDO = "[a-z0-9._%+-]+@[a-z0-9-]+(\\.[a-z0-9-]+)*\\.[a-z]{2,}";

    private Tipo tipo;

    /** Usado pelo GUI Builder do NetBeans (que precisa de um construtor sem parâmetros). */
    public CampoMascara() {
        this(Tipo.NOME);
    }

    public CampoMascara(Tipo tipo) {
        ((AbstractDocument) getDocument()).setDocumentFilter(new Filtro());
        setTipo(tipo);
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                if (CampoMascara.this.tipo == Tipo.NOME) {
                    setText(capitalizar(getText()));
                }
            }
        });
    }

    public Tipo getTipo() {
        return tipo;
    }

    public void setTipo(Tipo tipo) {
        this.tipo = tipo;
        setColumns(tipo.colunas);
        setHorizontalAlignment(tipo == Tipo.DINHEIRO ? RIGHT : LEADING);
        putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, tipo.exemplo);
        setText(getText());
    }

    // ------------------------------------------------------------------ leitura dos valores

    /** O texto sem espaços nas pontas, ou null se o campo estiver vazio. */
    public String getTexto() {
        String texto = getText().strip();
        return texto.isEmpty() ? null : texto;
    }

    /** Só os números digitados (útil para CPF e telefone). */
    public String getDigitos() {
        return getText().replaceAll("\\D", "");
    }

    public boolean isVazio() {
        return getText().isBlank();
    }

    /** Se o que foi digitado está completo e no formato do tipo. */
    public boolean isCompleto() {
        return switch (tipo) {
            case CPF -> getDigitos().length() == 11;
            case DATA -> getData() != null;
            case HORA -> getHora() != null;
            case TELEFONE -> getDigitos().length() == 10 || getDigitos().length() == 11;
            case DINHEIRO -> getValor() != null;
            case EMAIL -> getText().matches(EMAIL_VALIDO);
            case NOME -> getText().strip().length() >= 3;
            case MATRICULA -> !isVazio();
        };
    }

    /** A data digitada, ou null se estiver incompleta ou não existir (ex.: 31/02). */
    public LocalDate getData() {
        try {
            return LocalDate.parse(getText(), FORMATO_DATA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public void setData(LocalDate data) {
        setText(data == null ? "" : FORMATO_DATA.format(data));
    }

    public LocalTime getHora() {
        try {
            return LocalTime.parse(getText(), FORMATO_HORA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public void setHora(LocalTime hora) {
        setText(hora == null ? "" : FORMATO_HORA.format(hora));
    }

    /** O valor em reais, ou null se o campo estiver vazio. */
    public BigDecimal getValor() {
        String digitos = getDigitos();
        return digitos.isEmpty() ? null : new BigDecimal(digitos).movePointLeft(2);
    }

    public void setValor(BigDecimal valor) {
        setText(valor == null ? "" : valor.setScale(2, RoundingMode.HALF_UP).unscaledValue().toString());
    }

    // ------------------------------------------------------------------ formatação

    /** Refaz o texto no formato do tipo. */
    private String formatar(String texto) {
        return switch (tipo) {
            case CPF, DATA, HORA -> aplicarMascara(texto.replaceAll("\\D", ""), tipo.mascara);
            case TELEFONE -> formatarTelefone(limitar(texto.replaceAll("\\D", ""), 11));
            case DINHEIRO -> formatarDinheiro(limitar(texto.replaceAll("\\D", "").replaceFirst("^0+", ""), 8));
            case MATRICULA -> limitar(texto.toUpperCase().replaceAll("[^A-Z0-9]", ""), 10);
            case EMAIL -> limitar(arrobaUnica(texto.toLowerCase().replaceAll("[^a-z0-9._%+@-]", "")), 120);
            case NOME -> limitar(texto.replaceAll("[^\\p{L} '.-]", "").replaceAll("^ +", "").replaceAll(" {2,}", " "), 120);
        };
    }

    /** Coloca os números nos '#' da máscara; a pontuação só aparece quando vem um número depois dela. */
    private static String aplicarMascara(String digitos, String mascara) {
        StringBuilder saida = new StringBuilder();
        int i = 0;
        for (char c : mascara.toCharArray()) {
            if (i == digitos.length()) {
                break;
            }
            saida.append(c == '#' ? digitos.charAt(i++) : c);
        }
        return saida.toString();
    }

    /** (46) 3333-4444 para fixo e (46) 99999-4444 para celular. */
    private static String formatarTelefone(String d) {
        if (d.isEmpty()) {
            return "";
        }
        if (d.length() <= 2) {
            return "(" + d;
        }
        String resto = d.substring(2);
        int corte = d.length() == 11 ? 5 : 4;
        if (resto.length() > corte) {
            resto = resto.substring(0, corte) + "-" + resto.substring(corte);
        }
        return "(" + d.substring(0, 2) + ") " + resto;
    }

    /** Os números entram pela direita, como na maquininha: 2, 28, 2,80, 28,00. */
    private static String formatarDinheiro(String digitos) {
        if (digitos.isEmpty()) {
            return "";
        }
        DecimalFormat formato = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.of("pt", "BR")));
        return formato.format(new BigDecimal(digitos).movePointLeft(2));
    }

    private static String arrobaUnica(String texto) {
        int arroba = texto.indexOf('@');
        return arroba < 0 ? texto : texto.substring(0, arroba + 1) + texto.substring(arroba + 1).replace("@", "");
    }

    private static String limitar(String texto, int tamanho) {
        return texto.length() > tamanho ? texto.substring(0, tamanho) : texto;
    }

    /** "ana BEATRIZ da rocha" vira "Ana Beatriz da Rocha". */
    static String capitalizar(String nome) {
        String[] partes = nome.strip().toLowerCase().split(" +");
        StringBuilder saida = new StringBuilder();
        for (int i = 0; i < partes.length; i++) {
            String parte = partes[i];
            if (parte.isEmpty()) {
                continue;
            }
            boolean minuscula = i > 0 && MINUSCULAS_NO_NOME.contains(parte);
            saida.append(i > 0 ? " " : "")
                    .append(minuscula ? parte : Character.toUpperCase(parte.charAt(0)) + parte.substring(1));
        }
        return saida.toString();
    }

    /** O que conta para posicionar o cursor: nos tipos numéricos, só os números. */
    private boolean conta(char c) {
        return !tipo.numerico() || Character.isDigit(c);
    }

    /** Intercepta tudo o que entra no campo (digitação, colar, setText) e devolve já formatado. */
    private final class Filtro extends DocumentFilter {

        @Override
        public void insertString(FilterBypass fb, int posicao, String texto, AttributeSet atributos)
                throws BadLocationException {
            replace(fb, posicao, 0, texto, atributos);
        }

        @Override
        public void remove(FilterBypass fb, int posicao, int tamanho) throws BadLocationException {
            replace(fb, posicao, tamanho, "", null);
        }

        @Override
        public void replace(FilterBypass fb, int posicao, int tamanho, String texto, AttributeSet atributos)
                throws BadLocationException {
            String atual = fb.getDocument().getText(0, fb.getDocument().getLength());
            String inserido = texto == null ? "" : texto;

            // Backspace em cima de um ponto ou traço da máscara: apaga também o número antes dele.
            if (inserido.isEmpty() && tamanho > 0 && tipo.numerico() && posicao > 0
                    && atual.substring(posicao, posicao + tamanho).chars().noneMatch(Character::isDigit)) {
                int anterior = posicao - 1;
                while (anterior > 0 && !Character.isDigit(atual.charAt(anterior))) {
                    anterior--;
                }
                tamanho += posicao - anterior;
                posicao = anterior;
            }

            String novo = atual.substring(0, posicao) + inserido + atual.substring(posicao + tamanho);
            String formatado = formatar(novo);
            if (formatado.equals(atual) && !inserido.isEmpty()) {
                Toolkit.getDefaultToolkit().beep(); // caractere recusado ou campo cheio
                return;
            }
            fb.replace(0, atual.length(), formatado, atributos);
            posicionarCursor(novo.substring(0, posicao + inserido.length()), formatado);
        }

        /** Põe o cursor logo depois do que acabou de ser digitado, mesmo com a pontuação nova no meio. */
        private void posicionarCursor(String antesDoCursor, String formatado) {
            int posicao;
            if (tipo == Tipo.DINHEIRO) {
                posicao = formatado.length();
            } else if (!tipo.numerico()) {
                posicao = Math.min(formatar(antesDoCursor).length(), formatado.length());
            } else {
                long contar = antesDoCursor.chars().filter(c -> conta((char) c)).count();
                posicao = 0;
                while (posicao < formatado.length() && contar > 0) {
                    if (conta(formatado.charAt(posicao))) {
                        contar--;
                    }
                    posicao++;
                }
            }
            int destino = posicao;
            javax.swing.SwingUtilities.invokeLater(() -> setCaretPosition(Math.min(destino, getDocument().getLength())));
        }
    }
}
