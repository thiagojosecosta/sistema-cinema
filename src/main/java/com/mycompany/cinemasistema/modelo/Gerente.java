package com.mycompany.cinemasistema.modelo;

public class Gerente extends Funcionario {

    public Gerente() {
    }

    public Gerente(String nome, String cpf, String telefone, String matricula, String turno) {
        super(nome, cpf, telefone, matricula, turno);
    }

    @Override
    public String getTipo() {
        return "Gerente";
    }
}
