package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.controle.SessaoControle;
import com.mycompany.cinemasistema.modelo.Sala;
import com.mycompany.cinemasistema.visao.componentes.DialogoFormulario;
import com.mycompany.cinemasistema.visao.componentes.TabelaPadrao;
import com.mycompany.cinemasistema.visao.componentes.TabelaPadrao.Coluna;
import com.mycompany.cinemasistema.visao.componentes.Tema;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

/** Lista das salas com cadastro, edição e exclusão (aberta pela tela de sessões). */
public class DialogoSalas extends JDialog {

    private final TelaPrincipal tela;
    private final SessaoControle controle;
    private final TabelaPadrao<Sala> tabela = new TabelaPadrao<>(List.of(
            Coluna.<Sala>numero("Número", 80, Sala::getNumero),
            Coluna.<Sala>texto("Tipo", 80, Sala::getTipo),
            Coluna.<Sala>numero("Fileiras", 80, Sala::getFileiras),
            Coluna.<Sala>numero("Por fileira", 90, Sala::getPoltronasPorFileira),
            Coluna.<Sala>numero("Lugares", 80, Sala::getCapacidade)),
            Sala::getId);
    private final JButton editar = new JButton("Editar");
    private final JButton excluir = new JButton("Excluir");

    public DialogoSalas(TelaPrincipal tela, SessaoControle controle) {
        super(tela, "Salas", ModalityType.APPLICATION_MODAL);
        this.tela = tela;
        this.controle = controle;

        JLabel titulo = new JLabel("Salas");
        Tema.fonte(titulo, "h2");
        JButton nova = new JButton("+ Nova sala");
        Tema.destacar(nova);
        nova.addActionListener(e -> abrir(null));
        editar.addActionListener(e -> abrir(tabela.getSelecionado()));
        excluir.addActionListener(e -> excluir(tabela.getSelecionado()));
        tabela.aoAbrir(this::abrir);
        tabela.aoMudarSelecao(() -> {
            editar.setEnabled(tabela.getSelecionado() != null);
            excluir.setEnabled(tabela.getSelecionado() != null);
        });
        editar.setEnabled(false);
        excluir.setEnabled(false);

        JPanel topo = new JPanel(new BorderLayout());
        topo.add(titulo, BorderLayout.WEST);
        topo.add(nova, BorderLayout.EAST);
        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        acoes.add(editar);
        acoes.add(Box.createHorizontalStrut(8));
        acoes.add(excluir);

        JPanel conteudo = new JPanel(new BorderLayout(0, 16));
        conteudo.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        conteudo.add(topo, BorderLayout.NORTH);
        conteudo.add(new JScrollPane(tabela), BorderLayout.CENTER);
        conteudo.add(acoes, BorderLayout.SOUTH);
        setContentPane(conteudo);
        setSize(new Dimension(560, 380));
        setLocationRelativeTo(tela);
        recarregar();
    }

    private void recarregar() {
        tela.executar(() -> tabela.setDados(controle.listarSalas()));
    }

    private void abrir(Sala existente) {
        if (new FormularioSala(this, existente, controle::salvarSala).exibir()) {
            tela.informar("Sala salva.");
            recarregar();
            tela.atualizarTudo();
        }
    }

    private void excluir(Sala sala) {
        if (sala != null && tela.confirmar("Excluir sala", "Excluir a sala " + sala.getNumero() + "?", "Excluir", true)
                && tela.executar(() -> controle.excluirSala(sala))) {
            tela.informar("Sala " + sala.getNumero() + " excluída.");
            recarregar();
        }
    }

    /** Formulário de uma sala. */
    private static final class FormularioSala extends DialogoFormulario {

        private final JSpinner numero = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
        private final JComboBox<String> tipo = new JComboBox<>(SessaoControle.TIPOS_SALA);
        private final JSpinner fileiras = new JSpinner(new SpinnerNumberModel(8, 1, 26, 1));
        private final JSpinner porFileira = new JSpinner(new SpinnerNumberModel(10, 1, 30, 1));
        private final Sala existente;
        private final Consumer<Sala> salvar;
        private boolean salvo;

        FormularioSala(Window dono, Sala existente, Consumer<Sala> salvar) {
            super(dono, existente == null ? "Nova sala" : "Editar sala",
                    "As fileiras vão de A a Z; o mapa de poltronas segue esse tamanho.", "Salvar");
            this.existente = existente;
            this.salvar = salvar;
            adicionarCampo("Número", numero, "Como aparece na entrada da sala", false);
            adicionarCampo("Tipo", tipo, "2D, 3D ou VIP", false);
            adicionarCampo("Fileiras", fileiras, "De 1 a 26 (A a Z)", false);
            adicionarCampo("Poltronas por fileira", porFileira, "De 1 a 30", false);
            if (existente != null) {
                numero.setValue(existente.getNumero());
                tipo.setSelectedItem(existente.getTipo());
                fileiras.setValue(existente.getFileiras());
                porFileira.setValue(existente.getPoltronasPorFileira());
            }
            finalizarLayout();
        }

        @Override
        protected boolean validar() {
            return true;
        }

        @Override
        protected void confirmar() {
            Sala sala = new Sala((Integer) numero.getValue(), (String) tipo.getSelectedItem(),
                    (Integer) fileiras.getValue(), (Integer) porFileira.getValue());
            if (existente != null) {
                sala.setId(existente.getId());
            }
            salvar.accept(sala);
            salvo = true;
        }

        @Override
        public boolean exibir() {
            super.exibir();
            return salvo;
        }
    }
}
