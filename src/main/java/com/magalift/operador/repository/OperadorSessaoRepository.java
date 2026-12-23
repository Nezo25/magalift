package com.magalift.operador.repository;

import com.magalift.operador.domain.OperadorSessao;
import com.magalift.operador.domain.StatusOperador;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OperadorSessaoRepository extends JpaRepository<OperadorSessao, Long> {

    @Query("""
            SELECT s FROM OperadorSessao s
            JOIN FETCH s.operador o
            WHERE o.matricula = :matricula
            """)
    Optional<OperadorSessao> findByOperadorMatricula(@Param("matricula") String matricula);

    @Query("""
            SELECT s FROM OperadorSessao s
            JOIN FETCH s.operador o
            WHERE o.ativo = true
            ORDER BY o.nome ASC
            """)
    List<OperadorSessao> findAllAtivosComOperador();

    @Query("""
            SELECT COUNT(s) FROM OperadorSessao s
            JOIN s.operador o
            WHERE o.ativo = true AND s.statusAtual = :status
            """)
    long countAtivosByStatusAtual(@Param("status") StatusOperador status);
}
