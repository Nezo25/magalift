package com.magalift.operador.domain;

public enum StatusOperador {
    ONLINE,
    BANHEIRO,
    OFFLINE;

    public boolean podeTransicionarPara(StatusOperador destino) {
        if (destino == null || this == destino) {
            return false;
        }
        return switch (this) {
            case OFFLINE -> destino == ONLINE;
            case ONLINE -> destino == BANHEIRO || destino == OFFLINE;
            case BANHEIRO -> destino == ONLINE || destino == OFFLINE;
        };
    }
}
