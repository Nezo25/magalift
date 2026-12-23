package com.magalift;

import com.magalift.operador.domain.OperadorSessao;
import com.magalift.operador.domain.StatusOperador;
import com.magalift.operador.repository.OperadorSessaoRepository;
import com.magalift.solicitacao.domain.AndarMezanino;
import com.magalift.solicitacao.domain.SolicitacaoCaixa;
import com.magalift.solicitacao.repository.SolicitacaoCaixaRepository;
import com.magalift.usuario.domain.Usuario;
import com.magalift.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class OptimisticLockingIntegrationTest {

    @Autowired
    private OperadorSessaoRepository operadorSessaoRepository;

    @Autowired
    private SolicitacaoCaixaRepository solicitacaoCaixaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    void deveLancarOptimisticLockingFailureAoAtualizarSolicitacaoDesatualizada() {
        Usuario mov1 = usuarioRepository.findByMatricula("MOV001").orElseThrow();
        Usuario op1 = usuarioRepository.findByMatricula("OP001").orElseThrow();

        SolicitacaoCaixa criada = solicitacaoCaixaRepository.saveAndFlush(
                new SolicitacaoCaixa(AndarMezanino.ANDAR_3, 4, "Teste concorrência", mov1, Instant.now())
        );

        // Duas leituras concorrentes da mesma versão
        SolicitacaoCaixa leituraA = solicitacaoCaixaRepository.findById(criada.getId()).orElseThrow();
        SolicitacaoCaixa leituraB = solicitacaoCaixaRepository.findById(criada.getId()).orElseThrow();

        leituraA.assumir(op1, Instant.now());
        solicitacaoCaixaRepository.saveAndFlush(leituraA);

        // Segunda atualização usando versão obsoleta deve falhar com OptimisticLockingFailureException
        leituraB.cancelar(Instant.now());
        assertThatThrownBy(() -> solicitacaoCaixaRepository.saveAndFlush(leituraB))
                .isInstanceOf(OptimisticLockingFailureException.class);
    }

    @Test
    void deveLancarOptimisticLockingFailureAoAtualizarSessaoOperadorDesatualizada() {
        OperadorSessao leituraA = operadorSessaoRepository.findByOperadorMatricula("OP001").orElseThrow();
        OperadorSessao leituraB = operadorSessaoRepository.findByOperadorMatricula("OP001").orElseThrow();

        StatusOperador proximoStatus = leituraA.getStatusAtual() == StatusOperador.ONLINE
                ? StatusOperador.OFFLINE
                : StatusOperador.ONLINE;

        leituraA.alterarStatus(proximoStatus, Instant.now());
        operadorSessaoRepository.saveAndFlush(leituraA);

        leituraB.alterarStatus(StatusOperador.BANHEIRO, Instant.now());
        assertThatThrownBy(() -> operadorSessaoRepository.saveAndFlush(leituraB))
                .isInstanceOf(OptimisticLockingFailureException.class);
    }
}
