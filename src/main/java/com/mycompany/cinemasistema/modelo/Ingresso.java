package com.mycompany.cinemasistema.modelo;

import java.math.BigDecimal;

public class Ingresso {

    private int id;
    private Sessao sessao;
    private String poltrona;
    private TipoIngresso tipo;
    private BigDecimal preco;

    public Ingresso() {
    }

    public Ingresso(Sessao sessao, String poltrona, TipoIngresso tipo, BigDecimal preco) {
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

    public TipoIngresso getTipo() {
        return tipo;
    }

    public void setTipo(TipoIngresso tipo) {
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
