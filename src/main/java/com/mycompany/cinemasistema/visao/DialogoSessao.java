package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.modelo.Filme;
import com.mycompany.cinemasistema.modelo.Sala;
import com.mycompany.cinemasistema.modelo.Sessao;
import com.mycompany.cinemasistema.visao.componentes.CampoMascara;
import com.mycompany.cinemasistema.visao.componentes.DialogoFormulario;
import java.awt.Window;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JComboBox;

/** Formulário de sessão: filme, sala, data, horário e preço da inteira (a meia é metade). */
public class DialogoSessao extends DialogoFormulario {

    private final JComboBox<Filme> filme;
    private final JComboBox<Sala> sala;
    private final CampoMascara data = new CampoMascara(CampoMascara.Tipo.DATA);
    private final CampoMascara hora = new CampoMascara(CampoMascara.Tipo.HORA);
    private final CampoMascara preco = new CampoMascara(CampoMascara.Tipo.DINHEIRO);
    private final Campo campoData;
    private final Campo campoHora;
    private final Campo campoPreco;
    private final Sessao existente;
    private final Consumer<Sessao> salvar;
    private Sessao resultado;

    public DialogoSessao(Window dono, Sessao existente, List<Filme> filmes, List<Sala> salas, Consumer<Sessao> salvar) {
        super(dono,
                existente == null ? "Nova sessão" : "Editar sessão",
                "Duas sessões não podem ocupar a mesma sala no mesmo horário.",
                "Salvar");
        this.existente = existente;
        this.salvar = salvar;
        filme = new JComboBox<>(filmes.toArray(Filme[]::new));
        sala = new JComboBox<>(salas.toArray(Sala[]::new));

        adicionarCampo("Filme", filme, "Só filmes em cartaz", false);
        adicionarCampo("Sala", sala, "O mapa de poltronas segue o tamanho da sala", false);
        campoData = adicionarCampo("Data", data, "Digite só os números, ex.: 20122026", false);
        campoHora = adicionarCampo("Horário", hora, "Digite só os números, ex.: 1930", false);
        campoPreco = adicionarCampo("Inteira (R$)", preco, "Só os números: 2800 vira 28,00 (a meia é a metade)", false);

        if (existente != null) {
            selecionar(filme, existente.getFilme().getId());
            selecionar(sala, existente.getSala().getId());
            data.setData(existente.getDataHora().toLocalDate());
            hora.setHora(existente.getDataHora().toLocalTime());
            preco.setValor(existente.getPreco());
        } else {
            data.setData(LocalDate.now().plusDays(1));
        }
        finalizarLayout();
    }

    @Override
    protected boolean validar() {
        boolean ok = true;
        if (data.getData() == null) {
            campoData.erro("Data incompleta ou que não existe.");
            ok = false;
        }
        if (hora.getHora() == null) {
            campoHora.erro("Horário incompleto ou inválido, ex.: 19:30.");
            ok = false;
        }
        if (preco.getValor() == null) {
            campoPreco.erro("Informe um valor, ex.: 28,00.");
            ok = false;
        }
        return ok;
    }

    @Override
    protected void confirmar() {
        Sessao sessao = new Sessao((Filme) filme.getSelectedItem(), (Sala) sala.getSelectedItem(),
                data.getData().atTime(hora.getHora()), preco.getValor());
        if (existente != null) {
            sessao.setId(existente.getId());
        }
        salvar.accept(sessao);
        resultado = sessao;
    }

    public Sessao getResultado() {
        return resultado;
    }

    /** Seleciona no combo o item com esse id (os objetos da lista são outros, vindos do banco). */
    private static <T> void selecionar(JComboBox<T> combo, int id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            Object item = combo.getItemAt(i);
            int idItem = item instanceof Filme f ? f.getId() : item instanceof Sala s ? s.getId() : -1;
            if (idItem == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }
}
