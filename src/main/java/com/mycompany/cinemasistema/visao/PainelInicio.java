package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.controle.SessaoControle;
import com.mycompany.cinemasistema.controle.VendaControle;
import com.mycompany.cinemasistema.modelo.Sessao;
import com.mycompany.cinemasistema.visao.componentes.Cartao;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** Tela inicial (mesmo molde do Início da biblioteca): o resumo do dia e as próximas sessões. */
public class PainelInicio extends JPanel implements Painel {

    /** Uma sessão e quantos lugares ainda estão livres. */
    public record Linha(Sessao sessao, int livres) {

        String ocupacao() {
            int capacidade = sessao.getSala().getCapacidade();
            if (livres == 0) {
                return "Esgotada";
            }
            return livres * 4 <= capacidade ? "Quase cheia" : "Disponível";
        }
    }

    private final TelaPrincipal tela;
    private final VendaControle vendaControle;
    private final SessaoControle sessaoControle;

    private final JLabel data = new JLabel(" ");
    private final Cartao sessoesHoje = new Cartao("Sessões que ainda vão começar hoje");
    private final Cartao ingressosHoje = new Cartao("Ingressos vendidos hoje");
    private final Cartao faturamentoHoje = new Cartao("Faturamento de hoje");
    private final Cartao sessoesAVenda = new Cartao("Sessões à venda");
    private final TabelaPadrao<Linha> proximas;
    private final JButton novaVenda = new JButton("+ Nova venda");
    private final JButton vender = new JButton("Vender para esta sessão");

    public PainelInicio(TelaPrincipal tela, VendaControle vendaControle, SessaoControle sessaoControle) {
        super(new BorderLayout(0, 20));
        this.tela = tela;
        this.vendaControle = vendaControle;
        this.sessaoControle = sessaoControle;
        setBorder(BorderFactory.createEmptyBorder(24, 28, 16, 28));

        JLabel titulo = new JLabel("Início");
        Tema.fonte(titulo, "h1");
        Tema.suave(data);
        JPanel textos = new JPanel();
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.add(titulo);
        textos.add(Box.createVerticalStrut(2));
        textos.add(data);

        Tema.destacar(novaVenda);
        novaVenda.setToolTipText("Abrir a tela de venda (Ctrl+N)");
        novaVenda.addActionListener(e -> tela.mostrar(TelaPrincipal.VENDER));
        JPanel areaPrincipal = new JPanel(new GridBagLayout());
        areaPrincipal.add(novaVenda);

        JPanel cabecalho = new JPanel(new BorderLayout(16, 0));
        cabecalho.add(textos, BorderLayout.CENTER);
        cabecalho.add(areaPrincipal, BorderLayout.EAST);

        JPanel cartoes = new JPanel(new GridLayout(1, 4, 16, 0));
        cartoes.add(sessoesHoje);
        cartoes.add(ingressosHoje);
        cartoes.add(faturamentoHoje);
        cartoes.add(sessoesAVenda);
        sessoesAVenda.aoClicar("Ir para a venda", () -> tela.mostrar(TelaPrincipal.VENDER));

        JPanel topo = new JPanel(new BorderLayout(0, 20));
        topo.add(cabecalho, BorderLayout.NORTH);
        topo.add(cartoes, BorderLayout.SOUTH);

        proximas = new TabelaPadrao<>(List.of(
                Coluna.<Linha>texto("Filme", 260, l -> l.sessao().getFilme().getTitulo()),
                Coluna.<Linha>texto("Classificação", 110, l -> l.sessao().getFilme().getClassificacao().toString()),
                Coluna.<Linha>texto("Sala", 110, l -> l.sessao().getSala().toString()),
                Coluna.<Linha>texto("Quando", 170, l -> Formato.diaHora(l.sessao().getDataHora())),
                Coluna.<Linha>moeda("Inteira", 90, l -> l.sessao().getPreco()),
                Coluna.<Linha>texto("Lugares livres", 120,
                        l -> l.livres() + " de " + l.sessao().getSala().getCapacidade()),
                Coluna.<Linha>situacao("Ocupação", 130, Linha::ocupacao, texto -> switch (texto) {
                    case "Esgotada" -> Tema.Tom.PERIGO;
                    case "Quase cheia" -> Tema.Tom.ALERTA;
                    default -> Tema.Tom.SUCESSO;
                })),
                l -> l.sessao().getId());
        proximas.setMensagemVazia("Nenhuma sessão programada. O gerente cadastra sessões em “Sessões e salas”.");
        proximas.aoAbrir(l -> tela.venderSessao(l.sessao()));
        proximas.aoMudarSelecao(() -> vender.setEnabled(proximas.getSelecionado() != null));

        JLabel tituloLista = new JLabel("Próximas sessões");
        Tema.fonte(tituloLista, "h3");
        JLabel dicaLista = new JLabel("Da mais próxima para a mais distante. Duplo clique para vender.");
        Tema.suave(dicaLista);
        JPanel textosLista = new JPanel();
        textosLista.setLayout(new BoxLayout(textosLista, BoxLayout.Y_AXIS));
        textosLista.add(tituloLista);
        textosLista.add(dicaLista);

        JPanel lista = new JPanel(new BorderLayout(0, 10));
        lista.add(textosLista, BorderLayout.NORTH);
        lista.add(new JScrollPane(proximas), BorderLayout.CENTER);

        vender.setEnabled(false);
        vender.setToolTipText("Abrir a venda com a sessão selecionada (Enter ou duplo clique)");
        vender.addActionListener(e -> {
            Linha selecionada = proximas.getSelecionado();
            if (selecionada != null) {
                tela.venderSessao(selecionada.sessao());
            }
        });
        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        acoes.add(vender);

        add(topo, BorderLayout.NORTH);
        add(lista, BorderLayout.CENTER);
        add(acoes, BorderLayout.SOUTH);
    }

    public void atualizar() {
        Object[] resumo = vendaControle.resumoDeHoje();
        List<Linha> linhas = new ArrayList<>();
        for (Sessao sessao : sessaoControle.listarAbertas()) {
            int ocupadas = sessaoControle.poltronasOcupadas(sessao).size();
            linhas.add(new Linha(sessao, sessao.getSala().getCapacidade() - ocupadas));
        }
        data.setText(Formato.dataPorExtenso(LocalDate.now()));
        sessoesHoje.setValor(((Number) resumo[0]).longValue(), null);
        ingressosHoje.setValor(((Number) resumo[1]).longValue(), null);
        faturamentoHoje.setTexto(Formato.moeda((BigDecimal) resumo[2]));
        sessoesAVenda.setValor(linhas.size(), null);
        proximas.setDados(linhas);
        vender.setEnabled(proximas.getSelecionado() != null);
    }

    @Override
    public void acionarPrincipal() {
        novaVenda.doClick();
    }

    @Override
    public void focarBusca() {
        proximas.requestFocusInWindow();
    }
}
