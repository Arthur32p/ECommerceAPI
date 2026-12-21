package io.github.arthur32p.ECommerceAPI.produto.exception;

import io.github.arthur32p.ECommerceAPI.shared.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class EstoqueInsuficienteException extends BusinessException {
    public EstoqueInsuficienteException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
