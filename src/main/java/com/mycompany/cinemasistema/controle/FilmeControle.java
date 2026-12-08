package com.mycompany.cinemasistema.controle;

import com.mycompany.cinemasistema.modelo.Filme;
import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import com.mycompany.cinemasistema.dao.FilmeDAO;
import java.util.List;

/** Filmes: a entidade principal do sistema. */
public class FilmeControle {

    private final Funcionario logado;
    private final FilmeDAO filmeDAO = new FilmeDAO();

    public FilmeControle(Funcionario logado) {
        this.logado = logado;
    }

    public List<Filme> listar() {
        return filmeDAO.listar();
    }

    /** Cadastra (id 0) ou atualiza o filme. */
    public void salvar(Filme filme) {
        logado.exigirGerente("cadastrar filmes");
        if (filme.getTitulo() == null || filme.getTitulo().isBlank()) {
            throw new RegraNegocioException("Informe o título do filme.");
        }
        if (filme.getGenero() == null || filme.getGenero().isBlank()) {
            throw new RegraNegocioException("Informe o gênero do filme.");
        }
        if (filme.getDuracaoMinutos() <= 0 || filme.getDuracaoMinutos() > 600) {
            throw new RegraNegocioException("A duração deve ficar entre 1 e 600 minutos.");
        }
        if (filme.getClassificacao() == null) {
            throw new RegraNegocioException("Escolha a classificação indicativa.");
        }
        if (filme.getId() == 0) {
            filmeDAO.inserir(filme);
        } else {
            filmeDAO.atualizar(filme);
        }
    }

    public void excluir(Filme filme) {
        logado.exigirGerente("excluir filmes");
        filmeDAO.excluir(filme);
    }
}
