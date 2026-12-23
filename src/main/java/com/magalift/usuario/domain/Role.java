package com.magalift.usuario.domain;

public enum Role {
    MOVIMENTADOR,
    OPERADOR_EMPILHADEIRA;

    public String asAuthority() {
        return "ROLE_" + name();
    }
}
