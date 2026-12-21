package io.github.arthur32p.ECommerceAPI.produto.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ProdutoResumDto(
        UUID id,
        String nome,
        BigDecimal preco
) {
}
