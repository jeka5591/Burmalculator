package by.burmaldaculator.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.stream.Collectors;

public class MenuActivity extends Activity {
    private WebView site;
    private TextView hint;
    private String extractor;

    private static boolean allowed(Uri url) {
        String host = url.getHost();
        return "https".equals(url.getScheme()) && host != null
                && (host.equals("kfc.by") || host.endsWith(".kfc.by"));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bar = new LinearLayout(this);
        Button close = new Button(this);
        close.setText(R.string.close);
        close.setOnClickListener(v -> finish());
        bar.addView(close);
        Button read = new Button(this);
        read.setText(R.string.collect);
        read.setOnClickListener(v -> collect());
        bar.addView(read, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(bar);
        hint = new TextView(this);
        hint.setPadding(24, 8, 24, 20);
        hint.setText(R.string.help);
        root.addView(hint);
        site = new WebView(this);
        root.addView(site, new LinearLayout.LayoutParams(-1, 0, 1));
        MainActivity.show(this, root);
        try (BufferedReader input = new BufferedReader(new InputStreamReader(getAssets().open("extract.js")))) {
            extractor = input.lines().collect(Collectors.joining("\n"));
        } catch (IOException e) {
            finish();
            return;
        }
        site.getSettings().setJavaScriptEnabled(true);
        site.getSettings().setDomStorageEnabled(true);
        site.getSettings().setAllowFileAccess(false);
        site.getSettings().setAllowContentAccess(false);
        site.setWebViewClient(new AppWebClient(this) {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return request.isForMainFrame() && !allowed(request.getUrl());
            }

            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    hint.setText(R.string.unavailable);
                }
            }
        });
        site.loadUrl("https://kfc.by/");
    }

    private void collect() {
        if (site.getUrl() == null || !allowed(Uri.parse(site.getUrl()))) return;
        site.evaluateJavascript(extractor, result -> {
            if (result == null || !result.startsWith("[") || result.equals("[]") || result.length() > 200000) {
                hint.setText(R.string.missing);
                return;
            }
            setResult(RESULT_OK, new Intent().putExtra("items", result));
            finish();
        });
    }

    @Override public void onBackPressed() {
        if (site.canGoBack()) site.goBack();
        else finish();
    }

    @Override protected void onDestroy() {
        AppWebClient.dispose(site);
        super.onDestroy();
    }
}
