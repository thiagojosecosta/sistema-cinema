package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.controle.PessoaControle;
import com.mycompany.cinemasistema.controle.ProdutoControle;
import com.mycompany.cinemasistema.controle.SessaoControle;
import com.mycompany.cinemasistema.controle.VendaControle;
import com.mycompany.cinemasistema.modelo.Cliente;
import com.mycompany.cinemasistema.modelo.Ingresso;
import com.mycompany.cinemasistema.modelo.ItemBomboniere;
import com.mycompany.cinemasistema.modelo.Produto;
import com.mycompany.cinemasistema.modelo.Sessao;
import com.mycompany.cinemasistema.modelo.Venda;
import com.mycompany.cinemasistema.visao.componentes.Formato;
import com.mycompany.cinemasistema.visao.componentes.Painel;
import com.mycompany.cinemasistema.visao.componentes.TabelaPadrao.Coluna;
import com.mycompany.cinemasistema.visao.componentes.Tema;
import java.awt.Component;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JList;
import javax.swing.JOptionPane;

/**
 * A operação principal do cinema (a "operação que liga os cadastros", com data), feita no
 * GUI Builder do NetBeans. A venda é montada em etapas, como no balcão:
 * 1. sessão · 2. poltronas no mapa · 3. cliente pelo CPF (opcional) · 4. bomboniere · 5. pagamento.
 * Dá para vender só ingressos, só bomboniere ou os dois.
 * Todas as regras (poltrona livre, classificação, meia-entrada, estoque...) ficam no VendaControle;
 * a tela só mostra e repassa os pedidos.
 */
public class PainelVenda extends javax.swing.JPanel implements Painel {

    /** Uma linha da lista de itens: um ingresso ou um produto da bomboniere. */
    public record ItemCarrinho(String descricao, String detalhe, BigDecimal valor, Object origem) {
    }

    private final TelaPrincipal tela;
    private final VendaControle vendaControle;
    private final SessaoControle sessaoControle;
    private final PessoaControle pessoaControle;
    private final ProdutoControle produtoControle;
    private Venda venda;
    private Sessao sessaoAtual;

    public PainelVenda(TelaPrincipal tela, VendaControle vendaControle, SessaoControle sessaoControle,
            PessoaControle pessoaControle, ProdutoControle produtoControle) {
        this.tela = tela;
        this.vendaControle = vendaControle;
        this.sessaoControle = sessaoControle;
        this.pessoaControle = pessoaControle;
        this.produtoControle = produtoControle;
        initComponents();
        configurar();
        novaVenda();
    }

    private void configurar() {
        Tema.fonte(rotuloTitulo, "h1");
        Tema.suave(rotuloSubtitulo);
        for (javax.swing.JLabel etapa : new javax.swing.JLabel[]{rotuloSessoes, rotuloPoltronas, rotuloCliente,
            rotuloBomboniere, rotuloPagamento}) {
            Tema.fonte(etapa, "h3");
        }
        Tema.suave(rotuloItens);
        Tema.suave(rotuloLegenda);
        Tema.fonte(rotuloTotal, "h2");
        Tema.destacar(botaoFinalizar);
        rotuloLegenda.setText("Clique numa poltrona livre para escolher e de novo para tirar.  "
                + "Azul: nesta venda  ·  Vermelho: ocupada");

        tabelaSessoes.configurar(List.of(
                Coluna.<Sessao>texto("Filme", 220, s -> s.getFilme().getTitulo()),
                Coluna.<Sessao>texto("Classificação", 100, s -> s.getFilme().getClassificacao().toString()),
                Coluna.<Sessao>texto("Sala", 100, s -> s.getSala().toString()),
                Coluna.<Sessao>texto("Quando", 150, s -> Formato.diaHora(s.getDataHora())),
                Coluna.<Sessao>moeda("Inteira", 80, Sessao::getPreco)),
                Sessao::getId);
        tabelaSessoes.setMensagemVazia("Nenhuma sessão à venda.");
        tabelaSessoes.aoMudarSelecao(this::trocarSessao);

        tabelaItens.configurar(List.of(
                Coluna.<ItemCarrinho>texto("Item", 140, ItemCarrinho::descricao),
                Coluna.<ItemCarrinho>texto("Detalhe", 120, ItemCarrinho::detalhe),
                Coluna.<ItemCarrinho>moeda("Valor", 80, ItemCarrinho::valor)),
                item -> item);
        tabelaItens.setMensagemVazia("Nenhum item ainda.");
        tabelaItens.aoMudarSelecao(() -> botaoRemoverItem.setEnabled(tabelaItens.getSelecionado() != null));
        tabelaItens.aoExcluir(item -> botaoRemoverItem.doClick());

        mapa.aoClicar(this::clicarPoltrona);
        comboTipo.setModel(new DefaultComboBoxModel<>(Ingresso.Tipo.values()));
        comboPagamento.setModel(new DefaultComboBoxModel<>(Venda.FormaPagamento.values()));
        comboProduto.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                    boolean selecionado, boolean foco) {
                super.getListCellRendererComponent(lista, valor, indice, selecionado, foco);
                if (valor instanceof Produto produto) {
                    setText(produto.getNome() + " — " + Formato.moeda(produto.getPreco())
                            + " (" + produto.getEstoque() + " em estoque)");
                }
                return this;
            }
        });
    }

    /** Recarrega as sessões à venda e os produtos, mantendo a venda em andamento. */
    public void atualizar() {
        tabelaSessoes.setDados(sessaoControle.listarAbertas());
        Object produtoEscolhido = comboProduto.getSelectedItem();
        List<Produto> produtos = produtoControle.listar();
        comboProduto.setModel(new DefaultComboBoxModel<>(produtos.toArray(Produto[]::new)));
        if (produtoEscolhido instanceof Produto anterior) {
            produtos.stream().filter(p -> p.getId() == anterior.getId()).findFirst().ifPresent(comboProduto::setSelectedItem);
        }
        sessaoAtual = tabelaSessoes.getSelecionado();
        redesenharMapa();
    }

    /** Usado pelo Início: abre a venda com essa sessão escolhida. */
    public void selecionarSessao(Sessao sessao) {
        tabelaSessoes.selecionar(s -> s.getId() == sessao.getId());
    }

    private void novaVenda() {
        venda = vendaControle.iniciarVenda();
        campoCpf.setText("");
        semCliente();
        comboTipo.setSelectedItem(Ingresso.Tipo.INTEIRA);
        spinnerQuantidade.setValue(1);
        comboPagamento.setSelectedIndex(0);
        atualizarCarrinho();
        redesenharMapa();
    }

    private void trocarSessao() {
        sessaoAtual = tabelaSessoes.getSelecionado();
        redesenharMapa();
    }

    private void redesenharMapa() {
        if (sessaoAtual == null) {
            rotuloPoltronas.setText("2. Poltronas");
            mapa.limpar("Escolha uma sessão na lista acima para ver as poltronas.");
            return;
        }
        rotuloPoltronas.setText("2. Poltronas · " + sessaoAtual.getFilme().getTitulo() + " · "
                + Formato.diaHora(sessaoAtual.getDataHora()));
        Set<String> escolhidas = new HashSet<>();
        for (Ingresso ingresso : venda.getIngressos()) {
            if (ingresso.getSessao().getId() == sessaoAtual.getId()) {
                escolhidas.add(ingresso.getPoltrona());
            }
        }
        try {
            mapa.mostrar(sessaoAtual.getSala(), sessaoControle.poltronasOcupadas(sessaoAtual), escolhidas);
        } catch (RuntimeException e) {
            mapa.limpar("Não foi possível carregar o mapa.");
            tela.mostrarErro(e.getMessage());
        }
    }

    /** Poltrona livre: entra na venda. Poltrona já escolhida: sai da venda. */
    private void clicarPoltrona(String poltrona) {
        Ingresso escolhido = venda.getIngressos().stream()
                .filter(i -> i.getSessao().getId() == sessaoAtual.getId() && i.getPoltrona().equals(poltrona))
                .findFirst().orElse(null);
        if (escolhido != null) {
            vendaControle.removerIngresso(venda, escolhido);
        } else {
            Ingresso.Tipo tipo = (Ingresso.Tipo) comboTipo.getSelectedItem();
            tela.executar(() -> vendaControle.adicionarIngresso(venda, sessaoAtual, poltrona, tipo));
        }
        atualizarCarrinho();
        redesenharMapa();
    }

    private void buscarCliente() {
        String cpf = campoCpf.getDigitos();
        if (cpf.isEmpty()) {
            vendaControle.removerCliente(venda); // CPF apagado: a venda segue sem identificação
            semCliente();
            return;
        }
        tela.executar(() -> {
            Cliente cliente = pessoaControle.buscarClientePorCpf(cpf);
            if (cliente != null) {
                escolherCliente(cliente);
            } else if (tela.confirmar("Cliente não encontrado",
                    "Não há cliente com esse CPF. Cadastrar agora?", "Cadastrar", false)) {
                cadastrarCliente(cpf);
            }
        });
    }

    private void cadastrarCliente(String cpfInicial) {
        DialogoCliente dialogo = new DialogoCliente(tela, null, cpfInicial, c -> pessoaControle.salvar(c, null));
        if (dialogo.exibir()) {
            tela.informar("Cliente “" + dialogo.getResultado().getNome() + "” cadastrado.");
            escolherCliente(dialogo.getResultado());
        }
    }

    private void semCliente() {
        rotuloNomeCliente.setText("Sem CPF: venda sem identificação, só inteira.");
        Tema.suave(rotuloNomeCliente);
    }

    private void escolherCliente(Cliente cliente) {
        vendaControle.definirCliente(venda, cliente);
        campoCpf.setText(cliente.getCpf());
        String texto = cliente.getNome() + " · " + cliente.getIdade() + " anos";
        if (cliente.temDireitoMeia()) {
            texto += " · tem direito a meia";
        }
        rotuloNomeCliente.setText(texto);
        rotuloNomeCliente.putClientProperty(com.formdev.flatlaf.FlatClientProperties.STYLE, "font: bold");
    }

    private void atualizarCarrinho() {
        List<ItemCarrinho> itens = new ArrayList<>();
        for (Ingresso ingresso : venda.getIngressos()) {
            itens.add(new ItemCarrinho(ingresso.getSessao().getFilme().getTitulo(),
                    ingresso.getPoltrona() + " · " + ingresso.getTipo(), ingresso.getPreco(), ingresso));
        }
        for (ItemBomboniere item : venda.getItensBomboniere()) {
            itens.add(new ItemCarrinho(item.getProduto().getNome(), item.getQuantidade() + " x "
                    + Formato.moeda(item.getPrecoUnitario()), item.getSubtotal(), item));
        }
        tabelaItens.setDados(itens);
        rotuloTotal.setText("Total: " + Formato.moeda(venda.calcularTotal()));
        botaoFinalizar.setEnabled(!venda.getIngressos().isEmpty() || !venda.getItensBomboniere().isEmpty());
        botaoRemoverItem.setEnabled(tabelaItens.getSelecionado() != null);
    }

    @Override
    public void acionarPrincipal() {
        botaoLimpar.doClick();
    }

    @Override
    public void focarBusca() {
        tabelaSessoes.requestFocusInWindow();
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        java.awt.GridBagConstraints gridBagConstraints;

        painelCabecalho = new javax.swing.JPanel();
        painelTextos = new javax.swing.JPanel();
        rotuloTitulo = new javax.swing.JLabel();
        rotuloSubtitulo = new javax.swing.JLabel();
        painelBotaoLimpar = new javax.swing.JPanel();
        botaoLimpar = new javax.swing.JButton();
        painelCentro = new javax.swing.JPanel();
        painelSessoes = new javax.swing.JPanel();
        rotuloSessoes = new javax.swing.JLabel();
        rolagemSessoes = new javax.swing.JScrollPane();
        tabelaSessoes = new com.mycompany.cinemasistema.visao.componentes.TabelaPadrao<>();
        painelMapa = new javax.swing.JPanel();
        painelMapaTopo = new javax.swing.JPanel();
        rotuloPoltronas = new javax.swing.JLabel();
        painelTipo = new javax.swing.JPanel();
        rotuloTipo = new javax.swing.JLabel();
        comboTipo = new javax.swing.JComboBox<>();
        rolagemMapa = new javax.swing.JScrollPane();
        mapa = new com.mycompany.cinemasistema.visao.componentes.MapaPoltronas();
        rotuloLegenda = new javax.swing.JLabel();
        painelCarrinho = new javax.swing.JPanel();
        rotuloCliente = new javax.swing.JLabel();
        painelCpf = new javax.swing.JPanel();
        campoCpf = new com.mycompany.cinemasistema.visao.componentes.CampoMascara(com.mycompany.cinemasistema.visao.componentes.CampoMascara.Tipo.CPF);
        botaoBuscarCliente = new javax.swing.JButton();
        rotuloNomeCliente = new javax.swing.JLabel();
        botaoCadastrarCliente = new javax.swing.JButton();
        rotuloBomboniere = new javax.swing.JLabel();
        painelProduto = new javax.swing.JPanel();
        comboProduto = new javax.swing.JComboBox<>();
        painelQuantidade = new javax.swing.JPanel();
        spinnerQuantidade = new javax.swing.JSpinner();
        botaoAdicionarProduto = new javax.swing.JButton();
        rotuloItens = new javax.swing.JLabel();
        rolagemItens = new javax.swing.JScrollPane();
        tabelaItens = new com.mycompany.cinemasistema.visao.componentes.TabelaPadrao<>();
        botaoRemoverItem = new javax.swing.JButton();
        rotuloPagamento = new javax.swing.JLabel();
        comboPagamento = new javax.swing.JComboBox<>();
        rotuloTotal = new javax.swing.JLabel();
        botaoFinalizar = new javax.swing.JButton();

        setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 28, 16, 28));
        setLayout(new java.awt.BorderLayout(20, 16));

        painelCabecalho.setLayout(new java.awt.BorderLayout(16, 0));
        painelTextos.setLayout(new javax.swing.BoxLayout(painelTextos, javax.swing.BoxLayout.Y_AXIS));
        rotuloTitulo.setText("Vender");
        painelTextos.add(rotuloTitulo);

        rotuloSubtitulo.setText("Ingressos, bomboniere ou os dois. O CPF do cliente é opcional.");
        painelTextos.add(rotuloSubtitulo);

        painelCabecalho.add(painelTextos, java.awt.BorderLayout.CENTER);

        painelBotaoLimpar.setLayout(new java.awt.GridBagLayout());
        botaoLimpar.setText("Limpar venda");
        botaoLimpar.setToolTipText("Descartar esta venda e começar outra (Ctrl+N)");
        botaoLimpar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoLimparActionPerformed(evt);
            }
        });
        painelBotaoLimpar.add(botaoLimpar, new java.awt.GridBagConstraints());

        painelCabecalho.add(painelBotaoLimpar, java.awt.BorderLayout.EAST);

        add(painelCabecalho, java.awt.BorderLayout.NORTH);

        painelCentro.setLayout(new java.awt.BorderLayout(0, 16));
        painelSessoes.setPreferredSize(new java.awt.Dimension(0, 200));
        painelSessoes.setLayout(new java.awt.BorderLayout(0, 8));
        rotuloSessoes.setText("1. Sessão");
        painelSessoes.add(rotuloSessoes, java.awt.BorderLayout.NORTH);

        rolagemSessoes.setViewportView(tabelaSessoes);

        painelSessoes.add(rolagemSessoes, java.awt.BorderLayout.CENTER);

        painelCentro.add(painelSessoes, java.awt.BorderLayout.NORTH);

        painelMapa.setLayout(new java.awt.BorderLayout(0, 8));
        painelMapaTopo.setLayout(new java.awt.BorderLayout(12, 0));
        rotuloPoltronas.setText("2. Poltronas");
        painelMapaTopo.add(rotuloPoltronas, java.awt.BorderLayout.CENTER);

        painelTipo.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        rotuloTipo.setText("Ingresso:");
        painelTipo.add(rotuloTipo);

        comboTipo.setToolTipText("Tipo dos próximos ingressos escolhidos no mapa");
        painelTipo.add(comboTipo);

        painelMapaTopo.add(painelTipo, java.awt.BorderLayout.EAST);

        painelMapa.add(painelMapaTopo, java.awt.BorderLayout.NORTH);

        rolagemMapa.setViewportView(mapa);

        painelMapa.add(rolagemMapa, java.awt.BorderLayout.CENTER);

        rotuloLegenda.setText(" ");
        painelMapa.add(rotuloLegenda, java.awt.BorderLayout.SOUTH);

        painelCentro.add(painelMapa, java.awt.BorderLayout.CENTER);

        add(painelCentro, java.awt.BorderLayout.CENTER);

        painelCarrinho.setPreferredSize(new java.awt.Dimension(340, 0));
        painelCarrinho.setLayout(new java.awt.GridBagLayout());
        rotuloCliente.setText("3. Cliente (opcional)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        painelCarrinho.add(rotuloCliente, gridBagConstraints);

        painelCpf.setLayout(new java.awt.BorderLayout(8, 0));
        campoCpf.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                campoCpfActionPerformed(evt);
            }
        });
        painelCpf.add(campoCpf, java.awt.BorderLayout.CENTER);

        botaoBuscarCliente.setText("Buscar");
        botaoBuscarCliente.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoBuscarClienteActionPerformed(evt);
            }
        });
        painelCpf.add(botaoBuscarCliente, java.awt.BorderLayout.EAST);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        painelCarrinho.add(painelCpf, gridBagConstraints);

        rotuloNomeCliente.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        painelCarrinho.add(rotuloNomeCliente, gridBagConstraints);

        botaoCadastrarCliente.setText("Cadastrar cliente");
        botaoCadastrarCliente.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoCadastrarClienteActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.LINE_START;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 16, 0);
        painelCarrinho.add(botaoCadastrarCliente, gridBagConstraints);

        rotuloBomboniere.setText("4. Bomboniere");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        painelCarrinho.add(rotuloBomboniere, gridBagConstraints);

        painelProduto.setLayout(new java.awt.BorderLayout(8, 0));
        painelProduto.add(comboProduto, java.awt.BorderLayout.CENTER);

        painelQuantidade.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        spinnerQuantidade.setModel(new javax.swing.SpinnerNumberModel(1, 1, 20, 1));
        painelQuantidade.add(spinnerQuantidade);

        botaoAdicionarProduto.setText("Adicionar");
        botaoAdicionarProduto.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoAdicionarProdutoActionPerformed(evt);
            }
        });
        painelQuantidade.add(botaoAdicionarProduto);

        painelProduto.add(painelQuantidade, java.awt.BorderLayout.EAST);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 16, 0);
        painelCarrinho.add(painelProduto, gridBagConstraints);

        rotuloItens.setText("Itens da venda");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        painelCarrinho.add(rotuloItens, gridBagConstraints);

        rolagemItens.setViewportView(tabelaItens);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        painelCarrinho.add(rolagemItens, gridBagConstraints);

        botaoRemoverItem.setText("Remover item");
        botaoRemoverItem.setEnabled(false);
        botaoRemoverItem.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoRemoverItemActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 16, 0);
        painelCarrinho.add(botaoRemoverItem, gridBagConstraints);

        rotuloPagamento.setText("5. Pagamento");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        painelCarrinho.add(rotuloPagamento, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 0);
        painelCarrinho.add(comboPagamento, gridBagConstraints);

        rotuloTotal.setText("Total: R$ 0,00");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 0);
        painelCarrinho.add(rotuloTotal, gridBagConstraints);

        botaoFinalizar.setText("Finalizar venda");
        botaoFinalizar.setEnabled(false);
        botaoFinalizar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoFinalizarActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        painelCarrinho.add(botaoFinalizar, gridBagConstraints);

        add(painelCarrinho, java.awt.BorderLayout.EAST);
    }// </editor-fold>//GEN-END:initComponents

    private void botaoLimparActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoLimparActionPerformed
        boolean temItens = !venda.getIngressos().isEmpty() || !venda.getItensBomboniere().isEmpty();
        if (!temItens || tela.confirmar("Limpar venda", "Descartar os itens desta venda?", "Descartar", true)) {
            novaVenda();
        }
    }//GEN-LAST:event_botaoLimparActionPerformed

    private void campoCpfActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_campoCpfActionPerformed
        buscarCliente();
    }//GEN-LAST:event_campoCpfActionPerformed

    private void botaoBuscarClienteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoBuscarClienteActionPerformed
        buscarCliente();
    }//GEN-LAST:event_botaoBuscarClienteActionPerformed

    private void botaoCadastrarClienteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoCadastrarClienteActionPerformed
        cadastrarCliente(campoCpf.getDigitos());
    }//GEN-LAST:event_botaoCadastrarClienteActionPerformed

    private void botaoAdicionarProdutoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoAdicionarProdutoActionPerformed
        Produto produto = (Produto) comboProduto.getSelectedItem();
        int quantidade = (Integer) spinnerQuantidade.getValue();
        if (tela.executar(() -> vendaControle.adicionarItem(venda, produto, quantidade))) {
            spinnerQuantidade.setValue(1);
            atualizarCarrinho();
        }
    }//GEN-LAST:event_botaoAdicionarProdutoActionPerformed

    private void botaoRemoverItemActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoRemoverItemActionPerformed
        ItemCarrinho item = tabelaItens.getSelecionado();
        if (item == null) {
            return;
        }
        if (item.origem() instanceof Ingresso ingresso) {
            vendaControle.removerIngresso(venda, ingresso);
        } else if (item.origem() instanceof ItemBomboniere itemBomboniere) {
            vendaControle.removerItem(venda, itemBomboniere);
        }
        atualizarCarrinho();
        redesenharMapa();
    }//GEN-LAST:event_botaoRemoverItemActionPerformed

    private void botaoFinalizarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoFinalizarActionPerformed
        Venda.FormaPagamento forma = (Venda.FormaPagamento) comboPagamento.getSelectedItem();
        // Sem cliente identificado, o atendente confere o documento para filmes que não são livres.
        List<String> filmes = vendaControle.filmesParaConferirIdade(venda);
        boolean idadeConferida = false;
        if (!filmes.isEmpty()) {
            idadeConferida = tela.confirmar("Conferir a idade",
                    "A venda está sem cliente identificado e tem filme com classificação indicativa:\n"
                    + String.join(", ", filmes) + ".\n\nConferiu o documento do cliente?",
                    "Conferi, finalizar", false);
            if (!idadeConferida) {
                return;
            }
        }
        boolean conferida = idadeConferida;
        if (tela.executar(() -> vendaControle.finalizar(venda, forma, conferida))) {
            int produtos = venda.getItensBomboniere().stream().mapToInt(ItemBomboniere::getQuantidade).sum();
            String resumo = "Venda nº " + venda.getId() + " registrada"
                    + (venda.getCliente() == null ? " sem cliente identificado" : " para " + venda.getNomeCliente()) + ".\n"
                    + Formato.plural(venda.getIngressos().size(), "ingresso", "ingressos") + " · "
                    + Formato.plural(produtos, "item da bomboniere", "itens da bomboniere")
                    + " · total " + Formato.moeda(venda.getTotal()) + " (" + forma + ")";
            tela.informar("Venda nº " + venda.getId() + " finalizada · " + Formato.moeda(venda.getTotal()));
            JOptionPane.showMessageDialog(tela, Formato.html(resumo, 360), "Venda finalizada",
                    JOptionPane.INFORMATION_MESSAGE);
            novaVenda();
            tela.atualizarTudo();
        }
    }//GEN-LAST:event_botaoFinalizarActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel painelCabecalho;
    private javax.swing.JPanel painelTextos;
    private javax.swing.JLabel rotuloTitulo;
    private javax.swing.JLabel rotuloSubtitulo;
    private javax.swing.JPanel painelBotaoLimpar;
    private javax.swing.JButton botaoLimpar;
    private javax.swing.JPanel painelCentro;
    private javax.swing.JPanel painelSessoes;
    private javax.swing.JLabel rotuloSessoes;
    private javax.swing.JScrollPane rolagemSessoes;
    private com.mycompany.cinemasistema.visao.componentes.TabelaPadrao<Sessao> tabelaSessoes;
    private javax.swing.JPanel painelMapa;
    private javax.swing.JPanel painelMapaTopo;
    private javax.swing.JLabel rotuloPoltronas;
    private javax.swing.JPanel painelTipo;
    private javax.swing.JLabel rotuloTipo;
    private javax.swing.JComboBox<Ingresso.Tipo> comboTipo;
    private javax.swing.JScrollPane rolagemMapa;
    private com.mycompany.cinemasistema.visao.componentes.MapaPoltronas mapa;
    private javax.swing.JLabel rotuloLegenda;
    private javax.swing.JPanel painelCarrinho;
    private javax.swing.JLabel rotuloCliente;
    private javax.swing.JPanel painelCpf;
    private com.mycompany.cinemasistema.visao.componentes.CampoMascara campoCpf;
    private javax.swing.JButton botaoBuscarCliente;
    private javax.swing.JLabel rotuloNomeCliente;
    private javax.swing.JButton botaoCadastrarCliente;
    private javax.swing.JLabel rotuloBomboniere;
    private javax.swing.JPanel painelProduto;
    private javax.swing.JComboBox<Produto> comboProduto;
    private javax.swing.JPanel painelQuantidade;
    private javax.swing.JSpinner spinnerQuantidade;
    private javax.swing.JButton botaoAdicionarProduto;
    private javax.swing.JLabel rotuloItens;
    private javax.swing.JScrollPane rolagemItens;
    private com.mycompany.cinemasistema.visao.componentes.TabelaPadrao<ItemCarrinho> tabelaItens;
    private javax.swing.JButton botaoRemoverItem;
    private javax.swing.JLabel rotuloPagamento;
    private javax.swing.JComboBox<Venda.FormaPagamento> comboPagamento;
    private javax.swing.JLabel rotuloTotal;
    private javax.swing.JButton botaoFinalizar;
    // End of variables declaration//GEN-END:variables
}
