package com.example.mapaacessivelunir;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.ScrollView;

public final class PainelConsulta extends ScrollView {
    public PainelConsulta(Context contexto, AttributeSet attrs) { super(contexto, attrs); }
    @Override protected void onMeasure(int largura, int altura) {
        if (MeasureSpec.getMode(altura) == MeasureSpec.AT_MOST) {
            int limite = Math.round(MeasureSpec.getSize(altura) * 0.49f);
            altura = MeasureSpec.makeMeasureSpec(limite, MeasureSpec.AT_MOST);
        }
        super.onMeasure(largura, altura);
    }
}
