package io.github.arthur32p.ECommerceAPI.pagamento.service;

import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import com.stripe.param.checkout.SessionCreateParams;
import io.github.arthur32p.ECommerceAPI.pagamento.dto.CheckoutItem;
import io.github.arthur32p.ECommerceAPI.pagamento.dto.CheckoutRequest;
import io.github.arthur32p.ECommerceAPI.pagamento.event.PagamentoConfirmadoEvent;
import org.springframework.context.ApplicationEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final ApplicationEventPublisher eventPublisher;

    @Value("${stripe.success-url}")
    private String successUrl;

    @Value("${stripe.cancel-url}")
    private String cancelUrl;

    @Value("${stripe.webhook-secret}")
    private String endpointSecret;

    public Session criarSessaoCheckout(CheckoutRequest request) throws StripeException {

        List<SessionCreateParams.LineItem> lineItems = new ArrayList<>();

        for (CheckoutItem item : request.itens()) {
            long preco = item.precoUnitario()
                    .multiply(new BigDecimal("100"))
                    .longValue();
            SessionCreateParams.LineItem lineItem = SessionCreateParams.LineItem.builder()
                    .setQuantity((long) item.quantidade())
                    .setPriceData(
                            SessionCreateParams.LineItem.PriceData.builder()
                                    .setCurrency("brl")
                                    .setUnitAmount(preco)
                                    .setProductData(
                                            SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                                    .setName(item.nome())
                                                    .build()
                                    )
                                    .build()
                    )
                    .build();

            lineItems.add(lineItem);
        }

        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(this.successUrl)
                .setCancelUrl(this.cancelUrl)
                .addAllLineItem(lineItems)
                .putMetadata("pedidoId", request.pedidoId().toString())
                .build();

        return Session.create(params);

    }

    public void processarWebhookStripe(String payload, String sigHeader) throws SignatureVerificationException {
        Event event = Webhook.constructEvent(payload, sigHeader, endpointSecret);

        if ("checkout.session.completed".equals(event.getType())) {

            Session session = (Session) event.getDataObjectDeserializer().getObject().orElse(null);

            if (session == null) {
                session = (Session) event.getData().getObject();
            }

            if (session != null) {
                eventPublisher.publishEvent(new PagamentoConfirmadoEvent(session.getId()));
            }
        }
    }

}
