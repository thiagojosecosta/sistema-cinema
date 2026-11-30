package com.mycompany.cinemasistema.modelo;

import java.time.LocalDate;

public class Cliente extends Pessoa {

    private LocalDate dataNascimento;
    private boolean estudante;

    public Cliente() {
    }

    public Cliente(String nome, String cpf, String telefone, LocalDate dataNascimento, boolean estudante) {
        super(nome, cpf, telefone);
        this.dataNascimento = dataNascimento;
        this.estudante = estudante;
    }

    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    public void setDataNascimento(LocalDate dataNascimento) {
        this.dataNascimento = dataNascimento;
    }

    public boolean isEstudante() {
        return estudante;
    }

    public void setEstudante(boolean estudante) {
        this.estudante = estudante;
    }

    @Override
    public String getTipo() {
        return "Cliente";
    }
}
