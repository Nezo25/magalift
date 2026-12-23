package com.magalift.solicitacao.domain;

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
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "solicitacoes_caixa")
public class SolicitacaoCaixa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "andar", nullable = false, length = 20)
    private AndarMezanino andar;

    @Column(name = "quantidade_aproximada")
    private Integer quantidadeAproximada;

    @Column(name = "observacao", length = 255)
    private String observacao;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusSolicitacao status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "movimentador_id", nullable = false)
    private Usuario movimentador;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "operador_id")
    private Usuario operador;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(name = "iniciado_em")
    private Instant iniciadoEm;

    @Column(name = "concluido_em")
    private Instant concluidoEm;

    @Column(name = "cancelado_em")
    private Instant canceladoEm;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected SolicitacaoCaixa() {
    }

    public SolicitacaoCaixa(
            AndarMezanino andar,
            Integer quantidadeAproximada,
            String observacao,
            Usuario movimentador,
            Instant criadoEm
    ) {
        this.andar = Objects.requireNonNull(andar, "andar é obrigatório");
        this.quantidadeAproximada = quantidadeAproximada;
        this.observacao = observacao != null && !observacao.isBlank() ? observacao.trim() : null;
        this.movimentador = Objects.requireNonNull(movimentador, "movimentador é obrigatório");
        this.status = StatusSolicitacao.PENDENTE;
        this.criadoEm = Objects.requireNonNull(criadoEm, "criadoEm é obrigatório");
    }

    public void assumir(Usuario operador, Instant agora) {
        this.operador = Objects.requireNonNull(operador, "operador é obrigatório");
        this.status = StatusSolicitacao.EM_ATENDIMENTO;
        this.iniciadoEm = Objects.requireNonNull(agora, "agora é obrigatório");
    }

    public void concluir(Instant agora) {
        this.status = StatusSolicitacao.CONCLUIDA;
        this.concluidoEm = Objects.requireNonNull(agora, "agora é obrigatório");
    }

    public void cancelar(Instant agora) {
        this.status = StatusSolicitacao.CANCELADA;
        this.canceladoEm = Objects.requireNonNull(agora, "agora é obrigatório");
    }

    public Long getId() {
        return id;
    }

    public AndarMezanino getAndar() {
        return andar;
    }

    public Integer getQuantidadeAproximada() {
        return quantidadeAproximada;
    }

    public String getObservacao() {
        return observacao;
    }

    public StatusSolicitacao getStatus() {
        return status;
    }

    public Usuario getMovimentador() {
        return movimentador;
    }

    public Usuario getOperador() {
        return operador;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Instant getIniciadoEm() {
        return iniciadoEm;
    }

    public Instant getConcluidoEm() {
        return concluidoEm;
    }

    public Instant getCanceladoEm() {
        return canceladoEm;
    }

    public Long getVersion() {
        return version;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SolicitacaoCaixa other)) return false;
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
