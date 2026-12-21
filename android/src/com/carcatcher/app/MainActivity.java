package com.carcatcher.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** Unofficial test wrapper: opens the Car catcher page full screen, with gallery and camera for the photo picker. */
public class MainActivity extends Activity {
    static final String HOME = "https://claude.ai/artifact/KPn7hMaLghLQqEqDQFehXu";
    static final int PICK = 7;
    WebView web;
    ValueCallback<Uri[]> pending;
    Uri camUri;
    String lastClip = "";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setSupportMultipleWindows(false);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);

        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (!r.isForMainFrame()) return false;
                Uri u = r.getUrl();
                String scheme = u.getScheme() == null ? "" : u.getScheme();
                String host = u.getHost() == null ? "" : u.getHost();
                if (scheme.startsWith("http") && (host.equals("claude.ai") || host.endsWith(".claude.ai") || host.endsWith("anthropic.com")
                        || host.endsWith("claudeusercontent.com") || host.endsWith("claude.com"))) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { }
                return true;
            }
            @Override public void onPageFinished(WebView v, String url) { CookieManager.getInstance().flush(); }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (pending != null) pending.onReceiveValue(null);
                pending = cb;
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.addCategory(Intent.CATEGORY_OPENABLE);
                pick.setType("image/*");
                Intent chooser = Intent.createChooser(pick, "Car catcher");
                camUri = null;
                try {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.Images.Media.DISPLAY_NAME, "car_" + System.currentTimeMillis() + ".jpg");
                    cv.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                    cv.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Car catcher");
                    camUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                    if (camUri != null) {
                        Intent cam = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                        cam.putExtra(MediaStore.EXTRA_OUTPUT, camUri);
                        cam.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{cam});
                    }
                } catch (Exception e) { camUri = null; }
                try { startActivityForResult(chooser, PICK); }
                catch (Exception e) { pending = null; dropCam(); return false; }
                return true;
            }
        });

        if (state != null) web.restoreState(state); else web.loadUrl(HOME);
    }

    void dropCam() {
        if (camUri != null) { try { getContentResolver().delete(camUri, null, null); } catch (Exception e) { } }
        camUri = null;
    }

    @Override protected void onActivityResult(int req, int code, Intent data) {
        super.onActivityResult(req, code, data);
        if (req != PICK || pending == null) return;
        Uri[] res = null;
        if (code == RESULT_OK) {
            if (data != null && data.getData() != null) { res = new Uri[]{data.getData()}; dropCam(); }
            else if (camUri != null) { res = new Uri[]{camUri}; camUri = null; }
        } else dropCam();
        pending.onReceiveValue(res);
        pending = null;
    }

    /** Sign-in helper: if a Claude sign-in link was copied from the email, open it here. */
    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (!focus) return;
        try {
            ClipboardManager cb = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            ClipData c = cb == null ? null : cb.getPrimaryClip();
            if (c == null || c.getItemCount() == 0 || c.getItemAt(0).getText() == null) return;
            String t = c.getItemAt(0).getText().toString().trim();
            if (t.equals(lastClip)) return;
            lastClip = t;
            if (t.matches("https://(www\\.)?claude\\.ai/\\S*(magic|verify|login|auth)\\S*")) web.loadUrl(t);
        } catch (Exception e) { }
    }

    @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); web.saveState(out); }
    // let the page know it is hidden, so the scan / reveal animation pauses and resumes on return
    @Override protected void onPause() { super.onPause(); web.onPause(); CookieManager.getInstance().flush(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); }
    @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}
