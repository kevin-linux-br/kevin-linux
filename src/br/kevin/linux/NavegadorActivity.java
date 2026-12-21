package br.kevin.linux;

import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.os.Message;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Navegador de verdade dentro do Kevin Linux: WebView nativo em tela cheia,
 * com abas, barra de endereco arredondada, voltar/avancar/recarregar e menu
 * de tres pontinhos. Por ser WebView (e nao iframe), nao sofre o bloqueio
 * X-Frame-Options: UOL, Google e outros abrem aqui dentro. Nada e mandado
 * para o navegador de fora sem o usuario tocar em "Abrir fora".
 * Endereco http digitado e respeitado; localhost e IP da rede local
 * sempre abrem em http (servidor local nao tem certificado), e https
 * so e o padrao para site publico digitado sem esquema.
 * O botao voltar do Android navega na pagina; sem historico, fecha o
 * navegador e volta para a area de trabalho.
 */
public class NavegadorActivity extends AppCompatActivity {

    static class Guia {
        WebView web;
        LinearLayout aba;
        TextView titulo;
        String url = "";
    }

    private final List<Guia> guias = new ArrayList<>();
    private int ativa = -1;
    private LinearLayout abasBox;
    private FrameLayout telasBox;
    private EditText endereco;
    private TextView cadeado, btnVoltar, btnAvancar;
    private ProgressBar progresso;

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable fundo(int cor, int raioDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(cor);
        d.setCornerRadius(dp(raioDp));
        return d;
    }

    private TextView botao(String texto, int tamanhoSp) {
        TextView b = new TextView(this);
        b.setText(texto);
        b.setTextSize(tamanhoSp);
        b.setTextColor(Color.parseColor("#5f6368"));
        b.setGravity(Gravity.CENTER);
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(44)));
        return b;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackgroundColor(Color.parseColor("#f1f3f4"));

        // faixa de abas
        HorizontalScrollView rolagemAbas = new HorizontalScrollView(this);
        rolagemAbas.setHorizontalScrollBarEnabled(false);
        rolagemAbas.setBackgroundColor(Color.parseColor("#dee1e6"));
        abasBox = new LinearLayout(this);
        abasBox.setOrientation(LinearLayout.HORIZONTAL);
        abasBox.setGravity(Gravity.BOTTOM);
        abasBox.setPadding(dp(8), dp(8), dp(8), 0);
        rolagemAbas.addView(abasBox);
        raiz.addView(rolagemAbas, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // barra de endereco
        LinearLayout barra = new LinearLayout(this);
        barra.setOrientation(LinearLayout.HORIZONTAL);
        barra.setGravity(Gravity.CENTER_VERTICAL);
        barra.setBackgroundColor(Color.WHITE);
        barra.setPadding(dp(4), dp(6), dp(4), dp(6));
        btnVoltar = botao("←", 20);
        btnAvancar = botao("→", 20);
        TextView btnRecarregar = botao("↻", 19);
        btnVoltar.setOnClickListener(v -> { Guia g = atual(); if (g != null && g.web.canGoBack()) g.web.goBack(); });
        btnAvancar.setOnClickListener(v -> { Guia g = atual(); if (g != null && g.web.canGoForward()) g.web.goForward(); });
        btnRecarregar.setOnClickListener(v -> { Guia g = atual(); if (g != null) g.web.reload(); });
        barra.addView(btnVoltar);
        barra.addView(btnAvancar);
        barra.addView(btnRecarregar);

        LinearLayout omnibox = new LinearLayout(this);
        omnibox.setOrientation(LinearLayout.HORIZONTAL);
        omnibox.setGravity(Gravity.CENTER_VERTICAL);
        omnibox.setBackground(fundo(Color.parseColor("#f1f3f4"), 99));
        omnibox.setPadding(dp(14), 0, dp(14), 0);
        cadeado = new TextView(this);
        cadeado.setText("🔎");
        cadeado.setTextSize(14);
        omnibox.addView(cadeado);
        endereco = new EditText(this);
        endereco.setHint("Pesquisar ou digitar endereço");
        endereco.setSingleLine(true);
        endereco.setTextSize(15);
        endereco.setTextColor(Color.parseColor("#202124"));
        endereco.setBackgroundColor(Color.TRANSPARENT);
        endereco.setPadding(dp(8), 0, 0, 0);
        endereco.setImeOptions(EditorInfo.IME_ACTION_GO);
        endereco.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        endereco.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                navegar(endereco.getText().toString());
                esconderTeclado();
                return true;
            }
            return false;
        });
        endereco.setOnFocusChangeListener((v, foco) -> { if (foco) endereco.selectAll(); });
        omnibox.addView(endereco, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        barra.addView(omnibox, new LinearLayout.LayoutParams(0, dp(44), 1f));

        TextView btnMenu = botao("⋮", 22);
        btnMenu.setOnClickListener(this::abrirMenu);
        barra.addView(btnMenu);
        raiz.addView(barra, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        progresso = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progresso.setMax(100);
        progresso.setVisibility(View.GONE);
        raiz.addView(progresso, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        telasBox = new FrameLayout(this);
        telasBox.setBackgroundColor(Color.WHITE);
        raiz.addView(telasBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(raiz);
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            Insets barras = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(raiz);

        CookieManager.getInstance().setAcceptCookie(true);
        String inicial = getIntent() != null ? getIntent().getStringExtra("url") : null;
        novaGuia(inicial != null && !inicial.isEmpty() ? normalizar(inicial) : null);
    }

    private Guia atual() {
        return ativa >= 0 && ativa < guias.size() ? guias.get(ativa) : null;
    }

    @SuppressLint("SetJavaScriptEnabled")
    private WebView criarWebView(final Guia guia) {
        WebView web = new WebView(this);
        WebSettings cfg = web.getSettings();
        cfg.setJavaScriptEnabled(true);
        cfg.setDomStorageEnabled(true);
        cfg.setDatabaseEnabled(true);
        cfg.setLoadWithOverviewMode(true);
        cfg.setUseWideViewPort(true);
        cfg.setBuiltInZoomControls(true);
        cfg.setDisplayZoomControls(false);
        cfg.setSupportMultipleWindows(true);
        cfg.setJavaScriptCanOpenWindowsAutomatically(true);
        cfg.setMediaPlaybackRequiresUserGesture(false);
        cfg.setAllowFileAccess(false);
        cfg.setAllowContentAccess(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest pedido) {
                String url = pedido.getUrl().toString();
                String esquema = pedido.getUrl().getScheme();
                if (pedido.isForMainFrame() && "https".equals(esquema)
                        && enderecoLocal(pedido.getUrl().getHost())) {
                    // servidor local nao tem certificado: nao forcar https
                    view.loadUrl(url.replaceFirst("(?i)^https://", "http://"));
                    return true;
                }
                if ("http".equals(esquema) || "https".equals(esquema)
                        || "about".equals(esquema) || "data".equals(esquema)
                        || "blob".equals(esquema)) {
                    return false; // fica dentro do Kevin Linux
                }
                if ("intent".equals(esquema)) {
                    // tenta o endereco de reserva do proprio site, sem sair do app
                    try {
                        Intent intencao = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
                        String reserva = intencao.getStringExtra("browser_fallback_url");
                        if (reserva != null && !reserva.isEmpty()) {
                            view.loadUrl(normalizar(reserva));
                            return true;
                        }
                    } catch (Exception ignored) { }
                }
                Toast.makeText(NavegadorActivity.this,
                        "Esse link é de outro aplicativo. Não abri fora sem você pedir.",
                        Toast.LENGTH_LONG).show();
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                guia.url = url;
                if (guia == atual()) atualizarBarra();
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                guia.url = url;
                if (guia == atual()) atualizarBarra();
                desenharAbas();
            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError erro) {
                handler.cancel();
                Toast.makeText(NavegadorActivity.this,
                        "⚠️ Certificado do site com problema. Não abri por segurança.",
                        Toast.LENGTH_LONG).show();
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int novo) {
                if (guia == atual()) {
                    progresso.setProgress(novo);
                    progresso.setVisibility(novo >= 100 ? View.GONE : View.VISIBLE);
                }
            }

            @Override
            public void onReceivedTitle(WebView view, String titulo) {
                if (titulo != null && !titulo.isEmpty()) {
                    guia.titulo.setText(titulo);
                }
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean dialogo,
                                          boolean gestoUsuario, Message resultado) {
                // link que abre em nova janela vira aba nova aqui dentro
                Guia nova = novaGuia(null);
                WebView.WebViewTransport transporte =
                        (WebView.WebViewTransport) resultado.obj;
                transporte.setWebView(nova.web);
                resultado.sendToTarget();
                return true;
            }
        });
        return web;
    }

    private Guia novaGuia(String url) {
        Guia guia = new Guia();
        guia.web = criarWebView(guia);
        telasBox.addView(guia.web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        guias.add(guia);
        ativarGuia(guias.size() - 1);
        if (url != null && !url.isEmpty()) {
            guia.url = url;
            guia.web.loadUrl(url);
        } else {
            paginaInicial(guia);
        }
        desenharAbas();
        atualizarBarra();
        return guia;
    }

    private void ativarGuia(int indice) {
        ativa = indice;
        for (int i = 0; i < guias.size(); i++) {
            guias.get(i).web.setVisibility(i == indice ? View.VISIBLE : View.GONE);
        }
        desenharAbas();
        atualizarBarra();
    }

    private void fecharGuia(int indice) {
        Guia guia = guias.remove(indice);
        telasBox.removeView(guia.web);
        guia.web.destroy();
        if (guias.isEmpty()) {
            novaGuia(null);
            return;
        }
        ativarGuia(Math.min(indice, guias.size() - 1));
    }

    private void desenharAbas() {
        abasBox.removeAllViews();
        for (int i = 0; i < guias.size(); i++) {
            final int indice = i;
            Guia guia = guias.get(i);
            LinearLayout aba = new LinearLayout(this);
            aba.setOrientation(LinearLayout.HORIZONTAL);
            aba.setGravity(Gravity.CENTER_VERTICAL);
            boolean ehAtiva = i == ativa;
            GradientDrawable fundoAba = new GradientDrawable();
            fundoAba.setColor(ehAtiva ? Color.WHITE : Color.parseColor("#c9ced6"));
            fundoAba.setCornerRadii(new float[]{dp(10), dp(10), dp(10), dp(10), 0, 0, 0, 0});
            aba.setBackground(fundoAba);
            aba.setPadding(dp(12), dp(9), dp(6), dp(9));
            TextView titulo = new TextView(this);
            CharSequence atualTitulo = guia.titulo != null ? guia.titulo.getText() : null;
            titulo.setText(atualTitulo != null && atualTitulo.length() > 0
                    ? atualTitulo : tituloDe(guia.url));
            titulo.setSingleLine(true);
            titulo.setEllipsize(TextUtils.TruncateAt.END);
            titulo.setTextSize(13);
            titulo.setTextColor(Color.parseColor(ehAtiva ? "#202124" : "#3c4043"));
            if (ehAtiva) titulo.setTypeface(null, Typeface.BOLD);
            guia.titulo = titulo;
            aba.addView(titulo, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView fechar = new TextView(this);
            fechar.setText("✕");
            fechar.setTextSize(13);
            fechar.setTextColor(Color.parseColor("#5f6368"));
            fechar.setGravity(Gravity.CENTER);
            fechar.setLayoutParams(new LinearLayout.LayoutParams(dp(26), dp(26)));
            fechar.setOnClickListener(v -> fecharGuia(indice));
            aba.addView(fechar);
            aba.setOnClickListener(v -> ativarGuia(indice));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(160),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(4), 0);
            abasBox.addView(aba, lp);
        }
        TextView mais = new TextView(this);
        mais.setText("＋");
        mais.setTextSize(20);
        mais.setTypeface(null, Typeface.BOLD);
        mais.setTextColor(Color.parseColor("#3c4043"));
        mais.setGravity(Gravity.CENTER);
        mais.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
        mais.setOnClickListener(v -> novaGuia(null));
        abasBox.addView(mais);
    }

    private String tituloDe(String url) {
        if (url == null || url.isEmpty() || url.startsWith("https://kevin.local")) {
            return "Nova guia";
        }
        try {
            String host = Uri.parse(url).getHost();
            return host != null ? host.replaceFirst("^www\\.", "") : url;
        } catch (Exception e) {
            return url;
        }
    }

    private void atualizarBarra() {
        Guia guia = atual();
        if (guia == null) return;
        String url = guia.web.getUrl();
        if (url == null) url = guia.url;
        boolean inicial = url == null || url.isEmpty() || url.startsWith("https://kevin.local");
        if (!endereco.hasFocus()) {
            endereco.setText(inicial ? "" : url);
        }
        cadeado.setText(inicial ? "🔎"
                : url.toLowerCase(Locale.ROOT).startsWith("https://") ? "🔒" : "🔓");
        btnVoltar.setAlpha(guia.web.canGoBack() ? 1f : 0.35f);
        btnAvancar.setAlpha(guia.web.canGoForward() ? 1f : 0.35f);
    }

    /** Host de um endereco sem esquema (tira usuario, porta e caminho). */
    private String hostDe(String semEsquema) {
        String autoridade = semEsquema;
        int fim = autoridade.length();
        for (char separador : new char[]{'/', '?', '#'}) {
            int pos = autoridade.indexOf(separador);
            if (pos >= 0 && pos < fim) fim = pos;
        }
        autoridade = autoridade.substring(0, fim);
        int arroba = autoridade.lastIndexOf('@');
        if (arroba >= 0) autoridade = autoridade.substring(arroba + 1);
        if (autoridade.startsWith("[")) {
            int fecha = autoridade.indexOf(']');
            if (fecha > 0) return autoridade.substring(1, fecha).toLowerCase(Locale.ROOT);
        }
        int porta = autoridade.indexOf(':');
        if (porta >= 0) autoridade = autoridade.substring(0, porta);
        return autoridade.toLowerCase(Locale.ROOT);
    }

    /** localhost, 127.x e IP privado (10.x, 192.168.x, 172.16-31.x). */
    private boolean enderecoLocal(String host) {
        if (host == null) return false;
        String h = host.trim().toLowerCase(Locale.ROOT);
        if (h.endsWith(".")) h = h.substring(0, h.length() - 1);
        if (h.equals("localhost") || h.endsWith(".localhost")
                || h.equals("::1") || h.equals("0:0:0:0:0:0:0:1")) {
            return true;
        }
        String[] partes = h.split("\\.");
        if (partes.length != 4) return false;
        int[] octeto = new int[4];
        for (int i = 0; i < 4; i++) {
            if (partes[i].isEmpty() || partes[i].length() > 3) return false;
            for (int j = 0; j < partes[i].length(); j++) {
                if (!Character.isDigit(partes[i].charAt(j))) return false;
            }
            octeto[i] = Integer.parseInt(partes[i]);
            if (octeto[i] > 255) return false;
        }
        return octeto[0] == 10 || octeto[0] == 127
                || (octeto[0] == 192 && octeto[1] == 168)
                || (octeto[0] == 172 && octeto[1] >= 16 && octeto[1] <= 31);
    }

    private String normalizar(String texto) {
        String t = texto == null ? "" : texto.trim();
        if (t.isEmpty()) return "";
        String minusculo = t.toLowerCase(Locale.ROOT);
        if (minusculo.startsWith("http://") || minusculo.startsWith("https://")) {
            String semEsquema = t.substring(t.indexOf("://") + 3);
            if (enderecoLocal(hostDe(semEsquema))) {
                return "http://" + semEsquema;
            }
            // esquema digitado e respeitado: http continua http
            return (minusculo.startsWith("https://") ? "https://" : "http://") + semEsquema;
        }
        if (t.startsWith("//")) {
            String semEsquema = t.substring(2);
            return (enderecoLocal(hostDe(semEsquema)) ? "http://" : "https://") + semEsquema;
        }
        if (!t.contains(" ")) {
            if (enderecoLocal(hostDe(t))) return "http://" + t;
            if (t.contains(".")) return "https://" + t;
        }
        try {
            return "https://duckduckgo.com/?q=" + URLEncoder.encode(t, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return "https://duckduckgo.com/?q=" + t;
        }
    }

    private void navegar(String texto) {
        Guia guia = atual();
        String url = normalizar(texto);
        if (guia == null || url.isEmpty()) return;
        guia.url = url;
        guia.web.loadUrl(url);
    }

    private void paginaInicial(Guia guia) {
        guia.url = "";
        if (guia.titulo != null) guia.titulo.setText("Nova guia");
        String[][] atalhos = {
            {"🖥️", "Meu servidor", "http://localhost:8080"},
            {"📚", "Wikipédia", "https://pt.wikipedia.org"},
            {"🗺️", "Mapa", "https://www.openstreetmap.org"},
            {"🔎", "Buscar", "https://duckduckgo.com"},
            {"📖", "Dicionário", "https://pt.wiktionary.org"},
            {"📰", "Notícias", "https://pt.wikinews.org"},
            {"🧪", "Teste", "https://example.org"},
        };
        StringBuilder grade = new StringBuilder();
        for (String[] a : atalhos) {
            grade.append("<a class='atalho' href='").append(a[2])
                    .append("'><span class='bola'>").append(a[0]).append("</span>")
                    .append(a[1]).append("</a>");
        }
        String html = "<!DOCTYPE html><html lang='pt-BR'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1'>"
                + "<style>body{font-family:system-ui,sans-serif;margin:0;padding:34px 20px 26px;"
                + "color:#202124;background:#fff;text-align:center}"
                + "h1{font-size:30px;margin:0 0 4px;font-weight:600}"
                + "p{color:#5f6368;line-height:1.55;font-size:14.5px}"
                + "form{display:flex;align-items:center;gap:8px;max-width:520px;margin:22px auto 8px;"
                + "border:1px solid #dadce0;border-radius:99px;padding:0 18px;height:50px;"
                + "box-shadow:0 1px 6px rgba(32,33,36,.16)}"
                + "input{flex:1;min-width:0;border:0;outline:0;font-size:16px;background:transparent}"
                + ".grade{display:grid;grid-template-columns:repeat(3,1fr);gap:10px;max-width:430px;"
                + "margin:24px auto 6px}"
                + ".atalho{display:block;text-decoration:none;color:#202124;font-size:13.5px;"
                + "padding:12px 4px;border-radius:16px}"
                + ".bola{display:flex;align-items:center;justify-content:center;width:56px;height:56px;"
                + "margin:0 auto 7px;border-radius:50%;background:#f1f3f4;font-size:27px}</style>"
                + "</head><body><h1>🌐 Kevin Navegador</h1>"
                + "<p>Os sites abrem aqui dentro do Kevin Linux.</p>"
                + "<form action='https://duckduckgo.com/' method='get'><span>🔎</span>"
                + "<input name='q' placeholder='Pesquisar na internet' autocomplete='off'></form>"
                + "<div class='grade'>" + grade + "</div>"
                + "<p>Para voltar à área de trabalho, aperte o botão voltar do celular.</p>"
                + "</body></html>";
        guia.web.loadDataWithBaseURL("https://kevin.local/", html,
                "text/html", "UTF-8", null);
        if (guia == atual()) atualizarBarra();
        desenharAbas();
    }

    private void abrirMenu(View ancora) {
        PopupMenu menu = new PopupMenu(this, ancora);
        menu.getMenu().add(0, 1, 0, "＋  Nova guia");
        menu.getMenu().add(0, 2, 0, "↻  Recarregar");
        menu.getMenu().add(0, 3, 0, "⌂  Página inicial");
        menu.getMenu().add(0, 4, 0, "🔗  Copiar endereço");
        menu.getMenu().add(0, 5, 0, "↗  Abrir fora do Kevin Linux");
        menu.getMenu().add(0, 6, 0, "✕  Fechar esta guia");
        menu.getMenu().add(0, 7, 0, "⏹  Fechar o navegador");
        menu.setOnMenuItemClickListener(item -> {
            Guia guia = atual();
            switch (item.getItemId()) {
                case 1: novaGuia(null); return true;
                case 2: if (guia != null) guia.web.reload(); return true;
                case 3: if (guia != null) paginaInicial(guia); return true;
                case 4:
                    if (guia != null && guia.web.getUrl() != null) {
                        ClipboardManager area = (ClipboardManager)
                                getSystemService(Context.CLIPBOARD_SERVICE);
                        area.setPrimaryClip(ClipData.newPlainText("endereco", guia.web.getUrl()));
                        Toast.makeText(this, "Endereço copiado ✅", Toast.LENGTH_SHORT).show();
                    }
                    return true;
                case 5:
                    // so sai do app porque o usuario tocou aqui
                    if (guia != null && guia.web.getUrl() != null
                            && guia.web.getUrl().startsWith("http")) {
                        startActivity(new Intent(Intent.ACTION_VIEW,
                                Uri.parse(guia.web.getUrl())));
                    }
                    return true;
                case 6: if (ativa >= 0) fecharGuia(ativa); return true;
                case 7: finish(); return true;
                default: return false;
            }
        });
        menu.show();
    }

    private void esconderTeclado() {
        InputMethodManager teclado = (InputMethodManager)
                getSystemService(Context.INPUT_METHOD_SERVICE);
        if (teclado != null) {
            teclado.hideSoftInputFromWindow(endereco.getWindowToken(), 0);
        }
        endereco.clearFocus();
    }

    @Override
    public void onBackPressed() {
        Guia guia = atual();
        if (guia != null && guia.web.canGoBack()) {
            guia.web.goBack();
        } else {
            finish(); // volta para a area de trabalho do Kevin Linux
        }
    }

    @Override
    protected void onDestroy() {
        for (Guia guia : guias) {
            guia.web.destroy();
        }
        guias.clear();
        super.onDestroy();
    }
}
