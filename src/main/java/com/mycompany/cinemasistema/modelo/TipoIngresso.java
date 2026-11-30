package com.mycompany.cinemasistema.modelo;

public enum TipoIngresso {

    INTEIRA("Inteira"),
    MEIA("Meia-entrada");

    private final String descricao;

    TipoIngresso(String descricao) {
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
