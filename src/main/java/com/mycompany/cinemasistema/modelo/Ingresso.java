package com.mycompany.cinemasistema.modelo;

import java.math.BigDecimal;

public class Ingresso {

    public enum Tipo {

        INTEIRA("Inteira"),
        MEIA("Meia-entrada");

        private final String descricao;

        Tipo(String descricao) {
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

    private int id;
    private Sessao sessao;
    private String poltrona;
    private Tipo tipo;
    private BigDecimal preco;

    public Ingresso() {
    }

    public Ingresso(Sessao sessao, String poltrona, Tipo tipo, BigDecimal preco) {
        this.sessao = sessao;
        this.poltrona = poltrona;
        this.tipo = tipo;
        this.preco = preco;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Sessao getSessao() {
        return sessao;
    }

    public void setSessao(Sessao sessao) {
        this.sessao = sessao;
    }

    public String getPoltrona() {
        return poltrona;
    }

    public void setPoltrona(String poltrona) {
        this.poltrona = poltrona;
    }

    public Tipo getTipo() {
        return tipo;
    }

    public void setTipo(Tipo tipo) {
        this.tipo = tipo;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public void setPreco(BigDecimal preco) {
        this.preco = preco;
    }

    @Override
    public String toString() {
        return "Poltrona " + poltrona + " (" + tipo + ")";
    }
}
