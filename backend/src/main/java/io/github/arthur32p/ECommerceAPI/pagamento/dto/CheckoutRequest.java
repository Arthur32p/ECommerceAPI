package io.github.arthur32p.ECommerceAPI.pagamento.dto;

import java.util.List;
import java.util.UUID;

public record CheckoutRequest(UUID pedidoId, List<CheckoutItem> itens) {
}
