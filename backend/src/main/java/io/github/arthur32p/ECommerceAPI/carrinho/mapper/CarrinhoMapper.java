package io.github.arthur32p.ECommerceAPI.carrinho.mapper;

import io.github.arthur32p.ECommerceAPI.carrinho.dto.CarrinhoResponseDto;
import io.github.arthur32p.ECommerceAPI.carrinho.dto.ItemCarrinhoResponseDto;
import io.github.arthur32p.ECommerceAPI.carrinho.model.Carrinho;
import io.github.arthur32p.ECommerceAPI.carrinho.model.ItemCarrinho;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CarrinhoMapper {

    CarrinhoResponseDto toDto(Carrinho carrinho);

    @Mapping(target = "produtoNome", source = "nomeProduto")
    ItemCarrinhoResponseDto toItemDTO(ItemCarrinho item);
}
