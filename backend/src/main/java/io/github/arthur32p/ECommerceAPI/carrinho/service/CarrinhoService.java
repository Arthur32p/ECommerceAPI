package io.github.arthur32p.ECommerceAPI.carrinho.service;

import io.github.arthur32p.ECommerceAPI.auth.model.UserAuthenticated;
import io.github.arthur32p.ECommerceAPI.carrinho.dto.AtualizarQuantidadeItemDto;
import io.github.arthur32p.ECommerceAPI.carrinho.dto.CarrinhoResponseDto;
import io.github.arthur32p.ECommerceAPI.carrinho.dto.ItemCarrinhoRequestDto;
import io.github.arthur32p.ECommerceAPI.carrinho.mapper.CarrinhoMapper;
import io.github.arthur32p.ECommerceAPI.carrinho.model.Carrinho;
import io.github.arthur32p.ECommerceAPI.carrinho.model.ItemCarrinho;
import io.github.arthur32p.ECommerceAPI.carrinho.repository.CarrinhoRepository;
import io.github.arthur32p.ECommerceAPI.produto.dto.ProdutoResumDto;
import io.github.arthur32p.ECommerceAPI.produto.service.ProdutoService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CarrinhoService {

    private final CarrinhoRepository carrinhoRepository;
    private final ProdutoService produtoService;
    private final CarrinhoMapper carrinhoMapper;

    @Transactional
    public CarrinhoResponseDto adicionarItem(UserAuthenticated userAuthenticated, ItemCarrinhoRequestDto dto) {
        Carrinho carrinho = carrinhoRepository.findByUserId(userAuthenticated.getId())
                .orElseGet(() -> {
                    Carrinho novoCarrinho = new Carrinho();
                    novoCarrinho.setUserId(userAuthenticated.getId());
                    return carrinhoRepository.save(novoCarrinho);
                });

        Optional<ItemCarrinho> itemExistente = carrinho.getItens().stream()
                .filter(item -> item.getProdutoId().equals(dto.produtoId()))
                .findFirst();

        int quantidadeTotal = dto.quantidade();
        if (itemExistente.isPresent()) {
            quantidadeTotal += itemExistente.get().getQuantidade();
        }

        ProdutoResumDto produto = produtoService.buscarPorIdValidandoEstoque(dto.produtoId(), quantidadeTotal);

        if (itemExistente.isPresent()) {
            ItemCarrinho item = itemExistente.get();
            item.setQuantidade(quantidadeTotal);
        } else {
            ItemCarrinho novoItem = new ItemCarrinho();
            novoItem.setCarrinho(carrinho);
            novoItem.setProdutoId(produto.id());
            novoItem.setNomeProduto(produto.nome());
            novoItem.setQuantidade(dto.quantidade());
            novoItem.setPrecoUnitario(produto.preco());
            carrinho.getItens().add(novoItem);
        }

        recalcularValorTotal(carrinho);
        Carrinho carrinhoSalvo = carrinhoRepository.save(carrinho);

        return carrinhoMapper.toDto(carrinhoSalvo);
    }

    @Transactional(readOnly = true)
    public CarrinhoResponseDto buscarCarrinho(UserAuthenticated userAuthenticated) {
        Carrinho carrinho = carrinhoRepository.findByUserId(userAuthenticated.getId())
                .orElseThrow(() -> new EntityNotFoundException("Carrinho não encontrado"));

        return carrinhoMapper.toDto(carrinho);
    }

    @Transactional
    public CarrinhoResponseDto atualizarCarrinho(UserAuthenticated userAuthenticated, UUID itemId, AtualizarQuantidadeItemDto dto) {
        Carrinho carrinho = carrinhoRepository.findByUserId(userAuthenticated.getId())
                .orElseThrow(() -> new EntityNotFoundException("Carrinho não encontrado"));

        ItemCarrinho item = carrinho.getItens().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException("Item não encontrado no carrinho"));

        produtoService.buscarPorIdValidandoEstoque(item.getProdutoId(), dto.quantidade());

        item.setQuantidade(dto.quantidade());

        recalcularValorTotal(carrinho);
        Carrinho carrinhoSalvo = carrinhoRepository.save(carrinho);

        return carrinhoMapper.toDto(carrinhoSalvo);
    }

    @Transactional
    public void deletarItem(UserAuthenticated userAuthenticated, UUID itemId) {
        Carrinho carrinho = carrinhoRepository.findByUserId(userAuthenticated.getId())
                .orElseThrow(() -> new EntityNotFoundException("Carrinho não encontrado"));

        ItemCarrinho item = carrinho.getItens().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException("Item não encontrado no carrinho"));

        carrinho.getItens().remove(item);

        recalcularValorTotal(carrinho);
        carrinhoRepository.save(carrinho);
    }

    private void recalcularValorTotal(Carrinho carrinho) {
        BigDecimal total = carrinho.getItens().stream()
                .map(ItemCarrinho::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        carrinho.setValorTotal(total);
    }

    @Transactional(readOnly = true)
    public Carrinho buscarEntidadePorUserId(UUID userId) {
        return carrinhoRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Carrinho não encontrado"));
    }

    @Transactional
    public void limparCarrinho(UUID userId) {
        Carrinho carrinho = carrinhoRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Carrinho não encontrado"));
        carrinho.getItens().clear();
        carrinho.setValorTotal(BigDecimal.ZERO);
        carrinhoRepository.save(carrinho);
    }
}