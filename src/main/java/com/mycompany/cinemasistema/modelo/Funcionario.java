package com.mycompany.cinemasistema.modelo;

public class Funcionario extends Pessoa {

    /**
     * Cargo do funcionário no balcão. O cargo define o que ele pode fazer no sistema.
     */
    public enum Cargo {

        ATENDENTE("Atendente", false),
        GERENTE("Gerente", true);

        private final String descricao;
        private final boolean gerencia;

        Cargo(String descricao, boolean gerencia) {
            this.descricao = descricao;
            this.gerencia = gerencia;
        }

        public String getDescricao() {
            return descricao;
        }

        /** Só o gerente cancela vendas já finalizadas. */
        public boolean podeCancelarVenda() {
            return gerencia;
        }

        /** Só o gerente vê os relatórios de faturamento. */
        public boolean podeVerRelatorios() {
            return gerencia;
        }

        /** Só o gerente cadastra filmes, salas, sessões, produtos e funcionários. */
        public boolean podeGerenciarCadastros() {
            return gerencia;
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
}
