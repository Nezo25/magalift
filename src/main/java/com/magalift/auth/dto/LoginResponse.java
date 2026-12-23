package com.magalift.auth.dto;

import com.magalift.usuario.domain.Role;

public record LoginResponse(
        String token,
        String tipo,
        long expiraEmSegundos,
        Long usuarioId,
        String matricula,
        String nome,
        Role role
) {
    public static LoginResponse bearer(
            String token,
            long expiraEmSegundos,
            Long usuarioId,
            String matricula,
            String nome,
            Role role
    ) {
        return new LoginResponse(token, "Bearer", expiraEmSegundos, usuarioId, matricula, nome, role);
    }
}
