package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.modelo.Cliente;
import com.mycompany.cinemasistema.visao.componentes.CampoMascara;
import com.mycompany.cinemasistema.visao.componentes.DialogoFormulario;
import java.awt.Window;
import java.util.function.Consumer;
import javax.swing.JCheckBox;

/** Formulário de cliente (mesmo molde do DialogoLivro da biblioteca). Usado no balcão e na tela de pessoas. */
public class DialogoCliente extends DialogoFormulario {

    private final CampoMascara nome = new CampoMascara(CampoMascara.Tipo.NOME);
    private final CampoMascara cpf = new CampoMascara(CampoMascara.Tipo.CPF);
    private final CampoMascara telefone = new CampoMascara(CampoMascara.Tipo.TELEFONE);
    private final CampoMascara email = new CampoMascara(CampoMascara.Tipo.EMAIL);
    private final CampoMascara nascimento = new CampoMascara(CampoMascara.Tipo.DATA);
    private final JCheckBox estudante = new JCheckBox("Estudante (tem direito a meia-entrada)");
    private final Campo campoNome;
    private final Campo campoCpf;
    private final Campo campoTelefone;
    private final Campo campoEmail;
    private final Campo campoNascimento;
    private final Cliente existente;
    private final Consumer<Cliente> salvar;
    private Cliente resultado;

    public DialogoCliente(Window dono, Cliente existente, String cpfInicial, Consumer<Cliente> salvar) {
        super(dono,
                existente == null ? "Novo cliente" : "Editar cliente",
                existente == null ? "Preencha os dados do cliente." : "Altere o que precisar e clique em Salvar.",
                "Salvar");
        this.existente = existente;
        this.salvar = salvar;

        campoNome = adicionarCampo("Nome", nome, "Nome completo");
        campoCpf = adicionarCampo("CPF", cpf, "Digite só os números; a pontuação entra sozinha", false);
        campoTelefone = adicionarCampo("Telefone", telefone, "Opcional · com DDD, fixo ou celular", false);
        campoEmail = adicionarCampo("E-mail", email, "Opcional");
        campoNascimento = adicionarCampo("Nascimento", nascimento, "Digite só os números, ex.: 25032001", false);
        adicionarCampo("", estudante, "Pessoas com 60 anos ou mais também têm direito a meia.");

        if (existente != null) {
            nome.setText(existente.getNome());
            cpf.setText(existente.getCpf());
            telefone.setText(existente.getTelefone());
            email.setText(existente.getEmail());
            nascimento.setData(existente.getDataNascimento());
            estudante.setSelected(existente.isEstudante());
        } else if (cpfInicial != null) {
            cpf.setText(cpfInicial);
        }
        finalizarLayout();
    }

    /** Aqui só se confere o que a tela precisa para montar o objeto; as regras ficam no PessoaControle. */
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
        if (nascimento.getData() == null) {
            campoNascimento.erro("Data incompleta ou que não existe.");
            ok = false;
        }
        return ok;
    }

    @Override
    protected void confirmar() {
        Cliente cliente = new Cliente(nome.getTexto(), cpf.getDigitos(), telefone.getTexto(), nascimento.getData(),
                estudante.isSelected());
        cliente.setEmail(email.getTexto());
        if (existente != null) {
            cliente.setId(existente.getId());
        }
        salvar.accept(cliente);
        resultado = cliente;
    }

    public Cliente getResultado() {
        return resultado;
    }
}
