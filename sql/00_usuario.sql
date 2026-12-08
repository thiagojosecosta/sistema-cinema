-- 00: banco e usuário do sistema (rodar UMA vez, conectado no banco "postgres")
-- O sistema Java não usa o superusuário: ele entra com o usuário cinema_user,
-- que só pode ler e gravar dados no schema "cinema".
-- Troque a senha abaixo e coloque a mesma no arquivo .env (CINEMA_DB_SENHA).

CREATE ROLE cinema_user LOGIN PASSWORD 'troque_esta_senha';
CREATE DATABASE cinema;
