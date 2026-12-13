package com.example.mapaacessivelunir;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.Surface;
import android.view.WindowManager;
import android.widget.TextView;

final class Bussola implements SensorEventListener {
    private static final String[] DIRECOES = {"Norte", "Nordeste", "Leste", "Sudeste", "Sul", "Sudoeste", "Oeste", "Noroeste"};
    private final SensorManager sensores;
    private final Sensor acelerometro, magnetometro;
    private final WindowManager janela;
    private final RosaDosVentos rosa;
    private final TextView leitura;
    private final float[] gravidade = new float[3], campo = new float[3];
    private final float[] rotacao = new float[9], tela = new float[9], orientacao = new float[3];
    private boolean temGravidade, temCampo;
    private int anterior = -1;

    Bussola(Context contexto, RosaDosVentos rosa, TextView leitura) {
        sensores = (SensorManager) contexto.getSystemService(Context.SENSOR_SERVICE);
        janela = (WindowManager) contexto.getSystemService(Context.WINDOW_SERVICE);
        acelerometro = sensores.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        magnetometro = sensores.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        this.rosa = rosa;
        this.leitura = leitura;
    }
    void iniciar() {
        temCampo = temGravidade = false;
        anterior = -1;
        rosa.indicar(-1);
        if (acelerometro == null || magnetometro == null) {
            String ausente = acelerometro == null && magnetometro == null ? "acelerômetro e sensor magnético" :
                    (acelerometro == null ? "acelerômetro" : "sensor magnético");
            leitura.setText("Indisponível: " + ausente);
            return;
        }
        boolean a = sensores.registerListener(this, acelerometro, SensorManager.SENSOR_DELAY_UI);
        boolean m = sensores.registerListener(this, magnetometro, SensorManager.SENSOR_DELAY_UI);
        if (!a || !m) parar();
        leitura.setText(a && m ? "Aguardando sensores…" : "Leitura dos sensores indisponível");
    }
    void parar() { sensores.unregisterListener(this); }

    @Override public void onSensorChanged(SensorEvent evento) {
        boolean aceleracao = evento.sensor.getType() == Sensor.TYPE_ACCELEROMETER;
        float[] destino = aceleracao ? gravidade : campo;
        boolean primeira = aceleracao ? !temGravidade : !temCampo;
        for (int i = 0; i < 3; i++) {
            destino[i] = primeira ? evento.values[i] : 0.75f * destino[i] + 0.25f * evento.values[i];
        }
        if (aceleracao) temGravidade = true; else temCampo = true;
        if (!temGravidade || !temCampo || !SensorManager.getRotationMatrix(rotacao, null, gravidade, campo)) return;
        int x = SensorManager.AXIS_X, y = SensorManager.AXIS_Y;
        switch (janela.getDefaultDisplay().getRotation()) {
            case Surface.ROTATION_90: x = SensorManager.AXIS_Y; y = SensorManager.AXIS_MINUS_X; break;
            case Surface.ROTATION_180: x = SensorManager.AXIS_MINUS_X; y = SensorManager.AXIS_MINUS_Y; break;
            case Surface.ROTATION_270: x = SensorManager.AXIS_MINUS_Y; y = SensorManager.AXIS_X; break;
        }
        SensorManager.remapCoordinateSystem(rotacao, x, y, tela);
        SensorManager.getOrientation(tela, orientacao);
        int graus = (Math.round((float) Math.toDegrees(orientacao[0])) + 360) % 360;
        if (graus != anterior) {
            anterior = graus;
            rosa.indicar(graus);
            leitura.setText(graus + "° · " + DIRECOES[Math.round(graus / 45f) % 8]);
        }
    }
    @Override public void onAccuracyChanged(Sensor sensor, int precisao) { }
}
