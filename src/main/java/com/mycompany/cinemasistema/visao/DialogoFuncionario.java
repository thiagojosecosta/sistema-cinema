package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.controle.PessoaControle;
import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.visao.componentes.CampoMascara;
import com.mycompany.cinemasistema.visao.componentes.DialogoFormulario;
import java.awt.Window;
import java.util.function.BiConsumer;
import javax.swing.JComboBox;
import javax.swing.JPasswordField;

/** Formulário de funcionário (só o gerente abre). A senha é enviada ao controlador, que guarda só o hash. */
public class DialogoFuncionario extends DialogoFormulario {

    private final CampoMascara nome = new CampoMascara(CampoMascara.Tipo.NOME);
    private final CampoMascara cpf = new CampoMascara(CampoMascara.Tipo.CPF);
    private final CampoMascara telefone = new CampoMascara(CampoMascara.Tipo.TELEFONE);
    private final CampoMascara email = new CampoMascara(CampoMascara.Tipo.EMAIL);
    private final CampoMascara matricula = new CampoMascara(CampoMascara.Tipo.MATRICULA);
    private final JComboBox<String> turno = new JComboBox<>(PessoaControle.TURNOS);
    private final JComboBox<Funcionario.Cargo> cargo = new JComboBox<>(Funcionario.Cargo.values());
    private final JPasswordField senha = new JPasswordField(14);
    private final Campo campoNome;
    private final Campo campoCpf;
    private final Campo campoTelefone;
    private final Campo campoEmail;
    private final Campo campoMatricula;
    private final Funcionario existente;
    private final BiConsumer<Funcionario, String> salvar;
    private Funcionario resultado;

    public DialogoFuncionario(Window dono, Funcionario existente, BiConsumer<Funcionario, String> salvar) {
        super(dono,
                existente == null ? "Novo funcionário" : "Editar funcionário",
                existente == null ? "Preencha os dados e defina a senha de acesso."
                : "Altere o que precisar e clique em Salvar.",
                "Salvar");
        this.existente = existente;
        this.salvar = salvar;

        campoNome = adicionarCampo("Nome", nome, "Nome completo");
        campoCpf = adicionarCampo("CPF", cpf, "Digite só os números; a pontuação entra sozinha", false);
        campoTelefone = adicionarCampo("Telefone", telefone, "Opcional · com DDD, fixo ou celular", false);
        campoEmail = adicionarCampo("E-mail", email, "Opcional");
        campoMatricula = adicionarCampo("Matrícula", matricula, "Usada no login, ex.: A003", false);
        adicionarCampo("Turno", turno, "Turno em que costuma trabalhar", false);
        adicionarCampo("Cargo", cargo, "O gerente pode tudo; o atendente vende e cadastra clientes.", false);
        adicionarCampo("Senha", senha, existente == null ? "Pelo menos 6 caracteres"
                : "Deixe em branco para manter a senha atual", false);

        if (existente != null) {
            nome.setText(existente.getNome());
            cpf.setText(existente.getCpf());
            telefone.setText(existente.getTelefone());
            email.setText(existente.getEmail());
            matricula.setText(existente.getMatricula());
            turno.setSelectedItem(existente.getTurno());
            cargo.setSelectedItem(existente.getCargo());
        }
        finalizarLayout();
    }

    @Override
    protected boolean validar() {
        boolean ok = true;
        if (!nome.isCompleto()) {
            campoNome.erro("Informe o nome completo.");
            ok = false;
        }
        if (!cpf.isCompleto()) {
            campoCpf.erro("O CPF tem 11 números.");
            ok = false;
        }
        if (!telefone.isVazio() && !telefone.isCompleto()) {
            campoTelefone.erro("Informe o DDD e o número, ex.: (46) 99999-9999.");
            ok = false;
        }
        if (!email.isVazio() && !email.isCompleto()) {
            campoEmail.erro("E-mail incompleto, ex.: nome@email.com.");
            ok = false;
        }
        if (!matricula.isCompleto()) {
            campoMatricula.erro("Informe a matrícula.");
            ok = false;
        }
        return ok;
    }

    @Override
    protected void confirmar() {
        Funcionario funcionario = new Funcionario(nome.getTexto(), cpf.getDigitos(), telefone.getTexto(),
                matricula.getTexto(), (String) turno.getSelectedItem(), (Funcionario.Cargo) cargo.getSelectedItem());
        funcionario.setEmail(email.getTexto());
        if (existente != null) {
            funcionario.setId(existente.getId());
        }
        salvar.accept(funcionario, new String(senha.getPassword()));
        resultado = funcionario;
    }

    public Funcionario getResultado() {
        return resultado;
    }
}
