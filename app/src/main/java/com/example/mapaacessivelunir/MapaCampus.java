package com.example.mapaacessivelunir;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

final class MapaCampus {
    interface Eventos {
        void aoCadastrar(double lat, double lon);
        void aoSelecionar(long id);
    }

    static final double LAT_CAMPUS = -8.83525;
    static final double LON_CAMPUS = -63.94064;
    double latitude = LAT_CAMPUS;
    double longitude = LON_CAMPUS;
    double zoom = 17;
    private final WebView web;
    private final Eventos eventos;
    private boolean pronto;
    private boolean enquadrarAoCarregar;
    private boolean encerrado;
    private String dados = "[]";
    private long selecionado = -1;
    private Double latUsuario;
    private Double lonUsuario;

    @SuppressLint("SetJavaScriptEnabled")
    MapaCampus(WebView web, Eventos eventos) {
        this.web = web;
        this.eventos = eventos;
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setUserAgentString(
                web.getSettings().getUserAgentString() + " MapaAcessivelUNIR/1.0"
        );
        web.addJavascriptInterface(new Ponte(), "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest pedido) {
                Uri uri = pedido.getUrl();
                String caminho = uri.getPath();
                boolean recursoLocal = caminho != null &&
                        (caminho.equals("/mapa.html") || caminho.equals("/mapa.js") ||
                         caminho.matches("/icone_(cadeira|elevador|barreira)\\.png"));
                if ("https".equals(uri.getScheme()) &&
                        "appassets.androidplatform.net".equals(uri.getHost()) && recursoLocal) {
                    try {
                        String tipo = caminho.endsWith(".js") ? "application/javascript" :
                                caminho.endsWith(".png") ? "image/png" : "text/html";
                        return new WebResourceResponse(
                                tipo, "UTF-8", view.getContext().getAssets().open(caminho.substring(1))
                        );
                    } catch (IOException ignorada) {
                        return new WebResourceResponse(
                                "text/plain", "UTF-8", new ByteArrayInputStream(new byte[0])
                        );
                    }
                }
                if ("https".equals(uri.getScheme()) &&
                        "tile.openstreetmap.org".equals(uri.getHost()) &&
                        caminho != null && caminho.matches("/[0-9]+/[0-9]+/[0-9]+\\.png")) {
                    return null;
                }
                return new WebResourceResponse(
                        "text/plain", "UTF-8", new ByteArrayInputStream(new byte[0])
                );
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest pedido) {
                Uri uri = pedido.getUrl();
                if (pedido.hasGesture() &&
                        "https://www.openstreetmap.org/copyright".equals(uri.toString())) {
                    Context contexto = view.getContext();
                    Intent abrir = new Intent(Intent.ACTION_VIEW, uri);
                    if (abrir.resolveActivity(contexto.getPackageManager()) != null) {
                        contexto.startActivity(abrir);
                    }
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (encerrado) return;
                pronto = true;
                atualizarMarcas();
                if (latUsuario != null) {
                    executar("mostrarLocal(" + latUsuario + "," + lonUsuario + ")");
                }
                executar("irPara(" + latitude + "," + longitude + "," + zoom + ")");
                if (enquadrarAoCarregar) {
                    enquadrarAoCarregar = false;
                    enquadrarPontos();
                }
            }
        });
        web.loadUrl("https://appassets.androidplatform.net/mapa.html");
    }

    private static boolean valido(double lat, double lon) {
        return lat >= -90 && lat <= 90 && lon >= -180 && lon <= 180;
    }

    private final class Ponte {
        @JavascriptInterface
        public void cadastrar(double lat, double lon) {
            if (valido(lat, lon)) {
                web.post(() -> {
                    if (!encerrado) eventos.aoCadastrar(lat, lon);
                });
            }
        }

        @JavascriptInterface
        public void selecionar(long id) {
            web.post(() -> {
                if (!encerrado) eventos.aoSelecionar(id);
            });
        }

        @JavascriptInterface
        public void vista(double lat, double lon, double nivel) {
            if (valido(lat, lon) && nivel >= 2 && nivel <= 19) {
                web.post(() -> {
                    if (!encerrado) {
                        latitude = lat;
                        longitude = lon;
                        zoom = nivel;
                    }
                });
            }
        }
    }

    void pontos(List<Ponto> todos, long ativo) {
        JSONArray lista = new JSONArray();
        try {
            for (Ponto p : todos) {
                JSONObject item = new JSONObject();
                item.put("id", p.id)
                        .put("titulo", p.titulo)
                        .put("cat", p.categoria)
                        .put("lat", p.latitude)
                        .put("lon", p.longitude);
                lista.put(item);
            }
        } catch (JSONException falha) {
            throw new IllegalStateException(falha);
        }
        dados = lista.toString().replace("\\u2028", "\\\\u2028")
                .replace("\\u2029", "\\\\u2029");
        selecionado = ativo;
        atualizarMarcas();
    }

    private void atualizarMarcas() {
        executar("exibirPontos(" + dados + "," + selecionado + ")");
    }

    void enquadrarPontos() {
        if (pronto) executar("enquadrarPontos()");
        else enquadrarAoCarregar = true;
    }

    private void executar(String comando) {
        if (pronto && !encerrado) web.evaluateJavascript(comando, null);
    }

    void centralizar(double lat, double lon) {
        latitude = lat;
        longitude = lon;
        zoom = 17;
        executar("irPara(" + lat + "," + lon + ",17)");
    }

    void minhaPosicao(double lat, double lon) {
        latitude = lat;
        longitude = lon;
        zoom = 17;
        latUsuario = lat;
        lonUsuario = lon;
        executar("mostrarLocal(" + lat + "," + lon + ")");
    }

    void ocultarPosicao() {
        latUsuario = null;
        lonUsuario = null;
        executar("ocultarLocal()");
    }

    void alinharNorte() {
        executar("alinharNorte()");
    }

    void fechar() {
        encerrado = true;
        web.removeJavascriptInterface("Android");
        web.stopLoading();
        web.destroy();
    }
}
