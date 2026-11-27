package com.pinwheel.app;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Vibrator;
import android.view.WindowManager;
import android.webkit.*;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;

public class MainActivity extends AppCompatActivity {
    static final boolean EMBEDDED = true;
    static final String SITE = "";
    static final String UPDATE_URL = "";
    WebView web;
    ValueCallback<Uri[]> fileCb;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setGeolocationEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                if (u.startsWith("file:")) return false;
                if (!EMBEDDED && u.startsWith("http")) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception e) {}
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(final PermissionRequest r) {
                runOnUiThread(() -> r.grant(r.getResources()));
            }
            @Override public void onGeolocationPermissionsShowPrompt(String o, GeolocationPermissions.Callback cb) {
                cb.invoke(o, true, false);
            }
            @Override public boolean onShowFileChooser(WebView w, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                try { startActivityForResult(p.createIntent(), 1); } catch (Exception e) { fileCb = null; return false; }
                return true;
            }
        });
        ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        try {
            com.google.firebase.messaging.FirebaseMessaging fm = com.google.firebase.messaging.FirebaseMessaging.getInstance();
            fm.subscribeToTopic("all");
            fm.getToken().addOnSuccessListener(t -> getSharedPreferences("app", 0).edit().putString("fcm", t).apply());
        } catch (Exception e) {}
        if (EMBEDDED) {
            File f = new File(getFilesDir(), "www/index.html");
            web.loadUrl(f.exists() ? "file://" + f.getAbsolutePath() : "file:///android_asset/www/index.html");
            checkUpdate();
        } else {
            web.loadUrl(SITE);
        }
    }

    void checkUpdate() {
        if (UPDATE_URL.isEmpty()) return;
        new Thread(() -> {
            try {
                JSONObject j = new JSONObject(get(UPDATE_URL));
                int ver = j.getInt("version");
                SharedPreferences p = getSharedPreferences("app", 0);
                if (ver > p.getInt("ota", 0)) {
                    String html = get(j.getString("url"));
                    File d = new File(getFilesDir(), "www");
                    d.mkdirs();
                    File out = new File(d, "index.html");
                    FileOutputStream o = new FileOutputStream(out);
                    o.write(html.getBytes("UTF-8"));
                    o.close();
                    p.edit().putInt("ota", ver).apply();
                    runOnUiThread(() -> {
                        Toast.makeText(this, "Updated", Toast.LENGTH_SHORT).show();
                        web.loadUrl("file://" + out.getAbsolutePath());
                    });
                }
            } catch (Exception e) {}
        }).start();
    }

    String get(String u) throws Exception {
        String sep = u.contains("?") ? "&" : "?";
        HttpURLConnection c = (HttpURLConnection) new URL(u + sep + "t=" + System.currentTimeMillis()).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(15000);
        Reader r = new InputStreamReader(c.getInputStream(), "UTF-8");
        StringBuilder sb = new StringBuilder();
        char[] buf = new char[8192];
        int n;
        while ((n = r.read(buf)) > 0) sb.append(buf, 0, n);
        r.close();
        return sb.toString();
    }

    class Bridge {
        @JavascriptInterface public void toast(String m) {
            runOnUiThread(() -> Toast.makeText(MainActivity.this, m, Toast.LENGTH_SHORT).show());
        }
        @JavascriptInterface public void vibrate(int ms) {
            ((Vibrator) getSystemService(VIBRATOR_SERVICE)).vibrate(ms);
        }
        @JavascriptInterface public void share(String t) {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, t);
            startActivity(Intent.createChooser(i, null));
        }
        @JavascriptInterface public String getToken() {
            return getSharedPreferences("app", 0).getString("fcm", "");
        }
    }

    @Override protected void onActivityResult(int rc, int res, Intent d) {
        if (rc == 1 && fileCb != null) {
            fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, d));
            fileCb = null;
        } else super.onActivityResult(rc, res, d);
    }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
