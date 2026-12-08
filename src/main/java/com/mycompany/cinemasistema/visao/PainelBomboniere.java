package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.controle.ProdutoControle;
import com.mycompany.cinemasistema.modelo.Produto;
import com.mycompany.cinemasistema.visao.componentes.Formato;
import com.mycompany.cinemasistema.visao.componentes.PainelLista;
import com.mycompany.cinemasistema.visao.componentes.TabelaPadrao.Coluna;
import com.mycompany.cinemasistema.visao.componentes.Tema;
import java.util.List;
import javax.swing.JComboBox;

/** Produtos da Bomboniere: combos, pipocas, bebidas e doces, com o estoque. */
public class PainelBomboniere extends PainelLista<Produto> {

    private static final int ESTOQUE_BAIXO = 10;

    private final TelaPrincipal tela;
    private final ProdutoControle controle;

    public PainelBomboniere(TelaPrincipal tela, ProdutoControle controle) {
        super("Bomboniere", "Buscar por nome", List.of(
                Coluna.<Produto>numero("ID", 50, Produto::getId),
                Coluna.<Produto>texto("Produto", 280, Produto::getNome),
                Coluna.<Produto>texto("Categoria", 120, p -> p.getCategoria().toString()),
                Coluna.<Produto>moeda("Preço", 100, Produto::getPreco),
                Coluna.<Produto>numero("Estoque", 90, Produto::getEstoque),
                Coluna.<Produto>situacao("Situação", 130, PainelBomboniere::situacao, texto -> switch (texto) {
                    case "Esgotado" -> Tema.Tom.PERIGO;
                    case "Estoque baixo" -> Tema.Tom.ALERTA;
                    default -> Tema.Tom.SUCESSO;
                })),
                Produto::getId,
                Produto::getNome);
        this.tela = tela;
        this.controle = controle;

        definirAcaoPrincipal("+ Novo produto", "Cadastrar um produto (Ctrl+N)");
        aoNovo(() -> abrir(null));
        tabela.setMensagemVazia("Nenhum produto cadastrado.");

        JComboBox<Object> filtro = new JComboBox<>();
        filtro.addItem("Todas as categorias");
        for (Produto.Categoria categoria : Produto.Categoria.values()) {
            filtro.addItem(categoria);
        }
        filtro.addActionListener(e -> setFiltroExtra(filtro.getSelectedItem() instanceof Produto.Categoria categoria
                ? p -> p.getCategoria() == categoria : p -> true));
        adicionarFiltro(filtro);

        Acao editar = criarAcao("Editar", "Editar o produto selecionado (Enter ou duplo clique)", p -> true);
        editar.aoExecutar(this::abrir);
        tabela.aoAbrir(this::abrir);
        Acao excluir = criarAcao("Excluir", "Excluir o produto selecionado (Delete). "
                + "Produtos já vendidos só saem do cardápio.", p -> true);
        excluir.aoExecutar(this::excluir);
        tabela.aoExcluir(this::excluir);
    }

    private static String situacao(Produto produto) {
        if (produto.getEstoque() == 0) {
            return "Esgotado";
        }
        return produto.getEstoque() <= ESTOQUE_BAIXO ? "Estoque baixo" : "Disponível";
    }

    public void atualizar() {
        mostrar(controle.listar());
    }

    @Override
    protected String resumir(List<Produto> produtos) {
        long baixo = produtos.stream().filter(p -> p.getEstoque() <= ESTOQUE_BAIXO).count();
        return Formato.plural(produtos.size(), "produto", "produtos") + "  ·  "
                + Formato.plural(baixo, "com estoque baixo", "com estoque baixo");
    }

    private void abrir(Produto existente) {
        DialogoProduto dialogo = new DialogoProduto(tela, existente, controle::salvar);
        if (dialogo.exibir()) {
            String nome = dialogo.getResultado().getNome();
            tela.informar(existente == null ? "Produto “" + nome + "” cadastrado." : "Produto “" + nome + "” salvo.");
            tela.atualizarTudo();
        }
    }

    private void excluir(Produto produto) {
        boolean confirmado = tela.confirmar("Excluir produto", "Excluir “" + produto.getNome() + "”?\n"
                + "Se ele já foi vendido, só sai do cardápio (o histórico continua).", "Excluir", true);
        if (confirmado && tela.executar(() -> controle.excluir(produto))) {
            tela.informar("Produto “" + produto.getNome() + "” excluído.");
            tela.atualizarTudo();
        }
    }
}
