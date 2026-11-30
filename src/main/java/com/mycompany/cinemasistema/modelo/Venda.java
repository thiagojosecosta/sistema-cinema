package com.mycompany.cinemasistema.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Venda {

    private int id;
    private Cliente cliente;
    private Funcionario funcionario;
    private LocalDateTime dataHora;
    private FormaPagamento formaPagamento;
    private SituacaoVenda situacao = SituacaoVenda.FINALIZADA;
    private BigDecimal total = BigDecimal.ZERO;
    private List<Ingresso> ingressos = new ArrayList<>();
    private List<ItemBomboniere> itensBomboniere = new ArrayList<>();

    public Venda() {
    }

    public Venda(Cliente cliente, Funcionario funcionario, LocalDateTime dataHora) {
        this.cliente = cliente;
        this.funcionario = funcionario;
        this.dataHora = dataHora;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public Funcionario getFuncionario() {
        return funcionario;
    }

    public void setFuncionario(Funcionario funcionario) {
        this.funcionario = funcionario;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public void setDataHora(LocalDateTime dataHora) {
        this.dataHora = dataHora;
    }

    public FormaPagamento getFormaPagamento() {
        return formaPagamento;
    }

    public void setFormaPagamento(FormaPagamento formaPagamento) {
        this.formaPagamento = formaPagamento;
    }

    public SituacaoVenda getSituacao() {
        return situacao;
    }

    public void setSituacao(SituacaoVenda situacao) {
        this.situacao = situacao;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public List<Ingresso> getIngressos() {
        return ingressos;
    }

    public void setIngressos(List<Ingresso> ingressos) {
        this.ingressos = ingressos;
    }

    public List<ItemBomboniere> getItensBomboniere() {
        return itensBomboniere;
    }

    public void setItensBomboniere(List<ItemBomboniere> itensBomboniere) {
        this.itensBomboniere = itensBomboniere;
    }

    @Override
    public String toString() {
        return "Venda " + id + " - " + cliente;
    }
}
