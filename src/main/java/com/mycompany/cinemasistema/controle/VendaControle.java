package com.mycompany.cinemasistema.controle;

import com.mycompany.cinemasistema.modelo.Cliente;
import com.mycompany.cinemasistema.modelo.Filme;
import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.modelo.Ingresso;
import com.mycompany.cinemasistema.modelo.ItemBomboniere;
import com.mycompany.cinemasistema.modelo.Produto;
import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import com.mycompany.cinemasistema.modelo.Sessao;
import com.mycompany.cinemasistema.modelo.Venda;
import com.mycompany.cinemasistema.dao.SessaoDAO;
import com.mycompany.cinemasistema.dao.VendaDAO;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VendaControle {

    private final Funcionario logado;
    private final VendaDAO vendaDAO = new VendaDAO();
    private final SessaoDAO sessaoDAO = new SessaoDAO();

    public VendaControle(Funcionario logado) {
        this.logado = logado;
    }

    public Venda iniciarVenda() {
        return new Venda(null, logado, null);
    }

    public Ingresso adicionarIngresso(Venda venda, Sessao sessao, String poltrona, Ingresso.Tipo tipo) {
        if (sessao == null) {
            throw new RegraNegocioException("Escolha a sessão.");
        }
        if (!sessao.estaAberta()) {
            throw new RegraNegocioException("Essa sessão já começou: não é mais possível vender ingressos.");
        }
        String lugar = poltrona == null ? "" : poltrona.trim().toUpperCase();
        if (!sessao.getSala().temPoltrona(lugar)) {
            throw new RegraNegocioException("A poltrona " + lugar + " não existe na " + sessao.getSala() + ".");
        }
        for (Ingresso ingresso : venda.getIngressos()) {
            if (ingresso.getSessao().getId() == sessao.getId() && ingresso.getPoltrona().equals(lugar)) {
                throw new RegraNegocioException("A poltrona " + lugar + " já está nesta venda.");
            }
        }
        if (sessaoDAO.poltronasOcupadas(sessao).contains(lugar)) {
            throw new RegraNegocioException("A poltrona " + lugar + " já foi vendida.");
        }
        Ingresso.Tipo tipoIngresso = tipo == null ? Ingresso.Tipo.INTEIRA : tipo;
        Ingresso ingresso = new Ingresso(sessao, lugar, tipoIngresso, sessao.precoPara(tipoIngresso));
        venda.adicionarIngresso(ingresso);
        return ingresso;
    }

    public void removerIngresso(Venda venda, Ingresso ingresso) {
        venda.getIngressos().remove(ingresso);
        venda.setTotal(venda.calcularTotal());
    }

    public void definirCliente(Venda venda, Cliente cliente) {
        if (cliente == null || cliente.getId() == 0) {
            throw new RegraNegocioException("Escolha um cliente cadastrado.");
        }
        venda.setCliente(cliente);
    }

    public void removerCliente(Venda venda) {
        venda.setCliente(null);
    }

    public List<String> filmesParaConferirIdade(Venda venda) {
        List<String> filmes = new ArrayList<>();
        if (venda.getCliente() == null) {
            for (Ingresso ingresso : venda.getIngressos()) {
                Filme filme = ingresso.getSessao().getFilme();
                String descricao = "“" + filme.getTitulo() + "” (" + filme.getClassificacao() + ")";
                if (filme.getClassificacao() != Filme.Classificacao.LIVRE && !filmes.contains(descricao)) {
                    filmes.add(descricao);
                }
            }
        }
        return filmes;
    }

    public void adicionarItem(Venda venda, Produto produto, int quantidade) {
        if (produto == null) {
            throw new RegraNegocioException("Escolha o produto.");
        }
        if (quantidade <= 0) {
            throw new RegraNegocioException("A quantidade precisa ser maior que zero.");
        }
        ItemBomboniere existente = null;
        for (ItemBomboniere item : venda.getItensBomboniere()) {
            if (item.getProduto().getId() == produto.getId()) {
                existente = item;
            }
        }
        int total = quantidade + (existente == null ? 0 : existente.getQuantidade());
        if (total > produto.getEstoque()) {
            throw new RegraNegocioException("Só há " + produto.getEstoque() + " unidade(s) de “" + produto.getNome() + "”.");
        }
        if (existente == null) {
            venda.adicionarItem(new ItemBomboniere(produto, quantidade, produto.getPreco()));
        } else {
            existente.setQuantidade(total);
            venda.setTotal(venda.calcularTotal());
        }
    }

    public void diminuirItem(Venda venda, Produto produto) {
        for (ItemBomboniere item : venda.getItensBomboniere()) {
            if (item.getProduto().getId() == produto.getId()) {
                if (item.getQuantidade() > 1) {
                    item.setQuantidade(item.getQuantidade() - 1);
                    venda.setTotal(venda.calcularTotal());
                } else {
                    removerItem(venda, item);
                }
                return;
            }
        }
    }

    public void removerItem(Venda venda, ItemBomboniere item) {
        venda.getItensBomboniere().remove(item);
        venda.setTotal(venda.calcularTotal());
    }

    public void finalizar(Venda venda, Venda.FormaPagamento formaPagamento, boolean idadeConferida) {
        Cliente cliente = venda.getCliente();
        if (venda.getIngressos().isEmpty() && venda.getItensBomboniere().isEmpty()) {
            throw new RegraNegocioException("Adicione pelo menos um ingresso ou um produto da bomboniere.");
        }
        if (formaPagamento == null) {
            throw new RegraNegocioException("Escolha a forma de pagamento.");
        }
        Map<Integer, Integer> meiasPorSessao = new HashMap<>();
        for (Ingresso ingresso : venda.getIngressos()) {
            Sessao sessao = ingresso.getSessao();
            if (!sessao.estaAberta()) {
                throw new RegraNegocioException("A sessão de " + sessao.getFilme().getTitulo() + " já começou.");
            }
            if (cliente == null) {
                if (ingresso.getTipo() == Ingresso.Tipo.MEIA) {
                    throw new RegraNegocioException("Meia-entrada só com o cliente identificado pelo CPF "
                            + "(é preciso saber se é estudante ou tem 60 anos ou mais).");
                }
                if (sessao.getFilme().getClassificacao() != Filme.Classificacao.LIVRE && !idadeConferida) {
                    throw new RegraNegocioException("Confira o documento do cliente: “" + sessao.getFilme().getTitulo()
                            + "” é para " + sessao.getFilme().getClassificacao() + ".");
                }
                continue;
            }
            if (!cliente.podeAssistir(sessao.getFilme())) {
                throw new RegraNegocioException(cliente.getNome() + " tem " + cliente.getIdade() + " anos e “"
                        + sessao.getFilme().getTitulo() + "” é para " + sessao.getFilme().getClassificacao() + ".");
            }
            if (ingresso.getTipo() == Ingresso.Tipo.MEIA) {
                if (!cliente.temDireitoMeia()) {
                    throw new RegraNegocioException(cliente.getNome() + " não tem direito a meia-entrada "
                            + "(só estudantes e pessoas com 60 anos ou mais).");
                }
                if (meiasPorSessao.merge(sessao.getId(), 1, Integer::sum) > 1) {
                    throw new RegraNegocioException("A meia-entrada é pessoal: só uma por cliente em cada sessão.");
                }
            }
        }
        venda.setFormaPagamento(formaPagamento);
        venda.setFuncionario(logado);
        venda.setDataHora(LocalDateTime.now());
        venda.setSituacao(Venda.Situacao.FINALIZADA);
        venda.setTotal(venda.calcularTotal());
        vendaDAO.registrar(venda);
    }

    public List<Venda> listar() {
        return vendaDAO.listar();
    }

    public void carregarItens(Venda venda) {
        vendaDAO.carregarItens(venda);
    }

    public void cancelar(Venda venda) {
        logado.exigirGerente("cancelar vendas");
        if (venda.isCancelada()) {
            throw new RegraNegocioException("Essa venda já está cancelada.");
        }
        vendaDAO.carregarItens(venda);
        for (Ingresso ingresso : venda.getIngressos()) {
            if (!ingresso.getSessao().estaAberta()) {
                throw new RegraNegocioException("A sessão de " + ingresso.getSessao().getFilme().getTitulo()
                        + " já começou: essa venda não pode mais ser cancelada.");
            }
        }
        vendaDAO.cancelar(venda);
    }

    public Object[] resumoDeHoje() {
        return vendaDAO.resumoDeHoje();
    }

    public enum Periodo {
        HOJE("Hoje"),
        SETE_DIAS("Últimos 7 dias"),
        MES("Este mês"),
        TUDO("Todo o período");

        private final String descricao;

        Periodo(String descricao) {
            this.descricao = descricao;
        }

        public LocalDate inicio() {
            LocalDate hoje = LocalDate.now();
            return switch (this) {
                case HOJE -> hoje;
                case SETE_DIAS -> hoje.minusDays(6);
                case MES -> hoje.withDayOfMonth(1);
                case TUDO -> LocalDate.of(2000, 1, 1);
            };
        }

        public LocalDate fim() {
            return this == TUDO ? LocalDate.of(2999, 12, 31) : LocalDate.now();
        }

        @Override
        public String toString() {
            return descricao;
        }
    }

    public List<Object[]> faturamentoPorFilme(Periodo periodo) {
        logado.exigirGerente("ver os relatórios");
        return vendaDAO.faturamentoPorFilme(periodo.inicio(), periodo.fim());
    }

    public List<Object[]> faturamentoBomboniere(Periodo periodo) {
        logado.exigirGerente("ver os relatórios");
        return vendaDAO.faturamentoBomboniere(periodo.inicio(), periodo.fim());
    }

    public List<Object[]> faturamentoDiario(Periodo periodo) {
        logado.exigirGerente("ver os relatórios");
        return vendaDAO.faturamentoDiario(periodo.inicio(), periodo.fim());
    }

    public Object[] canceladas(Periodo periodo) {
        logado.exigirGerente("ver os relatórios");
        return vendaDAO.canceladas(periodo.inicio(), periodo.fim());
    }

    public Funcionario getLogado() {
        return logado;
    }
}
