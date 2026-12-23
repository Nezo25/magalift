package com.magalift.solicitacao.service;

import com.magalift.config.SolicitacaoProperties;
import com.magalift.config.WebSocketConfig;
import com.magalift.operador.service.OperadorStatusService;
import com.magalift.shared.exception.ConflictException;
import com.magalift.shared.exception.ForbiddenOperationException;
import com.magalift.shared.exception.ResourceNotFoundException;
import com.magalift.solicitacao.domain.SolicitacaoCaixa;
import com.magalift.solicitacao.domain.StatusSolicitacao;
import com.magalift.solicitacao.dto.CriarSolicitacaoRequest;
import com.magalift.solicitacao.dto.SolicitacaoEvent;
import com.magalift.solicitacao.dto.SolicitacaoResponse;
import com.magalift.solicitacao.dto.TipoEventoSolicitacao;
import com.magalift.solicitacao.repository.SolicitacaoCaixaRepository;
import com.magalift.usuario.domain.Role;
import com.magalift.usuario.domain.Usuario;
import com.magalift.usuario.repository.UsuarioRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
public class SolicitacaoService {

    private static final List<StatusSolicitacao> STATUS_ATIVOS =
            List.of(StatusSolicitacao.PENDENTE, StatusSolicitacao.EM_ATENDIMENTO);

    private final SolicitacaoCaixaRepository solicitacaoCaixaRepository;
    private final UsuarioRepository usuarioRepository;
    private final OperadorStatusService operadorStatusService;
    private final SolicitacaoProperties solicitacaoProperties;
    private final SimpMessagingTemplate messagingTemplate;
    private final Clock clock;

    public SolicitacaoService(
            SolicitacaoCaixaRepository solicitacaoCaixaRepository,
            UsuarioRepository usuarioRepository,
            OperadorStatusService operadorStatusService,
            SolicitacaoProperties solicitacaoProperties,
            SimpMessagingTemplate messagingTemplate,
            Clock clock
    ) {
        this.solicitacaoCaixaRepository = solicitacaoCaixaRepository;
        this.usuarioRepository = usuarioRepository;
        this.operadorStatusService = operadorStatusService;
        this.solicitacaoProperties = solicitacaoProperties;
        this.messagingTemplate = messagingTemplate;
        this.clock = clock;
    }

    @Transactional
    public SolicitacaoResponse criarSolicitacao(String matriculaMovimentador, CriarSolicitacaoRequest request) {
        operadorStatusService.validarDisponibilidadeParaPedidos();

        if (!solicitacaoProperties.permitirDuplicidadePorAndar()
                && solicitacaoCaixaRepository.existsByAndarAndStatus(request.andar(), StatusSolicitacao.PENDENTE)) {
            throw new ConflictException(
                    "Já existe uma solicitação PENDENTE para o " + request.andar().getDescricao() + "."
            );
        }

        Usuario movimentador = buscarUsuarioAtivo(matriculaMovimentador, Role.MOVIMENTADOR);
        Instant agora = Instant.now(clock);

        SolicitacaoCaixa solicitacao = new SolicitacaoCaixa(
                request.andar(),
                request.quantidadeAproximada(),
                request.observacao(),
                movimentador,
                agora
        );

        SolicitacaoCaixa salva = solicitacaoCaixaRepository.saveAndFlush(solicitacao);
        SolicitacaoResponse response = SolicitacaoResponse.from(salva);

        publicarAposCommit(new SolicitacaoEvent(TipoEventoSolicitacao.CRIADA, response, agora));

        return response;
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoResponse> listarAtivas() {
        return solicitacaoCaixaRepository.findAllByStatusInOrderByFifo(STATUS_ATIVOS)
                .stream()
                .map(SolicitacaoResponse::from)
                .toList();
    }

    @Transactional
    public SolicitacaoResponse assumirSolicitacao(Long solicitacaoId, String matriculaOperador) {
        operadorStatusService.validarOperadorOnline(matriculaOperador);

        SolicitacaoCaixa solicitacao = buscarSolicitacao(solicitacaoId);
        if (solicitacao.getStatus() != StatusSolicitacao.PENDENTE) {
            throw new ConflictException(
                    "A solicitação #" + solicitacaoId + " não pode ser assumida pois está com status "
                            + solicitacao.getStatus() + "."
            );
        }

        Usuario operador = buscarUsuarioAtivo(matriculaOperador, Role.OPERADOR_EMPILHADEIRA);
        Instant agora = Instant.now(clock);

        solicitacao.assumir(operador, agora);
        SolicitacaoCaixa atualizada = solicitacaoCaixaRepository.saveAndFlush(solicitacao);
        SolicitacaoResponse response = SolicitacaoResponse.from(atualizada);

        publicarAposCommit(new SolicitacaoEvent(TipoEventoSolicitacao.ASSUMIDA, response, agora));

        return response;
    }

    @Transactional
    public SolicitacaoResponse concluirSolicitacao(Long solicitacaoId, String matriculaOperador) {
        SolicitacaoCaixa solicitacao = buscarSolicitacao(solicitacaoId);
        if (solicitacao.getStatus() != StatusSolicitacao.EM_ATENDIMENTO) {
            throw new ConflictException(
                    "A solicitação #" + solicitacaoId + " não pode ser concluída pois está com status "
                            + solicitacao.getStatus() + "."
            );
        }

        if (solicitacao.getOperador() == null
                || !solicitacao.getOperador().getMatricula().equals(matriculaOperador)) {
            throw new ForbiddenOperationException(
                    "Apenas o operador que assumiu a solicitação pode concluí-la."
            );
        }

        Instant agora = Instant.now(clock);
        solicitacao.concluir(agora);
        SolicitacaoCaixa atualizada = solicitacaoCaixaRepository.saveAndFlush(solicitacao);
        SolicitacaoResponse response = SolicitacaoResponse.from(atualizada);

        publicarAposCommit(new SolicitacaoEvent(TipoEventoSolicitacao.CONCLUIDA, response, agora));

        return response;
    }

    @Transactional
    public SolicitacaoResponse cancelarSolicitacao(Long solicitacaoId, String matriculaMovimentador) {
        SolicitacaoCaixa solicitacao = buscarSolicitacao(solicitacaoId);

        if (!solicitacao.getMovimentador().getMatricula().equals(matriculaMovimentador)) {
            throw new ForbiddenOperationException(
                    "Apenas o movimentador que criou a solicitação pode cancelá-la."
            );
        }

        if (solicitacao.getStatus() != StatusSolicitacao.PENDENTE) {
            throw new ConflictException(
                    "A solicitação #" + solicitacaoId + " só pode ser cancelada enquanto estiver PENDENTE. Status atual: "
                            + solicitacao.getStatus() + "."
            );
        }

        Instant agora = Instant.now(clock);
        solicitacao.cancelar(agora);
        SolicitacaoCaixa atualizada = solicitacaoCaixaRepository.saveAndFlush(solicitacao);
        SolicitacaoResponse response = SolicitacaoResponse.from(atualizada);

        publicarAposCommit(new SolicitacaoEvent(TipoEventoSolicitacao.CANCELADA, response, agora));

        return response;
    }

    private SolicitacaoCaixa buscarSolicitacao(Long id) {
        return solicitacaoCaixaRepository.findByIdWithUsuarios(id)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitação #" + id + " não encontrada."));
    }

    private Usuario buscarUsuarioAtivo(String matricula, Role roleEsperada) {
        Usuario usuario = usuarioRepository.findByMatriculaAndAtivoTrue(matricula)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário autenticado não encontrado ou inativo."));

        if (usuario.getRole() != roleEsperada) {
            throw new ForbiddenOperationException("Perfil do usuário não autorizado para esta ação.");
        }
        return usuario;
    }

    private void publicarAposCommit(SolicitacaoEvent evento) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    messagingTemplate.convertAndSend(WebSocketConfig.TOPIC_SOLICITACOES, evento);
                }
            });
        } else {
            messagingTemplate.convertAndSend(WebSocketConfig.TOPIC_SOLICITACOES, evento);
        }
    }
}
