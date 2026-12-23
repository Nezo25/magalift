package com.magalift.operador.domain;

public enum StatusOperador {
    ONLINE,
    BANHEIRO,
    ALMOCO,
    OFFLINE;

    public boolean isPausa() {
        return this == BANHEIRO || this == ALMOCO;
    }

    public boolean podeTransicionarPara(StatusOperador destino) {
        if (destino == null || this == destino) {
            return false;
        }
        return switch (this) {
            case OFFLINE -> destino == ONLINE;
            case ONLINE -> destino == BANHEIRO || destino == ALMOCO || destino == OFFLINE;
            case BANHEIRO -> destino == ONLINE || destino == ALMOCO || destino == OFFLINE;
            case ALMOCO -> destino == ONLINE || destino == BANHEIRO || destino == OFFLINE;
        };
    }
}
