package io.github.arthur32p.ECommerceAPI.produto.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ProdutoResponseDto(
        UUID id,
        String nome,
        String descricao,
        BigDecimal preco,
        Integer quantidadeEstoque,
        String imagemUrl,
        Boolean ativo
) {
}
