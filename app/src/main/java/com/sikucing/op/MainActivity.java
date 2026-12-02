package com.sikucing.op;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {
    private WebView uiWebView;
    private WebView brokerWebView;
    private SharedPreferences prefs;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        prefs = getSharedPreferences("SiKucingPrefs", MODE_PRIVATE);

        FrameLayout root = new FrameLayout(this);
        brokerWebView = new WebView(this);
        uiWebView = new WebView(this);

        root.addView(brokerWebView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        root.addView(uiWebView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);

        setupBrokerWebView();
        setupUiWebView();
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupBrokerWebView() {
        WebSettings ws = brokerWebView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setDatabaseEnabled(true);
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);
        ws.setUserAgentString("Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36");

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(brokerWebView, true);

        brokerWebView.addJavascriptInterface(new BrokerBridge(), "AndroidBroker");
        brokerWebView.setWebChromeClient(new WebChromeClient());
        brokerWebView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                CookieManager.getInstance().flush();
                injectBrokerHook();
            }
        });

        brokerWebView.loadUrl("https://po-pvx.com/id/login/");
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupUiWebView() {
        WebSettings ws = uiWebView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        uiWebView.addJavascriptInterface(new UiBridge(), "AndroidUI");
        uiWebView.setWebChromeClient(new WebChromeClient());
        uiWebView.setWebViewClient(new WebViewClient());
        uiWebView.loadUrl("file:///android_asset/ui.html");
    }

    private void injectBrokerHook() {
        String js = "(() => {" +
                "  if (!document.getElementById('sk-back-btn')) {" +
                "    const b = document.createElement('button');" +
                "    b.id = 'sk-back-btn';" +
                "    b.innerText = '🐱 Menu SiKucing';" +
                "    b.style.cssText = 'position:fixed;bottom:14px;left:14px;z-index:999999;background:#38bdf8;color:#000;font-weight:800;border:none;padding:9px 15px;border-radius:999px;font-size:12px;box-shadow:0 4px 14px rgba(0,0,0,0.5);';" +
                "    b.onclick = () => { if (window.AndroidBroker) AndroidBroker.backToMenu(); };" +
                "    document.body.appendChild(b);" +
                "  }" +
                "  if (window.__skInjected) return;" +
                "  window.__skInjected = true;" +
                "  window.__skLastClick = 0;" +
                "  let lastSent = 0;" +
                "  function parseSmartNum(raw) {" +
                "    let s = (raw || '').replace(/[^\\d.,]/g, '');" +
                "    if (!s) return -1;" +
                "    const hasComma = s.includes(',');" +
                "    const hasDot = s.includes('.');" +
                "    if (hasComma && hasDot) {" +
                "      if (s.lastIndexOf(',') > s.lastIndexOf('.')) {" +
                "        s = s.replace(/\\./g, '').replace(',', '.');" +
                "      } else {" +
                "        s = s.replace(/,/g, '');" +
                "      }" +
                "    } else if (hasComma) {" +
                "      if (/,\\d{1,2}$/.test(s) && (s.match(/,/g) || []).length === 1) {" +
                "        s = s.replace(',', '.');" +
                "      } else {" +
                "        s = s.replace(/,/g, '');" +
                "      }" +
                "    } else if (hasDot) {" +
                "      if ((s.match(/\\./g) || []).length > 1 || /\\.\\d{3}$/.test(s)) {" +
                "        s = s.replace(/\\./g, '');" +
                "      }" +
                "    }" +
                "    const v = parseFloat(s);" +
                "    return isNaN(v) ? -1 : v;" +
                "  }" +
                "  function readBalanceAndCurrency() {" +
                "    let currency = '';" +
                "    let balance = -1;" +
                "    const topNodes = document.querySelectorAll('div, span, b, strong');" +
                "    for (const el of topNodes) {" +
                "      const r = el.getBoundingClientRect();" +
                "      if (r.width === 0 || r.top > 120 || r.left < 100) continue;" +
                "      const txt = (el.innerText || '').trim();" +
                "      if (/\\bIDR\\b/i.test(txt) || /(?:^|\\s)Rp\\.?\\s*\\d/i.test(txt)) currency = 'IDR';" +
                "      else if (/\\bUSD\\b/i.test(txt) || /\\$\\s*\\d/.test(txt)) { if (!currency) currency = 'USD'; }" +
                "    }" +
                "    const sels = ['.balance-info__value', '.js-balance-demo', '.js-balance-real', '[class*=\"balance\"]'];" +
                "    for (const s of sels) {" +
                "      const els = document.querySelectorAll(s);" +
                "      for (const el of els) {" +
                "        const r = el.getBoundingClientRect();" +
                "        if (r.width === 0 || r.top > 120) continue;" +
                "        const lines = (el.innerText || '').split('\\n');" +
                "        for (const ln of lines) {" +
                "          const t = ln.trim();" +
                "          if (/^(?:[\\$€£]|Rp\\.?|IDR)?\\s*[\\d.,]+\\s*(?:IDR|USD)?$/i.test(t) && /\\d/.test(t)) {" +
                "            const v = parseSmartNum(t);" +
                "            if (v >= 0) { balance = v; break; }" +
                "          }" +
                "        }" +
                "        if (balance >= 0) break;" +
                "      }" +
                "      if (balance >= 0) break;" +
                "    }" +
                "    if (balance < 0) {" +
                "      for (const el of topNodes) {" +
                "        if (el.children.length > 0) continue;" +
                "        const r = el.getBoundingClientRect();" +
                "        if (r.width === 0 || r.top < 15 || r.top > 95 || r.left < 120) continue;" +
                "        const t = (el.innerText || '').trim();" +
                "        if (/^(?:[\\$€£]|Rp\\.?|IDR)?\\s*[\\d.,]+\\s*(?:IDR|USD)?$/i.test(t) && /\\d/.test(t)) {" +
                "          const v = parseSmartNum(t);" +
                "          if (v >= 0) { balance = v; break; }" +
                "        }" +
                "      }" +
                "    }" +
                "    if (!currency) currency = (balance >= 100000) ? 'IDR' : 'USD';" +
                "    return { balance, currency };" +
                "  }" +
                "  function readPairAndPayout() {" +
                "    let pair = 'OTC LIVE', payout = 85, buySent = 50;" +
                "    const pEl = document.querySelector('.current-symbol, [class*=\"current-symbol\"]');" +
                "    if (pEl) pair = pEl.innerText.trim().split('\\n')[0];" +
                "    const blocks = document.querySelectorAll('div, span, p');" +
                "    for (const el of blocks) {" +
                "      const txt = (el.innerText || '').trim();" +
                "      if ((txt.includes('Pembayaran') || txt.includes('Keuntungan') || txt.includes('Payout') || txt.includes('Profit')) && txt.length < 90) {" +
                "        const m = txt.match(/\\+(\\d{2,3})%/);" +
                "        if (m) { payout = parseInt(m[1], 10); break; }" +
                "      }" +
                "    }" +
                "    const leaves = document.querySelectorAll('span, div, b');" +
                "    for (const el of leaves) {" +
                "      if (el.children.length > 0) continue;" +
                "      const r = el.getBoundingClientRect();" +
                "      if (r.width === 0 || r.left > 120 || r.top < 250) continue;" +
                "      const t = (el.innerText || '').trim();" +
                "      if (/^\\d{1,2}%$/.test(t)) {" +
                "        buySent = parseInt(t.replace('%', ''), 10);" +
                "        break;" +
                "      }" +
                "    }" +
                "    return { pair, payout, buySent };" +
                "  }" +
                "  const origFill = CanvasRenderingContext2D.prototype.fillText;" +
                "  CanvasRenderingContext2D.prototype.fillText = function(text, x, y, ...args) {" +
                "    const str = String(text).trim();" +
                "    const col = String(this.fillStyle || '').toLowerCase();" +
                "    if (/^\\d+\\.\\d{2,6}$/.test(str) && col === '#ffffff') {" +
                "      const now = Date.now();" +
                "      if (now - lastSent > 60) {" +
                "        lastSent = now;" +
                "        const val = parseFloat(str);" +
                "        const digits = str.split('.')[1].length;" +
                "        const balInfo = readBalanceAndCurrency();" +
                "        const meta = readPairAndPayout();" +
                "        AndroidBroker.onTick(val, digits, balInfo.balance, meta.pair, meta.payout, meta.buySent, balInfo.currency);" +
                "      }" +
                "    }" +
                "    return origFill.call(this, text, x, y, ...args);" +
                "  };" +
                "  window.__skExecuteTrade = function(dir) {" +
                "    const now = Date.now();" +
                "    if (now - window.__skLastClick < 2000) return 'LOCKED_SINGLE_SHOT';" +
                "    const clsSels = dir === 'BUY' " +
                "      ? ['.btn-call', '[class*=\"btn-call\"]', '[class*=\"action-high\"]', '[class*=\"button-call\"]'] " +
                "      : ['.btn-put', '[class*=\"btn-put\"]', '[class*=\"action-low\"]', '[class*=\"button-put\"]'];" +
                "    for (const s of clsSels) {" +
                "      const el = document.querySelector(s);" +
                "      if (el) {" +
                "        const r = el.getBoundingClientRect();" +
                "        if (r.width >= 45 && r.height >= 25) {" +
                "          window.__skLastClick = now;" +
                "          el.click();" +
                "          return 'OK_' + dir;" +
                "        }" +
                "      }" +
                "    }" +
                "    const keywords = dir === 'BUY' ? ['beli', 'buy', 'higher', 'call'] : ['jual', 'sell', 'lower', 'put'];" +
                "    const btns = Array.from(document.querySelectorAll('button, a, div'));" +
                "    for (const b of btns) {" +
                "      const r = b.getBoundingClientRect();" +
                "      if (r.width < 60 || r.height < 30 || r.top < 250) continue;" +
                "      const clean = (b.innerText || '').replace(/[^a-zA-Z\\s]/g, ' ').replace(/\\s+/g, ' ').trim().toLowerCase();" +
                "      if (keywords.includes(clean)) {" +
                "        const target = b.closest('button, a, [class*=\"btn\"]') || b;" +
                "        window.__skLastClick = now;" +
                "        target.click();" +
                "        return 'OK_' + dir;" +
                "      }" +
                "    }" +
                "    return 'BTN_NOT_FOUND';" +
                "  };" +
                "})();";
        brokerWebView.evaluateJavascript(js, null);
    }

    public class BrokerBridge {
        @JavascriptInterface
        public void onTick(double price, int digits, double balance, String pair, int payout, int buySent, String currency) {
            runOnUiThread(() -> {
                String call = String.format(java.util.Locale.US,
                        "if(window.onBrokerTick) window.onBrokerTick(%f, %d, %f, '%s', %d, %d, '%s');",
                        price, digits, balance, pair.replace("'", ""), payout, buySent, currency.replace("'", ""));
                uiWebView.evaluateJavascript(call, null);
            });
        }

        @JavascriptInterface
        public void backToMenu() {
            runOnUiThread(() -> uiWebView.setVisibility(View.VISIBLE));
        }
    }

    public class UiBridge {
        @JavascriptInterface
        public void showBrokerScreen(boolean showBroker) {
            runOnUiThread(() -> {
                uiWebView.setVisibility(showBroker ? View.GONE : View.VISIBLE);
            });
        }

        @JavascriptInterface
        public void executeOrder(String dir) {
            runOnUiThread(() -> {
                brokerWebView.evaluateJavascript("window.__skExecuteTrade('" + dir + "');", res -> {
                    uiWebView.evaluateJavascript("if(window.onOrderAck) window.onOrderAck(" + res + ");", null);
                });
            });
        }

        @JavascriptInterface
        public void setServiceState(boolean active, String statusText) {
            Intent svc = new Intent(MainActivity.this, BotForegroundService.class);
            if (active) {
                svc.putExtra("status", statusText);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(svc);
                } else {
                    startService(svc);
                }
            } else {
                stopService(svc);
            }
        }

        @JavascriptInterface
        public void saveConfig(String jsonStr) {
            prefs.edit().putString("config", jsonStr).apply();
        }

        @JavascriptInterface
        public String loadConfig() {
            return prefs.getString("config", "{}");
        }
    }

    @Override
    public void onBackPressed() {
        if (uiWebView.getVisibility() == View.GONE) {
            uiWebView.setVisibility(View.VISIBLE);
        } else {
            super.onBackPressed();
        }
    }
}
