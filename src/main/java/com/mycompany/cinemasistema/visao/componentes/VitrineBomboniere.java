package com.mycompany.cinemasistema.visao.componentes;

import com.formdev.flatlaf.FlatClientProperties;
import com.mycompany.cinemasistema.modelo.Produto;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import javax.swing.UIManager;

public class VitrineBomboniere extends JPanel {

    private static final int COLUNAS = 3;

    private final JTabbedPane abas = new JTabbedPane();
    private List<Produto> produtos = List.of();
    private Map<Integer, Integer> quantidades = new HashMap<>();
    private BiConsumer<Produto, Integer> aoAlterar = (produto, delta) -> { };

    public VitrineBomboniere() {
        super(new BorderLayout());
        add(abas, BorderLayout.CENTER);
    }

    public void aoAlterar(BiConsumer<Produto, Integer> acao) {
        aoAlterar = acao;
    }

    public void setProdutos(List<Produto> produtos) {
        this.produtos = produtos;
        montar();
    }

    public void setQuantidades(Map<Integer, Integer> quantidades) {
        this.quantidades = quantidades;
        montar();
    }

    private void montar() {
        int abaEscolhida = Math.max(abas.getSelectedIndex(), 0);
        abas.removeAll();
        abas.addTab("Todos", grade(null));
        for (Produto.Categoria categoria : Produto.Categoria.values()) {
            abas.addTab(categoria.toString(), grade(categoria));
        }
        abas.setSelectedIndex(Math.min(abaEscolhida, abas.getTabCount() - 1));
    }

    private JScrollPane grade(Produto.Categoria categoria) {
        JPanel grade = new JPanel(new GridLayout(0, COLUNAS, 12, 12));
        grade.setBorder(BorderFactory.createEmptyBorder(12, 2, 12, 2));
        for (Produto produto : produtos) {
            if (categoria == null || produto.getCategoria() == categoria) {
                grade.add(new CartaoProduto(produto, quantidades.getOrDefault(produto.getId(), 0)));
            }
        }
        if (grade.getComponentCount() == 0) {
            JLabel vazio = new JLabel("Nenhum produto nesta categoria.");
            Tema.suave(vazio);
            grade.add(vazio);
        }
        JPanel topo = new PainelLarguraDaJanela();
        topo.add(grade, BorderLayout.NORTH);
        JScrollPane rolagem = new JScrollPane(topo);
        rolagem.setBorder(BorderFactory.createEmptyBorder());
        rolagem.getVerticalScrollBar().setUnitIncrement(16);
        return rolagem;
    }

    private static final class PainelLarguraDaJanela extends JPanel implements javax.swing.Scrollable {

        PainelLarguraDaJanela() {
            super(new BorderLayout());
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle area, int orientacao, int direcao) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle area, int orientacao, int direcao) {
            return area.height;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    public static Color corDaCategoria(Produto.Categoria categoria) {
        return switch (categoria) {
            case COMBO -> new Color(0x7C3AED);
            case PIPOCA -> new Color(0xF59E0B);
            case BEBIDA -> new Color(0x0EA5E9);
            case DOCE -> new Color(0xEC4899);
        };
    }

    private final class CartaoProduto extends JPanel {

        private final Color corFaixa;
        private final boolean esgotado;

        CartaoProduto(Produto produto, int naVenda) {
            super(new BorderLayout(0, 10));
            corFaixa = corDaCategoria(produto.getCategoria());
            esgotado = produto.getEstoque() == 0;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(18, 14, 12, 14));

            JLabel categoria = new JLabel(produto.getCategoria().toString().toUpperCase());
            categoria.putClientProperty(FlatClientProperties.STYLE, "font: -2 bold");
            categoria.setForeground(corFaixa);
            JLabel nome = new JLabel(Formato.html(produto.getNome(), 120));
            nome.putClientProperty(FlatClientProperties.STYLE, "font: bold");
            JLabel preco = new JLabel(Formato.moeda(produto.getPreco()));
            Tema.fonte(preco, "h2");
            int restam = produto.getEstoque() - naVenda;
            JLabel estoque = new JLabel(esgotado ? "Esgotado" : "restam " + restam);
            if (esgotado || restam <= 5) {
                estoque.setForeground(Tema.cor(esgotado ? Tema.Tom.PERIGO : Tema.Tom.ALERTA));
            } else {
                Tema.suave(estoque);
            }

            JPanel textos = new JPanel();
            textos.setOpaque(false);
            textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
            textos.add(categoria);
            textos.add(javax.swing.Box.createVerticalStrut(4));
            textos.add(nome);
            textos.add(javax.swing.Box.createVerticalStrut(8));
            textos.add(preco);
            textos.add(estoque);

            JButton menos = botao("−", "Tirar um da venda");
            JButton mais = botao("+", "Pôr mais um na venda");
            menos.setEnabled(naVenda > 0);
            mais.setEnabled(restam > 0);
            menos.addActionListener(e -> aoAlterar.accept(produto, -1));
            mais.addActionListener(e -> aoAlterar.accept(produto, +1));
            if (naVenda > 0) {
                Tema.destacar(mais);
                mais.putClientProperty(FlatClientProperties.STYLE, mais.getClientProperty(FlatClientProperties.STYLE)
                        + "; font: +4 bold; margin: 2,12,2,12");
            }
            JLabel quantidade = new JLabel(String.valueOf(naVenda), SwingConstants.CENTER);
            quantidade.putClientProperty(FlatClientProperties.STYLE, "font: +3 bold");
            quantidade.setPreferredSize(new Dimension(32, quantidade.getPreferredSize().height));
            JPanel controles = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
            controles.setOpaque(false);
            controles.add(menos);
            controles.add(quantidade);
            controles.add(mais);

            add(textos, BorderLayout.CENTER);
            add(controles, BorderLayout.SOUTH);
            setToolTipText(produto.getNome() + " · " + Formato.moeda(produto.getPreco()));
            if (esgotado) {
                for (java.awt.Component c : new java.awt.Component[]{categoria, nome, preco}) {
                    c.setForeground(UIManager.getColor("Label.disabledForeground"));
                }
            }
        }

        private JButton botao(String texto, String dica) {
            JButton botao = new JButton(texto);
            botao.setToolTipText(dica);
            botao.setFocusable(false);
            botao.putClientProperty(FlatClientProperties.STYLE, "font: +4 bold; margin: 2,12,2,12");
            return botao;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth() - 1;
            int h = getHeight() - 1;
            g2.setColor(UIManager.getColor("Table.background"));
            g2.fillRoundRect(0, 0, w, h, 16, 16);
            java.awt.Shape recorte = g2.getClip();
            g2.clipRect(0, 0, getWidth(), 6);
            g2.setColor(esgotado ? UIManager.getColor("Component.borderColor") : corFaixa);
            g2.fillRoundRect(0, 0, w, h, 16, 16);
            g2.setClip(recorte);
            g2.setColor(UIManager.getColor("Component.borderColor"));
            g2.drawRoundRect(0, 0, w, h, 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
