package uz.vibe.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.webkit.GeolocationPermissions;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;

public class MainActivity extends Activity {
    private static final int FILE_PICKER = 42;
    private static final int LOCATION_PERMISSION = 43;
    private static final String PREFS = "vibe_settings";
    private static final String DEFAULT_URL = "http://127.0.0.1:8005/";
    private WebView web;
    private FrameLayout root;
    private LinearLayout splash;
    private ProgressBar progress;
    private TextView percent;
    private ValueCallback<Uri[]> fileCallback;
    private String pendingGeoOrigin;
    private GeolocationPermissions.Callback pendingGeoCallback;
    private String baseUrl;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(9, 11, 20));
        getWindow().setNavigationBarColor(Color.rgb(9, 11, 20));
        baseUrl = getSharedPreferences(PREFS, MODE_PRIVATE).getString("url", DEFAULT_URL);
        buildLayout();
        configureWebView();
        web.loadUrl(baseUrl);
    }

    private void buildLayout() {
        root = new FrameLayout(this);
        web = new WebView(this);
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));

        splash = new LinearLayout(this);
        splash.setOrientation(LinearLayout.VERTICAL);
        splash.setGravity(Gravity.CENTER);
        splash.setPadding(36, 36, 36, 36);
        splash.setBackgroundColor(Color.rgb(9, 11, 20));

        TextView logo = new TextView(this);
        logo.setText("VIBE");
        logo.setTextColor(Color.WHITE);
        logo.setTextSize(48);
        logo.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        logo.setLetterSpacing(0.18f);
        splash.addView(logo);

        TextView subtitle = new TextView(this);
        subtitle.setText("МАРКЕТПЛЕЙС НОВОГО ПОКОЛЕНИЯ");
        subtitle.setTextColor(Color.rgb(166, 145, 255));
        subtitle.setTextSize(11);
        subtitle.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-2, -2);
        subLp.topMargin = 10;
        splash.addView(subtitle, subLp);

        TextView loading = new TextView(this);
        loading.setText("ЗАГРУЖАЕМ VIBE");
        loading.setTextColor(Color.LTGRAY);
        loading.setTextSize(12);
        LinearLayout.LayoutParams loadLp = new LinearLayout.LayoutParams(-2, -2);
        loadLp.topMargin = 54;
        splash.addView(loading, loadLp);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(139, 92, 246)));
        progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(38, 40, 58)));
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(-1, 7);
        barLp.topMargin = 14;
        splash.addView(progress, barLp);

        percent = new TextView(this);
        percent.setText("0%");
        percent.setTextColor(Color.WHITE);
        percent.setTextSize(13);
        percent.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams pctLp = new LinearLayout.LayoutParams(-1, -2);
        pctLp.topMargin = 10;
        splash.addView(percent, pctLp);

        root.addView(splash, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
    }

    private void configureWebView() {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setGeolocationEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setLoadsImagesAutomatically(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        web.setBackgroundColor(Color.rgb(9, 11, 20));

        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme() == null ? "" : uri.getScheme();
                if (!scheme.equals("http") && !scheme.equals("https")) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); } catch (Exception ignored) {}
                    return true;
                }
                String host = uri.getHost();
                if (host != null && !host.equals("127.0.0.1") && !host.equals("localhost")) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); return true; } catch (Exception ignored) {}
                }
                return false;
            }
            @Override public void onPageFinished(WebView view, String url) {
                splash.animate().alpha(0f).setDuration(350).withEndAction(() -> splash.setVisibility(View.GONE)).start();
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) showConnectionError();
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view, int value) {
                progress.setProgress(value);
                percent.setText(value + "%");
            }
            @Override public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    callback.invoke(origin, true, false);
                } else {
                    pendingGeoOrigin = origin;
                    pendingGeoCallback = callback;
                    requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, LOCATION_PERMISSION);
                }
            }
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent intent = params.createIntent();
                try { startActivityForResult(intent, FILE_PICKER); return true; }
                catch (Exception e) { fileCallback = null; return false; }
            }
        });
    }

    private void showConnectionError() {
        runOnUiThread(() -> {
            splash.setVisibility(View.VISIBLE);
            splash.setAlpha(1f);
            splash.removeAllViews();
            TextView title = new TextView(this);
            title.setText("НЕТ ПОДКЛЮЧЕНИЯ К VIBE");
            title.setTextColor(Color.WHITE);
            title.setTextSize(20);
            title.setTypeface(null, Typeface.BOLD);
            splash.addView(title);
            TextView hint = new TextView(this);
            hint.setText("Проверьте, запущен ли сервер VIBE в Termux.\nТекущий адрес: " + baseUrl);
            hint.setTextColor(Color.LTGRAY);
            hint.setGravity(Gravity.CENTER);
            hint.setPadding(0, 20, 0, 20);
            splash.addView(hint);
            Button retry = new Button(this);
            retry.setText("ПОВТОРИТЬ");
            retry.setOnClickListener(v -> { splash.setVisibility(View.VISIBLE); web.reload(); });
            splash.addView(retry);
            Button change = new Button(this);
            change.setText("ИЗМЕНИТЬ АДРЕС СЕРВЕРА");
            change.setOnClickListener(v -> editServerAddress());
            splash.addView(change);
        });
    }

    private void editServerAddress() {
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setSingleLine(true);
        input.setText(baseUrl);
        new AlertDialog.Builder(this).setTitle("Адрес VIBE-сервера").setView(input)
            .setNegativeButton("ОТМЕНА", null)
            .setPositiveButton("СОХРАНИТЬ", (d, w) -> {
                String value = input.getText().toString().trim();
                if (!value.isEmpty()) {
                    baseUrl = value.endsWith("/") ? value : value + "/";
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("url", baseUrl).apply();
                    web.loadUrl(baseUrl);
                }
            }).show();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == LOCATION_PERMISSION && pendingGeoCallback != null) {
            boolean granted = false;
            for (int result : results) if (result == PackageManager.PERMISSION_GRANTED) granted = true;
            pendingGeoCallback.invoke(pendingGeoOrigin, granted, false);
            pendingGeoCallback = null;
            pendingGeoOrigin = null;
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_PICKER && fileCallback != null) {
            Uri[] results = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
            fileCallback.onReceiveValue(results);
            fileCallback = null;
        }
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (web != null) { web.destroy(); web = null; }
        super.onDestroy();
    }
}
