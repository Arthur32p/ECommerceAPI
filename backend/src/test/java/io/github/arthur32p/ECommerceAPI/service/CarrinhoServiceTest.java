package io.github.arthur32p.ECommerceAPI.service;

import io.github.arthur32p.ECommerceAPI.auth.model.Role;
import io.github.arthur32p.ECommerceAPI.auth.model.User;
import io.github.arthur32p.ECommerceAPI.auth.model.UserAuthenticated;
import io.github.arthur32p.ECommerceAPI.auth.repository.UserRepository;
import io.github.arthur32p.ECommerceAPI.carrinho.dto.AtualizarQuantidadeItemDto;
import io.github.arthur32p.ECommerceAPI.carrinho.dto.CarrinhoResponseDto;
import io.github.arthur32p.ECommerceAPI.carrinho.dto.ItemCarrinhoRequestDto;
import io.github.arthur32p.ECommerceAPI.carrinho.mapper.CarrinhoMapper;
import io.github.arthur32p.ECommerceAPI.carrinho.model.Carrinho;
import io.github.arthur32p.ECommerceAPI.carrinho.model.ItemCarrinho;
import io.github.arthur32p.ECommerceAPI.carrinho.repository.CarrinhoRepository;
import io.github.arthur32p.ECommerceAPI.carrinho.service.CarrinhoService;
import io.github.arthur32p.ECommerceAPI.produto.exception.EstoqueInsuficienteException;
import io.github.arthur32p.ECommerceAPI.produto.model.Produto;
import io.github.arthur32p.ECommerceAPI.produto.repository.ProdutoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
    private ProdutoRepository produtoRepository;

    @Mock
    private CarrinhoMapper carrinhoMapper;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CarrinhoService carrinhoService;

    @Test
    void deveAdicionarProdutoNovoQuandoEstoqueForSuficiente() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER, carrinho);
        carrinho.setUser(user);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        Produto produto = new Produto(UUID.randomUUID(), "Teclado Mecânico", "Switch Blue", new BigDecimal("50.00"), 10, "https://img.com/1", true);
        ItemCarrinhoRequestDto dto = new ItemCarrinhoRequestDto(produto.getId(), 3);
        CarrinhoResponseDto expectedResponse = new CarrinhoResponseDto(carrinho.getId(), user.getId(), List.of(), new BigDecimal("150.00"));

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));
        when(produtoRepository.findById(produto.getId())).thenReturn(Optional.of(produto));
        when(carrinhoRepository.save(carrinho)).thenReturn(carrinho);
        when(carrinhoMapper.toDto(carrinho)).thenReturn(expectedResponse);

        CarrinhoResponseDto response = carrinhoService.adicionarItem(userAuthenticated, dto);

        assertEquals(expectedResponse, response);
        assertEquals(1, carrinho.getItens().size());
        assertEquals(3, carrinho.getItens().getFirst().getQuantidade());
        assertEquals(new BigDecimal("50.00"), carrinho.getItens().getFirst().getPrecoUnitario());
        assertEquals(new BigDecimal("150.00"), carrinho.getValorTotal());
        verify(carrinhoRepository).save(carrinho);
        verify(carrinhoMapper).toDto(carrinho);
        verify(userRepository, never()).getReferenceById(any());
    }

    @Test
    void deveCriarNovoCarrinhoEAdicionarItemQuandoUsuarioNaoPossuirCarrinho() {
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER, null);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);
        Produto produto = new Produto(UUID.randomUUID(), "Mouse", "Mouse Gamer", new BigDecimal("80.00"), 5, "https://img.com/2", true);
        ItemCarrinhoRequestDto dto = new ItemCarrinhoRequestDto(produto.getId(), 2);
        CarrinhoResponseDto expectedResponse = new CarrinhoResponseDto(UUID.randomUUID(), user.getId(), List.of(), new BigDecimal("160.00"));

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.empty());
        when(userRepository.getReferenceById(userAuthenticated.getId())).thenReturn(user);
        when(carrinhoRepository.save(any(Carrinho.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(produtoRepository.findById(produto.getId())).thenReturn(Optional.of(produto));
        when(carrinhoMapper.toDto(any(Carrinho.class))).thenReturn(expectedResponse);

        CarrinhoResponseDto response = carrinhoService.adicionarItem(userAuthenticated, dto);

        assertEquals(expectedResponse, response);
        verify(userRepository).getReferenceById(userAuthenticated.getId());
        verify(carrinhoRepository, times(2)).save(any(Carrinho.class));
        verify(carrinhoMapper).toDto(any(Carrinho.class));
    }

    @Test
    void deveSomarQuantidadeQuandoProdutoJaExistirNoCarrinho() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER, carrinho);
        carrinho.setUser(user);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        Produto produto = new Produto(UUID.randomUUID(), "Monitor", "Monitor 27", new BigDecimal("25.00"), 10, "https://img.com/3", true);
        ItemCarrinho itemExistente = new ItemCarrinho(UUID.randomUUID(), carrinho, produto, 2, new BigDecimal("25.00"));
        carrinho.getItens().add(itemExistente);

        ItemCarrinhoRequestDto dto = new ItemCarrinhoRequestDto(produto.getId(), 3);
        CarrinhoResponseDto expectedResponse = new CarrinhoResponseDto(carrinho.getId(), user.getId(), List.of(), new BigDecimal("125.00"));

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));
        when(produtoRepository.findById(produto.getId())).thenReturn(Optional.of(produto));
        when(carrinhoRepository.save(carrinho)).thenReturn(carrinho);
        when(carrinhoMapper.toDto(carrinho)).thenReturn(expectedResponse);

        CarrinhoResponseDto response = carrinhoService.adicionarItem(userAuthenticated, dto);

        assertEquals(expectedResponse, response);
        assertEquals(1, carrinho.getItens().size());
        assertEquals(5, itemExistente.getQuantidade());
        assertEquals(new BigDecimal("125.00"), carrinho.getValorTotal());
        verify(carrinhoRepository).save(carrinho);
        verify(carrinhoMapper).toDto(carrinho);
    }

    @Test
    void deveLancarExcecaoQuandoQuantidadeAdicionadaExcederEstoqueDisponivel() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER, carrinho);
        carrinho.setUser(user);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        Produto produto = new Produto(UUID.randomUUID(), "Headset", "Headset USB", new BigDecimal("100.00"), 5, "https://img.com/4", true);
        ItemCarrinho itemExistente = new ItemCarrinho(UUID.randomUUID(), carrinho, produto, 4, new BigDecimal("100.00"));
        carrinho.getItens().add(itemExistente);

        ItemCarrinhoRequestDto dto = new ItemCarrinhoRequestDto(produto.getId(), 2);

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));
        when(produtoRepository.findById(produto.getId())).thenReturn(Optional.of(produto));

        assertThrows(EstoqueInsuficienteException.class, () -> carrinhoService.adicionarItem(userAuthenticated, dto));

        assertEquals(4, itemExistente.getQuantidade());
        verify(carrinhoRepository, never()).save(any());
        verify(carrinhoMapper, never()).toDto(any());
    }

    @Test
    void deveLancarExcecaoQuandoProdutoNaoForEncontradoAoAdicionarItem() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER, carrinho);
        carrinho.setUser(user);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        UUID produtoInexistenteId = UUID.randomUUID();
        ItemCarrinhoRequestDto dto = new ItemCarrinhoRequestDto(produtoInexistenteId, 1);

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));
        when(produtoRepository.findById(produtoInexistenteId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> carrinhoService.adicionarItem(userAuthenticated, dto));

        verify(carrinhoRepository, never()).save(any());
        verify(carrinhoMapper, never()).toDto(any());
    }

    @Test
    void deveAtualizarQuantidadeItemQuandoEstoqueForSuficiente() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER, carrinho);
        carrinho.setUser(user);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        UUID itemId = UUID.randomUUID();
        Produto produto = new Produto(UUID.randomUUID(), "SSD", "SSD 1TB", new BigDecimal("30.00"), 10, "https://img.com/5", true);
        ItemCarrinho item = new ItemCarrinho(itemId, carrinho, produto, 2, new BigDecimal("30.00"));
        carrinho.getItens().add(item);

        AtualizarQuantidadeItemDto dto = new AtualizarQuantidadeItemDto(5);
        CarrinhoResponseDto expectedResponse = new CarrinhoResponseDto(carrinho.getId(), user.getId(), List.of(), new BigDecimal("150.00"));

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));
        when(carrinhoRepository.save(carrinho)).thenReturn(carrinho);
        when(carrinhoMapper.toDto(carrinho)).thenReturn(expectedResponse);

        CarrinhoResponseDto response = carrinhoService.atualizarCarrinho(userAuthenticated, itemId, dto);

        assertEquals(expectedResponse, response);
        assertEquals(5, item.getQuantidade());
        assertEquals(new BigDecimal("150.00"), carrinho.getValorTotal());
        verify(carrinhoRepository).save(carrinho);
        verify(carrinhoMapper).toDto(carrinho);
    }

    @Test
    void deveLancarExcecaoQuandoQuantidadeAtualizadaExcederEstoqueDisponivel() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER, carrinho);
        carrinho.setUser(user);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        UUID itemId = UUID.randomUUID();
        Produto produto = new Produto(UUID.randomUUID(), "SSD", "SSD 1TB", new BigDecimal("30.00"), 4, "https://img.com/5", true);
        ItemCarrinho item = new ItemCarrinho(itemId, carrinho, produto, 2, new BigDecimal("30.00"));
        carrinho.getItens().add(item);

        AtualizarQuantidadeItemDto dto = new AtualizarQuantidadeItemDto(6);

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));

        assertThrows(EstoqueInsuficienteException.class, () -> carrinhoService.atualizarCarrinho(userAuthenticated, itemId, dto));

        assertEquals(2, item.getQuantidade());
        verify(carrinhoRepository, never()).save(any());
        verify(carrinhoMapper, never()).toDto(any());
    }

    @Test
    void deveLancarExcecaoQuandoItemNaoForEncontradoAoAtualizarQuantidade() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER, carrinho);
        carrinho.setUser(user);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        UUID itemInexistenteId = UUID.randomUUID();
        AtualizarQuantidadeItemDto dto = new AtualizarQuantidadeItemDto(3);

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));

        assertThrows(EntityNotFoundException.class, () -> carrinhoService.atualizarCarrinho(userAuthenticated, itemInexistenteId, dto));

        verify(carrinhoRepository, never()).save(any());
        verify(carrinhoMapper, never()).toDto(any());
    }

    @Test
    void deveRemoverItemDoCarrinhoQuandoItemExistir() {
        Carrinho carrinho = new Carrinho();
        carrinho.setId(UUID.randomUUID());
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER, carrinho);
        carrinho.setUser(user);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        UUID itemId = UUID.randomUUID();
        Produto produto = new Produto(UUID.randomUUID(), "Mousepad", "Mousepad XL", new BigDecimal("40.00"), 10, "https://img.com/6", true);
        ItemCarrinho item = new ItemCarrinho(itemId, carrinho, produto, 2, new BigDecimal("40.00"));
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
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER, carrinho);
        carrinho.setUser(user);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.of(carrinho));

        assertThrows(EntityNotFoundException.class, () -> carrinhoService.deletarItem(userAuthenticated, UUID.randomUUID()));

        verify(carrinhoRepository, never()).save(any());
    }

    @Test
    void deveLancarExcecaoQuandoCarrinhoNaoForEncontradoAoBuscar() {
        User user = new User(UUID.randomUUID(), "Arthur", "teste@gmail.com", "senha123", Role.USER, null);
        UserAuthenticated userAuthenticated = new UserAuthenticated(user);

        when(carrinhoRepository.findByUserId(userAuthenticated.getId())).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> carrinhoService.buscarCarrinho(userAuthenticated));

        verify(carrinhoMapper, never()).toDto(any());
    }
}
