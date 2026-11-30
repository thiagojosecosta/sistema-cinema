package com.mycompany.cinemasistema.modelo;

public enum SituacaoVenda {

    FINALIZADA("Finalizada"),
    CANCELADA("Cancelada");

    private final String descricao;

    SituacaoVenda(String descricao) {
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
