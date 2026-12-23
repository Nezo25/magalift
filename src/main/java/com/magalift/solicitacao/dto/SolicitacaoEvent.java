package com.magalift.solicitacao.dto;

import java.time.Instant;

public record SolicitacaoEvent(
        TipoEventoSolicitacao tipo,
        SolicitacaoResponse solicitacao,
        Instant timestamp
) {
}
