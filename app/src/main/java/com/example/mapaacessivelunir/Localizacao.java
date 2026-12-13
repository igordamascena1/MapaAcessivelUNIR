package com.example.mapaacessivelunir;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.util.concurrent.TimeUnit;

final class Localizacao implements LocationListener {
    interface Retorno { void local(Location resultado); void aviso(String texto); }
    private final LocationManager gerente;
    private final Retorno retorno;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable limite = () -> encerrarComAviso("Ainda não foi possível obter sua localização. Tente novamente em um local aberto.");
    private boolean buscando;
    Localizacao(Activity tela, Retorno retorno) {
        gerente = (LocationManager) tela.getSystemService(Activity.LOCATION_SERVICE);
        this.retorno = retorno;
    }
    boolean estaAtivada() {
        if (Build.VERSION.SDK_INT >= 28) return gerente.isLocationEnabled();
        return gerente.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                gerente.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
    }
    @SuppressLint("MissingPermission")
    void buscar() {
        cancelar();
        Location melhor = null;
        for (String fonte : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
            try {
                if (!gerente.isProviderEnabled(fonte)) continue;
                Location previa = gerente.getLastKnownLocation(fonte);
                if (previa != null && TimeUnit.NANOSECONDS.toSeconds(SystemClock.elapsedRealtimeNanos() - previa.getElapsedRealtimeNanos()) < 60
                        && (melhor == null || previa.getAccuracy() < melhor.getAccuracy())) melhor = previa;
                gerente.requestLocationUpdates(fonte, 0L, 0f, this, Looper.getMainLooper());
                buscando = true;
            } catch (IllegalArgumentException | SecurityException ignorada) {  }
        }
        if (melhor != null) { cancelar(); retorno.local(melhor); return; }
        if (!buscando) { retorno.aviso("Ative a localização do aparelho e tente novamente."); return; }
        handler.postDelayed(limite, 25000);
    }
    private void encerrarComAviso(String texto) { cancelar(); retorno.aviso(texto); }
    void cancelar() {
        handler.removeCallbacks(limite);
        if (buscando) {
            buscando = false;
            try { gerente.removeUpdates(this); } catch (SecurityException ignorada) { }
        }
    }
    @Override public void onLocationChanged(Location local) {
        if (buscando && local != null) { cancelar(); retorno.local(local); }
    }
    @Override public void onProviderEnabled(String fonte) {}
    @Override public void onProviderDisabled(String fonte) {}
    @Override public void onStatusChanged(String fonte, int status, Bundle dados) {}
}
