-- ---------------------------------------------------------------------------
-- OpenBao Lab — banco "loja" usado pelo módulo de credenciais dinâmicas.
--
-- O usuário lab_admin (criado pelo container) é o "usuário raiz" que o OpenBao usa
-- para CRIAR e APAGAR usuários temporários. As aplicações nunca o recebem: elas
-- pedem ao OpenBao uma credencial nova, com prazo de validade.
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS produtos (
    id    SERIAL PRIMARY KEY,
    nome  VARCHAR(80)    NOT NULL,
    preco NUMERIC(10, 2) NOT NULL
);

INSERT INTO produtos (nome, preco) VALUES
    ('Teclado mecânico', 349.90),
    ('Mouse sem fio', 129.00),
    ('Monitor 27"', 1899.00),
    ('Cadeira ergonômica', 1490.00),
    ('Headset', 259.90);
