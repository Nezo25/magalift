package com.magalift.operador.dto;

import com.magalift.operador.domain.StatusOperador;
import jakarta.validation.constraints.NotNull;

public record AlterarStatusOperadorRequest(
        @NotNull(message = "O novo status do operador é obrigatório.")
        StatusOperador status
) {
}
