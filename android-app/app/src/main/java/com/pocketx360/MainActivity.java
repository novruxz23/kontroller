package com.pocketx360;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final String PREFS = "pocket_x360_settings";
    private static final String KEY_HOST = "host";
    private static final String KEY_PORT = "port";
    private static final int BG = Color.rgb(11, 17, 24);
    private static final int PANEL = Color.rgb(20, 29, 39);
    private static final int TEXT = Color.rgb(239, 245, 248);
    private static final int MUTED = Color.rgb(157, 173, 185);
    private static final int ACCENT = Color.rgb(88, 214, 174);

    private LinearLayout root;
    private LinearLayout connectPanel;
    private EditText hostInput;
    private EditText portInput;
    private WebView webView;
    private Button changeButton;
    private String connectedHost = "";
    private int connectedPort = 8765;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildUi();

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String savedHost = prefs.getString(KEY_HOST, "");
        int savedPort = prefs.getInt(KEY_PORT, 8765);
        if (!savedHost.isEmpty()) {
            hostInput.setText(savedHost);
            portInput.setText(String.valueOf(savedPort));
            connectToPc(savedHost, String.valueOf(savedPort));
        }
    }

    private void buildUi() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(16), dp(10), dp(16), dp(12));
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);

        TextView title = new TextView(this);
        title.setText("POCKET X360");
        title.setTextColor(TEXT);
        title.setTextSize(19);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(52), 1));

        changeButton = new Button(this);
        changeButton.setText("IP DEĞİŞTİR");
        changeButton.setTextSize(11);
        changeButton.setTextColor(ACCENT);
        changeButton.setAllCaps(false);
        changeButton.setVisibility(View.GONE);
        changeButton.setOnClickListener(v -> showConnectPanel());
        header.addView(changeButton, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));
        root.addView(header);

        connectPanel = new LinearLayout(this);
        connectPanel.setOrientation(LinearLayout.VERTICAL);
        connectPanel.setPadding(dp(18), dp(20), dp(18), dp(20));
        connectPanel.setBackground(roundRect(PANEL, dp(18)));

        TextView heading = new TextView(this);
        heading.setText("PC'ne bağlan");
        heading.setTextColor(TEXT);
        heading.setTextSize(25);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        connectPanel.addView(heading);

        TextView hint = new TextView(this);
        hint.setText("PC'de Pocket X360 sunucusunu aç. Ekranda görünen IP adresini buraya yaz. Telefon ve PC aynı Wi-Fi ağında olmalı.");
        hint.setTextColor(MUTED);
        hint.setTextSize(14);
        hint.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintParams.topMargin = dp(8);
        hintParams.bottomMargin = dp(22);
        connectPanel.addView(hint, hintParams);

        TextView hostLabel = label("PC IP ADRESİ");
        connectPanel.addView(hostLabel);
        hostInput = new EditText(this);
        hostInput.setSingleLine(true);
        hostInput.setTextColor(TEXT);
        hostInput.setHintTextColor(MUTED);
        hostInput.setHint("Örn. 192.168.1.35");
        hostInput.setTextSize(16);
        hostInput.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        hostInput.setPadding(dp(14), 0, dp(14), 0);
        hostInput.setBackground(roundRect(Color.rgb(31, 43, 55), dp(12)));
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        inputParams.topMargin = dp(8);
        connectPanel.addView(hostInput, inputParams);

        TextView portLabel = label("PORT");
        LinearLayout.LayoutParams portLabelParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        portLabelParams.topMargin = dp(18);
        connectPanel.addView(portLabel, portLabelParams);
        portInput = new EditText(this);
        portInput.setSingleLine(true);
        portInput.setText("8765");
        portInput.setTextColor(TEXT);
        portInput.setHintTextColor(MUTED);
        portInput.setTextSize(16);
        portInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        portInput.setPadding(dp(14), 0, dp(14), 0);
        portInput.setBackground(roundRect(Color.rgb(31, 43, 55), dp(12)));
        LinearLayout.LayoutParams portParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        portParams.topMargin = dp(8);
        connectPanel.addView(portInput, portParams);

        Button connectButton = new Button(this);
        connectButton.setText("PC'YE BAĞLAN");
        connectButton.setTextColor(BG);
        connectButton.setTextSize(14);
        connectButton.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        connectButton.setAllCaps(false);
        connectButton.setBackground(roundRect(ACCENT, dp(12)));
        connectButton.setOnClickListener(v -> {
            String host = hostInput.getText().toString().trim();
            String port = portInput.getText().toString().trim();
            connectToPc(host, port);
        });
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54));
        buttonParams.topMargin = dp(24);
        connectPanel.addView(connectButton, buttonParams);
        root.addView(connectPanel, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        webView = new WebView(this);
        webView.setBackgroundColor(BG);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String host = uri.getHost();
                if (host != null && host.equalsIgnoreCase(connectedHost) && uri.getPort() == connectedPort) {
                    return false;
                }
                Toast.makeText(MainActivity.this, "Yalnızca eşleştiğin PC sunucusuna izin verilir.", Toast.LENGTH_SHORT).show();
                return true;
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, android.webkit.WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request.isForMainFrame()) {
                    Toast.makeText(MainActivity.this, "PC'ye ulaşılamadı. IP ve Wi-Fi bağlantısını kontrol et.", Toast.LENGTH_LONG).show();
                }
            }
        });
        webView.setVisibility(View.GONE);
        root.addView(webView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
    }

    private TextView label(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(ACCENT);
        view.setTextSize(11);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private void connectToPc(String host, String portText) {
        host = host.trim();
        if (host.startsWith("http://")) host = host.substring(7);
        if (host.startsWith("https://")) {
            Toast.makeText(this, "Bu yerel sunucu http kullanır. Yalnızca IP/host gir.", Toast.LENGTH_LONG).show();
            return;
        }
        int port;
        try {
            port = Integer.parseInt(portText.trim());
            if (port < 1 || port > 65535) throw new NumberFormatException();
        } catch (Exception ex) {
            portInput.setError("1 ile 65535 arasında port gir.");
            return;
        }
        if (host.isEmpty() || host.contains("/") || host.contains(" ") || host.contains(":")) {
            hostInput.setError("Yalnızca PC'nin IP adresini yaz. Örn. 192.168.1.35");
            return;
        }

        connectedHost = host;
        connectedPort = port;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(KEY_HOST, host)
                .putInt(KEY_PORT, port)
                .apply();

        try {
            ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE))
                    .hideSoftInputFromWindow(hostInput.getWindowToken(), 0);
        } catch (Exception ignored) { }

        connectPanel.setVisibility(View.GONE);
        webView.setVisibility(View.VISIBLE);
        changeButton.setVisibility(View.VISIBLE);
        webView.loadUrl("http://" + host + ":" + port + "/");
    }

    private void showConnectPanel() {
        webView.stopLoading();
        webView.setVisibility(View.GONE);
        connectPanel.setVisibility(View.VISIBLE);
        changeButton.setVisibility(View.GONE);
    }

    private GradientDrawable roundRect(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.getVisibility() == View.VISIBLE && webView.canGoBack()) {
            webView.goBack();
        } else if (webView != null && webView.getVisibility() == View.VISIBLE) {
            showConnectPanel();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
        }
        super.onDestroy();
    }
}
