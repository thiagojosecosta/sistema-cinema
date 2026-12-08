package com.mycompany.cinemasistema.modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class Sessao {

    private int id;
    private Filme filme;
    private Sala sala;
    private LocalDateTime dataHora;
    private BigDecimal preco;

    public Sessao() {
    }

    public Sessao(Filme filme, Sala sala, LocalDateTime dataHora, BigDecimal preco) {
        this.filme = filme;
        this.sala = sala;
        this.dataHora = dataHora;
        this.preco = preco;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Filme getFilme() {
        return filme;
    }

    public void setFilme(Filme filme) {
        this.filme = filme;
    }

    public Sala getSala() {
        return sala;
    }

    public void setSala(Sala sala) {
        this.sala = sala;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public void setDataHora(LocalDateTime dataHora) {
        this.dataHora = dataHora;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public void setPreco(BigDecimal preco) {
        this.preco = preco;
    }

    /** Horário em que a sessão termina (início + duração do filme). */
    public LocalDateTime getTermino() {
        return dataHora.plusMinutes(filme.getDuracaoMinutos());
    }

    /** Ainda dá para vender ingresso: a sessão não começou. */
    public boolean estaAberta() {
        return dataHora.isAfter(LocalDateTime.now());
    }

    /** Preço do ingresso conforme o tipo (meia = metade). */
    public BigDecimal precoPara(Ingresso.Tipo tipo) {
        return tipo == Ingresso.Tipo.MEIA ? preco.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP) : preco;
    }

    @Override
    public String toString() {
        return filme.getTitulo() + " - " + sala + " - " + dataHora;
    }
}
