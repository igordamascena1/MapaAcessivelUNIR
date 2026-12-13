package com.example.mapaacessivelunir;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;

final class BancoDePontos extends SQLiteOpenHelper {
    BancoDePontos(Context contexto) { super(contexto, "mapa_acessivel.db", null, 1); }

    @Override public void onCreate(SQLiteDatabase banco) {
        banco.execSQL("CREATE TABLE pontos (id INTEGER PRIMARY KEY, titulo TEXT NOT NULL, " +
                "categoria TEXT NOT NULL, descricao TEXT NOT NULL, latitude REAL NOT NULL, longitude REAL NOT NULL)");
    }
    @Override public void onUpgrade(SQLiteDatabase banco, int antiga, int nova) {
        throw new IllegalStateException("Versão de banco desconhecida: " + nova);
    }
    long adicionar(String titulo, String categoria, String descricao, double latitude, double longitude) {
        ContentValues dados = new ContentValues();
        dados.put("titulo", titulo);
        dados.put("categoria", categoria);
        dados.put("descricao", descricao);
        dados.put("latitude", latitude);
        dados.put("longitude", longitude);
        return getWritableDatabase().insertOrThrow("pontos", null, dados);
    }
    void excluir(long id) {
        getWritableDatabase().delete("pontos", "id = ?", new String[]{Long.toString(id)});
    }
    List<Ponto> listar() {
        List<Ponto> pontos = new ArrayList<>();
        String consulta = "SELECT id, titulo, categoria, descricao, latitude, longitude FROM pontos ORDER BY id";
        try (Cursor cursor = getReadableDatabase().rawQuery(consulta, null)) {
            while (cursor.moveToNext()) {
                pontos.add(new Ponto(cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                        cursor.getString(3), cursor.getDouble(4), cursor.getDouble(5)));
            }
        }
        return pontos;
    }
}
