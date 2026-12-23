package com.magalift;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.magalift.config.WebSocketConfig;
import com.magalift.operador.domain.OperadorStatusLog;
import com.magalift.operador.domain.StatusOperador;
import com.magalift.operador.dto.OperadorStatusEvent;
import com.magalift.operador.repository.OperadorStatusLogRepository;
import com.magalift.solicitacao.dto.SolicitacaoEvent;
import com.magalift.solicitacao.dto.TipoEventoSolicitacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.support.AbstractSubscribableChannel;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FluxoOperacionalIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OperadorStatusLogRepository operadorStatusLogRepository;

    @Autowired
    @Qualifier("brokerChannel")
    private AbstractSubscribableChannel brokerChannel;

    private final List<Message<?>> capturedBrokerMessages = new CopyOnWriteArrayList<>();

    @BeforeEach
    void setupBrokerCapture() {
        capturedBrokerMessages.clear();
        brokerChannel.addInterceptor(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                capturedBrokerMessages.add(message);
                return message;
            }
        });
    }

    @Test
    void deveExecutarFluxoCompletoComBloqueioBanheiroAuditoriaIdorEWebSocket() throws Exception {
        // 1. Login com seeds BCrypt da migration V1__init.sql
        String tokenOperador = autenticar("OP001", "123456");
        String tokenMov1 = autenticar("MOV001", "123456");
        String tokenMov2 = autenticar("MOV002", "123456");

        // Login inválido -> 401
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"matricula": "OP001", "senha": "errada"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("CREDENCIAIS_INVALIDAS"));

        // 2. Status inicial é OFFLINE -> criação de solicitação bloqueada (409)
        mockMvc.perform(get("/api/operadores/status-geral")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenMov1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sistemaDisponivelParaPedidos").value(false))
                .andExpect(jsonPath("$.statusAtual").value("OFFLINE"));

        mockMvc.perform(post("/api/solicitacoes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenMov1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"andar": "ANDAR_1", "quantidadeAproximada": 5}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OPERADOR_INDISPONIVEL"));

        // Movimentador não pode alterar status de operador -> 403
        mockMvc.perform(patch("/api/operadores/me/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenMov1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "ONLINE"}
                                """))
                .andExpect(status().isForbidden());

        // Transição inválida OFFLINE -> BANHEIRO -> 409
        mockMvc.perform(patch("/api/operadores/me/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenOperador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "BANHEIRO"}
                                """))
                .andExpect(status().isConflict());

        // 3. Operador fica ONLINE -> grava log e publica evento WebSocket
        capturedBrokerMessages.clear();
        mockMvc.perform(patch("/api/operadores/me/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenOperador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "ONLINE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusAtual").value("ONLINE"))
                .andExpect(jsonPath("$.version").value(1));

        OperadorStatusEvent eventoOnline = extrairUltimoEvento(WebSocketConfig.TOPIC_OPERADOR_STATUS, OperadorStatusEvent.class);
        assertThat(eventoOnline.sistemaDisponivelParaPedidos()).isTrue();
        assertThat(eventoOnline.statusAnterior()).isEqualTo(StatusOperador.OFFLINE);
        assertThat(eventoOnline.statusNovo()).isEqualTo(StatusOperador.ONLINE);

        // 4. Operador vai ao BANHEIRO -> bloqueia novos pedidos com mensagem específica (409)
        capturedBrokerMessages.clear();
        mockMvc.perform(patch("/api/operadores/me/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenOperador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "BANHEIRO"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusAtual").value("BANHEIRO"));

        OperadorStatusEvent eventoBanheiro = extrairUltimoEvento(WebSocketConfig.TOPIC_OPERADOR_STATUS, OperadorStatusEvent.class);
        assertThat(eventoBanheiro.sistemaDisponivelParaPedidos()).isFalse();

        mockMvc.perform(post("/api/solicitacoes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenMov1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"andar": "ANDAR_2", "quantidadeAproximada": 10, "observacao": "Urgente"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OPERADOR_INDISPONIVEL"))
                .andExpect(jsonPath("$.detail").value("Operador em pausa (BANHEIRO). Aguarde o retorno para solicitar caixas."));

        // 5. Operador entra em pausa de ALMOÇO -> bloqueia pedidos com mensagem de almoço (409)
        capturedBrokerMessages.clear();
        mockMvc.perform(patch("/api/operadores/me/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenOperador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "ALMOCO"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusAtual").value("ALMOCO"));

        OperadorStatusEvent eventoAlmoco = extrairUltimoEvento(WebSocketConfig.TOPIC_OPERADOR_STATUS, OperadorStatusEvent.class);
        assertThat(eventoAlmoco.sistemaDisponivelParaPedidos()).isFalse();
        assertThat(eventoAlmoco.statusNovo()).isEqualTo(StatusOperador.ALMOCO);

        mockMvc.perform(post("/api/solicitacoes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenMov1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"andar": "ANDAR_2"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OPERADOR_INDISPONIVEL"))
                .andExpect(jsonPath("$.detail").value("Operador em pausa de ALMOÇO. Aguarde o retorno para solicitar caixas."));

        // 5b. Operador retorna para ONLINE
        mockMvc.perform(patch("/api/operadores/me/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenOperador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "ONLINE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusAtual").value("ONLINE"));

        // Verifica trilha imutável de auditoria (4 transições registradas)
        List<OperadorStatusLog> logs = operadorStatusLogRepository.findByMatriculaOrderByTimestampDesc("OP001");
        assertThat(logs).hasSize(4);

        // 6. MOV001 cria solicitação no ANDAR_2 (201 Created)
        capturedBrokerMessages.clear();
        MvcResult criacao1 = mockMvc.perform(post("/api/solicitacoes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenMov1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"andar": "ANDAR_2", "quantidadeAproximada": 8, "observacao": "Caixas grandes"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.movimentadorMatricula").value("MOV001"))
                .andReturn();
        long sol1Id = objectMapper.readTree(criacao1.getResponse().getContentAsString()).get("id").asLong();

        SolicitacaoEvent eventoCriada = extrairUltimoEvento(WebSocketConfig.TOPIC_SOLICITACOES, SolicitacaoEvent.class);
        assertThat(eventoCriada.tipo()).isEqualTo(TipoEventoSolicitacao.CRIADA);
        assertThat(eventoCriada.solicitacao().id()).isEqualTo(sol1Id);

        // Prevenção de duplicidade: novo pedido PENDENTE para o mesmo ANDAR_2 -> 409
        mockMvc.perform(post("/api/solicitacoes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenMov2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"andar": "ANDAR_2", "quantidadeAproximada": 3}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLITO_OPERACIONAL"));

        // MOV002 cria solicitação no ANDAR_4 -> 201 Created
        MvcResult criacao2 = mockMvc.perform(post("/api/solicitacoes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenMov2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"andar": "ANDAR_4"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long sol2Id = objectMapper.readTree(criacao2.getResponse().getContentAsString()).get("id").asLong();

        // Listagem FIFO: sol1 deve aparecer antes de sol2
        mockMvc.perform(get("/api/solicitacoes/ativas")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenOperador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(sol1Id))
                .andExpect(jsonPath("$[1].id").value(sol2Id));

        // 7. IDOR check: MOV002 tenta cancelar pedido do MOV001 -> 403 Forbidden
        mockMvc.perform(patch("/api/solicitacoes/{id}/cancelar", sol1Id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenMov2)))
                .andExpect(status().isForbidden());

        // MOV002 cancela o próprio pedido PENDENTE -> 200 OK
        mockMvc.perform(patch("/api/solicitacoes/{id}/cancelar", sol2Id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenMov2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"))
                .andExpect(jsonPath("$.canceladoEm").isNotEmpty());

        // 8. Operador assume sol1 -> EM_ATENDIMENTO
        mockMvc.perform(patch("/api/solicitacoes/{id}/assumir", sol1Id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenOperador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ATENDIMENTO"))
                .andExpect(jsonPath("$.operadorMatricula").value("OP001"))
                .andExpect(jsonPath("$.iniciadoEm").isNotEmpty())
                .andExpect(jsonPath("$.version").value(1));

        // MOV001 tenta cancelar pedido já EM_ATENDIMENTO -> 409 Conflict
        mockMvc.perform(patch("/api/solicitacoes/{id}/cancelar", sol1Id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenMov1)))
                .andExpect(status().isConflict());

        // 9. Operador conclui sol1 -> CONCLUIDA
        mockMvc.perform(patch("/api/solicitacoes/{id}/concluir", sol1Id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenOperador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.concluidoEm").isNotEmpty());

        // Lista de ativas agora deve estar vazia
        mockMvc.perform(get("/api/solicitacoes/ativas")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenOperador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    private <T> T extrairUltimoEvento(String destino, Class<T> clazz) throws Exception {
        Message<?> mensagem = capturedBrokerMessages.stream()
                .filter(m -> destino.equals(SimpMessageHeaderAccessor.getDestination(m.getHeaders())))
                .reduce((first, second) -> second)
                .orElseThrow(() -> new AssertionError("Nenhuma mensagem publicada em " + destino));

        Object payload = mensagem.getPayload();
        if (payload instanceof byte[] bytes) {
            return objectMapper.readValue(bytes, clazz);
        }
        return objectMapper.convertValue(payload, clazz);
    }

    private String autenticar(String matricula, String senha) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"matricula": "%s", "senha": "%s"}
                                """.formatted(matricula, senha)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
