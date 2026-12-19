package io.github.arthur32p.ECommerceAPI.pagamento.dto;

import java.util.UUID;

public record CheckoutResponse(
        UUID pedidoId,
        String urlPagamento
) {
}
