package com.mycompany.cinemasistema.modelo;

public class Atendente extends Funcionario {

    public Atendente() {
    }

    public Atendente(String nome, String cpf, String telefone, String matricula, String turno) {
        super(nome, cpf, telefone, matricula, turno);
    }

    @Override
    public String getTipo() {
        return "Atendente";
    }
}
