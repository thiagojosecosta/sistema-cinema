package com.mycompany.cinemasistema.modelo;

public enum CategoriaProduto {

    COMBO("Combo"),
    PIPOCA("Pipoca"),
    BEBIDA("Bebida"),
    DOCE("Doce");

    private final String descricao;

    CategoriaProduto(String descricao) {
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
