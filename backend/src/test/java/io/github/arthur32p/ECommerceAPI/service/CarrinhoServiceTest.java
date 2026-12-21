package io.github.arthur32p.ECommerceAPI.service;

import io.github.arthur32p.ECommerceAPI.auth.model.Role;
import io.github.arthur32p.ECommerceAPI.auth.model.User;
import io.github.arthur32p.ECommerceAPI.auth.model.UserAuthenticated;
import io.github.arthur32p.ECommerceAPI.carrinho.dto.AtualizarQuantidadeItemDto;
import io.github.arthur32p.ECommerceAPI.carrinho.dto.CarrinhoResponseDto;
import io.github.arthur32p.ECommerceAPI.carrinho.dto.ItemCarrinhoRequestDto;
import io.github.arthur32p.ECommerceAPI.carrinho.mapper.CarrinhoMapper;
import io.github.arthur32p.ECommerceAPI.carrinho.model.Carrinho;
import io.github.arthur32p.ECommerceAPI.carrinho.model.ItemCarrinho;
import io.github.arthur32p.ECommerceAPI.carrinho.repository.CarrinhoRepository;
import io.github.arthur32p.ECommerceAPI.carrinho.service.CarrinhoService;
import io.github.arthur32p.ECommerceAPI.produto.dto.ProdutoResumDto;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CarrinhoServiceTest {

    @Mock
    private CarrinhoRepository carrinhoRepository;

    @Mock
    private ProdutoService produtoService;

    @Mock
    private CarrinhoMapper carrinhoMapper;

    @InjectMocks
    private CarrinhoService carrinhoService;

    @Test
    void deveAdicionarProdutoNovoQuandoEstoqueForSuficiente() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER);
        carrinho.setUserId(user.getId());
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        ProdutoResumDto produto = new ProdutoResumDto(UUID.randomUUID(), "Teclado Mecânico", new BigDecimal("50.00"));
        ItemCarrinhoRequestDto dto = new ItemCarrinhoRequestDto(produto.id(), 3);
        CarrinhoResponseDto expectedResponse = new CarrinhoResponseDto(carrinho.getId(), user.getId(), List.of(), new BigDecimal("150.00"));

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));
        when(produtoService.buscarPorIdValidandoEstoque(produto.id(), 3)).thenReturn(produto);
        when(carrinhoRepository.save(carrinho)).thenReturn(carrinho);
        when(carrinhoMapper.toDto(carrinho)).thenReturn(expectedResponse);

        CarrinhoResponseDto response = carrinhoService.adicionarItem(userAuthenticated, dto);

        assertEquals(expectedResponse, response);
        assertEquals(1, carrinho.getItens().size());
        assertEquals(produto.id(), carrinho.getItens().getFirst().getProdutoId());
        assertEquals(produto.nome(), carrinho.getItens().getFirst().getNomeProduto());
        assertEquals(3, carrinho.getItens().getFirst().getQuantidade());
        assertEquals(new BigDecimal("50.00"), carrinho.getItens().getFirst().getPrecoUnitario());
        assertEquals(new BigDecimal("150.00"), carrinho.getValorTotal());
        verify(produtoService).buscarPorIdValidandoEstoque(produto.id(), 3);
        verify(carrinhoRepository).save(carrinho);
        verify(carrinhoMapper).toDto(carrinho);
    }

    @Test
    void deveCriarNovoCarrinhoEAdicionarItemQuandoUsuarioNaoPossuirCarrinho() {
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);
        ProdutoResumDto produto = new ProdutoResumDto(UUID.randomUUID(), "Mouse", new BigDecimal("80.00"));
        ItemCarrinhoRequestDto dto = new ItemCarrinhoRequestDto(produto.id(), 2);
        CarrinhoResponseDto expectedResponse = new CarrinhoResponseDto(UUID.randomUUID(), user.getId(), List.of(), new BigDecimal("160.00"));

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.empty());
        when(carrinhoRepository.save(any(Carrinho.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(produtoService.buscarPorIdValidandoEstoque(produto.id(), 2)).thenReturn(produto);
        when(carrinhoMapper.toDto(any(Carrinho.class))).thenReturn(expectedResponse);

        CarrinhoResponseDto response = carrinhoService.adicionarItem(userAuthenticated, dto);

        assertEquals(expectedResponse, response);
        verify(produtoService).buscarPorIdValidandoEstoque(produto.id(), 2);
        ArgumentCaptor<Carrinho> carrinhoCaptor = ArgumentCaptor.forClass(Carrinho.class);
        verify(carrinhoRepository, times(2)).save(carrinhoCaptor.capture());
        assertEquals(userAuthenticated.getId(), carrinhoCaptor.getValue().getUserId());
        verify(carrinhoMapper).toDto(any(Carrinho.class));
    }

    @Test
    void deveSomarQuantidadeQuandoProdutoJaExistirNoCarrinho() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER);
        carrinho.setUserId(user.getId());
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        ProdutoResumDto produto = new ProdutoResumDto(UUID.randomUUID(), "Monitor", new BigDecimal("25.00"));
        ItemCarrinho itemExistente = new ItemCarrinho(UUID.randomUUID(), carrinho, produto.id(), produto.nome(), 2, new BigDecimal("25.00"));
        carrinho.getItens().add(itemExistente);

        ItemCarrinhoRequestDto dto = new ItemCarrinhoRequestDto(produto.id(), 3);
        CarrinhoResponseDto expectedResponse = new CarrinhoResponseDto(carrinho.getId(), user.getId(), List.of(), new BigDecimal("125.00"));

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));
        when(produtoService.buscarPorIdValidandoEstoque(produto.id(), 5)).thenReturn(produto);
        when(carrinhoRepository.save(carrinho)).thenReturn(carrinho);
        when(carrinhoMapper.toDto(carrinho)).thenReturn(expectedResponse);

        CarrinhoResponseDto response = carrinhoService.adicionarItem(userAuthenticated, dto);

        assertEquals(expectedResponse, response);
        assertEquals(1, carrinho.getItens().size());
        assertEquals(5, itemExistente.getQuantidade());
        assertEquals(new BigDecimal("125.00"), carrinho.getValorTotal());
        verify(produtoService).buscarPorIdValidandoEstoque(produto.id(), 5);
        verify(carrinhoRepository).save(carrinho);
        verify(carrinhoMapper).toDto(carrinho);
    }

    @Test
    void deveLancarExcecaoQuandoQuantidadeAdicionadaExcederEstoqueDisponivel() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER);
        carrinho.setUserId(user.getId());
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        UUID produtoId = UUID.randomUUID();
        ItemCarrinho itemExistente = new ItemCarrinho(UUID.randomUUID(), carrinho, produtoId, "Headset", 4, new BigDecimal("100.00"));
        carrinho.getItens().add(itemExistente);

        ItemCarrinhoRequestDto dto = new ItemCarrinhoRequestDto(produtoId, 2);

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));
        when(produtoService.buscarPorIdValidandoEstoque(produtoId, 6))
                .thenThrow(new EstoqueInsuficienteException("Estoque insuficiente para o produto: Headset"));

        assertThrows(EstoqueInsuficienteException.class, () -> carrinhoService.adicionarItem(userAuthenticated, dto));

        assertEquals(4, itemExistente.getQuantidade());
        verify(produtoService).buscarPorIdValidandoEstoque(produtoId, 6);
        verify(carrinhoRepository, never()).save(any());
        verify(carrinhoMapper, never()).toDto(any());
    }

    @Test
    void deveLancarExcecaoQuandoProdutoNaoForEncontradoAoAdicionarItem() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER);
        carrinho.setUserId(user.getId());
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        UUID produtoInexistenteId = UUID.randomUUID();
        ItemCarrinhoRequestDto dto = new ItemCarrinhoRequestDto(produtoInexistenteId, 1);

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));
        when(produtoService.buscarPorIdValidandoEstoque(produtoInexistenteId, 1))
                .thenThrow(new EntityNotFoundException("Produto não encontrado"));

        assertThrows(EntityNotFoundException.class, () -> carrinhoService.adicionarItem(userAuthenticated, dto));

        verify(produtoService).buscarPorIdValidandoEstoque(produtoInexistenteId, 1);
        verify(carrinhoRepository, never()).save(any());
        verify(carrinhoMapper, never()).toDto(any());
    }

    @Test
    void deveAtualizarQuantidadeItemQuandoEstoqueForSuficiente() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER);
        carrinho.setUserId(user.getId());
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        UUID itemId = UUID.randomUUID();
        ProdutoResumDto produto = new ProdutoResumDto(UUID.randomUUID(), "SSD", new BigDecimal("30.00"));
        ItemCarrinho item = new ItemCarrinho(itemId, carrinho, produto.id(), produto.nome(), 2, new BigDecimal("30.00"));
        carrinho.getItens().add(item);

        AtualizarQuantidadeItemDto dto = new AtualizarQuantidadeItemDto(5);
        CarrinhoResponseDto expectedResponse = new CarrinhoResponseDto(carrinho.getId(), user.getId(), List.of(), new BigDecimal("150.00"));

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));
        when(produtoService.buscarPorIdValidandoEstoque(produto.id(), 5)).thenReturn(produto);
        when(carrinhoRepository.save(carrinho)).thenReturn(carrinho);
        when(carrinhoMapper.toDto(carrinho)).thenReturn(expectedResponse);

        CarrinhoResponseDto response = carrinhoService.atualizarCarrinho(userAuthenticated, itemId, dto);

        assertEquals(expectedResponse, response);
        assertEquals(5, item.getQuantidade());
        assertEquals(new BigDecimal("150.00"), carrinho.getValorTotal());
        verify(produtoService).buscarPorIdValidandoEstoque(produto.id(), 5);
        verify(carrinhoRepository).save(carrinho);
        verify(carrinhoMapper).toDto(carrinho);
    }

    @Test
    void deveLancarExcecaoQuandoQuantidadeAtualizadaExcederEstoqueDisponivel() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER);
        carrinho.setUserId(user.getId());
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        UUID itemId = UUID.randomUUID();
        UUID produtoId = UUID.randomUUID();
        ItemCarrinho item = new ItemCarrinho(itemId, carrinho, produtoId, "SSD", 2, new BigDecimal("30.00"));
        carrinho.getItens().add(item);

        AtualizarQuantidadeItemDto dto = new AtualizarQuantidadeItemDto(6);

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));
        when(produtoService.buscarPorIdValidandoEstoque(produtoId, 6))
                .thenThrow(new EstoqueInsuficienteException("Estoque insuficiente para o produto: SSD"));

        assertThrows(EstoqueInsuficienteException.class, () -> carrinhoService.atualizarCarrinho(userAuthenticated, itemId, dto));

        assertEquals(2, item.getQuantidade());
        verify(produtoService).buscarPorIdValidandoEstoque(produtoId, 6);
        verify(carrinhoRepository, never()).save(any());
        verify(carrinhoMapper, never()).toDto(any());
    }

    @Test
    void deveLancarExcecaoQuandoItemNaoForEncontradoAoAtualizarQuantidade() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER);
        carrinho.setUserId(user.getId());
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        UUID itemInexistenteId = UUID.randomUUID();
        AtualizarQuantidadeItemDto dto = new AtualizarQuantidadeItemDto(3);

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));

        assertThrows(EntityNotFoundException.class, () -> carrinhoService.atualizarCarrinho(userAuthenticated, itemInexistenteId, dto));

        verifyNoInteractions(produtoService);
        verify(carrinhoRepository, never()).save(any());
        verify(carrinhoMapper, never()).toDto(any());
    }

    @Test
    void deveRemoverItemDoCarrinhoQuandoItemExistir() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER);
        carrinho.setUserId(user.getId());
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        UUID itemId = UUID.randomUUID();
        ItemCarrinho item = new ItemCarrinho(itemId, carrinho, UUID.randomUUID(), "Mousepad", 2, new BigDecimal("40.00"));
        carrinho.getItens().add(item);
        carrinho.setValorTotal(new BigDecimal("80.00"));

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));

        carrinhoService.deletarItem(userAuthenticated, itemId);

        assertTrue(carrinho.getItens().isEmpty());
        assertEquals(BigDecimal.ZERO, carrinho.getValorTotal());
        verify(carrinhoRepository).save(carrinho);
    }

    @Test
    void deveLancarExcecaoQuandoItemNaoForEncontradoAoRemoverDoCarrinho() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER);
        carrinho.setUserId(user.getId());
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));

        assertThrows(EntityNotFoundException.class, () -> carrinhoService.deletarItem(userAuthenticated, UUID.randomUUID()));

        verify(carrinhoRepository, never()).save(any());
    }

    @Test
    void deveLancarExcecaoQuandoCarrinhoNaoForEncontradoAoBuscar() {
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> carrinhoService.buscarCarrinho(userAuthenticated));

        verify(carrinhoMapper, never()).toDto(any());
    }

    @Test
    void deveBuscarEntidadeCarrinhoPorUserIdQuandoExistir() {
        UUID userId = UUID.randomUUID();
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());

        when(carrinhoRepository.findByUserId(userId)).thenReturn(Optional.of(carrinho));

        Carrinho resultado = carrinhoService.buscarEntidadePorUserId(userId);

        assertEquals(carrinho, resultado);
        verify(carrinhoRepository).findByUserId(userId);
    }

    @Test
    void deveLancarExcecaoQuandoCarrinhoNaoForEncontradoAoBuscarEntidadePorUserId() {
        UUID userId = UUID.randomUUID();

        when(carrinhoRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> carrinhoService.buscarEntidadePorUserId(userId));
    }

    @Test
    void deveLimparCarrinhoQuandoExistir() {
        UUID userId = UUID.randomUUID();
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        ItemCarrinho item = new ItemCarrinho(UUID.randomUUID(), carrinho, UUID.randomUUID(), "Mousepad", 2, new BigDecimal("40.00"));
        carrinho.getItens().add(item);
        carrinho.setValorTotal(new BigDecimal("80.00"));

        when(carrinhoRepository.findByUserId(userId)).thenReturn(Optional.of(carrinho));

        carrinhoService.limparCarrinho(userId);

        assertTrue(carrinho.getItens().isEmpty());
        assertEquals(BigDecimal.ZERO, carrinho.getValorTotal());
        verify(carrinhoRepository).save(carrinho);
    }

    @Test
    void deveLancarExcecaoQuandoCarrinhoNaoForEncontradoAoLimpar() {
        UUID userId = UUID.randomUUID();

        when(carrinhoRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> carrinhoService.limparCarrinho(userId));

        verify(carrinhoRepository, never()).save(any());
    }
}
