package io.github.arthur32p.ECommerceAPI.pedido.service;

import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import io.github.arthur32p.ECommerceAPI.auth.model.UserAuthenticated;
import io.github.arthur32p.ECommerceAPI.carrinho.exception.CarrinhoVazioException;
import io.github.arthur32p.ECommerceAPI.carrinho.model.Carrinho;
import io.github.arthur32p.ECommerceAPI.carrinho.model.ItemCarrinho;
import io.github.arthur32p.ECommerceAPI.carrinho.service.CarrinhoService;
import io.github.arthur32p.ECommerceAPI.pagamento.dto.CheckoutItem;
import io.github.arthur32p.ECommerceAPI.pagamento.dto.CheckoutRequest;
import io.github.arthur32p.ECommerceAPI.pagamento.dto.CheckoutResponse;
import io.github.arthur32p.ECommerceAPI.pagamento.event.PagamentoConfirmadoEvent;
import io.github.arthur32p.ECommerceAPI.pagamento.service.PaymentService;
import io.github.arthur32p.ECommerceAPI.pedido.model.ItemPedido;
import io.github.arthur32p.ECommerceAPI.pedido.model.Pedido;
import io.github.arthur32p.ECommerceAPI.pedido.model.StatusPedido;
import io.github.arthur32p.ECommerceAPI.pedido.repository.PedidoRepository;
import io.github.arthur32p.ECommerceAPI.produto.service.ProdutoService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final CarrinhoService carrinhoService;
    private final ProdutoService produtoService;
    private final PaymentService paymentService;

    @Transactional(rollbackFor = Exception.class)
    public CheckoutResponse realizarCheckout(UserAuthenticated userAuthenticated) throws StripeException {
        Carrinho carrinho = carrinhoService.buscarEntidadePorUserId(userAuthenticated.getId());

        if (carrinho.getItens().isEmpty()) {
            throw new CarrinhoVazioException("Não é possível realizar o checkout com o carrinho vazio.");
        }

        BigDecimal valorTotal = BigDecimal.ZERO;
        List<ItemPedido> itensPedido = new ArrayList<>();

        Pedido pedido = new Pedido();
        pedido.setUserId(userAuthenticated.getId());
        pedido.setStatus(StatusPedido.PENDENTE);
        pedido.setDataCriacao(LocalDateTime.now());

        for (ItemCarrinho item : carrinho.getItens()) {
            produtoService.baixarEstoque(item.getProdutoId(), item.getQuantidade());

            ItemPedido itemPedido = new ItemPedido();
            itemPedido.setPedido(pedido);
            itemPedido.setProdutoId(item.getProdutoId());
            itemPedido.setNomeProduto(item.getNomeProduto());
            itemPedido.setQuantidade(item.getQuantidade());
            itemPedido.setPrecoUnitario(item.getPrecoUnitario());

            itensPedido.add(itemPedido);

            BigDecimal subtotal = item.getPrecoUnitario().multiply(BigDecimal.valueOf(item.getQuantidade()));
            valorTotal = valorTotal.add(subtotal);
        }

        pedido.setItens(itensPedido);
        pedido.setValorTotal(valorTotal);

        pedido = pedidoRepository.save(pedido);

        List<CheckoutItem> checkoutItens = pedido.getItens().stream()
                .map(item -> new CheckoutItem(
                        item.getNomeProduto(),
                        item.getPrecoUnitario(),
                        item.getQuantidade()
                ))
                .toList();
        CheckoutRequest checkoutRequest = new CheckoutRequest(pedido.getId(), checkoutItens);

        Session session = paymentService.criarSessaoCheckout(checkoutRequest);

        pedido.setStripePaymentIntentId(session.getId());
        pedidoRepository.save(pedido);

        carrinhoService.limparCarrinho(userAuthenticated.getId());

        return new CheckoutResponse(pedido.getId(), session.getUrl());
    }

    @EventListener
    @Transactional
    public void onPagamentoConfirmado(PagamentoConfirmadoEvent event) {
        Pedido pedido = pedidoRepository.findByStripePaymentIntentId(event.stripeSessionId())
                .orElseThrow(() -> new EntityNotFoundException("Pedido não localizado para o ID de sessão: " + event.stripeSessionId()));

        if (pedido.getStatus() == StatusPedido.PENDENTE) {
            pedido.setStatus(StatusPedido.PAGO);
            pedidoRepository.save(pedido);
        }
    }
}