package com.mycompany.cinemasistema.modelo;

public enum SituacaoFilme {

    EM_CARTAZ("Em cartaz"),
    FORA_DE_CARTAZ("Fora de cartaz");

    private final String descricao;

    SituacaoFilme(String descricao) {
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
