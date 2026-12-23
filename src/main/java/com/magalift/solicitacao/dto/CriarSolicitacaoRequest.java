package com.magalift.solicitacao.dto;

import com.magalift.solicitacao.domain.AndarMezanino;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CriarSolicitacaoRequest(
        @NotNull(message = "O andar do mezanino é obrigatório.")
        AndarMezanino andar,

        @Min(value = 1, message = "A quantidade aproximada deve ser de pelo menos 1 caixa.")
        @Max(value = 1000, message = "A quantidade aproximada não pode exceder 1000 caixas.")
        Integer quantidadeAproximada,

        @Size(max = 255, message = "A observação deve ter no máximo 255 caracteres.")
        String observacao
) {
}
