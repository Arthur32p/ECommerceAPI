package io.github.arthur32p.ECommerceAPI.service;

import io.github.arthur32p.ECommerceAPI.produto.dto.ProdutoResumDto;
import io.github.arthur32p.ECommerceAPI.produto.exception.EstoqueInsuficienteException;
import io.github.arthur32p.ECommerceAPI.produto.mapper.ProdutoMapper;
import io.github.arthur32p.ECommerceAPI.produto.model.Produto;
import io.github.arthur32p.ECommerceAPI.produto.repository.ProdutoRepository;
import io.github.arthur32p.ECommerceAPI.produto.service.ProdutoService;
import io.github.arthur32p.ECommerceAPI.produto.service.StorageService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceTest {

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private ProdutoMapper produtoMapper;

    @Mock
    private StorageService storageService;

    @InjectMocks
    private ProdutoService produtoService;

    @Test
    void deveBaixarEstoqueEManterAtivoQuandoEstoqueForSuficiente() {
        UUID produtoId = UUID.randomUUID();
        Produto produto = new Produto(produtoId, "Teclado Mecânico", "Switch Blue", new BigDecimal("250.00"), 10, "https://img.com/1", true);

        when(produtoRepository.findById(produtoId)).thenReturn(Optional.of(produto));

        produtoService.baixarEstoque(produtoId, 3);

        assertEquals(7, produto.getQuantidadeEstoque());
        assertTrue(produto.getAtivo());
        verify(produtoRepository).save(produto);
    }

    @Test
    void deveBaixarEstoqueEDefinirAtivoComoFalseQuandoEstoqueZerar() {
        UUID produtoId = UUID.randomUUID();
        Produto produto = new Produto(produtoId, "Mouse Gamer", "RGB", new BigDecimal("150.00"), 5, "https://img.com/2", true);

        when(produtoRepository.findById(produtoId)).thenReturn(Optional.of(produto));

        produtoService.baixarEstoque(produtoId, 5);

        assertEquals(0, produto.getQuantidadeEstoque());
        assertFalse(produto.getAtivo());
        verify(produtoRepository).save(produto);
    }

    @Test
    void deveLancarExcecaoENaoSalvarQuandoEstoqueForInsuficiente() {
        UUID produtoId = UUID.randomUUID();
        Produto produto = new Produto(produtoId, "Monitor", "27 polegadas", new BigDecimal("1200.00"), 2, "https://img.com/3", true);

        when(produtoRepository.findById(produtoId)).thenReturn(Optional.of(produto));

        assertThrows(EstoqueInsuficienteException.class, () -> produtoService.baixarEstoque(produtoId, 5));

        assertEquals(2, produto.getQuantidadeEstoque());
        assertTrue(produto.getAtivo());
        verify(produtoRepository, never()).save(any());
    }

    @Test
    void deveLancarExcecaoQuandoProdutoNaoForEncontradoAoBaixarEstoque() {
        UUID produtoId = UUID.randomUUID();

        when(produtoRepository.findById(produtoId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> produtoService.baixarEstoque(produtoId, 1));

        verify(produtoRepository, never()).save(any());
    }

    @Test
    void deveRetornarProdutoQuandoBuscarPorIdValidandoEstoqueComEstoqueSuficiente() {
        UUID produtoId = UUID.randomUUID();
        Produto produto = new Produto(produtoId, "Headset", "Headset USB", new BigDecimal("200.00"), 10, "https://img.com/4", true);

        when(produtoRepository.findById(produtoId)).thenReturn(Optional.of(produto));

        ProdutoResumDto resultado = produtoService.buscarPorIdValidandoEstoque(produtoId, 4);

        assertEquals(new ProdutoResumDto(produtoId, "Headset", new BigDecimal("200.00")), resultado);
        verify(produtoRepository).findById(produtoId);
    }

    @Test
    void deveLancarExcecaoQuandoBuscarPorIdValidandoEstoqueComEstoqueInsuficiente() {
        UUID produtoId = UUID.randomUUID();
        Produto produto = new Produto(produtoId, "Headset", "Headset USB", new BigDecimal("200.00"), 3, "https://img.com/4", true);

        when(produtoRepository.findById(produtoId)).thenReturn(Optional.of(produto));

        assertThrows(EstoqueInsuficienteException.class, () -> produtoService.buscarPorIdValidandoEstoque(produtoId, 5));

        verify(produtoRepository).findById(produtoId);
    }

    @Test
    void deveLancarExcecaoQuandoProdutoNaoForEncontradoAoBuscarValidandoEstoque() {
        UUID produtoId = UUID.randomUUID();

        when(produtoRepository.findById(produtoId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> produtoService.buscarPorIdValidandoEstoque(produtoId, 1));

        verify(produtoRepository).findById(produtoId);
    }
}
