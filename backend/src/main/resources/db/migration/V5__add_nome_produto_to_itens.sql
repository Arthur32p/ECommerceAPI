ALTER TABLE itens_carrinho ADD COLUMN nome_produto VARCHAR(255);

UPDATE itens_carrinho ic
SET nome_produto = p.nome
FROM produto p
WHERE ic.produto_id = p.id;

ALTER TABLE itens_carrinho ALTER COLUMN nome_produto SET NOT NULL;

ALTER TABLE itens_pedido ADD COLUMN nome_produto VARCHAR(255);

UPDATE itens_pedido ip
SET nome_produto = p.nome
FROM produto p
WHERE ip.produto_id = p.id;

ALTER TABLE itens_pedido ALTER COLUMN nome_produto SET NOT NULL;
