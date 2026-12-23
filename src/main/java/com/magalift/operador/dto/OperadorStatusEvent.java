package com.magalift.operador.dto;

import com.magalift.operador.domain.StatusOperador;

import java.time.Instant;

public record OperadorStatusEvent(
        String matricula,
        String nomeOperador,
        StatusOperador statusAnterior,
        StatusOperador statusNovo,
        Instant timestamp,
        boolean sistemaDisponivelParaPedidos,
        long operadoresOnline,
        String motivoBloqueio
) {
}
