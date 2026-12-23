package com.magalift.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "A matrícula é obrigatória.")
        @Size(max = 30, message = "A matrícula deve ter no máximo 30 caracteres.")
        String matricula,

        @NotBlank(message = "A senha é obrigatória.")
        @Size(max = 100, message = "A senha deve ter no máximo 100 caracteres.")
        String senha
) {
}
