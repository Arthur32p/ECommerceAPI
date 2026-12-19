package io.github.arthur32p.ECommerceAPI.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RegisterRequestDto(
        @NotBlank(message = "Campo obrigatório")
        String name,
        @NotBlank(message = "Campo obrigatório")
        @Email(message = "Informe um email válido")
        String email,
        @NotBlank(message = "Campo obrigatório")
        String password
) {
}
