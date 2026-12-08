package com.mycompany.cinemasistema.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Venda {

    public enum Situacao {

        FINALIZADA("Finalizada"),
        CANCELADA("Cancelada");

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

    public enum FormaPagamento {

        DINHEIRO("Dinheiro"),
        PIX("Pix"),
        CARTAO_DEBITO("Cartão de débito"),
        CARTAO_CREDITO("Cartão de crédito");

        private final String descricao;

        FormaPagamento(String descricao) {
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
    private Cliente cliente;
    private Funcionario funcionario;
    private LocalDateTime dataHora;
    private FormaPagamento formaPagamento;
    private Situacao situacao = Situacao.FINALIZADA;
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

    /** Nome para as telas: a venda pode ser feita sem identificar o cliente. */
    public String getNomeCliente() {
        return cliente == null ? "Não identificado" : cliente.getNome();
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

    public Situacao getSituacao() {
        return situacao;
    }

    public void setSituacao(Situacao situacao) {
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

    public void adicionarIngresso(Ingresso ingresso) {
        ingressos.add(ingresso);
        total = calcularTotal();
    }

    public void adicionarItem(ItemBomboniere item) {
        itensBomboniere.add(item);
        total = calcularTotal();
    }

    /** Total = soma dos ingressos + soma dos itens da bomboniere. */
    public BigDecimal calcularTotal() {
        BigDecimal soma = BigDecimal.ZERO;
        for (Ingresso ingresso : ingressos) {
            soma = soma.add(ingresso.getPreco());
        }
        for (ItemBomboniere item : itensBomboniere) {
            soma = soma.add(item.getSubtotal());
        }
        return soma;
    }

    public boolean isCancelada() {
        return situacao == Situacao.CANCELADA;
    }

    @Override
    public String toString() {
        return "Venda " + id + " - " + getNomeCliente();
    }
}
