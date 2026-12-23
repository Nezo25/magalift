package com.magalift.solicitacao.domain;

public enum AndarMezanino {
    ANDAR_1("1º Andar"),
    ANDAR_2("2º Andar"),
    ANDAR_3("3º Andar"),
    ANDAR_4("4º Andar");

    private final String descricao;

    AndarMezanino(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
