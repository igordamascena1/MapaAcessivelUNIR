package com.example.mapaacessivelunir;

import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class TesteInstrumentado {
    @Test
    public void usaContextoDoAplicativo() {
        Context contexto = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("com.example.mapaacessivelunir", contexto.getPackageName());
    }
}
