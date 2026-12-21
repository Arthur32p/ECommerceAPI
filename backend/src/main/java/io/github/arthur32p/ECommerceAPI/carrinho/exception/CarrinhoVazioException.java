package io.github.arthur32p.ECommerceAPI.carrinho.exception;

import io.github.arthur32p.ECommerceAPI.shared.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class CarrinhoVazioException extends BusinessException {
    public CarrinhoVazioException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
