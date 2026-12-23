package com.magalift.shared.security;

import com.magalift.config.WebSocketProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

@Component
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final WebSocketProperties webSocketProperties;

    public StompAuthChannelInterceptor(
            JwtService jwtService,
            CustomUserDetailsService userDetailsService,
            WebSocketProperties webSocketProperties
    ) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.webSocketProperties = webSocketProperties;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || !StompCommand.CONNECT.equals(accessor.getCommand())) {
            return message;
        }

        String authHeader = accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
            String token = authHeader.substring(BEARER_PREFIX.length()).trim();
            String matricula = jwtService.extrairMatriculaValida(token)
                    .orElseThrow(() -> new MessagingException("Token JWT inválido ou expirado na conexão WebSocket."));

            UserDetails userDetails = userDetailsService.loadUserByUsername(matricula);
            if (!userDetails.isEnabled()) {
                throw new MessagingException("Usuário inativo na conexão WebSocket.");
            }

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            accessor.setUser(authentication);
            return message;
        }

        if (webSocketProperties.requireAuth()) {
            throw new MessagingException("Cabeçalho Authorization Bearer é obrigatório para conectar ao WebSocket.");
        }

        return message;
    }
}
