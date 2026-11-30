package com.mycompany.cinemasistema.modelo;

public class Filme {

    private int id;
    private String titulo;
    private String genero;
    private int duracaoMinutos;
    private Classificacao classificacao;
    private String sinopse;
    private SituacaoFilme situacao = SituacaoFilme.EM_CARTAZ;

    public Filme() {
    }

    public Filme(String titulo, String genero, int duracaoMinutos, Classificacao classificacao) {
        this.titulo = titulo;
        this.genero = genero;
        this.duracaoMinutos = duracaoMinutos;
        this.classificacao = classificacao;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getGenero() {
        return genero;
    }

    public void setGenero(String genero) {
        this.genero = genero;
    }

    public int getDuracaoMinutos() {
        return duracaoMinutos;
    }

    public void setDuracaoMinutos(int duracaoMinutos) {
        this.duracaoMinutos = duracaoMinutos;
    }

    public Classificacao getClassificacao() {
        return classificacao;
    }

    public void setClassificacao(Classificacao classificacao) {
        this.classificacao = classificacao;
    }

    public String getSinopse() {
        return sinopse;
    }

    public void setSinopse(String sinopse) {
        this.sinopse = sinopse;
    }

    public SituacaoFilme getSituacao() {
        return situacao;
    }

    public void setSituacao(SituacaoFilme situacao) {
        this.situacao = situacao;
    }

    @Override
    public String toString() {
        return titulo + " (" + classificacao + ")";
    }
}
