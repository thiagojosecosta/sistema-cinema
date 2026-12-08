package com.mycompany.cinemasistema.visao;

import com.mycompany.cinemasistema.modelo.Produto;
import com.mycompany.cinemasistema.visao.componentes.CampoMascara;
import com.mycompany.cinemasistema.visao.componentes.DialogoFormulario;
import java.awt.Window;
import java.util.function.Consumer;
import javax.swing.JComboBox;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/** Formulário de produto da Bomboniere. */
public class DialogoProduto extends DialogoFormulario {

    private final JTextField nome = new JTextField(26);
    private final JComboBox<Produto.Categoria> categoria = new JComboBox<>(Produto.Categoria.values());
    private final CampoMascara preco = new CampoMascara(CampoMascara.Tipo.DINHEIRO);
    private final JSpinner estoque = new JSpinner(new SpinnerNumberModel(0, 0, 9999, 1));
    private final Campo campoNome;
    private final Campo campoPreco;
    private final Produto existente;
    private final Consumer<Produto> salvar;
    private Produto resultado;

    public DialogoProduto(Window dono, Produto existente, Consumer<Produto> salvar) {
        super(dono,
                existente == null ? "Novo produto" : "Editar produto",
                existente == null ? "Preencha os dados do produto." : "Altere o que precisar e clique em Salvar.",
                "Salvar");
        this.existente = existente;
        this.salvar = salvar;

        campoNome = adicionarCampo("Nome", nome, "Ex.: Pipoca grande");
        adicionarCampo("Categoria", categoria, "Combo, pipoca, bebida ou doce", false);
        campoPreco = adicionarCampo("Preço (R$)", preco, "Digite só os números, ex.: 2200 vira 22,00", false);
        adicionarCampo("Estoque", estoque, "Quantidade disponível agora", false);

        if (existente != null) {
            nome.setText(existente.getNome());
            categoria.setSelectedItem(existente.getCategoria());
            preco.setValor(existente.getPreco());
            estoque.setValue(existente.getEstoque());
        }
        finalizarLayout();
    }

    @Override
    protected boolean validar() {
        boolean ok = true;
        if (nome.getText().isBlank()) {
            campoNome.erro("Informe o nome.");
            ok = false;
        }
        if (preco.getValor() == null) {
            campoPreco.erro("Informe um valor, ex.: 22,00.");
            ok = false;
        }
        return ok;
    }

    @Override
    protected void confirmar() {
        Produto produto = new Produto(nome.getText().strip(), (Produto.Categoria) categoria.getSelectedItem(),
                preco.getValor(), (Integer) estoque.getValue());
        if (existente != null) {
            produto.setId(existente.getId());
        }
        salvar.accept(produto);
        resultado = produto;
    }

    public Produto getResultado() {
        return resultado;
    }
}
