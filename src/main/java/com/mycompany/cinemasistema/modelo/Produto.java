package com.mycompany.cinemasistema.modelo;

import java.math.BigDecimal;

public class Produto {

    public enum Categoria {

        COMBO("Combo"),
        PIPOCA("Pipoca"),
        BEBIDA("Bebida"),
        DOCE("Doce");

        private final String descricao;

        Categoria(String descricao) {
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
    private String nome;
    private Categoria categoria;
    private BigDecimal preco;
    private int estoque;

    public Produto() {
    }

    public Produto(String nome, Categoria categoria, BigDecimal preco, int estoque) {
        this.nome = nome;
        this.categoria = categoria;
        this.preco = preco;
        this.estoque = estoque;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public void setPreco(BigDecimal preco) {
        this.preco = preco;
    }

    public int getEstoque() {
        return estoque;
    }

    public void setEstoque(int estoque) {
        this.estoque = estoque;
    }

    @Override
    public String toString() {
        return nome;
    }
}
