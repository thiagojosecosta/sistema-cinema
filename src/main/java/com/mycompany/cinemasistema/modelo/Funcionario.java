package com.mycompany.cinemasistema.modelo;

public class Funcionario extends Pessoa {

    /**
     * Cargo do funcionário: o gerente pode tudo; o atendente vende e cadastra clientes.
     * No banco, o cargo fica na coluna tipo da tabela pessoa.
     */
    public enum Cargo {

        ATENDENTE("Atendente"),
        GERENTE("Gerente");

        private final String descricao;

        Cargo(String descricao) {
            this.descricao = descricao;
        }

        public String getDescricao() {
            return descricao;
        }

        @Override
        public String toString() {
            return descricao;
        }
    }

    private String matricula;
    private String senhaHash;
    private String turno;
    private Cargo cargo;

    public Funcionario() {
    }

    public Funcionario(String nome, String cpf, String telefone, String matricula, String turno, Cargo cargo) {
        super(nome, cpf, telefone);
        this.matricula = matricula;
        this.turno = turno;
        this.cargo = cargo;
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

    public Cargo getCargo() {
        return cargo;
    }

    public void setCargo(Cargo cargo) {
        this.cargo = cargo;
    }

    @Override
    public String getTipo() {
        return cargo == null ? "Funcionário" : cargo.getDescricao();
    }

    /**
     * Barra a ação se o funcionário não for gerente.
     * Ex.: logado.exigirGerente("cancelar vendas") → "Apenas o gerente pode cancelar vendas."
     */
    public void exigirGerente(String acao) {
        if (cargo != Cargo.GERENTE) {
            throw new RegraNegocioException("Apenas o gerente pode " + acao + ".");
        }
    }

    @Override
    public String getDetalhes() {
        return "Matrícula " + matricula + " · Turno da " + (turno == null ? "-" : turno.toLowerCase());
    }
}
