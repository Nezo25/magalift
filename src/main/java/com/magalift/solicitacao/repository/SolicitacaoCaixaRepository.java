package com.magalift.solicitacao.repository;

import com.magalift.solicitacao.domain.AndarMezanino;
import com.magalift.solicitacao.domain.SolicitacaoCaixa;
import com.magalift.solicitacao.domain.StatusSolicitacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SolicitacaoCaixaRepository extends JpaRepository<SolicitacaoCaixa, Long> {

    boolean existsByAndarAndStatus(AndarMezanino andar, StatusSolicitacao status);

    @Query("""
            SELECT s FROM SolicitacaoCaixa s
            JOIN FETCH s.movimentador m
            LEFT JOIN FETCH s.operador o
            WHERE s.status IN :statuses
            ORDER BY s.criadoEm ASC, s.id ASC
            """)
    List<SolicitacaoCaixa> findAllByStatusInOrderByFifo(@Param("statuses") Collection<StatusSolicitacao> statuses);

    @Query("""
            SELECT s FROM SolicitacaoCaixa s
            JOIN FETCH s.movimentador m
            LEFT JOIN FETCH s.operador o
            WHERE s.id = :id
            """)
    Optional<SolicitacaoCaixa> findByIdWithUsuarios(@Param("id") Long id);
}
