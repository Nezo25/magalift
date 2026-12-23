package com.magalift.operador.dto;

import com.magalift.operador.domain.StatusOperador;

import java.util.List;

public record StatusGeralOperadoresResponse(
        boolean sistemaDisponivelParaPedidos,
        StatusOperador statusAtual,
        String motivoBloqueio,
        long operadoresOnline,
        long operadoresEmBanheiro,
        long operadoresEmAlmoco,
        long operadoresOffline,
        List<OperadorStatusResponse> operadores
) {
}
