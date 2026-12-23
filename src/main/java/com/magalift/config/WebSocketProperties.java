package com.magalift.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "magalift.websocket")
public record WebSocketProperties(
        boolean requireAuth
) {
}
