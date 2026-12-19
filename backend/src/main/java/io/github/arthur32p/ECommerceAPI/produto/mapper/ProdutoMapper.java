package io.github.arthur32p.ECommerceAPI.produto.mapper;

import io.github.arthur32p.ECommerceAPI.produto.dto.ProdutoRequestDto;
import io.github.arthur32p.ECommerceAPI.produto.dto.ProdutoResponseDto;
import io.github.arthur32p.ECommerceAPI.produto.model.Produto;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ProdutoMapper {

    public abstract Produto toEntity(ProdutoRequestDto dto);

    public abstract ProdutoRequestDto toDto(Produto produto);

    public abstract ProdutoResponseDto toResponse(Produto produto);

}
