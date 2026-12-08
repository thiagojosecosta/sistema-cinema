package com.mycompany.cinemasistema.controle;

import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.modelo.Produto;
import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import com.mycompany.cinemasistema.dao.ProdutoDAO;
import java.math.BigDecimal;
import java.util.List;

/** Produtos da Bomboniere. */
public class ProdutoControle {

    private final Funcionario logado;
    private final ProdutoDAO produtoDAO = new ProdutoDAO();

    public ProdutoControle(Funcionario logado) {
        this.logado = logado;
    }

    public List<Produto> listar() {
        return produtoDAO.listar();
    }

    public void salvar(Produto produto) {
        logado.exigirGerente("cadastrar produtos");
        if (produto.getNome() == null || produto.getNome().isBlank()) {
            throw new RegraNegocioException("Informe o nome do produto.");
        }
        if (produto.getCategoria() == null) {
            throw new RegraNegocioException("Escolha a categoria do produto.");
        }
        if (produto.getPreco() == null || produto.getPreco().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraNegocioException("Informe o preço do produto.");
        }
        if (produto.getEstoque() < 0) {
            throw new RegraNegocioException("O estoque não pode ser negativo.");
        }
        if (produto.getId() == 0) {
            produtoDAO.inserir(produto);
        } else {
            produtoDAO.atualizar(produto);
        }
    }

    /** Produto já vendido não é apagado: só sai do cardápio. */
    public void excluir(Produto produto) {
        logado.exigirGerente("excluir produtos");
        produtoDAO.excluir(produto);
    }
}
