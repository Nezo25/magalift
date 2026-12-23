package com.magalift.operador.dto;

import com.magalift.operador.domain.OperadorSessao;
import com.magalift.operador.domain.StatusOperador;

import java.time.Instant;

public record OperadorStatusResponse(
        Long operadorId,
        String matricula,
        String nome,
        StatusOperador statusAtual,
        Instant atualizadoEm,
        Long version
) {
    public static OperadorStatusResponse from(OperadorSessao sessao) {
        return new OperadorStatusResponse(
                sessao.getOperador().getId(),
                sessao.getOperador().getMatricula(),
                sessao.getOperador().getNome(),
                sessao.getStatusAtual(),
                sessao.getAtualizadoEm(),
                sessao.getVersion()
        );
    }
}
