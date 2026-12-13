package com.example.mapaacessivelunir;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;

final class Permissoes {
    static final int PEDIDO_LOCAL = 41;
    static boolean temLocal(Activity tela) {
        return tela.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || tela.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }
    static void solicitarLocal(Activity tela) {
        tela.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION}, PEDIDO_LOCAL);
    }
}
