package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.controle.VendaControle;
import com.mycompany.cinemasistema.visao.componentes.Formato;
import com.mycompany.cinemasistema.visao.componentes.Painel;
import com.mycompany.cinemasistema.visao.componentes.TabelaPadrao;
import com.mycompany.cinemasistema.visao.componentes.TabelaPadrao.Coluna;
import com.mycompany.cinemasistema.visao.componentes.Tema;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.sql.Date;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** Relatórios do gerente, feitos sobre as views do banco (só vendas finalizadas entram). */
public class PainelRelatorios extends JPanel implements Painel {

    private final VendaControle controle;
    private final JLabel resumo = new JLabel(" ");
    private final TabelaPadrao<Object[]> porFilme = new TabelaPadrao<>(List.of(
            Coluna.<Object[]>texto("Filme", 220, l -> (String) l[0]),
            Coluna.<Object[]>numero("Ingressos", 90, l -> ((Number) l[1]).intValue()),
            Coluna.<Object[]>numero("Meias", 70, l -> ((Number) l[2]).intValue()),
            Coluna.<Object[]>moeda("Faturamento", 120, l -> (BigDecimal) l[3])),
            l -> l[0]);
    private final TabelaPadrao<Object[]> bomboniere = new TabelaPadrao<>(List.of(
            Coluna.<Object[]>texto("Produto", 220, l -> (String) l[0]),
            Coluna.<Object[]>numero("Vendidos", 90, l -> ((Number) l[2]).intValue()),
            Coluna.<Object[]>moeda("Faturamento", 120, l -> (BigDecimal) l[3]),
            Coluna.<Object[]>numero("Estoque", 80, l -> ((Number) l[4]).intValue())),
            l -> l[0]);
    private final TabelaPadrao<Object[]> diario = new TabelaPadrao<>(List.of(
            Coluna.<Object[]>data("Dia", 120, l -> ((Date) l[0]).toLocalDate()),
            Coluna.<Object[]>numero("Vendas", 90, l -> ((Number) l[1]).intValue()),
            Coluna.<Object[]>moeda("Faturamento", 120, l -> (BigDecimal) l[2])),
            l -> l[0]);

    public PainelRelatorios(VendaControle controle) {
        super(new BorderLayout(0, 20));
        this.controle = controle;
        setBorder(BorderFactory.createEmptyBorder(24, 28, 16, 28));

        JLabel titulo = new JLabel("Relatórios");
        Tema.fonte(titulo, "h1");
        Tema.suave(resumo);
        JPanel textos = new JPanel();
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.add(titulo);
        textos.add(Box.createVerticalStrut(2));
        textos.add(resumo);

        JPanel esquerda = new JPanel(new GridLayout(2, 1, 0, 20));
        esquerda.add(bloco("Faturamento por filme", "Ingressos de vendas finalizadas", porFilme));
        esquerda.add(bloco("Bomboniere", "Produtos vendidos e estoque atual", bomboniere));
        JPanel centro = new JPanel(new GridLayout(1, 2, 20, 0));
        centro.add(esquerda);
        centro.add(bloco("Faturamento por dia", "Ingressos + bomboniere", diario));

        add(textos, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);
    }

    private static JPanel bloco(String titulo, String dica, TabelaPadrao<Object[]> tabela) {
        JLabel rotulo = new JLabel(titulo);
        Tema.fonte(rotulo, "h3");
        JLabel ajuda = new JLabel(dica);
        Tema.suave(ajuda);
        JPanel textos = new JPanel();
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.add(rotulo);
        textos.add(ajuda);
        tabela.setMensagemVazia("Nenhuma venda ainda.");
        JPanel painel = new JPanel(new BorderLayout(0, 8));
        painel.add(textos, BorderLayout.NORTH);
        painel.add(new JScrollPane(tabela), BorderLayout.CENTER);
        return painel;
    }

    public void atualizar() {
        List<Object[]> dias = controle.faturamentoDiario();
        porFilme.setDados(controle.faturamentoPorFilme());
        bomboniere.setDados(controle.faturamentoBomboniere());
        diario.setDados(dias);
        BigDecimal total = dias.stream().map(l -> (BigDecimal) l[2]).reduce(BigDecimal.ZERO, BigDecimal::add);
        resumo.setText("Total faturado: " + Formato.moeda(total) + "  ·  "
                + Formato.plural(dias.size(), "dia com vendas", "dias com vendas"));
    }

    @Override
    public void acionarPrincipal() {
    }

    @Override
    public void focarBusca() {
        porFilme.requestFocusInWindow();
    }
}
