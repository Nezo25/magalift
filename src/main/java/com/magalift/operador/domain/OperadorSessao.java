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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "operador_sessao")
public class OperadorSessao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operador_id", nullable = false, unique = true)
    private Usuario operador;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_atual", nullable = false, length = 20)
    private StatusOperador statusAtual;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected OperadorSessao() {
    }

    public OperadorSessao(Usuario operador, StatusOperador statusInicial, Instant agora) {
        this.operador = Objects.requireNonNull(operador, "operador é obrigatório");
        this.statusAtual = Objects.requireNonNull(statusInicial, "statusInicial é obrigatório");
        this.atualizadoEm = Objects.requireNonNull(agora, "agora é obrigatório");
    }

    public StatusOperador alterarStatus(StatusOperador novoStatus, Instant agora) {
        StatusOperador anterior = this.statusAtual;
        this.statusAtual = Objects.requireNonNull(novoStatus, "novoStatus é obrigatório");
        this.atualizadoEm = Objects.requireNonNull(agora, "agora é obrigatório");
        return anterior;
    }

    public Long getId() {
        return id;
    }

    public Usuario getOperador() {
        return operador;
    }

    public StatusOperador getStatusAtual() {
        return statusAtual;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public Long getVersion() {
        return version;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OperadorSessao other)) return false;
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
