package com.mycompany.cinemasistema.modelo;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;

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

    public int getIdade() {
        return Period.between(dataNascimento, LocalDate.now()).getYears();
    }

    public boolean temDireitoMeia() {
        return estudante || getIdade() >= 60;
    }

    public boolean podeAssistir(Filme filme) {
        return getIdade() >= filme.getClassificacao().getIdadeMinima();
    }

    @Override
    public String getDetalhes() {
        String nascimento = dataNascimento.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        return "Nascimento " + nascimento + " (" + getIdade() + " anos)" + (estudante ? " · Estudante" : "");
    }
}
