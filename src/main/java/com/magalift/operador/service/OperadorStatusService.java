package com.magalift.operador.service;

import com.magalift.config.WebSocketConfig;
import com.magalift.operador.domain.OperadorSessao;
import com.magalift.operador.domain.OperadorStatusLog;
import com.magalift.operador.domain.StatusOperador;
import com.magalift.operador.dto.AlterarStatusOperadorRequest;
import com.magalift.operador.dto.OperadorStatusEvent;
import com.magalift.operador.dto.OperadorStatusResponse;
import com.magalift.operador.dto.StatusGeralOperadoresResponse;
import com.magalift.operador.repository.OperadorSessaoRepository;
import com.magalift.operador.repository.OperadorStatusLogRepository;
import com.magalift.shared.exception.ConflictException;
import com.magalift.shared.exception.ForbiddenOperationException;
import com.magalift.shared.exception.OperadorIndisponivelException;
import com.magalift.shared.exception.ResourceNotFoundException;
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
public class OperadorStatusService {

    private static final String MSG_OPERADOR_BANHEIRO =
            "Operador em pausa (BANHEIRO). Aguarde o retorno para solicitar caixas.";
    private static final String MSG_OPERADOR_ALMOCO =
            "Operador em pausa de ALMOÇO. Aguarde o retorno para solicitar caixas.";
    private static final String MSG_OPERADORES_EM_PAUSA =
            "Operadores em pausa (BANHEIRO / ALMOÇO). Aguarde o retorno para solicitar caixas.";
    private static final String MSG_OPERADOR_OFFLINE =
            "Nenhum operador de empilhadeira disponível (OFFLINE). Aguarde o início do turno para solicitar caixas.";

    private final UsuarioRepository usuarioRepository;
    private final OperadorSessaoRepository operadorSessaoRepository;
    private final OperadorStatusLogRepository operadorStatusLogRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final Clock clock;

    public OperadorStatusService(
            UsuarioRepository usuarioRepository,
            OperadorSessaoRepository operadorSessaoRepository,
            OperadorStatusLogRepository operadorStatusLogRepository,
            SimpMessagingTemplate messagingTemplate,
            Clock clock
    ) {
        this.usuarioRepository = usuarioRepository;
        this.operadorSessaoRepository = operadorSessaoRepository;
        this.operadorStatusLogRepository = operadorStatusLogRepository;
        this.messagingTemplate = messagingTemplate;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public StatusGeralOperadoresResponse consultarStatusGeral() {
        List<OperadorSessao> sessoes = operadorSessaoRepository.findAllAtivosComOperador();

        long online = sessoes.stream().filter(s -> s.getStatusAtual() == StatusOperador.ONLINE).count();
        long banheiro = sessoes.stream().filter(s -> s.getStatusAtual() == StatusOperador.BANHEIRO).count();
        long almoco = sessoes.stream().filter(s -> s.getStatusAtual() == StatusOperador.ALMOCO).count();
        long offline = sessoes.stream().filter(s -> s.getStatusAtual() == StatusOperador.OFFLINE).count();

        boolean disponivel = online > 0;
        StatusOperador statusAtual = resolverStatusPredominante(online, banheiro, almoco);
        String motivoBloqueio = resolverMotivoBloqueio(online, banheiro, almoco);

        List<OperadorStatusResponse> operadores = sessoes.stream()
                .map(OperadorStatusResponse::from)
                .toList();

        return new StatusGeralOperadoresResponse(
                disponivel,
                statusAtual,
                motivoBloqueio,
                online,
                banheiro,
                almoco,
                offline,
                operadores
        );
    }

    @Transactional
    public OperadorStatusResponse alterarMeuStatus(String matriculaOperador, AlterarStatusOperadorRequest request) {
        Usuario operador = usuarioRepository.findByMatriculaAndAtivoTrue(matriculaOperador)
                .orElseThrow(() -> new ResourceNotFoundException("Operador autenticado não encontrado ou inativo."));

        if (operador.getRole() != Role.OPERADOR_EMPILHADEIRA) {
            throw new ForbiddenOperationException("Apenas operadores de empilhadeira podem alterar status operacional.");
        }

        Instant agora = Instant.now(clock);
        StatusOperador novoStatus = request.status();

        OperadorSessao sessao = operadorSessaoRepository.findByOperadorMatricula(matriculaOperador)
                .orElseGet(() -> operadorSessaoRepository.saveAndFlush(
                        new OperadorSessao(operador, StatusOperador.OFFLINE, agora)
                ));

        StatusOperador statusAnterior = sessao.getStatusAtual();
        validarTransicao(statusAnterior, novoStatus);

        sessao.alterarStatus(novoStatus, agora);
        OperadorSessao sessaoAtualizada = operadorSessaoRepository.saveAndFlush(sessao);

        OperadorStatusLog logAuditoria = new OperadorStatusLog(operador, statusAnterior, novoStatus, agora);
        operadorStatusLogRepository.save(logAuditoria);

        long operadoresOnline = operadorSessaoRepository.countAtivosByStatusAtual(StatusOperador.ONLINE);
        long operadoresBanheiro = operadorSessaoRepository.countAtivosByStatusAtual(StatusOperador.BANHEIRO);
        long operadoresAlmoco = operadorSessaoRepository.countAtivosByStatusAtual(StatusOperador.ALMOCO);
        boolean disponivel = operadoresOnline > 0;
        String motivoBloqueio = resolverMotivoBloqueio(operadoresOnline, operadoresBanheiro, operadoresAlmoco);

        OperadorStatusEvent evento = new OperadorStatusEvent(
                operador.getMatricula(),
                operador.getNome(),
                statusAnterior,
                novoStatus,
                agora,
                disponivel,
                operadoresOnline,
                motivoBloqueio
        );

        publicarAposCommit(WebSocketConfig.TOPIC_OPERADOR_STATUS, evento);

        return OperadorStatusResponse.from(sessaoAtualizada);
    }

    @Transactional(readOnly = true)
    public void validarDisponibilidadeParaPedidos() {
        long online = operadorSessaoRepository.countAtivosByStatusAtual(StatusOperador.ONLINE);
        if (online > 0) {
            return;
        }

        long emBanheiro = operadorSessaoRepository.countAtivosByStatusAtual(StatusOperador.BANHEIRO);
        long emAlmoco = operadorSessaoRepository.countAtivosByStatusAtual(StatusOperador.ALMOCO);
        throw new OperadorIndisponivelException(resolverMotivoBloqueio(0, emBanheiro, emAlmoco));
    }

    @Transactional(readOnly = true)
    public void validarOperadorOnline(String matriculaOperador) {
        StatusOperador statusAtual = operadorSessaoRepository.findByOperadorMatricula(matriculaOperador)
                .map(OperadorSessao::getStatusAtual)
                .orElse(StatusOperador.OFFLINE);

        if (statusAtual != StatusOperador.ONLINE) {
            throw new ConflictException(
                    "Operador precisa estar ONLINE para assumir solicitações. Status atual: " + statusAtual + "."
            );
        }
    }

    private void validarTransicao(StatusOperador statusAnterior, StatusOperador novoStatus) {
        if (statusAnterior == novoStatus) {
            throw new ConflictException("Operador já se encontra no status " + novoStatus + ".");
        }
        if (!statusAnterior.podeTransicionarPara(novoStatus)) {
            throw new ConflictException(
                    "Transição de status inválida de " + statusAnterior + " para " + novoStatus
                            + ". O operador deve ficar ONLINE antes de entrar em pausa."
            );
        }
    }

    private StatusOperador resolverStatusPredominante(long online, long banheiro, long almoco) {
        if (online > 0) {
            return StatusOperador.ONLINE;
        }
        if (almoco > 0) {
            return StatusOperador.ALMOCO;
        }
        if (banheiro > 0) {
            return StatusOperador.BANHEIRO;
        }
        return StatusOperador.OFFLINE;
    }

    private String resolverMotivoBloqueio(long online, long banheiro, long almoco) {
        if (online > 0) {
            return null;
        }
        if (banheiro > 0 && almoco > 0) {
            return MSG_OPERADORES_EM_PAUSA;
        }
        if (almoco > 0) {
            return MSG_OPERADOR_ALMOCO;
        }
        if (banheiro > 0) {
            return MSG_OPERADOR_BANHEIRO;
        }
        return MSG_OPERADOR_OFFLINE;
    }

    private void publicarAposCommit(String destino, Object payload) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    messagingTemplate.convertAndSend(destino, payload);
                }
            });
        } else {
            messagingTemplate.convertAndSend(destino, payload);
        }
    }
}
