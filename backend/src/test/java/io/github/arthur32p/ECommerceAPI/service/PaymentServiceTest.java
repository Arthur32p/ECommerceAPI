package io.github.arthur32p.ECommerceAPI.service;

import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import com.stripe.param.checkout.SessionCreateParams;
import io.github.arthur32p.ECommerceAPI.pagamento.service.PaymentService;
import io.github.arthur32p.ECommerceAPI.pedido.model.ItemPedido;
import io.github.arthur32p.ECommerceAPI.pedido.model.Pedido;
import io.github.arthur32p.ECommerceAPI.pedido.model.StatusPedido;
import io.github.arthur32p.ECommerceAPI.pedido.repository.PedidoRepository;
import io.github.arthur32p.ECommerceAPI.produto.model.Produto;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    private static final String SUCCESS_URL = "http://localhost:8080/sucesso";
    private static final String CANCEL_URL = "http://localhost:8080/cancelado";
    private static final String ENDPOINT_SECRET = "whsec_test_secret_key";

    @Mock
    private PedidoRepository pedidoRepository;

    @InjectMocks
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(paymentService, "successUrl", SUCCESS_URL);
        ReflectionTestUtils.setField(paymentService, "cancelUrl", CANCEL_URL);
        ReflectionTestUtils.setField(paymentService, "endpointSecret", ENDPOINT_SECRET);
    }

    @Test
    void deveCriarSessaoCheckoutComParametrosCorretosQuandoPedidoForValido() throws StripeException {
        UUID pedidoId = UUID.randomUUID();
        Produto notebook = new Produto(UUID.randomUUID(), "Notebook", "Notebook Pro", new BigDecimal("1999.90"), 5, "https://img.com/1", true);
        Produto mouse = new Produto(UUID.randomUUID(), "Mouse", "Mouse Wireless", new BigDecimal("50.00"), 10, "https://img.com/2", true);

        Pedido pedido = new Pedido();
        pedido.setId(pedidoId);
        ItemPedido item1 = new ItemPedido(UUID.randomUUID(), pedido, notebook, 1, new BigDecimal("1999.90"));
        ItemPedido item2 = new ItemPedido(UUID.randomUUID(), pedido, mouse, 2, new BigDecimal("50.00"));
        pedido.setItens(List.of(item1, item2));

        Session sessionMock = mock(Session.class);

        try (MockedStatic<Session> sessionMockStatic = mockStatic(Session.class)) {
            sessionMockStatic.when(() -> Session.create(any(SessionCreateParams.class))).thenReturn(sessionMock);

            Session resultado = paymentService.criarSessaoCheckout(pedido);

            assertEquals(sessionMock, resultado);

            ArgumentCaptor<SessionCreateParams> paramsCaptor = ArgumentCaptor.forClass(SessionCreateParams.class);
            sessionMockStatic.verify(() -> Session.create(paramsCaptor.capture()));

            SessionCreateParams params = paramsCaptor.getValue();
            assertEquals(SessionCreateParams.Mode.PAYMENT, params.getMode());
            assertEquals(SUCCESS_URL, params.getSuccessUrl());
            assertEquals(CANCEL_URL, params.getCancelUrl());
            assertEquals(pedidoId.toString(), params.getMetadata().get("pedidoId"));
            assertEquals(2, params.getLineItems().size());

            SessionCreateParams.LineItem firstLineItem = params.getLineItems().get(0);
            assertEquals(1L, firstLineItem.getQuantity());
            assertEquals("brl", firstLineItem.getPriceData().getCurrency());
            assertEquals(199990L, firstLineItem.getPriceData().getUnitAmount());
            assertEquals("Notebook", firstLineItem.getPriceData().getProductData().getName());

            SessionCreateParams.LineItem secondLineItem = params.getLineItems().get(1);
            assertEquals(2L, secondLineItem.getQuantity());
            assertEquals("brl", secondLineItem.getPriceData().getCurrency());
            assertEquals(5000L, secondLineItem.getPriceData().getUnitAmount());
            assertEquals("Mouse", secondLineItem.getPriceData().getProductData().getName());
        }
    }

    @Test
    void deveAtualizarStatusPedidoParaPagoQuandoWebhookConfirmarPagamento() throws SignatureVerificationException {
        String payload = "{\"id\":\"evt_123\"}";
        String sigHeader = "t=123456,v1=assinatura_valida";
        String sessionId = "cs_test_123";

        Pedido pedido = new Pedido();
        pedido.setId(UUID.randomUUID());
        pedido.setStatus(StatusPedido.PENDENTE);
        pedido.setStripePaymentIntentId(sessionId);

        Event eventMock = mock(Event.class);
        EventDataObjectDeserializer deserializerMock = mock(EventDataObjectDeserializer.class);
        Session sessionMock = mock(Session.class);

        when(eventMock.getType()).thenReturn("checkout.session.completed");
        when(eventMock.getDataObjectDeserializer()).thenReturn(deserializerMock);
        when(deserializerMock.getObject()).thenReturn(Optional.of(sessionMock));
        when(sessionMock.getId()).thenReturn(sessionId);
        when(pedidoRepository.findByStripePaymentIntentId(sessionId)).thenReturn(Optional.of(pedido));

        try (MockedStatic<Webhook> webhookMockStatic = mockStatic(Webhook.class)) {
            webhookMockStatic.when(() -> Webhook.constructEvent(payload, sigHeader, ENDPOINT_SECRET))
                    .thenReturn(eventMock);

            paymentService.processarWebhookStripe(payload, sigHeader);

            assertEquals(StatusPedido.PAGO, pedido.getStatus());
            verify(pedidoRepository).findByStripePaymentIntentId(sessionId);
            verify(pedidoRepository).save(pedido);
        }
    }

    @Test
    void deveManterIdempotenciaQuandoWebhookForRecebidoParaPedidoJaPago() throws SignatureVerificationException {
        String payload = "{\"id\":\"evt_repetido\"}";
        String sigHeader = "t=123456,v1=assinatura_valida";
        String sessionId = "cs_test_123";

        Pedido pedido = new Pedido();
        pedido.setId(UUID.randomUUID());
        pedido.setStatus(StatusPedido.PAGO);
        pedido.setStripePaymentIntentId(sessionId);

        Event eventMock = mock(Event.class);
        EventDataObjectDeserializer deserializerMock = mock(EventDataObjectDeserializer.class);
        Session sessionMock = mock(Session.class);

        when(eventMock.getType()).thenReturn("checkout.session.completed");
        when(eventMock.getDataObjectDeserializer()).thenReturn(deserializerMock);
        when(deserializerMock.getObject()).thenReturn(Optional.of(sessionMock));
        when(sessionMock.getId()).thenReturn(sessionId);
        when(pedidoRepository.findByStripePaymentIntentId(sessionId)).thenReturn(Optional.of(pedido));

        try (MockedStatic<Webhook> webhookMockStatic = mockStatic(Webhook.class)) {
            webhookMockStatic.when(() -> Webhook.constructEvent(payload, sigHeader, ENDPOINT_SECRET))
                    .thenReturn(eventMock);

            paymentService.processarWebhookStripe(payload, sigHeader);

            assertEquals(StatusPedido.PAGO, pedido.getStatus());
            verify(pedidoRepository).findByStripePaymentIntentId(sessionId);
            verify(pedidoRepository, never()).save(any());
        }
    }

    @Test
    void deveLancarExcecaoQuandoAssinaturaDoWebhookForInvalida() {
        String payload = "{\"id\":\"evt_invalido\"}";
        String sigHeaderInvalido = "t=123456,v1=assinatura_invalida";

        assertThrows(SignatureVerificationException.class,
                () -> paymentService.processarWebhookStripe(payload, sigHeaderInvalido));

        verify(pedidoRepository, never()).findByStripePaymentIntentId(any());
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    void deveLancarExcecaoQuandoPedidoNaoForEncontradoNoWebhook() {
        String payload = "{\"id\":\"evt_sem_pedido\"}";
        String sigHeader = "t=123456,v1=assinatura_valida";
        String sessionId = "cs_inexistente";

        Event eventMock = mock(Event.class);
        EventDataObjectDeserializer deserializerMock = mock(EventDataObjectDeserializer.class);
        Session sessionMock = mock(Session.class);

        when(eventMock.getType()).thenReturn("checkout.session.completed");
        when(eventMock.getDataObjectDeserializer()).thenReturn(deserializerMock);
        when(deserializerMock.getObject()).thenReturn(Optional.of(sessionMock));
        when(sessionMock.getId()).thenReturn(sessionId);
        when(pedidoRepository.findByStripePaymentIntentId(sessionId)).thenReturn(Optional.empty());

        try (MockedStatic<Webhook> webhookMockStatic = mockStatic(Webhook.class)) {
            webhookMockStatic.when(() -> Webhook.constructEvent(payload, sigHeader, ENDPOINT_SECRET))
                    .thenReturn(eventMock);

            assertThrows(EntityNotFoundException.class,
                    () -> paymentService.processarWebhookStripe(payload, sigHeader));

            verify(pedidoRepository).findByStripePaymentIntentId(sessionId);
            verify(pedidoRepository, never()).save(any());
        }
    }

    @Test
    void deveIgnorarEventoQuandoTipoNaoForCheckoutSessionCompleted() throws SignatureVerificationException {
        String payload = "{\"id\":\"evt_outro_tipo\"}";
        String sigHeader = "t=123456,v1=assinatura_valida";

        Event eventMock = mock(Event.class);
        when(eventMock.getType()).thenReturn("payment_intent.created");

        try (MockedStatic<Webhook> webhookMockStatic = mockStatic(Webhook.class)) {
            webhookMockStatic.when(() -> Webhook.constructEvent(payload, sigHeader, ENDPOINT_SECRET))
                    .thenReturn(eventMock);

            paymentService.processarWebhookStripe(payload, sigHeader);

            verifyNoInteractions(pedidoRepository);
        }
    }
}
