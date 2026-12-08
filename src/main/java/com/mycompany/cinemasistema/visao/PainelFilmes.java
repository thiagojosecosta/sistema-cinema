package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.controle.FilmeControle;
import com.mycompany.cinemasistema.modelo.Filme;
import com.mycompany.cinemasistema.visao.componentes.Formato;
import com.mycompany.cinemasistema.visao.componentes.Painel;
import com.mycompany.cinemasistema.visao.componentes.TabelaPadrao.Coluna;
import com.mycompany.cinemasistema.visao.componentes.Tema;
import java.util.List;

/**
 * Listagem dos filmes (entidade principal), feita no GUI Builder do NetBeans: abra a aba
 * Design para mudar o layout. O visual segue o das telas de lista do sistema-biblioteca.
 */
public class PainelFilmes extends javax.swing.JPanel implements Painel {

    private final TelaPrincipal tela;
    private final FilmeControle controle;
    private List<Filme> filmes = List.of();

    public PainelFilmes(TelaPrincipal tela, FilmeControle controle) {
        this.tela = tela;
        this.controle = controle;
        initComponents();
        configurar();
    }

    /** O que o GUI Builder não faz: estilos do tema, colunas da tabela e busca enquanto digita. */
    private void configurar() {
        Tema.fonte(rotuloTitulo, "h1");
        Tema.suave(rotuloResumo);
        Tema.destacar(botaoNovo);

        tabela.configurar(List.of(
                Coluna.<Filme>numero("ID", 50, Filme::getId),
                Coluna.<Filme>texto("Título", 300, Filme::getTitulo),
                Coluna.<Filme>texto("Gênero", 160, Filme::getGenero),
                Coluna.<Filme>numero("Duração (min)", 110, Filme::getDuracaoMinutos),
                Coluna.<Filme>texto("Classificação", 120, f -> f.getClassificacao().toString()),
                Coluna.<Filme>situacao("Situação", 130, f -> f.getSituacao().toString(),
                        texto -> texto.equals(Filme.Situacao.EM_CARTAZ.toString()) ? Tema.Tom.SUCESSO : Tema.Tom.NEUTRO)),
                Filme::getId);
        tabela.setTextoBusca(f -> f.getTitulo() + " " + f.getGenero());
        tabela.setMensagemVazia("Nenhum filme cadastrado. Clique em “+ Novo filme” para começar.");
        tabela.aoMudarSelecao(this::atualizarBotoes);
        tabela.aoAbrir(f -> botaoEditar.doClick());
        tabela.aoExcluir(f -> botaoExcluir.doClick());
        campoBusca.aoDigitar(texto -> {
            tabela.filtrar(texto);
            atualizarResumo();
        });
    }

    public void atualizar() {
        filmes = controle.listar();
        tabela.setDados(filmes);
        atualizarResumo();
        atualizarBotoes();
    }

    private void atualizarResumo() {
        long emCartaz = filmes.stream().filter(f -> f.getSituacao() == Filme.Situacao.EM_CARTAZ).count();
        String texto = Formato.plural(filmes.size(), "filme cadastrado", "filmes cadastrados")
                + "  ·  " + Formato.plural(emCartaz, "em cartaz", "em cartaz");
        if (tabela.getRowCount() != filmes.size()) {
            texto += "  ·  mostrando " + tabela.getRowCount();
        }
        rotuloResumo.setText(texto);
    }

    private void atualizarBotoes() {
        boolean selecionado = tabela.getSelecionado() != null;
        botaoEditar.setEnabled(selecionado);
        botaoExcluir.setEnabled(selecionado);
    }

    private void abrirFormulario(Filme existente) {
        DialogoFilme dialogo = new DialogoFilme(tela, existente, controle::salvar);
        if (dialogo.exibir()) {
            String titulo = dialogo.getResultado().getTitulo();
            tela.informar(existente == null ? "Filme “" + titulo + "” cadastrado." : "Filme “" + titulo + "” salvo.");
            tela.atualizarTudo();
        }
    }

    @Override
    public void acionarPrincipal() {
        botaoNovo.doClick();
    }

    @Override
    public void focarBusca() {
        campoBusca.requestFocusInWindow();
        campoBusca.selectAll();
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        java.awt.GridBagConstraints gridBagConstraints;

        painelTopo = new javax.swing.JPanel();
        painelCabecalho = new javax.swing.JPanel();
        painelTextos = new javax.swing.JPanel();
        rotuloTitulo = new javax.swing.JLabel();
        rotuloResumo = new javax.swing.JLabel();
        painelBotaoNovo = new javax.swing.JPanel();
        botaoNovo = new javax.swing.JButton();
        painelFiltros = new javax.swing.JPanel();
        campoBusca = new com.mycompany.cinemasistema.visao.componentes.CampoBusca("Buscar por título ou gênero");
        comboSituacao = new javax.swing.JComboBox<>();
        rolagemTabela = new javax.swing.JScrollPane();
        tabela = new com.mycompany.cinemasistema.visao.componentes.TabelaPadrao<>();
        painelAcoes = new javax.swing.JPanel();
        botaoEditar = new javax.swing.JButton();
        botaoExcluir = new javax.swing.JButton();

        setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 28, 16, 28));
        setLayout(new java.awt.BorderLayout(0, 16));

        painelTopo.setLayout(new java.awt.BorderLayout(0, 16));
        painelCabecalho.setLayout(new java.awt.BorderLayout(16, 0));
        painelTextos.setLayout(new javax.swing.BoxLayout(painelTextos, javax.swing.BoxLayout.Y_AXIS));
        rotuloTitulo.setText("Filmes");
        painelTextos.add(rotuloTitulo);

        rotuloResumo.setText(" ");
        painelTextos.add(rotuloResumo);

        painelCabecalho.add(painelTextos, java.awt.BorderLayout.CENTER);

        painelBotaoNovo.setLayout(new java.awt.GridBagLayout());
        botaoNovo.setText("+ Novo filme");
        botaoNovo.setToolTipText("Cadastrar um filme (Ctrl+N)");
        botaoNovo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoNovoActionPerformed(evt);
            }
        });
        painelBotaoNovo.add(botaoNovo, new java.awt.GridBagConstraints());

        painelCabecalho.add(painelBotaoNovo, java.awt.BorderLayout.EAST);

        painelTopo.add(painelCabecalho, java.awt.BorderLayout.NORTH);

        painelFiltros.setLayout(new java.awt.GridBagLayout());
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        painelFiltros.add(campoBusca, gridBagConstraints);

        comboSituacao.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Todos os filmes", "Em cartaz", "Fora de cartaz" }));
        comboSituacao.setToolTipText("Mostrar todos ou só uma situação");
        comboSituacao.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                comboSituacaoActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.LINE_START;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 12, 0, 0);
        painelFiltros.add(comboSituacao, gridBagConstraints);

        painelTopo.add(painelFiltros, java.awt.BorderLayout.SOUTH);

        add(painelTopo, java.awt.BorderLayout.NORTH);

        rolagemTabela.setViewportView(tabela);

        add(rolagemTabela, java.awt.BorderLayout.CENTER);

        painelAcoes.setLayout(new java.awt.GridBagLayout());
        botaoEditar.setText("Editar");
        botaoEditar.setToolTipText("Editar o filme selecionado (Enter ou duplo clique)");
        botaoEditar.setEnabled(false);
        botaoEditar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoEditarActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.weightx = 1.0;
        painelAcoes.add(botaoEditar, gridBagConstraints);

        botaoExcluir.setText("Excluir");
        botaoExcluir.setToolTipText("Excluir o filme selecionado (Delete)");
        botaoExcluir.setEnabled(false);
        botaoExcluir.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoExcluirActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.insets = new java.awt.Insets(0, 8, 0, 0);
        painelAcoes.add(botaoExcluir, gridBagConstraints);

        add(painelAcoes, java.awt.BorderLayout.SOUTH);
    }// </editor-fold>//GEN-END:initComponents

    private void botaoNovoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoNovoActionPerformed
        abrirFormulario(null);
    }//GEN-LAST:event_botaoNovoActionPerformed

    private void comboSituacaoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_comboSituacaoActionPerformed
        String escolha = (String) comboSituacao.getSelectedItem();
        tabela.setFiltroExtra(switch (escolha) {
            case "Em cartaz" -> f -> f.getSituacao() == Filme.Situacao.EM_CARTAZ;
            case "Fora de cartaz" -> f -> f.getSituacao() == Filme.Situacao.FORA_DE_CARTAZ;
            default -> f -> true;
        });
        atualizarResumo();
    }//GEN-LAST:event_comboSituacaoActionPerformed

    private void botaoEditarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoEditarActionPerformed
        Filme selecionado = tabela.getSelecionado();
        if (selecionado != null) {
            abrirFormulario(selecionado);
        }
    }//GEN-LAST:event_botaoEditarActionPerformed

    private void botaoExcluirActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoExcluirActionPerformed
        Filme filme = tabela.getSelecionado();
        if (filme == null) {
            return;
        }
        boolean confirmado = tela.confirmar("Excluir filme",
                "Excluir o filme “" + filme.getTitulo() + "”?\nEssa ação não pode ser desfeita.", "Excluir", true);
        if (confirmado && tela.executar(() -> controle.excluir(filme))) {
            tela.informar("Filme “" + filme.getTitulo() + "” excluído.");
            tela.atualizarTudo();
        }
    }//GEN-LAST:event_botaoExcluirActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel painelTopo;
    private javax.swing.JPanel painelCabecalho;
    private javax.swing.JPanel painelTextos;
    private javax.swing.JLabel rotuloTitulo;
    private javax.swing.JLabel rotuloResumo;
    private javax.swing.JPanel painelBotaoNovo;
    private javax.swing.JButton botaoNovo;
    private javax.swing.JPanel painelFiltros;
    private com.mycompany.cinemasistema.visao.componentes.CampoBusca campoBusca;
    private javax.swing.JComboBox<String> comboSituacao;
    private javax.swing.JScrollPane rolagemTabela;
    private com.mycompany.cinemasistema.visao.componentes.TabelaPadrao<Filme> tabela;
    private javax.swing.JPanel painelAcoes;
    private javax.swing.JButton botaoEditar;
    private javax.swing.JButton botaoExcluir;
    // End of variables declaration//GEN-END:variables
}
