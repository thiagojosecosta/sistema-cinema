package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.controle.VendaControle;
import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.modelo.Ingresso;
import com.mycompany.cinemasistema.modelo.ItemBomboniere;
import com.mycompany.cinemasistema.modelo.Venda;
import com.mycompany.cinemasistema.visao.componentes.Formato;
import com.mycompany.cinemasistema.visao.componentes.PainelLista;
import com.mycompany.cinemasistema.visao.componentes.TabelaPadrao.Coluna;
import com.mycompany.cinemasistema.visao.componentes.Tema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;

/**
 * Histórico de vendas e cancelamento, que é o encerramento da operação: libera as poltronas
 * e devolve os produtos ao estoque (como a devolução na biblioteca). Só o gerente cancela.
 */
public class PainelVendas extends PainelLista<Venda> {

    private static final String TODAS = "Todas as vendas";
    private static final String HOJE = "Só de hoje";
    private static final String FINALIZADAS = "Só finalizadas";
    private static final String CANCELADAS = "Só canceladas";

    private final TelaPrincipal tela;
    private final VendaControle controle;

    public PainelVendas(TelaPrincipal tela, VendaControle controle) {
        super("Vendas", "Buscar por cliente, CPF ou número da venda", List.of(
                Coluna.<Venda>numero("Nº", 60, Venda::getId),
                Coluna.<Venda>dataHora("Data e hora", 150, Venda::getDataHora),
                Coluna.<Venda>texto("Cliente", 220, Venda::getNomeCliente),
                Coluna.<Venda>texto("Vendido por", 160, v -> v.getFuncionario().getNome()),
                Coluna.<Venda>texto("Pagamento", 140, v -> v.getFormaPagamento().toString()),
                Coluna.<Venda>moeda("Total", 100, Venda::getTotal),
                Coluna.<Venda>situacao("Situação", 120, v -> v.getSituacao().toString(),
                        texto -> texto.equals(Venda.Situacao.CANCELADA.toString()) ? Tema.Tom.PERIGO : Tema.Tom.SUCESSO)),
                Venda::getId,
                v -> v.getId() + " " + v.getNomeCliente() + " " + (v.getCliente() == null ? "" : v.getCliente().getCpf()));
        this.tela = tela;
        this.controle = controle;

        definirAcaoPrincipal("+ Nova venda", "Abrir a tela de venda (Ctrl+N)");
        aoNovo(() -> tela.mostrar(TelaPrincipal.VENDER));
        tabela.setMensagemVazia("Nenhuma venda registrada ainda.");

        JComboBox<String> filtro = new JComboBox<>(new String[]{TODAS, HOJE, FINALIZADAS, CANCELADAS});
        filtro.setToolTipText("Mostrar todas ou só uma parte");
        filtro.addActionListener(e -> setFiltroExtra(switch ((String) filtro.getSelectedItem()) {
            case HOJE -> v -> v.getDataHora().toLocalDate().equals(LocalDate.now());
            case FINALIZADAS -> v -> !v.isCancelada();
            case CANCELADAS -> Venda::isCancelada;
            default -> v -> true;
        }));
        adicionarFiltro(filtro);

        Acao detalhes = criarAcao("Ver itens", "Ver os ingressos e a bomboniere da venda (Enter ou duplo clique)", v -> true);
        detalhes.aoExecutar(this::mostrarItens);
        tabela.aoAbrir(this::mostrarItens);
        if (tela.getLogado().getCargo() == Funcionario.Cargo.GERENTE) {
            Acao cancelar = criarAcao("Cancelar venda",
                    "Cancelar a venda selecionada: libera as poltronas e devolve os produtos ao estoque",
                    v -> !v.isCancelada());
            cancelar.aoExecutar(this::cancelar);
        }
    }

    public void atualizar() {
        mostrar(controle.listar());
    }

    @Override
    protected String resumir(List<Venda> vendas) {
        BigDecimal faturado = vendas.stream().filter(v -> !v.isCancelada()).map(Venda::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long canceladas = vendas.stream().filter(Venda::isCancelada).count();
        return Formato.plural(vendas.size(), "venda", "vendas") + "  ·  " + Formato.moeda(faturado) + " faturados"
                + "  ·  " + Formato.plural(canceladas, "cancelada", "canceladas");
    }

    private void mostrarItens(Venda venda) {
        if (!tela.executar(() -> controle.carregarItens(venda))) {
            return;
        }
        StringBuilder texto = new StringBuilder("<html><b>Venda nº " + venda.getId() + "</b> · "
                + Formato.dataHora(venda.getDataHora()) + " · " + venda.getSituacao() + "<br>Cliente: "
                + venda.getNomeCliente() + "<br>");
        if (!venda.getIngressos().isEmpty()) {
            texto.append("<br><b>Ingressos</b><br>");
        }
        for (Ingresso ingresso : venda.getIngressos()) {
            texto.append(ingresso.getSessao().getFilme().getTitulo()).append(" · ")
                    .append(Formato.diaHora(ingresso.getSessao().getDataHora())).append(" · poltrona ")
                    .append(ingresso.getPoltrona()).append(" (").append(ingresso.getTipo()).append(") · ")
                    .append(Formato.moeda(ingresso.getPreco())).append("<br>");
        }
        if (!venda.getItensBomboniere().isEmpty()) {
            texto.append("<br><b>Bomboniere</b><br>");
            for (ItemBomboniere item : venda.getItensBomboniere()) {
                texto.append(item.getQuantidade()).append(" x ").append(item.getProduto().getNome()).append(" · ")
                        .append(Formato.moeda(item.getSubtotal())).append("<br>");
            }
        }
        texto.append("<br><b>Total: ").append(Formato.moeda(venda.getTotal())).append("</b> (")
                .append(venda.getFormaPagamento()).append(")</html>");
        JOptionPane.showMessageDialog(tela, texto.toString(), "Itens da venda", JOptionPane.PLAIN_MESSAGE);
    }

    private void cancelar(Venda venda) {
        boolean confirmado = tela.confirmar("Cancelar venda",
                "Cancelar a venda nº " + venda.getId() + " de " + venda.getNomeCliente() + " ("
                + Formato.moeda(venda.getTotal()) + ")?\nAs poltronas ficam livres de novo e os produtos voltam ao estoque.",
                "Cancelar venda", true);
        if (confirmado && tela.executar(() -> controle.cancelar(venda))) {
            tela.informar("Venda nº " + venda.getId() + " cancelada.");
            tela.atualizarTudo();
        }
    }
}
