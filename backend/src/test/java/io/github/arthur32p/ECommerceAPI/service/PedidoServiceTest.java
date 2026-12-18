package io.github.arthur32p.ECommerceAPI.service;

import io.github.arthur32p.ECommerceAPI.repository.CarrinhoRepository;
import io.github.arthur32p.ECommerceAPI.repository.PedidoRepository;
import io.github.arthur32p.ECommerceAPI.repository.ProdutoRepository;
import io.github.arthur32p.ECommerceAPI.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@RequiredArgsConstructor
public class PedidoServiceTeste {

    @Mock
    private final PedidoRepository pedidoRepository;

    @Mock
    private final CarrinhoRepository carrinhoRepository;

    @Mock
    private final ProdutoRepository produtoRepository;

    @Mock
    private final PaymentService paymentService;

    @Mock
    private final UserRepository userRepository;

    @InjectMocks
    private final PedidoService service;

}
