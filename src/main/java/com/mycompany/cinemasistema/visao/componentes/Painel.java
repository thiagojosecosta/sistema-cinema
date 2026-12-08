/*
 * Componente visual reaproveitado do projeto sistema-biblioteca, desenvolvido em sala
 * na disciplina de Programação de Computadores III (IFPR Palmas):
 * https://github.com/thiagojosecosta/sistema-biblioteca
 */
package com.mycompany.cinemasistema.visao.componentes;

/** Uma das telas do menu lateral; responde aos atalhos globais. */
public interface Painel {

    /** Ctrl+N: a ação principal da tela (ex.: novo livro). */
    void acionarPrincipal();

    /** Ctrl+F e ao abrir a tela: coloca o cursor na busca. */
    void focarBusca();
}
