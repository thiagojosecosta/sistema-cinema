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
import java.awt.CardLayout;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;

/**
 * A operação principal do cinema (a "operação que liga os cadastros", com data), feita no
 * GUI Builder do NetBeans. A venda é feita por etapas, uma por vez na tela, como no balcão:
 * 1. sessão · 2. poltronas no mapa · 3. cliente pelo CPF (opcional) · 4. bomboniere · 5. pagamento.
 * Dá para vender só ingressos, só bomboniere ou os dois; o resumo da venda fica sempre à direita.
 * Atalhos (só com esta tela aberta): F1 a F4 escolhem o pagamento, Ctrl+Enter finaliza,
 * Alt+← e Alt+→ trocam de etapa. Tudo também funciona com o mouse.
 * Todas as regras (poltrona livre, classificação, meia-entrada, estoque...) ficam no VendaControle;
 * a tela só mostra e repassa os pedidos.
 */
public class PainelVenda extends javax.swing.JPanel implements Painel {

    /** Uma linha da lista de itens: um ingresso ou um produto da bomboniere. */
    public record ItemCarrinho(String descricao, String detalhe, BigDecimal valor, Object origem) {
    }

    private static final String[] ETAPAS = {"Sessão", "Poltronas", "Cliente", "Bomboniere", "Pagamento"};
    private static final String[] CARTOES = {"sessao", "poltronas", "cliente", "bomboniere", "pagamento"};
    private static final int SESSAO = 0, POLTRONAS = 1, CLIENTE = 2, BOMBONIERE = 3, PAGAMENTO = 4;

    private final TelaPrincipal tela;
    private final VendaControle vendaControle;
    private final SessaoControle sessaoControle;
    private final PessoaControle pessoaControle;
    private final ProdutoControle produtoControle;
    private final Map<JToggleButton, Venda.FormaPagamento> formas = new HashMap<>();
    private Venda venda;
    private Sessao sessaoAtual;
    private int etapa;
    /** Filmes para os quais o atendente marcou que conferiu o documento (venda sem CPF). */
    private final List<String> conferidosPara = new ArrayList<>();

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
        for (javax.swing.JLabel titulo : new javax.swing.JLabel[]{rotuloSessoes, rotuloPoltronas, rotuloCliente,
            rotuloBomboniere, rotuloPagamento, rotuloResumo}) {
            Tema.fonte(titulo, "h3");
        }
        for (javax.swing.JComponent suave : new javax.swing.JComponent[]{rotuloLegenda, rotuloDicaCliente,
            rotuloDicaPagamento, rotuloPagamentoResumo}) {
            Tema.suave(suave);
        }
        Tema.fonte(rotuloTotal, "h2");
        Tema.destacar(botaoFinalizar);
        Tema.destacar(botaoProximo);
        rotuloLegenda.setText("Clique numa poltrona livre para escolher e de novo para tirar.  "
                + "Azul: nesta venda  ·  Vermelho: ocupada");
        rotuloDicaCliente.setText(Formato.html(rotuloDicaCliente.getText(), 420));
        rotuloAvisoIdade.putClientProperty(com.formdev.flatlaf.FlatClientProperties.STYLE, "font: bold");
        caixaDocumentoConferido.addActionListener(e -> marcarDocumento());

        barraEtapas.setEtapas(ETAPAS);
        barraEtapas.aoClicar(this::irPara);

        tabelaSessoes.configurar(List.of(
                Coluna.<Sessao>texto("Filme", 200, s -> s.getFilme().getTitulo()),
                Coluna.<Sessao>texto("Classificação", 100, s -> s.getFilme().getClassificacao().toString()),
                Coluna.<Sessao>texto("Sala", 100, s -> s.getSala().toString()),
                Coluna.<Sessao>texto("Quando", 140, s -> Formato.diaHora(s.getDataHora())),
                Coluna.<Sessao>moeda("Inteira", 80, Sessao::getPreco)),
                Sessao::getId);
        tabelaSessoes.setMensagemVazia("Nenhuma sessão à venda.");
        tabelaSessoes.aoMudarSelecao(this::trocarSessao);
        tabelaSessoes.aoAbrir(sessao -> irPara(POLTRONAS)); // duplo clique ou Enter na sessão

        tabelaItens.configurar(List.of(
                Coluna.<ItemCarrinho>texto("Item", 140, ItemCarrinho::descricao),
                Coluna.<ItemCarrinho>texto("Detalhe", 100, ItemCarrinho::detalhe),
                Coluna.<ItemCarrinho>moeda("Valor", 80, ItemCarrinho::valor)),
                item -> item);
        tabelaItens.setMensagemVazia("Nenhum item ainda.");
        tabelaItens.aoMudarSelecao(() -> botaoRemoverItem.setEnabled(tabelaItens.getSelecionado() != null));
        tabelaItens.aoExcluir(item -> botaoRemoverItem.doClick());

        mapa.aoClicar(this::clicarPoltrona);
        comboTipo.setModel(new DefaultComboBoxModel<>(Ingresso.Tipo.values()));
        vitrine.aoAlterar(this::alterarProduto);

        formas.put(botaoDinheiro, Venda.FormaPagamento.DINHEIRO);
        formas.put(botaoPix, Venda.FormaPagamento.PIX);
        formas.put(botaoDebito, Venda.FormaPagamento.CARTAO_DEBITO);
        formas.put(botaoCredito, Venda.FormaPagamento.CARTAO_CREDITO);
        for (JToggleButton botao : formas.keySet()) {
            Tema.destacarQuandoLigado(botao, "font: +3; margin: 22,12,22,12");
            botao.addItemListener(e -> atualizarCarrinho());
        }
    }

    // ---------- Etapas ----------

    private void irPara(int destino) {
        if (destino == POLTRONAS && sessaoAtual == null) {
            tela.mostrarErro("Escolha uma sessão primeiro (ou use “Só bomboniere”).");
            destino = SESSAO;
        }
        etapa = destino;
        ((CardLayout) painelEtapas.getLayout()).show(painelEtapas, CARTOES[etapa]);
        barraEtapas.setAtual(etapa);
        botaoVoltar.setVisible(etapa > SESSAO);
        botaoProximo.setVisible(etapa < PAGAMENTO);
        if (etapa < PAGAMENTO) {
            botaoProximo.setText("Próximo: " + ETAPAS[etapa + 1] + " ›");
        }
        SwingUtilities.invokeLater(this::focarEtapa);
    }

    private void focarEtapa() {
        switch (etapa) {
            case SESSAO -> tabelaSessoes.requestFocusInWindow();
            case CLIENTE -> campoCpf.requestFocusInWindow();
            case PAGAMENTO -> formaEscolhidaBotao().requestFocusInWindow();
            default -> botaoProximo.requestFocusInWindow();
        }
    }

    private void avancar() {
        if (etapa < PAGAMENTO) {
            irPara(etapa + 1);
        }
    }

    private void voltar() {
        if (etapa > SESSAO) {
            irPara(etapa - 1);
        }
    }

    /** Pinta de verde na barra as etapas que já têm o que precisam. */
    private void atualizarBarra() {
        boolean clienteOk = venda.getCliente() != null || (precisaConferirDocumento() && documentoConferido());
        barraEtapas.setConcluidas(sessaoAtual != null, !venda.getIngressos().isEmpty(), clienteOk,
                !venda.getItensBomboniere().isEmpty(), false);
    }

    // ---------- Dados ----------

    /** Recarrega as sessões à venda e os produtos, mantendo a venda em andamento. */
    public void atualizar() {
        tabelaSessoes.setDados(sessaoControle.listarAbertas());
        vitrine.setProdutos(produtoControle.listar());
        sessaoAtual = tabelaSessoes.getSelecionado();
        redesenharMapa();
        atualizarCarrinho();
    }

    /** Usado pelo Início: abre a venda com essa sessão escolhida, já no mapa de poltronas. */
    public void selecionarSessao(Sessao sessao) {
        tabelaSessoes.selecionar(s -> s.getId() == sessao.getId());
        sessaoAtual = tabelaSessoes.getSelecionado();
        redesenharMapa();
        irPara(sessaoAtual == null ? SESSAO : POLTRONAS);
    }

    private void novaVenda() {
        venda = vendaControle.iniciarVenda();
        campoCpf.setText("");
        semCliente();
        comboTipo.setSelectedItem(Ingresso.Tipo.INTEIRA);
        conferidosPara.clear();
        caixaDocumentoConferido.setSelected(false);
        botaoDinheiro.setSelected(true);
        atualizarCarrinho();
        redesenharMapa();
        irPara(SESSAO);
    }

    private void trocarSessao() {
        sessaoAtual = tabelaSessoes.getSelecionado();
        redesenharMapa();
        atualizarBarra();
    }

    private void redesenharMapa() {
        if (sessaoAtual == null) {
            rotuloPoltronas.setText("2. Poltronas");
            mapa.limpar("Escolha uma sessão na etapa 1 para ver as poltronas.");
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

    // ---------- Cliente ----------

    private void buscarCliente() {
        String cpf = campoCpf.getDigitos();
        if (cpf.isEmpty()) {
            vendaControle.removerCliente(venda); // CPF apagado: a venda segue sem identificação
            semCliente();
            atualizarCarrinho();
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
        atualizarCarrinho();
    }

    // ---------- Conferência do documento (venda sem CPF) ----------

    private boolean precisaConferirDocumento() {
        return !vendaControle.filmesParaConferirIdade(venda).isEmpty();
    }

    /** A marcação vale só para os filmes que estavam na venda quando foi feita. */
    private boolean documentoConferido() {
        return caixaDocumentoConferido.isSelected()
                && conferidosPara.containsAll(vendaControle.filmesParaConferirIdade(venda));
    }

    private void marcarDocumento() {
        conferidosPara.clear();
        if (caixaDocumentoConferido.isSelected()) {
            conferidosPara.addAll(vendaControle.filmesParaConferirIdade(venda));
        }
        atualizarCarrinho();
    }

    /**
     * Mostra o aviso na etapa Cliente quando a venda está sem CPF e tem filme que não é livre.
     * Se entrou filme novo depois da marcação (ou o cliente foi identificado), a marcação se desfaz.
     */
    private void atualizarAvisoIdade() {
        List<String> filmes = vendaControle.filmesParaConferirIdade(venda);
        painelAvisoIdade.setVisible(!filmes.isEmpty());
        if (!conferidosPara.containsAll(filmes) || filmes.isEmpty()) {
            conferidosPara.clear();
            caixaDocumentoConferido.setSelected(false);
        }
        if (!filmes.isEmpty()) {
            caixaDocumentoConferido.setText(Formato.html(
                    "Conferi o documento: o cliente pode assistir a " + String.join(", ", filmes), 460));
        }
        estiloAviso(false);
    }

    /** Faixa amarela; verde depois de conferido; vermelha quando o atendente tenta seguir sem conferir. */
    private void estiloAviso(boolean alerta) {
        boolean ok = !alerta && documentoConferido();
        java.awt.Color cor = Tema.cor(alerta ? Tema.Tom.PERIGO : ok ? Tema.Tom.SUCESSO : Tema.Tom.ALERTA);
        painelAvisoIdade.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createMatteBorder(0, 4, 0, 0, cor),
                javax.swing.BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        rotuloAvisoIdade.setForeground(cor);
        rotuloAvisoIdade.setText(Formato.html(ok ? "Documento conferido: a venda pode seguir sem CPF."
                : (alerta ? "Confira o documento antes de seguir: " : "Atenção: ")
                + "sem CPF, o sistema não sabe a idade do cliente. Peça um documento.", 460));
    }

    /** Sem CPF e sem conferir o documento: leva para a etapa Cliente com o aviso em vermelho. */
    private boolean exigirDocumento() {
        if (precisaConferirDocumento() && !documentoConferido()) {
            irPara(CLIENTE);
            estiloAviso(true);
            tela.mostrarErro("Confira o documento do cliente (ou informe o CPF) antes de seguir.");
            return false;
        }
        return true;
    }

    // ---------- Bomboniere ----------

    /** + ou − num cartão da vitrine. */
    private void alterarProduto(Produto produto, int delta) {
        if (delta > 0) {
            tela.executar(() -> vendaControle.adicionarItem(venda, produto, 1));
        } else {
            vendaControle.diminuirItem(venda, produto);
        }
        atualizarCarrinho();
    }

    // ---------- Pagamento ----------

    private Venda.FormaPagamento formaEscolhida() {
        return formas.get(formaEscolhidaBotao());
    }

    private JToggleButton formaEscolhidaBotao() {
        for (JToggleButton botao : formas.keySet()) {
            if (botao.isSelected()) {
                return botao;
            }
        }
        return botaoDinheiro;
    }

    // ---------- Resumo (sempre à direita) ----------

    private void atualizarCarrinho() {
        List<ItemCarrinho> itens = new ArrayList<>();
        Map<Integer, Integer> naVenda = new HashMap<>();
        for (Ingresso ingresso : venda.getIngressos()) {
            itens.add(new ItemCarrinho(ingresso.getSessao().getFilme().getTitulo(),
                    ingresso.getPoltrona() + " · " + ingresso.getTipo(), ingresso.getPreco(), ingresso));
        }
        for (ItemBomboniere item : venda.getItensBomboniere()) {
            itens.add(new ItemCarrinho(item.getProduto().getNome(), item.getQuantidade() + " x "
                    + Formato.moeda(item.getPrecoUnitario()), item.getSubtotal(), item));
            naVenda.put(item.getProduto().getId(), item.getQuantidade());
        }
        tabelaItens.setDados(itens);
        vitrine.setQuantidades(naVenda);
        rotuloClienteResumo.setText("Cliente: " + (venda.getCliente() == null ? "não identificado" : venda.getNomeCliente()));
        rotuloPagamentoResumo.setText("Pagamento: " + formaEscolhida() + "  (F1 a F4 para trocar)");
        rotuloTotal.setText("Total: " + Formato.moeda(venda.calcularTotal()));
        botaoFinalizar.setEnabled(temItens());
        botaoRemoverItem.setEnabled(tabelaItens.getSelecionado() != null);
        atualizarAvisoIdade();
        atualizarBarra();
    }

    private boolean temItens() {
        return !venda.getIngressos().isEmpty() || !venda.getItensBomboniere().isEmpty();
    }

    // ---------- Atalhos de teclado ----------

    /**
     * F1 a F4, Ctrl+Enter e Alt+←/→. Ficam num KeyEventDispatcher (como o F5 da TelaPrincipal) para
     * funcionar com o foco em qualquer componente, inclusive na tabela; só valem com esta tela à mostra.
     */
    private final KeyEventDispatcher atalhos = this::tratarAtalho;

    private boolean tratarAtalho(KeyEvent evento) {
        if (evento.getID() != KeyEvent.KEY_PRESSED || !isShowing()) {
            return false;
        }
        Window janela = SwingUtilities.getWindowAncestor(this);
        if (janela == null || !janela.isActive()) {
            return false; // um diálogo aberto por cima (ex.: confirmação) fica com as teclas
        }
        int tecla = evento.getKeyCode();
        boolean ctrl = (evento.getModifiersEx() & InputEvent.CTRL_DOWN_MASK) != 0;
        boolean alt = (evento.getModifiersEx() & InputEvent.ALT_DOWN_MASK) != 0;
        JToggleButton forma = switch (tecla) {
            case KeyEvent.VK_F1 -> botaoDinheiro;
            case KeyEvent.VK_F2 -> botaoPix;
            case KeyEvent.VK_F3 -> botaoDebito;
            case KeyEvent.VK_F4 -> botaoCredito;
            default -> null;
        };
        if (forma != null && !ctrl && !alt) {
            forma.setSelected(true);
            tela.informar("Pagamento: " + formas.get(forma));
            return true;
        }
        if (ctrl && tecla == KeyEvent.VK_ENTER) {
            if (botaoFinalizar.isEnabled()) {
                botaoFinalizar.doClick();
            }
            return true;
        }
        if (alt && tecla == KeyEvent.VK_RIGHT) {
            avancar();
            return true;
        }
        if (alt && tecla == KeyEvent.VK_LEFT) {
            voltar();
            return true;
        }
        return false;
    }

    @Override
    public void addNotify() {
        super.addNotify();
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(atalhos);
    }

    @Override
    public void removeNotify() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(atalhos);
        super.removeNotify();
    }

    @Override
    public void acionarPrincipal() {
        botaoLimpar.doClick();
    }

    @Override
    public void focarBusca() {
        irPara(SESSAO);
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        java.awt.GridBagConstraints gridBagConstraints;

        grupoPagamento = new javax.swing.ButtonGroup();
        painelCabecalho = new javax.swing.JPanel();
        painelTextos = new javax.swing.JPanel();
        rotuloTitulo = new javax.swing.JLabel();
        rotuloSubtitulo = new javax.swing.JLabel();
        painelBotaoLimpar = new javax.swing.JPanel();
        botaoLimpar = new javax.swing.JButton();
        barraEtapas = new com.mycompany.cinemasistema.visao.componentes.BarraEtapas();
        painelPrincipal = new javax.swing.JPanel();
        painelEtapas = new javax.swing.JPanel();
        etapaSessao = new javax.swing.JPanel();
        painelSessaoTopo = new javax.swing.JPanel();
        rotuloSessoes = new javax.swing.JLabel();
        botaoSoBomboniere = new javax.swing.JButton();
        rolagemSessoes = new javax.swing.JScrollPane();
        tabelaSessoes = new com.mycompany.cinemasistema.visao.componentes.TabelaPadrao<>();
        etapaPoltronas = new javax.swing.JPanel();
        painelMapaTopo = new javax.swing.JPanel();
        rotuloPoltronas = new javax.swing.JLabel();
        painelTipo = new javax.swing.JPanel();
        rotuloTipo = new javax.swing.JLabel();
        comboTipo = new javax.swing.JComboBox<>();
        rolagemMapa = new javax.swing.JScrollPane();
        mapa = new com.mycompany.cinemasistema.visao.componentes.MapaPoltronas();
        rotuloLegenda = new javax.swing.JLabel();
        etapaCliente = new javax.swing.JPanel();
        rotuloCliente = new javax.swing.JLabel();
        painelCliente = new javax.swing.JPanel();
        rotuloCpf = new javax.swing.JLabel();
        painelCpf = new javax.swing.JPanel();
        campoCpf = new com.mycompany.cinemasistema.visao.componentes.CampoMascara(com.mycompany.cinemasistema.visao.componentes.CampoMascara.Tipo.CPF);
        botaoBuscarCliente = new javax.swing.JButton();
        rotuloNomeCliente = new javax.swing.JLabel();
        painelBotoesCliente = new javax.swing.JPanel();
        botaoCadastrarCliente = new javax.swing.JButton();
        botaoSemCpf = new javax.swing.JButton();
        painelAvisoIdade = new javax.swing.JPanel();
        rotuloAvisoIdade = new javax.swing.JLabel();
        caixaDocumentoConferido = new javax.swing.JCheckBox();
        rotuloDicaCliente = new javax.swing.JLabel();
        etapaBomboniere = new javax.swing.JPanel();
        rotuloBomboniere = new javax.swing.JLabel();
        vitrine = new com.mycompany.cinemasistema.visao.componentes.VitrineBomboniere();
        etapaPagamento = new javax.swing.JPanel();
        rotuloPagamento = new javax.swing.JLabel();
        painelPagamento = new javax.swing.JPanel();
        rotuloFormas = new javax.swing.JLabel();
        painelFormas = new javax.swing.JPanel();
        botaoDinheiro = new javax.swing.JToggleButton();
        botaoPix = new javax.swing.JToggleButton();
        botaoDebito = new javax.swing.JToggleButton();
        botaoCredito = new javax.swing.JToggleButton();
        rotuloDicaPagamento = new javax.swing.JLabel();
        painelNavegacao = new javax.swing.JPanel();
        botaoVoltar = new javax.swing.JButton();
        botaoProximo = new javax.swing.JButton();
        painelResumo = new javax.swing.JPanel();
        rotuloResumo = new javax.swing.JLabel();
        rotuloClienteResumo = new javax.swing.JLabel();
        rolagemItens = new javax.swing.JScrollPane();
        tabelaItens = new com.mycompany.cinemasistema.visao.componentes.TabelaPadrao<>();
        botaoRemoverItem = new javax.swing.JButton();
        rotuloPagamentoResumo = new javax.swing.JLabel();
        rotuloTotal = new javax.swing.JLabel();
        botaoFinalizar = new javax.swing.JButton();

        setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 28, 16, 28));
        setLayout(new java.awt.BorderLayout(20, 16));

        painelCabecalho.setLayout(new java.awt.BorderLayout(16, 14));
        painelTextos.setLayout(new javax.swing.BoxLayout(painelTextos, javax.swing.BoxLayout.Y_AXIS));
        rotuloTitulo.setText("Vender");
        painelTextos.add(rotuloTitulo);

        rotuloSubtitulo.setText("Siga as etapas e pule as que não precisar. F1 a F4 escolhem o pagamento; Ctrl+Enter finaliza.");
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
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = -1;
        gridBagConstraints.gridy = -1;
        painelBotaoLimpar.add(botaoLimpar, gridBagConstraints);

        painelCabecalho.add(painelBotaoLimpar, java.awt.BorderLayout.EAST);

        painelCabecalho.add(barraEtapas, java.awt.BorderLayout.SOUTH);

        add(painelCabecalho, java.awt.BorderLayout.NORTH);

        painelPrincipal.setLayout(new java.awt.BorderLayout(0, 16));
        painelEtapas.setLayout(new java.awt.CardLayout());
        etapaSessao.setLayout(new java.awt.BorderLayout(0, 8));
        painelSessaoTopo.setLayout(new java.awt.BorderLayout(12, 0));
        rotuloSessoes.setText("1. Escolha a sessão");
        painelSessaoTopo.add(rotuloSessoes, java.awt.BorderLayout.CENTER);

        botaoSoBomboniere.setText("Só bomboniere");
        botaoSoBomboniere.setToolTipText("Vender só a bomboniere, sem ingresso");
        botaoSoBomboniere.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoSoBomboniereActionPerformed(evt);
            }
        });
        painelSessaoTopo.add(botaoSoBomboniere, java.awt.BorderLayout.EAST);

        etapaSessao.add(painelSessaoTopo, java.awt.BorderLayout.NORTH);

        rolagemSessoes.setViewportView(tabelaSessoes);

        etapaSessao.add(rolagemSessoes, java.awt.BorderLayout.CENTER);

        painelEtapas.add(etapaSessao, "sessao");

        etapaPoltronas.setLayout(new java.awt.BorderLayout(0, 8));
        painelMapaTopo.setLayout(new java.awt.BorderLayout(12, 0));
        rotuloPoltronas.setText("2. Poltronas");
        painelMapaTopo.add(rotuloPoltronas, java.awt.BorderLayout.CENTER);

        painelTipo.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        rotuloTipo.setText("Ingresso:");
        painelTipo.add(rotuloTipo);

        comboTipo.setToolTipText("Tipo dos próximos ingressos escolhidos no mapa");
        painelTipo.add(comboTipo);

        painelMapaTopo.add(painelTipo, java.awt.BorderLayout.EAST);

        etapaPoltronas.add(painelMapaTopo, java.awt.BorderLayout.NORTH);

        rolagemMapa.setViewportView(mapa);

        etapaPoltronas.add(rolagemMapa, java.awt.BorderLayout.CENTER);

        rotuloLegenda.setText(" ");
        etapaPoltronas.add(rotuloLegenda, java.awt.BorderLayout.SOUTH);

        painelEtapas.add(etapaPoltronas, "poltronas");

        etapaCliente.setLayout(new java.awt.BorderLayout(0, 12));
        rotuloCliente.setText("3. Cliente (opcional)");
        etapaCliente.add(rotuloCliente, java.awt.BorderLayout.NORTH);

        painelCliente.setLayout(new java.awt.GridBagLayout());
        rotuloCpf.setText("CPF do cliente");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        painelCliente.add(rotuloCpf, gridBagConstraints);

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
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        painelCliente.add(painelCpf, gridBagConstraints);

        rotuloNomeCliente.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 16, 0);
        painelCliente.add(rotuloNomeCliente, gridBagConstraints);

        painelBotoesCliente.setLayout(new java.awt.GridBagLayout());
        botaoCadastrarCliente.setText("Cadastrar cliente");
        botaoCadastrarCliente.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoCadastrarClienteActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        painelBotoesCliente.add(botaoCadastrarCliente, gridBagConstraints);

        botaoSemCpf.setText("Continuar sem CPF");
        botaoSemCpf.setToolTipText("Seguir para a bomboniere sem identificar o cliente");
        botaoSemCpf.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoSemCpfActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 8, 0, 0);
        painelBotoesCliente.add(botaoSemCpf, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        painelCliente.add(painelBotoesCliente, gridBagConstraints);

        painelAvisoIdade.setLayout(new java.awt.BorderLayout(0, 6));
        rotuloAvisoIdade.setText("Sem CPF, o sistema não sabe a idade do cliente. Peça um documento.");
        painelAvisoIdade.add(rotuloAvisoIdade, java.awt.BorderLayout.NORTH);

        caixaDocumentoConferido.setText("Conferi o documento");
        painelAvisoIdade.add(caixaDocumentoConferido, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(20, 0, 0, 0);
        painelCliente.add(painelAvisoIdade, gridBagConstraints);

        rotuloDicaCliente.setText("Com o CPF, o sistema confere a idade para a classificação do filme e o direito à meia-entrada.");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.NORTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(20, 0, 0, 0);
        painelCliente.add(rotuloDicaCliente, gridBagConstraints);

        etapaCliente.add(painelCliente, java.awt.BorderLayout.CENTER);

        painelEtapas.add(etapaCliente, "cliente");

        etapaBomboniere.setLayout(new java.awt.BorderLayout(0, 8));
        rotuloBomboniere.setText("4. Bomboniere");
        etapaBomboniere.add(rotuloBomboniere, java.awt.BorderLayout.NORTH);

        etapaBomboniere.add(vitrine, java.awt.BorderLayout.CENTER);

        painelEtapas.add(etapaBomboniere, "bomboniere");

        etapaPagamento.setLayout(new java.awt.BorderLayout(0, 12));
        rotuloPagamento.setText("5. Pagamento");
        etapaPagamento.add(rotuloPagamento, java.awt.BorderLayout.NORTH);

        painelPagamento.setLayout(new java.awt.GridBagLayout());
        rotuloFormas.setText("Forma de pagamento");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        painelPagamento.add(rotuloFormas, gridBagConstraints);

        painelFormas.setLayout(new java.awt.GridLayout(2, 2, 12, 12));
        grupoPagamento.add(botaoDinheiro);
        botaoDinheiro.setText("Dinheiro  ·  F1");
        botaoDinheiro.setSelected(true);
        painelFormas.add(botaoDinheiro);

        grupoPagamento.add(botaoPix);
        botaoPix.setText("Pix  ·  F2");
        painelFormas.add(botaoPix);

        grupoPagamento.add(botaoDebito);
        botaoDebito.setText("Cartão de débito  ·  F3");
        painelFormas.add(botaoDebito);

        grupoPagamento.add(botaoCredito);
        botaoCredito.setText("Cartão de crédito  ·  F4");
        painelFormas.add(botaoCredito);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 16, 0);
        painelPagamento.add(painelFormas, gridBagConstraints);

        rotuloDicaPagamento.setText("Confira os itens e o total ao lado e clique em Finalizar venda (ou Ctrl+Enter).");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.NORTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        painelPagamento.add(rotuloDicaPagamento, gridBagConstraints);

        etapaPagamento.add(painelPagamento, java.awt.BorderLayout.CENTER);

        painelEtapas.add(etapaPagamento, "pagamento");

        painelPrincipal.add(painelEtapas, java.awt.BorderLayout.CENTER);

        painelNavegacao.setLayout(new java.awt.BorderLayout(12, 0));
        botaoVoltar.setText("‹ Voltar");
        botaoVoltar.setToolTipText("Etapa anterior (Alt+←)");
        botaoVoltar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoVoltarActionPerformed(evt);
            }
        });
        painelNavegacao.add(botaoVoltar, java.awt.BorderLayout.WEST);

        botaoProximo.setText("Próximo ›");
        botaoProximo.setToolTipText("Próxima etapa (Alt+→)");
        botaoProximo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoProximoActionPerformed(evt);
            }
        });
        painelNavegacao.add(botaoProximo, java.awt.BorderLayout.EAST);

        painelPrincipal.add(painelNavegacao, java.awt.BorderLayout.SOUTH);

        add(painelPrincipal, java.awt.BorderLayout.CENTER);

        painelResumo.setPreferredSize(new java.awt.Dimension(320, 0));
        painelResumo.setLayout(new java.awt.GridBagLayout());
        rotuloResumo.setText("Resumo da venda");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        painelResumo.add(rotuloResumo, gridBagConstraints);

        rotuloClienteResumo.setText("Cliente: não identificado");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        painelResumo.add(rotuloClienteResumo, gridBagConstraints);

        rolagemItens.setViewportView(tabelaItens);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        painelResumo.add(rolagemItens, gridBagConstraints);

        botaoRemoverItem.setText("Remover item");
        botaoRemoverItem.setEnabled(false);
        botaoRemoverItem.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoRemoverItemActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 0);
        painelResumo.add(botaoRemoverItem, gridBagConstraints);

        rotuloPagamentoResumo.setText("Pagamento: Dinheiro");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        painelResumo.add(rotuloPagamentoResumo, gridBagConstraints);

        rotuloTotal.setText("Total: R$ 0,00");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 0);
        painelResumo.add(rotuloTotal, gridBagConstraints);

        botaoFinalizar.setText("Finalizar venda");
        botaoFinalizar.setToolTipText("Finalizar a venda (Ctrl+Enter)");
        botaoFinalizar.setEnabled(false);
        botaoFinalizar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoFinalizarActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        painelResumo.add(botaoFinalizar, gridBagConstraints);

        add(painelResumo, java.awt.BorderLayout.EAST);
    }// </editor-fold>//GEN-END:initComponents

    private void botaoLimparActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoLimparActionPerformed
        if (!temItens() || tela.confirmar("Limpar venda", "Descartar os itens desta venda?", "Descartar", true)) {
            novaVenda();
        }
    }//GEN-LAST:event_botaoLimparActionPerformed

    private void botaoSoBomboniereActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoSoBomboniereActionPerformed
        irPara(BOMBONIERE);
    }//GEN-LAST:event_botaoSoBomboniereActionPerformed

    private void campoCpfActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_campoCpfActionPerformed
        buscarCliente();
    }//GEN-LAST:event_campoCpfActionPerformed

    private void botaoBuscarClienteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoBuscarClienteActionPerformed
        buscarCliente();
    }//GEN-LAST:event_botaoBuscarClienteActionPerformed

    private void botaoCadastrarClienteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoCadastrarClienteActionPerformed
        cadastrarCliente(campoCpf.getDigitos());
    }//GEN-LAST:event_botaoCadastrarClienteActionPerformed

    private void botaoSemCpfActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoSemCpfActionPerformed
        campoCpf.setText("");
        vendaControle.removerCliente(venda);
        semCliente();
        atualizarCarrinho();
        if (exigirDocumento()) {
            irPara(BOMBONIERE);
        }
    }//GEN-LAST:event_botaoSemCpfActionPerformed

    private void botaoVoltarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoVoltarActionPerformed
        voltar();
    }//GEN-LAST:event_botaoVoltarActionPerformed

    private void botaoProximoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoProximoActionPerformed
        avancar();
    }//GEN-LAST:event_botaoProximoActionPerformed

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
        Venda.FormaPagamento forma = formaEscolhida();
        // Sem CPF e com filme que não é livre, a conferência do documento é feita na etapa Cliente.
        if (!exigirDocumento()) {
            return;
        }
        boolean conferida = documentoConferido();
        if (tela.executar(() -> vendaControle.finalizar(venda, forma, conferida))) {
            String finalizada = "Venda nº " + venda.getId() + " finalizada · " + Formato.moeda(venda.getTotal());
            tela.informar(finalizada);
            new DialogoComprovante(tela, venda, finalizada).setVisible(true); // cupom, com opção de imprimir
            novaVenda();
            tela.atualizarTudo();
        }
    }//GEN-LAST:event_botaoFinalizarActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.ButtonGroup grupoPagamento;
    private javax.swing.JPanel painelCabecalho;
    private javax.swing.JPanel painelTextos;
    private javax.swing.JLabel rotuloTitulo;
    private javax.swing.JLabel rotuloSubtitulo;
    private javax.swing.JPanel painelBotaoLimpar;
    private javax.swing.JButton botaoLimpar;
    private com.mycompany.cinemasistema.visao.componentes.BarraEtapas barraEtapas;
    private javax.swing.JPanel painelPrincipal;
    private javax.swing.JPanel painelEtapas;
    private javax.swing.JPanel etapaSessao;
    private javax.swing.JPanel painelSessaoTopo;
    private javax.swing.JLabel rotuloSessoes;
    private javax.swing.JButton botaoSoBomboniere;
    private javax.swing.JScrollPane rolagemSessoes;
    private com.mycompany.cinemasistema.visao.componentes.TabelaPadrao<Sessao> tabelaSessoes;
    private javax.swing.JPanel etapaPoltronas;
    private javax.swing.JPanel painelMapaTopo;
    private javax.swing.JLabel rotuloPoltronas;
    private javax.swing.JPanel painelTipo;
    private javax.swing.JLabel rotuloTipo;
    private javax.swing.JComboBox<Ingresso.Tipo> comboTipo;
    private javax.swing.JScrollPane rolagemMapa;
    private com.mycompany.cinemasistema.visao.componentes.MapaPoltronas mapa;
    private javax.swing.JLabel rotuloLegenda;
    private javax.swing.JPanel etapaCliente;
    private javax.swing.JLabel rotuloCliente;
    private javax.swing.JPanel painelCliente;
    private javax.swing.JLabel rotuloCpf;
    private javax.swing.JPanel painelCpf;
    private com.mycompany.cinemasistema.visao.componentes.CampoMascara campoCpf;
    private javax.swing.JButton botaoBuscarCliente;
    private javax.swing.JLabel rotuloNomeCliente;
    private javax.swing.JPanel painelBotoesCliente;
    private javax.swing.JButton botaoCadastrarCliente;
    private javax.swing.JButton botaoSemCpf;
    private javax.swing.JPanel painelAvisoIdade;
    private javax.swing.JLabel rotuloAvisoIdade;
    private javax.swing.JCheckBox caixaDocumentoConferido;
    private javax.swing.JLabel rotuloDicaCliente;
    private javax.swing.JPanel etapaBomboniere;
    private javax.swing.JLabel rotuloBomboniere;
    private com.mycompany.cinemasistema.visao.componentes.VitrineBomboniere vitrine;
    private javax.swing.JPanel etapaPagamento;
    private javax.swing.JLabel rotuloPagamento;
    private javax.swing.JPanel painelPagamento;
    private javax.swing.JLabel rotuloFormas;
    private javax.swing.JPanel painelFormas;
    private javax.swing.JToggleButton botaoDinheiro;
    private javax.swing.JToggleButton botaoPix;
    private javax.swing.JToggleButton botaoDebito;
    private javax.swing.JToggleButton botaoCredito;
    private javax.swing.JLabel rotuloDicaPagamento;
    private javax.swing.JPanel painelNavegacao;
    private javax.swing.JButton botaoVoltar;
    private javax.swing.JButton botaoProximo;
    private javax.swing.JPanel painelResumo;
    private javax.swing.JLabel rotuloResumo;
    private javax.swing.JLabel rotuloClienteResumo;
    private javax.swing.JScrollPane rolagemItens;
    private com.mycompany.cinemasistema.visao.componentes.TabelaPadrao<ItemCarrinho> tabelaItens;
    private javax.swing.JButton botaoRemoverItem;
    private javax.swing.JLabel rotuloPagamentoResumo;
    private javax.swing.JLabel rotuloTotal;
    private javax.swing.JButton botaoFinalizar;
    // End of variables declaration//GEN-END:variables
}
