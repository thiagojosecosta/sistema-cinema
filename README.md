# Sistema Cinema

<p align="center">
  <img src="https://img.shields.io/badge/Linguagem-Java%2026-ED8B00?logo=openjdk&logoColor=white" alt="Linguagem: Java 26">
  <img src="https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven&logoColor=white" alt="Build: Maven">
  <img src="https://img.shields.io/badge/Banco-PostgreSQL-4169E1?logo=postgresql&logoColor=white" alt="Banco: PostgreSQL">
  <img src="https://img.shields.io/badge/IDE-NetBeans-1B6AC6?logo=apachenetbeanside&logoColor=white" alt="IDE: NetBeans">
  <img src="https://img.shields.io/badge/Interface-Swing%20%2B%20FlatLaf-2563EB?logo=data:image/svg%2bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0ibm9uZSIgc3Ryb2tlPSJ3aGl0ZSIgc3Ryb2tlLXdpZHRoPSIyIj48cmVjdCB4PSIzIiB5PSI0IiB3aWR0aD0iMTgiIGhlaWdodD0iMTYiIHJ4PSIyIi8+PHBhdGggZD0iTTMgOWgxOE05IDl2MTEiLz48L3N2Zz4=" alt="Interface: Swing + FlatLaf">
</p>

Sistema de balcão para um cinema em Java: venda de ingressos com mapa de poltronas, bomboniere, cadastros e relatórios. Trabalho prático final da disciplina de Programação de Computadores 3 (Sistemas de Informação, IFPR Palmas).

## O que o sistema faz

- Login de funcionários com dois cargos: o **atendente** vende e cadastra clientes; o **gerente** também cadastra filmes, sessões, produtos e funcionários, cancela vendas e vê os relatórios.
- Venda em etapas: sessão → poltronas → cliente → bomboniere → pagamento. Dá para vender só ingressos, só bomboniere ou os dois.
- Mapa de poltronas da sala, com as ocupadas em vermelho.
- Cliente opcional pelo CPF: com ele o sistema confere a idade para a classificação do filme e libera a meia-entrada para estudantes.
- Comprovante da venda, que pode ser impresso ou salvo em PDF.
- Cancelamento de venda, que devolve as poltronas e o estoque.
- Relatórios de faturamento por filme, por dia e da bomboniere, com escolha de período.
- Tema claro e escuro.

## Etapas do desenvolvimento

### Modelo
- Projeto Maven no NetBeans, com os pacotes modelo, controle, visao, dao e aplicacao.
- Herança: Pessoa → Cliente e Funcionario.
- Enums dentro das classes: Filme.Classificacao, Produto.Categoria, Venda.FormaPagamento, Ingresso.Tipo e Funcionario.Cargo.

### Banco de dados
- PostgreSQL com schema próprio (`cinema`) e scripts numerados em `sql/`.
- Tipos ENUM, CHECKs e uma tabela só para pessoas, separadas pela coluna `tipo`.
- Funções e triggers: impedem poltrona repetida e sessões que se sobrepõem na mesma sala, e conferem quem pode estar numa venda.
- Views para a lista de sessões, o detalhe das vendas e o faturamento.
- O sistema entra com um usuário próprio (`cinema_user`), que só lê e grava dados.

### DAO e controle
- ConexaoBanco com JDBC; os dados de acesso ficam no arquivo `.env`, fora do Git.
- Um DAO por tabela principal e as vendas gravadas numa transação.
- Os controladores validam as regras (CPF, idade, meia-entrada, estoque) e o que cada cargo pode fazer.
- Senhas guardadas com hash PBKDF2.

### Interface gráfica
- Telas em Swing com FlatLaf; Filmes, Cadastro de filme e Venda feitas no GUI Builder do NetBeans.
- Campos com máscara para CPF, telefone, data, dinheiro e e-mail.
- Atalhos: F5 atualiza, Ctrl+N cria um novo cadastro, F1 a F4 escolhem o pagamento e Ctrl+Enter finaliza a venda.

## Como executar

1. Suba um PostgreSQL e rode `sql/00_usuario.sql` conectado no banco `postgres`.
2. No banco `cinema`, rode `sql/01_schema.sql`, `02_funcoes.sql`, `03_views.sql` e `04_dados.sql`, nessa ordem.
3. Crie um arquivo `.env` na pasta do projeto com `CINEMA_DB_SENHA=` e a senha que você definiu no passo 1.
4. Abra o projeto no NetBeans e rode, ou use `mvn compile exec:java`.

Logins dos dados de exemplo:

| Cargo | Matrícula | Senha |
|---|---|---|
| Gerente | G001 | gerente123 |
| Atendente | A001 | atendente123 |

## Origem do projeto

- Os componentes visuais em `visao/componentes` vieram do [sistema-biblioteca](https://github.com/thiagojosecosta/sistema-biblioteca), feito em sala na mesma disciplina. Eles foram copiados sem alteração num commit separado, e cada arquivo cita a origem no cabeçalho.
- O banco segue o que foi aprendido no [chamados-db](https://github.com/thiagojosecosta/chamados-db), trabalho de Banco de Dados 2: schema próprio, ENUMs, CHECKs, scripts numerados, funções, triggers, views e transações.

## Telas

### Login
![Tela de login](docs/telas/login.png)

### Início
![Tela de início](docs/telas/inicio.png)

### Venda: poltronas
![Escolha das poltronas no mapa da sala](docs/telas/venda-poltronas.png)

### Venda: cliente
![Cliente identificado pelo CPF](docs/telas/venda-cliente.png)

### Venda: bomboniere
![Produtos da bomboniere na venda](docs/telas/venda-bomboniere.png)

### Venda: pagamento
![Escolha da forma de pagamento](docs/telas/venda-pagamento.png)

### Comprovante
![Comprovante da venda](docs/telas/comprovante.png)

### Vendas
![Lista de vendas](docs/telas/vendas.png)

### Filmes
![Lista de filmes](docs/telas/filmes.png)

### Cadastro de filme
![Formulário de cadastro de filme](docs/telas/cadastro-filme.png)

### Sessões e salas
![Lista de sessões](docs/telas/sessoes.png)

### Pessoas
![Lista de clientes e funcionários](docs/telas/pessoas.png)

### Bomboniere
![Produtos da bomboniere](docs/telas/bomboniere.png)

### Relatórios
![Relatórios de faturamento](docs/telas/relatorios.png)

### Relatório emitido
![Relatório de vendas pronto para imprimir](docs/telas/relatorio.png)

### Tema escuro
![Tela de início no tema escuro](docs/telas/inicio-escuro.png)
