package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.modelo.Ingresso;
import com.mycompany.cinemasistema.modelo.ItemBomboniere;
import com.mycompany.cinemasistema.modelo.Sessao;
import com.mycompany.cinemasistema.modelo.Venda;
import com.mycompany.cinemasistema.visao.componentes.Formato;
import com.mycompany.cinemasistema.visao.componentes.Tema;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.print.PrinterException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;

/**
 * Comprovante da venda no formato de cupom de cinema: um bloco por ingresso (filme, sala,
 * dia e hora, poltrona), a bomboniere, o total e a forma de pagamento. Abre ao finalizar a
 * venda e na tela Vendas (para reimprimir). "Imprimir" usa a janela de impressão do sistema,
 * que também permite gerar um PDF.
 */
public class DialogoComprovante extends JDialog {

    /** Largura do cupom, em caracteres (como numa impressora de cupom). */
    private static final int LARGURA = 38;

    private final JTextArea cupom = new JTextArea();
    private final TelaPrincipal tela;

    /** @param titulo frase no topo da janela, ex.: "Venda nº 128 finalizada · R$ 132,00" */
    public DialogoComprovante(TelaPrincipal tela, Venda venda, String titulo) {
        super(tela, "Comprovante · venda nº " + venda.getId(), true);
        this.tela = tela;

        JLabel rotulo = new JLabel(titulo);
        Tema.fonte(rotulo, "h3");

        cupom.setText(montarTexto(venda));
        cupom.setEditable(false);
        cupom.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        // Papel branco e letra preta nos dois temas, como o cupom impresso.
        cupom.setBackground(Color.WHITE);
        cupom.setForeground(Color.BLACK);
        cupom.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        cupom.setFocusable(false); // só leitura: sem cursor piscando no papel
        cupom.getCaret().setVisible(false);
        // O papel ocupa a janela toda e o cupom fica centralizado nele (no alto, no meio da largura).
        JPanel papel = new JPanel(new java.awt.GridBagLayout());
        papel.setBackground(Color.WHITE);
        java.awt.GridBagConstraints centro = new java.awt.GridBagConstraints();
        centro.anchor = java.awt.GridBagConstraints.NORTH;
        centro.weightx = 1;
        centro.weighty = 1;
        papel.add(cupom, centro);
        JScrollPane rolagem = new JScrollPane(papel);
        rolagem.getVerticalScrollBar().setUnitIncrement(16);

        JButton fechar = new JButton("Fechar");
        fechar.setToolTipText("Fechar (Enter ou Esc)");
        fechar.addActionListener(e -> dispose());
        JButton imprimir = new JButton("Imprimir");
        imprimir.setToolTipText("Imprimir o comprovante ou salvar em PDF (Ctrl+P)");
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

        // Enter e Esc fecham: o caixa segue para a próxima venda. Ctrl+P imprime.
        for (int tecla : new int[]{KeyEvent.VK_ESCAPE, KeyEvent.VK_ENTER}) {
            getRootPane().registerKeyboardAction(e -> dispose(),
                    KeyStroke.getKeyStroke(tecla, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        }
        getRootPane().registerKeyboardAction(e -> imprimir(),
                KeyStroke.getKeyStroke(KeyEvent.VK_P, InputEvent.CTRL_DOWN_MASK), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(440, 640);
        setLocationRelativeTo(tela);
    }

    private void imprimir() {
        try {
            if (cupom.print()) { // abre a janela de impressão do sistema
                tela.informar("Comprovante enviado para impressão.");
            }
        } catch (PrinterException e) {
            tela.mostrarErro("Não foi possível imprimir: " + e.getMessage());
        }
    }

    /** O texto do cupom, linha a linha. */
    public static String montarTexto(Venda venda) {
        StringBuilder t = new StringBuilder();
        centro(t, "CINEMA");
        centro(t, "Bilheteria e bomboniere");
        linha(t, '=');
        par(t, "Venda nº " + venda.getId(), Formato.dataHora(venda.getDataHora()));
        t.append("Atendente: ").append(venda.getFuncionario().getNome()).append('\n');
        t.append("Cliente: ").append(venda.getNomeCliente()).append('\n');
        if (venda.isCancelada()) {
            t.append('\n');
            centro(t, "*** VENDA CANCELADA ***");
        }

        for (Ingresso ingresso : venda.getIngressos()) {
            Sessao sessao = ingresso.getSessao();
            linha(t, '-');
            par(t, "INGRESSO", sessao.getFilme().getClassificacao().toString());
            t.append(sessao.getFilme().getTitulo().toUpperCase()).append('\n');
            par(t, sessao.getSala().toString(), Formato.diaHora(sessao.getDataHora()));
            par(t, "POLTRONA " + ingresso.getPoltrona() + " · " + ingresso.getTipo(), Formato.moeda(ingresso.getPreco()));
        }

        if (!venda.getItensBomboniere().isEmpty()) {
            linha(t, '-');
            t.append("BOMBONIERE\n");
            for (ItemBomboniere item : venda.getItensBomboniere()) {
                par(t, item.getQuantidade() + " x " + item.getProduto().getNome(), Formato.moeda(item.getSubtotal()));
            }
        }

        linha(t, '=');
        par(t, "TOTAL", Formato.moeda(venda.getTotal()));
        par(t, "Pagamento", String.valueOf(venda.getFormaPagamento()));
        linha(t, '=');
        if (!venda.getIngressos().isEmpty()) {
            centro(t, "Chegue 15 minutos antes da sessão.");
            centro(t, "Apresente este comprovante na entrada.");
        }
        centro(t, "Bom filme!");
        return t.toString();
    }

    /** Texto à esquerda e à direita na mesma linha; se não couber, a direita desce para a linha de baixo. */
    private static void par(StringBuilder t, String esquerda, String direita) {
        int espaco = LARGURA - esquerda.length() - direita.length();
        if (espaco >= 1) {
            t.append(esquerda).append(" ".repeat(espaco)).append(direita).append('\n');
        } else {
            t.append(esquerda).append('\n');
            t.append(" ".repeat(Math.max(0, LARGURA - direita.length()))).append(direita).append('\n');
        }
    }

    private static void centro(StringBuilder t, String texto) {
        int margem = Math.max(0, (LARGURA - texto.length()) / 2);
        t.append(" ".repeat(margem)).append(texto).append('\n');
    }

    private static void linha(StringBuilder t, char caractere) {
        t.append(String.valueOf(caractere).repeat(LARGURA)).append('\n');
    }
}
