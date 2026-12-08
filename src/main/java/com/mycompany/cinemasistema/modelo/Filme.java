package com.mycompany.cinemasistema.modelo;

public class Filme {

    public enum Situacao {

        EM_CARTAZ("Em cartaz"),
        FORA_DE_CARTAZ("Fora de cartaz");

        private final String descricao;

        Situacao(String descricao) {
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

    /**
     * Classificação indicativa do filme, com a idade mínima para assistir.
     */
    public enum Classificacao {

        LIVRE("Livre", 0),
        DEZ("10 anos", 10),
        DOZE("12 anos", 12),
        QUATORZE("14 anos", 14),
        DEZESSEIS("16 anos", 16),
        DEZOITO("18 anos", 18);

        private final String descricao;
        private final int idadeMinima;

        Classificacao(String descricao, int idadeMinima) {
            this.descricao = descricao;
            this.idadeMinima = idadeMinima;
        }

        public String getDescricao() {
            return descricao;
        }

        public int getIdadeMinima() {
            return idadeMinima;
        }

        @Override
        public String toString() {
            return descricao;
        }
    }

    private int id;
    private String titulo;
    private String genero;
    private int duracaoMinutos;
    private Classificacao classificacao;
    private String sinopse;
    private Situacao situacao = Situacao.EM_CARTAZ;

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

    public Situacao getSituacao() {
        return situacao;
    }

    public void setSituacao(Situacao situacao) {
        this.situacao = situacao;
    }

    @Override
    public String toString() {
        return titulo + " (" + classificacao + ")";
    }
}
