package com.example.mapaacessivelunir;

import java.util.Locale;

final class Ponto {
    static final String[] CATEGORIAS = {"Rampa", "Elevador", "Obstáculo"};
    final long id;
    final String titulo, categoria, descricao;
    final double latitude, longitude;

    Ponto(long id, String titulo, String categoria, String descricao, double latitude, double longitude) {
        this.id = id;
        this.titulo = titulo;
        this.categoria = categoria;
        this.descricao = descricao;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    static String coordenadas(double latitude, double longitude) {
        return String.format(new Locale("pt", "BR"), "Latitude %.6f  ·  Longitude %.6f", latitude, longitude);
    }
}
