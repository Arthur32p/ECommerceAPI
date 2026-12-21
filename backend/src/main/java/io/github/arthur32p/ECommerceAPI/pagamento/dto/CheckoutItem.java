package io.github.arthur32p.ECommerceAPI.pagamento.dto;

import java.math.BigDecimal;

public record CheckoutItem(String nome, BigDecimal precoUnitario, int quantidade) {
}
