package com.mycompany.cinemasistema.controle;

import com.mycompany.cinemasistema.modelo.Filme;
import com.mycompany.cinemasistema.modelo.Funcionario;
import com.mycompany.cinemasistema.modelo.RegraNegocioException;
import com.mycompany.cinemasistema.modelo.Sala;
import com.mycompany.cinemasistema.modelo.Sessao;
import com.mycompany.cinemasistema.dao.SalaDAO;
import com.mycompany.cinemasistema.dao.SessaoDAO;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public class SessaoControle {

    public static final String[] TIPOS_SALA = {"2D", "3D", "VIP"};

    private final Funcionario logado;
    private final SessaoDAO sessaoDAO = new SessaoDAO();
    private final SalaDAO salaDAO = new SalaDAO();

    public SessaoControle(Funcionario logado) {
        this.logado = logado;
    }

    public List<Sessao> listar() {
        return sessaoDAO.listar();
    }

    public List<Sessao> listarAbertas() {
        return sessaoDAO.listarAbertas();
    }

    public Set<String> poltronasOcupadas(Sessao sessao) {
        return sessaoDAO.poltronasOcupadas(sessao);
    }

    public void salvar(Sessao sessao) {
        logado.exigirGerente("cadastrar sessões");
        if (sessao.getFilme() == null || sessao.getSala() == null) {
            throw new RegraNegocioException("Escolha o filme e a sala.");
        }
        if (sessao.getFilme().getSituacao() != Filme.Situacao.EM_CARTAZ) {
            throw new RegraNegocioException("“" + sessao.getFilme().getTitulo() + "” está fora de cartaz.");
        }
        if (sessao.getDataHora() == null || !sessao.getDataHora().isAfter(LocalDateTime.now())) {
            throw new RegraNegocioException("A sessão precisa ter data e horário no futuro.");
        }
        if (sessao.getPreco() == null || sessao.getPreco().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraNegocioException("Informe o preço da inteira.");
        }
        if (sessao.getId() == 0) {
            sessaoDAO.inserir(sessao);
        } else {
            sessaoDAO.atualizar(sessao);
        }
    }

    public void excluir(Sessao sessao) {
        logado.exigirGerente("excluir sessões");
        sessaoDAO.excluir(sessao);
    }

    public List<Sala> listarSalas() {
        return salaDAO.listar();
    }

    public void salvarSala(Sala sala) {
        logado.exigirGerente("cadastrar salas");
        if (sala.getNumero() <= 0) {
            throw new RegraNegocioException("Informe o número da sala.");
        }
        if (!List.of(TIPOS_SALA).contains(sala.getTipo())) {
            throw new RegraNegocioException("Escolha o tipo da sala: 2D, 3D ou VIP.");
        }
        if (sala.getFileiras() < 1 || sala.getFileiras() > 26) {
            throw new RegraNegocioException("A sala deve ter de 1 a 26 fileiras (A a Z).");
        }
        if (sala.getPoltronasPorFileira() < 1 || sala.getPoltronasPorFileira() > 30) {
            throw new RegraNegocioException("Cada fileira deve ter de 1 a 30 poltronas.");
        }
        if (sala.getId() == 0) {
            salaDAO.inserir(sala);
        } else {
            salaDAO.atualizar(sala);
        }
    }

    public void excluirSala(Sala sala) {
        logado.exigirGerente("excluir salas");
        salaDAO.excluir(sala);
    }
}
