package com.example.mapaacessivelunir;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

final class ConsultaEndereco {
    interface Retorno { void recebido(String endereco); }
    private final Geocoder geocoder;
    private final Handler principal = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private Future<?> tarefa;
    private int geracao;
    ConsultaEndereco(Context contexto) { geocoder = new Geocoder(contexto, new Locale("pt","BR")); }

    void cancelar() {
        geracao++;
        if (tarefa != null) tarefa.cancel(true);
        principal.removeCallbacksAndMessages(null);
    }
    void buscar(Ponto ponto, Retorno retorno) {
        cancelar();
        final int pedido = geracao;
        if (!Geocoder.isPresent()) { retorno.recebido(null); return; }
        principal.postDelayed(() -> entregar(pedido, null, retorno), 12000);
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                geocoder.getFromLocation(ponto.latitude, ponto.longitude, 1, new Geocoder.GeocodeListener() {
                    @Override public void onGeocode(List<Address> enderecos) { responder(pedido, enderecos, retorno); }
                    @Override public void onError(String erro) { responder(pedido, null, retorno); }
                });
            } catch (RuntimeException erro) { responder(pedido, null, retorno); }
        } else {
            tarefa = executor.submit(() -> {
                try { responder(pedido, geocoder.getFromLocation(ponto.latitude,ponto.longitude,1), retorno); }
                catch (IOException | RuntimeException erro) { responder(pedido,null,retorno); }
            });
        }
    }
    private void responder(int pedido, List<Address> lista, Retorno retorno) {
        String texto = lista == null || lista.isEmpty() ? null : lista.get(0).getAddressLine(0);
        principal.post(() -> entregar(pedido, texto, retorno));
    }
    private void entregar(int pedido, String texto, Retorno retorno) {
        if (geracao != pedido) return;
        geracao++;
        principal.removeCallbacksAndMessages(null);
        retorno.recebido(texto);
    }
    void fechar() { cancelar(); executor.shutdownNow(); }
}
