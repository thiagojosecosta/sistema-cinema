/*
 * Componente visual reaproveitado do projeto sistema-biblioteca, desenvolvido em sala
 * na disciplina de Programação de Computadores III (IFPR Palmas):
 * https://github.com/thiagojosecosta/sistema-biblioteca
 * Adaptado para o cinema: valores em reais e data com hora.
 */
package com.mycompany.cinemasistema.visao.componentes;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatação de textos para a tela, no jeito brasileiro. */
public final class Formato {

    private static final Locale BRASIL = Locale.of("pt", "BR");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter POR_EXTENSO = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", BRASIL);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DIA_HORA = DateTimeFormatter.ofPattern("EEE dd/MM 'às' HH:mm", BRASIL);

    private Formato() {
    }

    public static String data(LocalDate data) {
        return data == null ? "—" : DATA.format(data);
    }

    public static String dataPorExtenso(LocalDate data) {
        String texto = POR_EXTENSO.format(data);
        return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    public static String hora(LocalTime hora) {
        return HORA.format(hora);
    }

    public static String dataHora(LocalDateTime dataHora) {
        return dataHora == null ? "—" : DATA_HORA.format(dataHora);
    }

    /** Ex.: "qua 09/12 às 19:30" — usado nas sessões. */
    public static String diaHora(LocalDateTime dataHora) {
        return dataHora == null ? "—" : DIA_HORA.format(dataHora);
    }

    /** Ex.: "R$ 1.234,50". */
    public static String moeda(BigDecimal valor) {
        return NumberFormat.getCurrencyInstance(BRASIL).format(valor == null ? BigDecimal.ZERO : valor)
                .replace('\u00A0', ' ');
    }

    /** plural(1, "livro", "livros") = "1 livro"; plural(3, ...) = "3 livros". */
    public static String plural(long quantidade, String singular, String plural) {
        return quantidade + " " + (quantidade == 1 ? singular : plural);
    }

    /** Texto que quebra linha sozinho dentro de um JLabel. */
    public static String html(String texto, int largura) {
        String seguro = texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
        return "<html><div style='width:" + largura + "px'>" + seguro + "</div></html>";
    }
}
