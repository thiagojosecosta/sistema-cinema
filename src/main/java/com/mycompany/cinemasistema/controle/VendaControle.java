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

/**
 * A operação principal do cinema. A venda é montada em etapas, como no balcão:
 * sessão e poltronas → cliente (CPF, opcional) → bomboniere → pagamento.
 * Dá para vender só ingressos, só bomboniere ou os dois.
 * Enquanto não é finalizada, a venda fica só na memória; ao finalizar, tudo é
 * gravado de uma vez numa transação (VendaDAO.registrar).
 */
public class VendaControle {

    private final Funcionario logado;
    private final VendaDAO vendaDAO = new VendaDAO();
    private final SessaoDAO sessaoDAO = new SessaoDAO();

    public VendaControle(Funcionario logado) {
        this.logado = logado;
    }

    /** Começa uma venda nova, feita pelo funcionário logado. */
    public Venda iniciarVenda() {
        return new Venda(null, logado, null);
    }

    /** Etapa 1: escolhe uma poltrona da sessão. O preço sai da sessão (meia = metade). */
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

    /** Etapa 2 (opcional): o cliente, encontrado pelo CPF (PessoaControle.buscarClientePorCpf). */
    public void definirCliente(Venda venda, Cliente cliente) {
        if (cliente == null || cliente.getId() == 0) {
            throw new RegraNegocioException("Escolha um cliente cadastrado.");
        }
        venda.setCliente(cliente);
    }

    /** Tira o cliente da venda: ela segue sem identificação. */
    public void removerCliente(Venda venda) {
        venda.setCliente(null);
    }

    /**
     * Sem cliente identificado não dá para saber a idade: devolve os filmes da venda que não são
     * livres, para o atendente conferir o documento antes de finalizar. Com cliente, a lista é vazia.
     */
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

    /** Etapa 3: Bomboniere. O mesmo produto adicionado de novo soma na quantidade. */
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

    /** Tira uma unidade do produto da venda; com a última, o item sai da venda. */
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

    /**
     * Etapa 4: confere tudo e grava. Regras:
     * <ul>
     * <li>precisa de pelo menos um item (ingresso ou bomboniere) e da forma de pagamento;</li>
     * <li>as sessões ainda não podem ter começado;</li>
     * <li>com cliente, ele precisa ter idade para a classificação do filme;</li>
     * <li>sem cliente, o atendente confirma que conferiu o documento (idadeConferida)
     * para filmes que não são livres, e não há meia-entrada;</li>
     * <li>meia-entrada é pessoal: só para estudante ou 60+, e uma por sessão.</li>
     * </ul>
     */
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

    /** Carrega os ingressos e os itens da venda (para a tela de detalhes e o cancelamento). */
    public void carregarItens(Venda venda) {
        vendaDAO.carregarItens(venda);
    }

    /**
     * Encerramento da operação: cancela a venda, libera as poltronas e devolve os
     * produtos ao estoque. Só o gerente cancela, e só antes de a sessão começar.
     */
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

    // ---------- Relatórios ----------

    /** Para a tela inicial (todos): sessões que ainda vão começar hoje, ingressos e faturamento de hoje. */
    public Object[] resumoDeHoje() {
        return vendaDAO.resumoDeHoje();
    }

    /** Período dos relatórios do gerente, contado a partir de hoje. */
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

    /** Título, ingressos, meias, faturamento. */
    public List<Object[]> faturamentoPorFilme(Periodo periodo) {
        logado.exigirGerente("ver os relatórios");
        return vendaDAO.faturamentoPorFilme(periodo.inicio(), periodo.fim());
    }

    /** Produto, categoria, quantidade vendida, faturamento, estoque atual. */
    public List<Object[]> faturamentoBomboniere(Periodo periodo) {
        logado.exigirGerente("ver os relatórios");
        return vendaDAO.faturamentoBomboniere(periodo.inicio(), periodo.fim());
    }

    /** Dia, quantidade de vendas, faturamento. */
    public List<Object[]> faturamentoDiario(Periodo periodo) {
        logado.exigirGerente("ver os relatórios");
        return vendaDAO.faturamentoDiario(periodo.inicio(), periodo.fim());
    }

    /** Quantidade e valor das vendas canceladas no período. */
    public Object[] canceladas(Periodo periodo) {
        logado.exigirGerente("ver os relatórios");
        return vendaDAO.canceladas(periodo.inicio(), periodo.fim());
    }

    /** Quem está usando o sistema (o relatório impresso mostra quem emitiu). */
    public Funcionario getLogado() {
        return logado;
    }
}
