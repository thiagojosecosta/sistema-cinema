package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.controle.VendaControle;
import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.visao.componentes.Formato;
import com.mycompany.cinemasistema.visao.componentes.Tema;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.sql.Date;
import java.text.MessageFormat;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;

/**
 * Relatório de vendas do gerente, em formato de folha A4: cabeçalho (período, quem emitiu),
 * resumo e as três tabelas com totais. "Imprimir" usa a janela de impressão do sistema,
 * que também permite salvar em PDF.
 */
public class DialogoRelatorio extends JDialog {

    private final JEditorPane folha = new JEditorPane();
    private final TelaPrincipal tela;

    public DialogoRelatorio(TelaPrincipal tela, VendaControle.Periodo periodo, Funcionario emissor,
            List<Object[]> porFilme, List<Object[]> bomboniere, List<Object[]> diario, Object[] canceladas) {
        super(tela, "Relatório de vendas · " + periodo, true);
        this.tela = tela;

        folha.setContentType("text/html");
        folha.setEditable(false);
        folha.setFocusable(false);
        // Papel branco nos dois temas, como a folha impressa.
        folha.setBackground(Color.WHITE);
        folha.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, false);
        folha.setText(montarHtml(periodo, emissor, porFilme, bomboniere, diario, canceladas));
        folha.setCaretPosition(0);
        JScrollPane rolagem = new JScrollPane(folha);
        rolagem.getVerticalScrollBar().setUnitIncrement(16);

        JLabel rotulo = new JLabel("Relatório de vendas · " + periodo);
        Tema.fonte(rotulo, "h3");
        JButton fechar = new JButton("Fechar");
        fechar.setToolTipText("Fechar (Esc)");
        fechar.addActionListener(e -> dispose());
        JButton imprimir = new JButton("Imprimir");
        imprimir.setToolTipText("Imprimir o relatório ou salvar em PDF (Ctrl+P)");
        Tema.destacar(imprimir);
        imprimir.addActionListener(e -> imprimir());
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.add(fechar);
        botoes.add(imprimir);

        JPanel conteudo = new JPanel(new BorderLayout(0, 12));
        conteudo.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        conteudo.add(rotulo, BorderLayout.NORTH);
        conteudo.add(rolagem, BorderLayout.CENTER);
        conteudo.add(botoes, BorderLayout.SOUTH);
        setContentPane(conteudo);

        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(e -> imprimir(),
                KeyStroke.getKeyStroke(KeyEvent.VK_P, InputEvent.CTRL_DOWN_MASK), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(760, 720);
        setLocationRelativeTo(tela);
    }

    private void imprimir() {
        try {
            // Número da página no rodapé; a largura do texto se ajusta à folha.
            if (folha.print(null, new MessageFormat("Página {0}"), true, null, null, true)) {
                tela.informar("Relatório enviado para impressão.");
            }
        } catch (PrinterException e) {
            tela.mostrarErro("Não foi possível imprimir: " + e.getMessage());
        }
    }

    // ---------- Montagem do HTML ----------

    private static String montarHtml(VendaControle.Periodo periodo, Funcionario emissor, List<Object[]> porFilme,
            List<Object[]> bomboniere, List<Object[]> diario, Object[] canceladas) {
        BigDecimal totalFilmes = soma(porFilme, 3);
        BigDecimal totalBomboniere = soma(bomboniere, 3);
        BigDecimal totalGeral = soma(diario, 2);
        long ingressos = contar(porFilme, 1);
        long meias = contar(porFilme, 2);
        long itens = contar(bomboniere, 2);
        long vendas = contar(diario, 1);
        String intervalo = periodo == VendaControle.Periodo.TUDO ? "todas as vendas registradas"
                : periodo.inicio().equals(periodo.fim()) ? Formato.data(periodo.inicio())
                : Formato.data(periodo.inicio()) + " a " + Formato.data(periodo.fim());

        // As células de tabela do HTML do Swing não herdam a fonte do body: o estilo vai para todas.
        StringBuilder h = new StringBuilder("<html><head><style>body, td, th { font-family: Dialog; "
                + "font-size: 11pt; color: #111111 }</style></head><body style='margin: 18px 24px'>");
        h.append("<div style='font-size: 20pt; font-weight: bold'>Cinema</div>");
        h.append("<div style='font-size: 13pt; color: #444444'>Relatório de vendas</div>");
        h.append("<p style='color: #444444'><b>Período:</b> ").append(esc(periodo.toString())).append(" (")
                .append(esc(intervalo)).append(")<br><b>Emitido por:</b> ").append(esc(emissor.getNome()))
                .append(" (").append(esc(emissor.getTipo())).append(") em ")
                .append(Formato.dataHora(LocalDateTime.now())).append("</p>");

        h.append(titulo("Resumo"));
        h.append("<table width='100%' cellspacing='0' cellpadding='5'>");
        resumo(h, "Faturamento total (ingressos + bomboniere)", "<b>" + Formato.moeda(totalGeral) + "</b>", true);
        resumo(h, "Vendas finalizadas", String.valueOf(vendas), false);
        resumo(h, "Ingressos vendidos", ingressos + " (" + Formato.plural(meias, "meia-entrada", "meias-entradas")
                + ") · " + Formato.moeda(totalFilmes), true);
        resumo(h, "Bomboniere", Formato.plural(itens, "item vendido", "itens vendidos") + " · "
                + Formato.moeda(totalBomboniere), false);
        resumo(h, "Vendas canceladas", ((Number) canceladas[0]).longValue() + " · "
                + Formato.moeda((BigDecimal) canceladas[1]), true);
        h.append("</table>");

        h.append(titulo("Faturamento por filme"));
        tabela(h, new String[]{"Filme", "Ingressos", "Meias", "Faturamento"}, porFilme,
                List.of(l -> esc((String) l[0]), l -> numero(l[1]), l -> numero(l[2]), l -> Formato.moeda((BigDecimal) l[3])),
                new String[]{"Total", String.valueOf(ingressos), String.valueOf(meias), Formato.moeda(totalFilmes)});

        h.append(titulo("Bomboniere"));
        tabela(h, new String[]{"Produto", "Categoria", "Vendidos", "Faturamento", "Estoque atual"}, bomboniere,
                List.of(l -> esc((String) l[0]), l -> esc(categoria((String) l[1])), l -> numero(l[2]),
                        l -> Formato.moeda((BigDecimal) l[3]), l -> numero(l[4])),
                new String[]{"Total", "", String.valueOf(itens), Formato.moeda(totalBomboniere), ""});

        h.append(titulo("Faturamento por dia"));
        tabela(h, new String[]{"Dia", "Vendas", "Faturamento"}, diario,
                List.of(l -> Formato.data(((Date) l[0]).toLocalDate()), l -> numero(l[1]),
                        l -> Formato.moeda((BigDecimal) l[2])),
                new String[]{"Total", String.valueOf(vendas), Formato.moeda(totalGeral)});

        h.append("<p style='color: #777777; font-size: 9pt'>Só entram vendas finalizadas; ")
                .append("vendas canceladas aparecem apenas no resumo.</p>");
        h.append("</body></html>");
        return h.toString();
    }

    private static String titulo(String texto) {
        return "<div style='font-size: 13pt; font-weight: bold; margin-top: 16px; margin-bottom: 6px; "
                + "color: #1D4ED8'>" + esc(texto) + "</div>";
    }

    private static void resumo(StringBuilder h, String rotulo, String valor, boolean fundo) {
        h.append("<tr").append(fundo ? " bgcolor='#F3F4F6'" : "").append("><td>").append(esc(rotulo))
                .append("</td><td align='right'>").append(valor).append("</td></tr>");
    }

    /** Tabela com cabeçalho cinza, linhas alternadas e uma linha de total em negrito. */
    private static void tabela(StringBuilder h, String[] colunas, List<Object[]> linhas,
            List<Function<Object[], String>> valores, String[] total) {
        if (linhas.isEmpty()) {
            h.append("<p style='color: #777777'>Nenhuma venda no período.</p>");
            return;
        }
        h.append("<table width='100%' cellspacing='0' cellpadding='5'><tr bgcolor='#E5E7EB'>");
        for (int i = 0; i < colunas.length; i++) {
            h.append("<th align='").append(i == 0 ? "left" : "right").append("'>").append(colunas[i]).append("</th>");
        }
        h.append("</tr>");
        for (int l = 0; l < linhas.size(); l++) {
            h.append("<tr").append(l % 2 == 1 ? " bgcolor='#F9FAFB'" : "").append(">");
            for (int i = 0; i < valores.size(); i++) {
                h.append("<td align='").append(i == 0 ? "left" : "right").append("'>")
                        .append(valores.get(i).apply(linhas.get(l))).append("</td>");
            }
            h.append("</tr>");
        }
        h.append("<tr bgcolor='#E5E7EB'>");
        for (int i = 0; i < total.length; i++) {
            h.append("<td align='").append(i == 0 ? "left" : "right").append("'><b>").append(total[i]).append("</b></td>");
        }
        h.append("</tr></table>");
    }

    private static BigDecimal soma(List<Object[]> linhas, int coluna) {
        return linhas.stream().map(l -> (BigDecimal) l[coluna]).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static long contar(List<Object[]> linhas, int coluna) {
        return linhas.stream().mapToLong(l -> ((Number) l[coluna]).longValue()).sum();
    }

    private static String numero(Object valor) {
        return String.valueOf(((Number) valor).longValue());
    }

    /** "COMBO" → "Combo" (o banco guarda o nome do enum). */
    private static String categoria(String nome) {
        try {
            return com.mycompany.cinemasistema.modelo.Produto.Categoria.valueOf(nome).toString();
        } catch (IllegalArgumentException e) {
            return nome;
        }
    }

    private static String esc(String texto) {
        return texto == null ? "" : texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
