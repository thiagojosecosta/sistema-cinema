package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.modelo.Filme;
import com.mycompany.cinemasistema.visao.componentes.Formato;
import com.mycompany.cinemasistema.visao.componentes.Tema;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

/**
 * Formulário para cadastrar ou editar um filme, feito no GUI Builder do NetBeans.
 * A tela só coleta os dados: quem valida e salva é o FilmeControle (recebido em "salvar").
 * Se o controlador recusar, a mensagem aparece aqui e a janela continua aberta.
 */
public class DialogoFilme extends javax.swing.JDialog {

    private final Filme existente;
    private final Consumer<Filme> salvar;
    private Filme resultado;

    public DialogoFilme(Window dono, Filme existente, Consumer<Filme> salvar) {
        super(dono, ModalityType.APPLICATION_MODAL);
        this.existente = existente;
        this.salvar = salvar;
        initComponents();
        configurar();
    }

    private void configurar() {
        setTitle(existente == null ? "Novo filme" : "Editar filme");
        rotuloTitulo.setText(getTitle());
        rotuloSubtitulo.setText(existente == null ? "Preencha os dados do filme."
                : "Altere o que precisar e clique em Salvar.");
        Tema.fonte(rotuloTitulo, "h2");
        Tema.suave(rotuloSubtitulo);
        Tema.destacar(botaoSalvar);
        rotuloErro.setForeground(Tema.cor(Tema.Tom.PERIGO));

        comboClassificacao.setModel(new DefaultComboBoxModel<>(Filme.Classificacao.values()));
        comboSituacao.setModel(new DefaultComboBoxModel<>(Filme.Situacao.values()));
        if (existente != null) {
            campoTitulo.setText(existente.getTitulo());
            campoGenero.setText(existente.getGenero());
            spinnerDuracao.setValue(existente.getDuracaoMinutos());
            comboClassificacao.setSelectedItem(existente.getClassificacao());
            comboSituacao.setSelectedItem(existente.getSituacao());
            areaSinopse.setText(existente.getSinopse());
        }

        getRootPane().setDefaultButton(botaoSalvar);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setLocationRelativeTo(getOwner());
    }

    /** Abre a janela e espera. Devolve true se o filme foi salvo. */
    public boolean exibir() {
        setVisible(true);
        return resultado != null;
    }

    public Filme getResultado() {
        return resultado;
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        java.awt.GridBagConstraints gridBagConstraints;

        painelConteudo = new javax.swing.JPanel();
        painelTopo = new javax.swing.JPanel();
        rotuloTitulo = new javax.swing.JLabel();
        rotuloSubtitulo = new javax.swing.JLabel();
        painelCampos = new javax.swing.JPanel();
        rotuloTituloFilme = new javax.swing.JLabel();
        campoTitulo = new javax.swing.JTextField();
        rotuloGenero = new javax.swing.JLabel();
        campoGenero = new javax.swing.JTextField();
        rotuloDuracao = new javax.swing.JLabel();
        spinnerDuracao = new javax.swing.JSpinner();
        rotuloClassificacao = new javax.swing.JLabel();
        comboClassificacao = new javax.swing.JComboBox<>();
        rotuloSituacao = new javax.swing.JLabel();
        comboSituacao = new javax.swing.JComboBox<>();
        rotuloSinopse = new javax.swing.JLabel();
        rolagemSinopse = new javax.swing.JScrollPane();
        areaSinopse = new javax.swing.JTextArea();
        painelRodape = new javax.swing.JPanel();
        rotuloErro = new javax.swing.JLabel();
        painelBotoes = new javax.swing.JPanel();
        botaoCancelar = new javax.swing.JButton();
        botaoSalvar = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Filme");
        setResizable(false);
        getContentPane().setLayout(new java.awt.BorderLayout(0, 0));

        painelConteudo.setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 24, 20, 24));
        painelConteudo.setLayout(new java.awt.BorderLayout(0, 20));
        painelTopo.setLayout(new javax.swing.BoxLayout(painelTopo, javax.swing.BoxLayout.Y_AXIS));
        rotuloTitulo.setText("Novo filme");
        painelTopo.add(rotuloTitulo);

        rotuloSubtitulo.setText("Preencha os dados do filme.");
        painelTopo.add(rotuloSubtitulo);

        painelConteudo.add(painelTopo, java.awt.BorderLayout.NORTH);

        painelCampos.setLayout(new java.awt.GridBagLayout());
        rotuloTituloFilme.setText("Título");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.LINE_START;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 16);
        painelCampos.add(rotuloTituloFilme, gridBagConstraints);

        campoTitulo.setColumns(28);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.LINE_START;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 0);
        painelCampos.add(campoTitulo, gridBagConstraints);

        rotuloGenero.setText("Gênero");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.LINE_START;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 16);
        painelCampos.add(rotuloGenero, gridBagConstraints);

        campoGenero.setColumns(28);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.LINE_START;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 0);
        painelCampos.add(campoGenero, gridBagConstraints);

        rotuloDuracao.setText("Duração (min)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.LINE_START;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 16);
        painelCampos.add(rotuloDuracao, gridBagConstraints);

        spinnerDuracao.setModel(new javax.swing.SpinnerNumberModel(120, 1, 600, 1));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.LINE_START;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 0);
        painelCampos.add(spinnerDuracao, gridBagConstraints);

        rotuloClassificacao.setText("Classificação");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.LINE_START;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 16);
        painelCampos.add(rotuloClassificacao, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.LINE_START;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 0);
        painelCampos.add(comboClassificacao, gridBagConstraints);

        rotuloSituacao.setText("Situação");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.LINE_START;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 16);
        painelCampos.add(rotuloSituacao, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.LINE_START;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 0);
        painelCampos.add(comboSituacao, gridBagConstraints);

        rotuloSinopse.setText("Sinopse");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.FIRST_LINE_START;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 16);
        painelCampos.add(rotuloSinopse, gridBagConstraints);

        areaSinopse.setColumns(28);
        areaSinopse.setRows(4);
        areaSinopse.setLineWrap(true);
        areaSinopse.setWrapStyleWord(true);
        rolagemSinopse.setViewportView(areaSinopse);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.LINE_START;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 0);
        painelCampos.add(rolagemSinopse, gridBagConstraints);

        painelConteudo.add(painelCampos, java.awt.BorderLayout.CENTER);

        painelRodape.setLayout(new java.awt.BorderLayout(0, 12));
        rotuloErro.setText(" ");
        painelRodape.add(rotuloErro, java.awt.BorderLayout.NORTH);

        painelBotoes.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        botaoCancelar.setText("Cancelar");
        botaoCancelar.setToolTipText("Fechar sem salvar (Esc)");
        botaoCancelar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoCancelarActionPerformed(evt);
            }
        });
        painelBotoes.add(botaoCancelar);

        botaoSalvar.setText("Salvar");
        botaoSalvar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                botaoSalvarActionPerformed(evt);
            }
        });
        painelBotoes.add(botaoSalvar);

        painelRodape.add(painelBotoes, java.awt.BorderLayout.SOUTH);

        painelConteudo.add(painelRodape, java.awt.BorderLayout.SOUTH);

        getContentPane().add(painelConteudo, java.awt.BorderLayout.CENTER);

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void botaoCancelarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoCancelarActionPerformed
        dispose();
    }//GEN-LAST:event_botaoCancelarActionPerformed

    private void botaoSalvarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_botaoSalvarActionPerformed
        Filme filme = new Filme(campoTitulo.getText().strip(), campoGenero.getText().strip(),
                (Integer) spinnerDuracao.getValue(), (Filme.Classificacao) comboClassificacao.getSelectedItem());
        filme.setSituacao((Filme.Situacao) comboSituacao.getSelectedItem());
        filme.setSinopse(areaSinopse.getText().isBlank() ? null : areaSinopse.getText().strip());
        if (existente != null) {
            filme.setId(existente.getId());
        }
        try {
            salvar.accept(filme);
            resultado = filme;
            dispose();
        } catch (RuntimeException e) {
            rotuloErro.setText(Formato.html(e.getMessage(), 360));
            pack();
        }
    }//GEN-LAST:event_botaoSalvarActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel painelConteudo;
    private javax.swing.JPanel painelTopo;
    private javax.swing.JLabel rotuloTitulo;
    private javax.swing.JLabel rotuloSubtitulo;
    private javax.swing.JPanel painelCampos;
    private javax.swing.JLabel rotuloTituloFilme;
    private javax.swing.JTextField campoTitulo;
    private javax.swing.JLabel rotuloGenero;
    private javax.swing.JTextField campoGenero;
    private javax.swing.JLabel rotuloDuracao;
    private javax.swing.JSpinner spinnerDuracao;
    private javax.swing.JLabel rotuloClassificacao;
    private javax.swing.JComboBox<Filme.Classificacao> comboClassificacao;
    private javax.swing.JLabel rotuloSituacao;
    private javax.swing.JComboBox<Filme.Situacao> comboSituacao;
    private javax.swing.JLabel rotuloSinopse;
    private javax.swing.JScrollPane rolagemSinopse;
    private javax.swing.JTextArea areaSinopse;
    private javax.swing.JPanel painelRodape;
    private javax.swing.JLabel rotuloErro;
    private javax.swing.JPanel painelBotoes;
    private javax.swing.JButton botaoCancelar;
    private javax.swing.JButton botaoSalvar;
    // End of variables declaration//GEN-END:variables
}
