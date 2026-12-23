package com.magalift.operador.domain;

import com.magalift.usuario.domain.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

/**
 * Registro imutável (append-only) de auditoria das transições de status do operador.
 */
@Entity
@Table(name = "operador_status_log")
public class OperadorStatusLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operador_id", nullable = false, updatable = false)
    private Usuario operador;

    @Column(name = "matricula", nullable = false, updatable = false, length = 30)
    private String matricula;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_anterior", nullable = false, updatable = false, length = 20)
    private StatusOperador statusAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_novo", nullable = false, updatable = false, length = 20)
    private StatusOperador statusNovo;

    @Column(name = "timestamp_utc", nullable = false, updatable = false)
    private Instant timestamp;

    protected OperadorStatusLog() {
    }

    public OperadorStatusLog(
            Usuario operador,
            StatusOperador statusAnterior,
            StatusOperador statusNovo,
            Instant timestamp
    ) {
        this.operador = Objects.requireNonNull(operador, "operador é obrigatório");
        this.matricula = Objects.requireNonNull(operador.getMatricula(), "matricula é obrigatória");
        this.statusAnterior = Objects.requireNonNull(statusAnterior, "statusAnterior é obrigatório");
        this.statusNovo = Objects.requireNonNull(statusNovo, "statusNovo é obrigatório");
        this.timestamp = Objects.requireNonNull(timestamp, "timestamp é obrigatório");
    }

    public Long getId() {
        return id;
    }

    public Usuario getOperador() {
        return operador;
    }

    public String getMatricula() {
        return matricula;
    }

    public StatusOperador getStatusAnterior() {
        return statusAnterior;
    }

    public StatusOperador getStatusNovo() {
        return statusNovo;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
