package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.controle.VendaControle;
import com.mycompany.cinemasistema.visao.componentes.Formato;
import com.mycompany.cinemasistema.visao.componentes.Painel;
import com.mycompany.cinemasistema.visao.componentes.TabelaPadrao;
import com.mycompany.cinemasistema.visao.componentes.TabelaPadrao.Coluna;
import com.mycompany.cinemasistema.visao.componentes.Tema;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.sql.Date;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * Relatórios do gerente, feitos sobre as views do banco (só vendas finalizadas entram).
 * O período (hoje, 7 dias, mês, tudo) vale para as tabelas e para o relatório emitido.
 */
public class PainelRelatorios extends JPanel implements Painel {

    private final TelaPrincipal tela;
    private final VendaControle controle;
    private final JLabel resumo = new JLabel(" ");
    private final JComboBox<VendaControle.Periodo> periodo = new JComboBox<>(VendaControle.Periodo.values());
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

    public PainelRelatorios(TelaPrincipal tela, VendaControle controle) {
        super(new BorderLayout(0, 20));
        this.tela = tela;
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

        periodo.setSelectedItem(VendaControle.Periodo.MES);
        periodo.setToolTipText("Período das tabelas e do relatório");
        periodo.addActionListener(e -> tela.executar(this::atualizar));
        JButton emitir = new JButton("Emitir relatório");
        emitir.setToolTipText("Ver o relatório do período em folha A4 para imprimir ou salvar em PDF");
        Tema.destacar(emitir);
        emitir.addActionListener(e -> emitir());
        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acoes.add(new JLabel("Período:"));
        acoes.add(periodo);
        acoes.add(emitir);
        JPanel areaAcoes = new JPanel(new GridBagLayout()); // centraliza na altura do título
        areaAcoes.add(acoes);
        JPanel cabecalho = new JPanel(new BorderLayout(16, 0));
        cabecalho.add(textos, BorderLayout.CENTER);
        cabecalho.add(areaAcoes, BorderLayout.EAST);

        JPanel esquerda = new JPanel(new GridLayout(2, 1, 0, 20));
        esquerda.add(bloco("Faturamento por filme", "Ingressos de vendas finalizadas", porFilme));
        esquerda.add(bloco("Bomboniere", "Produtos vendidos e estoque atual", bomboniere));
        JPanel centro = new JPanel(new GridLayout(1, 2, 20, 0));
        centro.add(esquerda);
        centro.add(bloco("Faturamento por dia", "Ingressos + bomboniere", diario));

        add(cabecalho, BorderLayout.NORTH);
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

    private VendaControle.Periodo periodoEscolhido() {
        return (VendaControle.Periodo) periodo.getSelectedItem();
    }

    public void atualizar() {
        VendaControle.Periodo escolhido = periodoEscolhido();
        List<Object[]> dias = controle.faturamentoDiario(escolhido);
        porFilme.setDados(controle.faturamentoPorFilme(escolhido));
        bomboniere.setDados(controle.faturamentoBomboniere(escolhido));
        diario.setDados(dias);
        BigDecimal total = dias.stream().map(l -> (BigDecimal) l[2]).reduce(BigDecimal.ZERO, BigDecimal::add);
        resumo.setText(escolhido + ": " + Formato.moeda(total) + " faturados  ·  "
                + Formato.plural(dias.size(), "dia com vendas", "dias com vendas"));
    }

    /** Monta o relatório do período com os mesmos dados das tabelas e abre a prévia para imprimir. */
    private void emitir() {
        tela.executar(() -> {
            VendaControle.Periodo escolhido = periodoEscolhido();
            DialogoRelatorio dialogo = new DialogoRelatorio(tela, escolhido, controle.getLogado(),
                    controle.faturamentoPorFilme(escolhido), controle.faturamentoBomboniere(escolhido),
                    controle.faturamentoDiario(escolhido), controle.canceladas(escolhido));
            dialogo.setVisible(true);
        });
    }

    @Override
    public void acionarPrincipal() {
    }

    @Override
    public void focarBusca() {
        porFilme.requestFocusInWindow();
    }
}
