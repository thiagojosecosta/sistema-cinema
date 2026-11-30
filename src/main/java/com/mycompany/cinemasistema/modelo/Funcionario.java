package com.mycompany.cinemasistema.modelo;

public abstract class Funcionario extends Pessoa {

    private String matricula;
    private String senhaHash;
    private String turno;

    protected Funcionario() {
    }

    protected Funcionario(String nome, String cpf, String telefone, String matricula, String turno) {
        super(nome, cpf, telefone);
        this.matricula = matricula;
        this.turno = turno;
    }

    public String getMatricula() {
        return matricula;
    }

    public void setMatricula(String matricula) {
        this.matricula = matricula;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public void setSenhaHash(String senhaHash) {
        this.senhaHash = senhaHash;
    }

    public String getTurno() {
        return turno;
    }

    public void setTurno(String turno) {
        this.turno = turno;
    }
}
