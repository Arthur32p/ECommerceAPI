package io.github.arthur32p.ECommerceAPI.service;

import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import io.github.arthur32p.ECommerceAPI.auth.model.Role;
import io.github.arthur32p.ECommerceAPI.auth.model.User;
import io.github.arthur32p.ECommerceAPI.auth.model.UserAuthenticated;
import io.github.arthur32p.ECommerceAPI.auth.repository.UserRepository;
import io.github.arthur32p.ECommerceAPI.carrinho.exception.CarrinhoVazioException;
import io.github.arthur32p.ECommerceAPI.carrinho.model.Carrinho;
import io.github.arthur32p.ECommerceAPI.carrinho.model.ItemCarrinho;
import io.github.arthur32p.ECommerceAPI.carrinho.repository.CarrinhoRepository;
import io.github.arthur32p.ECommerceAPI.pagamento.service.PaymentService;
import io.github.arthur32p.ECommerceAPI.pedido.model.Pedido;
import io.github.arthur32p.ECommerceAPI.pedido.repository.PedidoRepository;
import io.github.arthur32p.ECommerceAPI.pedido.service.PedidoService;
import io.github.arthur32p.ECommerceAPI.produto.exception.EstoqueInsuficienteException;
import io.github.arthur32p.ECommerceAPI.produto.model.Produto;
import io.github.arthur32p.ECommerceAPI.produto.repository.ProdutoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
    private CarrinhoRepository carrinhoRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private PaymentService paymentService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private PedidoService service;

    @Test
    void deveLancarExcecaoQuandoCarrinhoEstiverVazio(){
        Carrinho carrinho = new Carrinho();
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "teste", Role.USER, carrinho);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        when(userRepository.findById(userAuthenticated.getId())).thenReturn(Optional.of(user));
        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));

        assertThrows(CarrinhoVazioException.class, () -> service.realizarCheckout(userAuthenticated));
    }

    @Test
    void deveLancarExcecaoQuandoEstoqueForInsuficiente(){
        Produto produto = new Produto(UUID.randomUUID(), "leite", "leite", BigDecimal.valueOf(2), 2, "www.com", true);
        ItemCarrinho itemCarrinho = new ItemCarrinho();
        itemCarrinho.setProduto(produto);
        itemCarrinho.setQuantidade(6);
        Carrinho carrinho = new Carrinho();
        List<ItemCarrinho> list = new ArrayList<>();
        list.add(itemCarrinho);
        carrinho.setItens(list);
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "teste", Role.USER, carrinho);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);
        carrinho.setUser(user);

        when(userRepository.findById(userAuthenticated.getId())).thenReturn(Optional.of(user));
        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));

        assertThrows(EstoqueInsuficienteException.class, () -> service.realizarCheckout(userAuthenticated));
    }

    @Test
    void deveRealizarCheckoutComSucesso() throws StripeException {
        Produto produto = new Produto(UUID.randomUUID(), "leite", "leite", BigDecimal.valueOf(50.00), 10, "www.com", true);
        ItemCarrinho itemCarrinho = new ItemCarrinho();
        itemCarrinho.setProduto(produto);
        itemCarrinho.setQuantidade(3);
        Carrinho carrinho = new Carrinho();
        List<ItemCarrinho> list = new ArrayList<>();
        list.add(itemCarrinho);
        carrinho.setItens(list);
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "teste", Role.USER, carrinho);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);
        carrinho.setUser(user);

        when(userRepository.findById(userAuthenticated.getId())).thenReturn(Optional.of(user));
        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Session session = mock(Session.class);

        when(session.getId()).thenReturn("cs_test_123");
        when(session.getUrl()).thenReturn("https://checkout.stripe.com/pay/cs_test_123");
        when(paymentService.criarSessaoCheckout(any(Pedido.class))).thenReturn(session);

        var response = service.realizarCheckout(userAuthenticated);

        assertEquals("https://checkout.stripe.com/pay/cs_test_123", response.urlPagamento());
        assertEquals(7, produto.getQuantidadeEstoque());
        assertTrue(carrinho.getItens().isEmpty());
    }

}
