package io.github.arthur32p.ECommerceAPI.service;

import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import io.github.arthur32p.ECommerceAPI.auth.model.Role;
import io.github.arthur32p.ECommerceAPI.auth.model.User;
import io.github.arthur32p.ECommerceAPI.auth.model.UserAuthenticated;
import io.github.arthur32p.ECommerceAPI.carrinho.exception.CarrinhoVazioException;
import io.github.arthur32p.ECommerceAPI.carrinho.model.Carrinho;
import io.github.arthur32p.ECommerceAPI.carrinho.model.ItemCarrinho;
import io.github.arthur32p.ECommerceAPI.carrinho.service.CarrinhoService;
import io.github.arthur32p.ECommerceAPI.pagamento.dto.CheckoutRequest;
import io.github.arthur32p.ECommerceAPI.pagamento.event.PagamentoConfirmadoEvent;
import io.github.arthur32p.ECommerceAPI.pagamento.service.PaymentService;
import io.github.arthur32p.ECommerceAPI.pedido.model.Pedido;
import io.github.arthur32p.ECommerceAPI.pedido.model.StatusPedido;
import io.github.arthur32p.ECommerceAPI.pedido.repository.PedidoRepository;
import io.github.arthur32p.ECommerceAPI.pedido.service.PedidoService;
import io.github.arthur32p.ECommerceAPI.produto.exception.EstoqueInsuficienteException;
import io.github.arthur32p.ECommerceAPI.produto.service.ProdutoService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;


import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PedidoServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private CarrinhoService carrinhoService;

    @Mock
    private ProdutoService produtoService;

    @Mock
    private PaymentService paymentService;

    @InjectMocks
    private PedidoService service;

    @Test
    void deveLancarExcecaoQuandoCarrinhoEstiverVazio(){
        Carrinho carrinho = new Carrinho();
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "teste", Role.USER);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        when(carrinhoService.buscarEntidadePorUserId(userAuthenticated.getId())).thenReturn(carrinho);

        assertThrows(CarrinhoVazioException.class, () -> service.realizarCheckout(userAuthenticated));

        verify(carrinhoService, never()).limparCarrinho(any());
        verifyNoInteractions(produtoService, pedidoRepository, paymentService);
    }

    @Test
    void deveLancarExcecaoQuandoEstoqueForInsuficiente() throws StripeException {
        UUID produtoId = UUID.randomUUID();
        ItemCarrinho itemCarrinho = new ItemCarrinho();
        itemCarrinho.setProdutoId(produtoId);
        itemCarrinho.setNomeProduto("leite");
        itemCarrinho.setPrecoUnitario(BigDecimal.valueOf(2));
        itemCarrinho.setQuantidade(6);
        Carrinho carrinho = new Carrinho();
        List<ItemCarrinho> list = new ArrayList<>();
        list.add(itemCarrinho);
        carrinho.setItens(list);
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "teste", Role.USER);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);
        carrinho.setUserId(user.getId());

        when(carrinhoService.buscarEntidadePorUserId(userAuthenticated.getId())).thenReturn(carrinho);
        doThrow(new EstoqueInsuficienteException("Estoque insuficiente para o produto: leite"))
                .when(produtoService).baixarEstoque(produtoId, 6);

        assertThrows(EstoqueInsuficienteException.class, () -> service.realizarCheckout(userAuthenticated));

        verify(produtoService).baixarEstoque(produtoId, 6);
        verify(pedidoRepository, never()).save(any());
        verify(paymentService, never()).criarSessaoCheckout(any());
        verify(carrinhoService, never()).limparCarrinho(any());
    }

    @Test
    void deveRealizarCheckoutComSucesso() throws StripeException {
        UUID produtoId = UUID.randomUUID();
        ItemCarrinho itemCarrinho = new ItemCarrinho();
        itemCarrinho.setProdutoId(produtoId);
        itemCarrinho.setNomeProduto("leite");
        itemCarrinho.setPrecoUnitario(new BigDecimal("50.00"));
        itemCarrinho.setQuantidade(3);
        Carrinho carrinho = new Carrinho();
        List<ItemCarrinho> list = new ArrayList<>();
        list.add(itemCarrinho);
        carrinho.setItens(list);
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "teste", Role.USER);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);
        carrinho.setUserId(user.getId());

        when(carrinhoService.buscarEntidadePorUserId(userAuthenticated.getId())).thenReturn(carrinho);
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Session session = mock(Session.class);

        when(session.getId()).thenReturn("cs_test_123");
        when(session.getUrl()).thenReturn("https://checkout.stripe.com/pay/cs_test_123");
        when(paymentService.criarSessaoCheckout(any(CheckoutRequest.class))).thenReturn(session);

        var response = service.realizarCheckout(userAuthenticated);

        assertEquals("https://checkout.stripe.com/pay/cs_test_123", response.urlPagamento());
        ArgumentCaptor<Pedido> pedidoCaptor = ArgumentCaptor.forClass(Pedido.class);
        verify(pedidoRepository, times(2)).save(pedidoCaptor.capture());
        Pedido pedidoSalvo = pedidoCaptor.getValue();
        assertEquals(userAuthenticated.getId(), pedidoSalvo.getUserId());
        assertEquals(new BigDecimal("150.00"), pedidoSalvo.getValorTotal());
        assertEquals(1, pedidoSalvo.getItens().size());
        assertEquals(produtoId, pedidoSalvo.getItens().getFirst().getProdutoId());
        assertEquals("leite", pedidoSalvo.getItens().getFirst().getNomeProduto());
        assertEquals(new BigDecimal("50.00"), pedidoSalvo.getItens().getFirst().getPrecoUnitario());
        assertEquals(3, pedidoSalvo.getItens().getFirst().getQuantidade());
        verify(produtoService).baixarEstoque(produtoId, 3);
        verify(carrinhoService).limparCarrinho(userAuthenticated.getId());
    }

    @Test
    void deveAtualizarStatusPedidoParaPagoQuandoPagamentoForConfirmado() {
        String sessionId = "cs_test_123";
        Pedido pedido = new Pedido();
        pedido.setId(UUID.randomUUID());
        pedido.setStatus(StatusPedido.PENDENTE);
        pedido.setStripePaymentIntentId(sessionId);

        when(pedidoRepository.findByStripePaymentIntentId(sessionId)).thenReturn(Optional.of(pedido));

        service.onPagamentoConfirmado(new PagamentoConfirmadoEvent(sessionId));

        assertEquals(StatusPedido.PAGO, pedido.getStatus());
        verify(pedidoRepository).findByStripePaymentIntentId(sessionId);
        verify(pedidoRepository).save(pedido);
    }

    @Test
    void deveManterIdempotenciaQuandoEventoForRecebidoParaPedidoJaPago() {
        String sessionId = "cs_test_123";
        Pedido pedido = new Pedido();
        pedido.setId(UUID.randomUUID());
        pedido.setStatus(StatusPedido.PAGO);
        pedido.setStripePaymentIntentId(sessionId);

        when(pedidoRepository.findByStripePaymentIntentId(sessionId)).thenReturn(Optional.of(pedido));

        service.onPagamentoConfirmado(new PagamentoConfirmadoEvent(sessionId));

        assertEquals(StatusPedido.PAGO, pedido.getStatus());
        verify(pedidoRepository).findByStripePaymentIntentId(sessionId);
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    void deveLancarExcecaoQuandoPedidoNaoForEncontradoAoConfirmarPagamento() {
        String sessionId = "cs_inexistente";
        when(pedidoRepository.findByStripePaymentIntentId(sessionId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.onPagamentoConfirmado(new PagamentoConfirmadoEvent(sessionId)));

        verify(pedidoRepository).findByStripePaymentIntentId(sessionId);
        verify(pedidoRepository, never()).save(any());
    }

}
