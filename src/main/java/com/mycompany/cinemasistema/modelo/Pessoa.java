package com.mycompany.cinemasistema.modelo;

public abstract class Pessoa {

    private int id;
    private String nome;
    private String cpf;
    private String telefone;
    private String email;

    protected Pessoa() {
    }

    protected Pessoa(String nome, String cpf, String telefone) {
        this.nome = nome;
        this.cpf = cpf;
        this.telefone = telefone;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) {
        this.cpf = cpf;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    /** "Cliente", "Atendente" ou "Gerente". */
    public abstract String getTipo();

    /** Os dados que só o tipo dessa pessoa tem, em uma linha (cada subclasse monta o seu). */
    public abstract String getDetalhes();

    @Override
    public String toString() {
        return nome;
    }
}
