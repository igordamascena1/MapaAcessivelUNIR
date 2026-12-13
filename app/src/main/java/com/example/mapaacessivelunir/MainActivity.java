package com.example.mapaacessivelunir;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.database.SQLException;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.webkit.WebView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MainActivity extends Activity implements MapaCampus.Eventos, Localizacao.Retorno {
    private static final String TODOS = "Todos";
    private static final String[] FILTROS = {TODOS, "Rampa", "Elevador", "Obstáculo"};
    private BancoDePontos banco;
    private List<Ponto> cadastrados;
    private final List<Ponto> visiveis = new ArrayList<>();
    private final Button[] botoesFiltro = new Button[FILTROS.length];
    private String filtro = TODOS;
    private Ponto selecionado;
    private MapaCampus mapa;
    private WebView web;
    private Bussola bussola;
    private Localizacao localizacao;
    private ConsultaEndereco consulta;
    private TextView nomePonto, resumo, endereco;
    private Button listar, excluir;
    private ImageButton localizar;
    private AlertDialog formulario;
    private View campos;
    private double latCadastro, lonCadastro;
    private final BroadcastReceiver modoLocalizacao = new BroadcastReceiver() {
        @Override public void onReceive(Context contexto, Intent evento) {
            if (!localizacao.estaAtivada()) {
                localizacao.cancelar();
                mapa.ocultarPosicao();
                if (!localizar.isEnabled()) aviso("Ative a localização do aparelho e tente novamente.");
            }
        }
    };

    @Override protected void onCreate(Bundle salvo) {
        super.onCreate(salvo);
        setContentView(R.layout.activity_main);
        View raiz = findViewById(R.id.main);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        raiz.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets b = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                int teclado = insets.getInsets(WindowInsets.Type.ime()).bottom;
                v.setPadding(b.left, b.top, b.right, Math.max(b.bottom, teclado));
            } else {
                v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        else getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        nomePonto = findViewById(R.id.nomePonto);
        resumo = findViewById(R.id.resumo);
        endereco = findViewById(R.id.endereco);
        listar = findViewById(R.id.listar);
        localizar = findViewById(R.id.localizar);
        excluir = findViewById(R.id.excluirPonto);
        web = findViewById(R.id.mapa);
        banco = new BancoDePontos(this);
        cadastrados = banco.listar();
        consulta = new ConsultaEndereco(this);
        localizacao = new Localizacao(this, this);
        bussola = new Bussola(this, findViewById(R.id.rosa), findViewById(R.id.orientacao));
        mapa = new MapaCampus(web, this);
        findViewById(R.id.rosa).setOnClickListener(v -> mapa.alinharNorte());
        if (salvo != null) {
            filtro = salvo.getString("filtro", TODOS);
            selecionado = procurar(salvo.getLong("selecionado", -1));
            mapa.latitude = salvo.getDouble("lat", MapaCampus.LAT_CAMPUS);
            mapa.longitude = salvo.getDouble("lon", MapaCampus.LON_CAMPUS);
            mapa.zoom = salvo.getDouble("zoom", 17);
        }
        criarFiltros();
        atualizarMapa();
        mostrarDetalhes();
        listar.setOnClickListener(v -> listarPontos());
        excluir.setOnClickListener(v -> confirmarExclusao());
        localizar.setOnClickListener(v -> {
            mapa.ocultarPosicao();
            if (!localizacao.estaAtivada()) {
                aviso("Ative a localização do aparelho e tente novamente.");
                return;
            }
            if (Permissoes.temLocal(this)) iniciarLocalizacao();
            else Permissoes.solicitarLocal(this);
        });
        if (salvo != null && salvo.getBoolean("formAberto")) {
            abrirFormulario(salvo.getDouble("latCadastro"), salvo.getDouble("lonCadastro"), salvo);
        }
        IntentFilter eventos = new IntentFilter(LocationManager.MODE_CHANGED_ACTION);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(modoLocalizacao, eventos, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(modoLocalizacao, eventos);
    }

    private int dp(int unidade) { return Math.round(unidade * getResources().getDisplayMetrics().density); }
    private void criarFiltros() {
        LinearLayout grupo = findViewById(R.id.filtros);
        for (int i = 0; i < FILTROS.length; i++) {
            String categoria = FILTROS[i];
            Button botao = new Button(this);
            botao.setText(categoria);
            botao.setTextSize(14);
            botao.setAllCaps(false);
            botao.setMinWidth(dp(58));
            botao.setMinimumHeight(dp(48));
            botao.setMinHeight(dp(48));
            botao.setPadding(dp(12), 0, dp(12), 0);
            LinearLayout.LayoutParams pos = new LinearLayout.LayoutParams(-2, -2);
            pos.setMargins(dp(2), 0, dp(3), 0);
            grupo.addView(botao, pos);
            botoesFiltro[i] = botao;
            botao.setOnClickListener(v -> {
                filtro = categoria;
                if (selecionado != null && !visivel(selecionado)) selecionado = null;
                atualizarMapa();
                mostrarDetalhes();
                mapa.enquadrarPontos();
            });
        }
    }
    private boolean visivel(Ponto p) { return TODOS.equals(filtro) || filtro.equals(p.categoria); }
    private Ponto procurar(long id) {
        for (Ponto p : cadastrados) if (p.id == id) return p;
        return null;
    }
    private void atualizarMapa() {
        visiveis.clear();
        for (Ponto p : cadastrados) if (visivel(p)) visiveis.add(p);
        for (int i = 0; i < FILTROS.length; i++) {
            boolean ativo = FILTROS[i].equals(filtro);
            Button botao = botoesFiltro[i];
            GradientDrawable fundo = new GradientDrawable();
            fundo.setCornerRadius(dp(16));
            fundo.setColor(ativo ? 0xff214f91 : 0xffedf3f7);
            android.graphics.drawable.InsetDrawable margem = new android.graphics.drawable.InsetDrawable(fundo,0,dp(7),0,dp(7));
            botao.setBackground(new RippleDrawable(ColorStateList.valueOf(0x403f79ba), margem,null));
            botao.setTextColor(ativo ? Color.WHITE : 0xff28475d);
            botao.setSelected(ativo);
            botao.setContentDescription("Filtro " + FILTROS[i] + (ativo ? ", selecionado" : ""));
        }
        mapa.pontos(visiveis, selecionado == null ? -1 : selecionado.id);
        listar.setText("Pontos (" + visiveis.size() + ")");
        listar.setContentDescription("Consultar os pontos do filtro " + filtro + ": " + visiveis.size());
    }
    @Override public void aoSelecionar(long id) {
        Ponto p = procurar(id);
        if (p == null || !visivel(p)) return;
        selecionado = p;
        atualizarMapa();
        mostrarDetalhes();
        nomePonto.announceForAccessibility(p.titulo + ", " + p.categoria);
    }
    private void mostrarDetalhes() {
        consulta.cancelar();
        excluir.setVisibility(selecionado == null ? View.GONE : View.VISIBLE);
        if (selecionado == null) {
            boolean categoriaVazia = !TODOS.equals(filtro) && visiveis.isEmpty();
            nomePonto.setText(categoriaVazia ? "Nenhum ponto em " + filtro : "Cadastrar um ponto");
            resumo.setText(categoriaVazia ? "Toque no mapa para cadastrar um ponto nesta categoria." :
                    "Toque no mapa onde encontrou uma rampa, um elevador ou um obstáculo.");
            endereco.setVisibility(View.GONE);
            return;
        }
        Ponto p = selecionado;
        nomePonto.setText(p.titulo);
        resumo.setText(p.categoria + " · " + p.descricao + "\n" + Ponto.coordenadas(p.latitude, p.longitude));
        endereco.setVisibility(View.VISIBLE);
        endereco.setText("Consultando endereço…");
        consulta.buscar(p, texto -> endereco.setText(texto == null || texto.trim().isEmpty() ?
                "Endereço indisponível" : "Endereço: " + texto));
    }
    private void confirmarExclusao() {
        Ponto ponto = selecionado;
        if (ponto == null) return;

        new AlertDialog.Builder(this)
                .setTitle(R.string.excluir_ponto)
                .setMessage(getString(R.string.confirmar_exclusao_ponto, ponto.titulo))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.confirmar_exclusao, (dialogo, botao) -> {
                    try {
                        banco.excluir(ponto.id);
                    } catch (SQLException erro) {
                        Toast.makeText(this, R.string.erro_exclusao_ponto, Toast.LENGTH_LONG).show();
                        return;
                    }
                    cadastrados.remove(ponto);
                    selecionado = null;
                    atualizarMapa();
                    mostrarDetalhes();
                    Toast.makeText(this, R.string.ponto_excluido, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void listarPontos() {
        AlertDialog.Builder janela = new AlertDialog.Builder(this).setTitle("Pontos · " + filtro)
                .setNegativeButton("Fechar", null);
        if (visiveis.isEmpty()) janela.setMessage("Nenhum ponto neste filtro. Toque no mapa para cadastrar.");
        else {
            String[] nomes = new String[visiveis.size()];
            for (int i=0; i<nomes.length; i++) nomes[i] = visiveis.get(i).titulo + " · " + visiveis.get(i).categoria;
            janela.setItems(nomes, (d, i) -> {
                Ponto p = visiveis.get(i);
                mapa.centralizar(p.latitude, p.longitude);
                aoSelecionar(p.id);
            });
        }
        janela.show();
    }
    @Override public void aoCadastrar(double lat, double lon) { abrirFormulario(lat,lon,null); }
    private void abrirFormulario(double lat, double lon, Bundle salvo) {
        if (formulario != null && formulario.isShowing()) return;
        latCadastro=lat; lonCadastro=lon;
        campos = getLayoutInflater().inflate(R.layout.formulario_ponto, null);
        EditText titulo = campos.findViewById(R.id.titulo), descricao = campos.findViewById(R.id.descricao);
        Spinner categoria = campos.findViewById(R.id.categoria);
        ((TextView) campos.findViewById(R.id.coordenadas)).setText(Ponto.coordenadas(lat,lon));
        ArrayAdapter<String> opcoes = new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,Ponto.CATEGORIAS);
        opcoes.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categoria.setAdapter(opcoes);
        int atual = Math.max(0, Arrays.asList(Ponto.CATEGORIAS).indexOf(filtro));
        categoria.setSelection(salvo == null ? atual : salvo.getInt("categoria",atual));
        if (salvo != null) {
            titulo.setText(salvo.getString("titulo","")); descricao.setText(salvo.getString("descricao",""));
        }
        formulario = new AlertDialog.Builder(this).setTitle("Cadastrar ponto").setView(campos)
                .setNegativeButton("Cancelar", null).setPositiveButton("Salvar",null).create();
        formulario.setOnDismissListener(d -> { formulario = null; campos = null; });
        formulario.show();
        formulario.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String t=titulo.getText().toString().trim(), d=descricao.getText().toString().trim();
            if (t.isEmpty()) { titulo.setError("Informe o título"); titulo.requestFocus(); return; }
            if (d.isEmpty()) { descricao.setError("Descreva o que você observou"); descricao.requestFocus(); return; }
            String c = (String) categoria.getSelectedItem();
            long id;
            try { id = banco.adicionar(t,c,d,lat,lon); }
            catch (SQLException erro) { aviso("Não foi possível salvar o ponto. Tente novamente."); return; }
            cadastrados = banco.listar();
            if (!TODOS.equals(filtro) && !filtro.equals(c)) filtro = c;
            formulario.dismiss();
            aoSelecionar(id);
            aviso("Ponto cadastrado");
        });
    }
    private void iniciarLocalizacao() {
        localizar.setEnabled(false);
        localizar.setAlpha(0.45f);
        localizar.setContentDescription(getString(R.string.localizando));
        localizacao.buscar();
    }
    private void restaurarBotao() {
        localizar.setEnabled(true);
        localizar.setAlpha(1f);
        localizar.setContentDescription(getString(R.string.minha_localizacao));
    }
    @Override public void local(Location posicao) {
        if (!localizacao.estaAtivada()) {
            aviso("Ative a localização do aparelho e tente novamente.");
            return;
        }
        restaurarBotao();
        mapa.minhaPosicao(posicao.getLatitude(), posicao.getLongitude());
        aviso("Mapa centralizado na sua localização");
    }
    @Override public void aviso(String texto) {
        restaurarBotao();
        Toast.makeText(this,texto,Toast.LENGTH_LONG).show();
    }
    @Override public void onRequestPermissionsResult(int codigo, String[] permissoes, int[] resultados) {
        super.onRequestPermissionsResult(codigo,permissoes,resultados);
        if (codigo == Permissoes.PEDIDO_LOCAL) {
            if (Permissoes.temLocal(this)) iniciarLocalizacao();
            else aviso("Permissão de localização negada. Você pode continuar usando o mapa.");
        }
    }
    @Override protected void onSaveInstanceState(Bundle dados) {
        super.onSaveInstanceState(dados);
        dados.putString("filtro",filtro);
        dados.putLong("selecionado",selecionado == null ? -1 : selecionado.id);
        dados.putDouble("lat",mapa.latitude); dados.putDouble("lon",mapa.longitude); dados.putDouble("zoom",mapa.zoom);
        if (formulario != null && formulario.isShowing()) {
            dados.putBoolean("formAberto",true);
            dados.putDouble("latCadastro",latCadastro); dados.putDouble("lonCadastro",lonCadastro);
            dados.putString("titulo",((EditText)campos.findViewById(R.id.titulo)).getText().toString());
            dados.putString("descricao",((EditText)campos.findViewById(R.id.descricao)).getText().toString());
            dados.putInt("categoria",((Spinner)campos.findViewById(R.id.categoria)).getSelectedItemPosition());
        }
    }
    @Override protected void onStart() {
        super.onStart();
        if (!localizacao.estaAtivada() || !Permissoes.temLocal(this)) mapa.ocultarPosicao();
    }
    @Override protected void onResume() { super.onResume(); web.onResume(); bussola.iniciar(); }
    @Override protected void onPause() { bussola.parar(); web.onPause(); super.onPause(); }
    @Override protected void onStop() { localizacao.cancelar(); restaurarBotao(); super.onStop(); }
    @Override protected void onDestroy() {
        unregisterReceiver(modoLocalizacao);
        if (formulario != null) formulario.dismiss();
        consulta.fechar(); banco.close();
        ((ViewGroup)web.getParent()).removeView(web);
        mapa.fechar();
        super.onDestroy();
    }
}
