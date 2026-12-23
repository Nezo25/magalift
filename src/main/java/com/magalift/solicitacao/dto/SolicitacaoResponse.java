package com.magalift.solicitacao.dto;

import com.magalift.solicitacao.domain.AndarMezanino;
import com.magalift.solicitacao.domain.SolicitacaoCaixa;
import com.magalift.solicitacao.domain.StatusSolicitacao;

import java.time.Instant;

public record SolicitacaoResponse(
        Long id,
        AndarMezanino andar,
        Integer quantidadeAproximada,
        String observacao,
        StatusSolicitacao status,
        String movimentadorMatricula,
        String movimentadorNome,
        String operadorMatricula,
        String operadorNome,
        Instant criadoEm,
        Instant iniciadoEm,
        Instant concluidoEm,
        Instant canceladoEm,
        Long version
) {
    public static SolicitacaoResponse from(SolicitacaoCaixa entity) {
        return new SolicitacaoResponse(
                entity.getId(),
                entity.getAndar(),
                entity.getQuantidadeAproximada(),
                entity.getObservacao(),
                entity.getStatus(),
                entity.getMovimentador().getMatricula(),
                entity.getMovimentador().getNome(),
                entity.getOperador() != null ? entity.getOperador().getMatricula() : null,
                entity.getOperador() != null ? entity.getOperador().getNome() : null,
                entity.getCriadoEm(),
                entity.getIniciadoEm(),
                entity.getConcluidoEm(),
                entity.getCanceladoEm(),
                entity.getVersion()
        );
    }
}
