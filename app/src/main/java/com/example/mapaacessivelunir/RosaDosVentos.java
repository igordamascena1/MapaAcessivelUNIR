package com.example.mapaacessivelunir;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;

public final class RosaDosVentos extends View {
    private final Drawable icone;
    private int graus = -1;

    public RosaDosVentos(Context contexto, AttributeSet atributos) {
        super(contexto, atributos);
        icone = contexto.getDrawable(R.drawable.icone_bussola).mutate();
    }

    void indicar(int valor) {
        graus = valor;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas tela) {
        super.onDraw(tela);
        int margem = (int) (Math.min(getWidth(), getHeight()) * 0.08f);
        int disponivel = Math.max(0, Math.min(getWidth(), getHeight()) - 2 * margem);
        float escala = (float) disponivel / Math.max(icone.getIntrinsicWidth(), icone.getIntrinsicHeight());
        int meiaLargura = Math.round(icone.getIntrinsicWidth() * escala / 2f);
        int meiaAltura = Math.round(icone.getIntrinsicHeight() * escala / 2f);
        icone.setBounds(-meiaLargura, -meiaAltura, meiaLargura, meiaAltura);
        icone.setAlpha(graus >= 0 ? 255 : 96);
        tela.save();
        tela.translate(getWidth() / 2f, getHeight() / 2f);
        if (graus >= 0) {
            tela.rotate(-graus);
        }
        icone.draw(tela);
        tela.restore();
    }
}
