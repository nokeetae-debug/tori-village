package io.github.torivillage;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

import java.util.Collections;
import java.util.Locale;

// 토리의 마을 안드로이드 앱: 웹 게임을 화면 가득 열어 주고,
// 웹뷰에 없는 읽어 주기(목소리)와 공유, 복사를 휴대폰 기능으로 이어 줘요.
public class MainActivity extends Activity {
    static final String HOME = "https://nokeetae-debug.github.io/tori-village/";
    static final String HOST = "nokeetae-debug.github.io";

    WebView web;
    TextToSpeech tts;
    boolean ttsReady = false;

    // 웹 게임이 읽기 전에 먼저 넣는 연결 코드
    static final String BRIDGE_JS =
        "(function(){if(!window.ToriApp||window.TORI_APP)return;window.TORI_APP=1;" +
        "navigator.share=function(d){d=d||{};if(d.files&&d.files.length&&!d.text&&!d.url)return Promise.reject(new Error('files'));" +
        "ToriApp.share(String(d.title||''),[d.text,d.url].filter(Boolean).join('\\n'));return Promise.resolve();};" +
        "navigator.canShare=function(d){return !(d&&d.files&&d.files.length);};" +
        "try{var c={writeText:function(t){ToriApp.copy(String(t));return Promise.resolve();},readText:function(){return Promise.resolve('');}};" +
        "Object.defineProperty(navigator,'clipboard',{value:c,configurable:true});}catch(e){}" +
        "var n=0,cur={};" +
        "window.SpeechSynthesisUtterance=function(t){this.text=t||'';this.lang='ko-KR';this.rate=1;this.pitch=1;this.volume=1;this.voice=null;this.onend=null;this.onstart=null;this.onerror=null;};" +
        "window.__toriTtsEnd=function(id){var u=cur[id];delete cur[id];if(u&&u.onend)try{u.onend({})}catch(e){}};" +
        "var ss={speaking:false,pending:false,paused:false,onvoiceschanged:null," +
        "getVoices:function(){return[{name:'Android 한국어',lang:'ko-KR','default':true,localService:true,voiceURI:'ko'},{name:'Android English',lang:'en-US','default':false,localService:true,voiceURI:'en'}];}," +
        "speak:function(u){var id='u'+(++n);cur[id]=u;ToriApp.speak(String(u.text||''),String((u.voice&&u.voice.lang)||u.lang||'ko-KR'),+u.rate||1,+u.pitch||1,id);}," +
        "cancel:function(){for(var k in cur)delete cur[k];ToriApp.stopSpeak();}," +
        "pause:function(){},resume:function(){},addEventListener:function(){},removeEventListener:function(){}};" +
        "try{Object.defineProperty(window,'speechSynthesis',{value:ss,configurable:true});}catch(e){window.speechSynthesis=ss;}" +
        "try{var st=document.createElement('style');st.textContent='*{-webkit-user-select:none!important;user-select:none!important;-webkit-touch-callout:none!important;-webkit-tap-highlight-color:transparent}input,textarea,[contenteditable]{-webkit-user-select:text!important;user-select:text!important}html,body{overscroll-behavior:none;touch-action:manipulation}';" +
        "(document.head||document.documentElement).appendChild(st);}catch(e){}" +
        "document.addEventListener('contextmenu',function(e){e.preventDefault();},true);" +
        "})();";

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#A8D88A"));
        setContentView(web);
        hideBars();

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setTextZoom(100);
        // 잘못 눌림 막기: 확대, 길게 누르기 메뉴, 화면 튕김 끄기
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setLongClickable(false);
        web.setOnLongClickListener(v -> true);
        web.setHapticFeedbackEnabled(false);
        // 이 세션에서 고친 게임이 바로 보이도록 늘 새로 받아 와요
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setUserAgentString(s.getUserAgentString() + " ToriVillageApp/1");
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);

        web.addJavascriptInterface(new Bridge(), "ToriApp");
        final boolean early = WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT);
        if (early) WebViewCompat.addDocumentStartJavaScript(web, BRIDGE_JS, Collections.singleton("*"));

        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                Uri u = req.getUrl();
                String sch = u.getScheme() == null ? "" : u.getScheme();
                String host = u.getHost() == null ? "" : u.getHost();
                if ((sch.equals("https") || sch.equals("http")) && (host.equals(HOST) || host.endsWith("firebaseapp.com") || host.endsWith("google.com") || host.endsWith("googleapis.com"))) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { Toast.makeText(MainActivity.this, "열 수 없는 주소예요", Toast.LENGTH_SHORT).show(); }
                return true;
            }
            @Override
            public void onPageStarted(WebView v, String url, android.graphics.Bitmap icon) {
                if (!early) v.evaluateJavascript(BRIDGE_JS, null);
            }
            @Override
            public void onPageFinished(WebView v, String url) {
                if (!early) v.evaluateJavascript(BRIDGE_JS, null);
                CookieManager.getInstance().flush();
            }
            @Override
            public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                if (req.isForMainFrame()) showOffline();
            }
        });

        tts = new TextToSpeech(this, st -> {
            ttsReady = st == TextToSpeech.SUCCESS;
            if (ttsReady) tts.setLanguage(Locale.KOREAN);
        });
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) {}
            @Override public void onDone(String id) { endSpeak(id); }
            @Override public void onError(String id) { endSpeak(id); }
        });

        if (saved != null) web.restoreState(saved);
        else web.loadUrl(HOME);
    }

    void endSpeak(final String id) {
        runOnUiThread(() -> web.evaluateJavascript("window.__toriTtsEnd&&__toriTtsEnd('" + id.replaceAll("[^a-z0-9]", "") + "')", null));
    }

    void showOffline() {
        String html = "<html><head><meta name=viewport content='width=device-width,initial-scale=1'></head>" +
            "<body style='margin:0;background:#a8d88a;font-family:sans-serif;display:flex;align-items:center;justify-content:center;height:100vh;color:#4a3423;text-align:center'>" +
            "<div><div style='font-size:64px'>🏠</div><h2>인터넷이 연결되지 않았어요</h2><p>와이파이나 데이터를 켜고 다시 눌러 봐요!</p>" +
            "<button onclick=\"location.replace('" + HOME + "')\" style='font-size:20px;padding:12px 28px;border-radius:16px;border:3px solid #4a3423;background:#fff3c4'>🔄 다시 들어가기</button></div></body></html>";
        web.loadDataWithBaseURL(null, html, "text/html", "utf-8", null);
    }

    void hideBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        if (has) hideBars();
    }

    // 뒤로 가기: 열린 창이 있으면 닫고, 없으면 끌지 물어봐요
    @Override
    public void onBackPressed() {
        web.evaluateJavascript("(function(){try{if(typeof uiOpen!=='undefined'&&uiOpen){closeAllUI();return 1}}catch(e){}return 0})()", v -> {
            if ("1".equals(v)) return;
            new AlertDialog.Builder(this)
                .setMessage("토리의 마을을 끌까요?")
                .setPositiveButton("끌래요", (d, w) -> finish())
                .setNegativeButton("더 놀래요", null)
                .show();
        });
    }

    @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); web.saveState(out); }
    @Override protected void onPause() { super.onPause(); web.onPause(); CookieManager.getInstance().flush(); if (tts != null) tts.stop(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); hideBars(); }
    @Override protected void onDestroy() { if (tts != null) tts.shutdown(); web.destroy(); super.onDestroy(); }

    class Bridge {
        @JavascriptInterface
        public void share(String title, String text) {
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, text);
                if (title != null && !title.isEmpty()) i.putExtra(Intent.EXTRA_SUBJECT, title);
                try { startActivity(Intent.createChooser(i, "친구에게 보내기")); } catch (Exception e) { copy(text); }
            });
        }
        @JavascriptInterface
        public void copy(String text) {
            runOnUiThread(() -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("토리의 마을", text));
                Toast.makeText(MainActivity.this, "📋 복사했어요", Toast.LENGTH_SHORT).show();
            });
        }
        @JavascriptInterface
        public void speak(String text, String lang, double rate, double pitch, String id) {
            if (!ttsReady) { endSpeak(id); return; }
            Locale loc = Locale.forLanguageTag(lang == null || lang.isEmpty() ? "ko-KR" : lang);
            tts.setLanguage(loc);
            tts.setSpeechRate((float) rate);
            tts.setPitch((float) pitch);
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id);
        }
        @JavascriptInterface
        public void stopSpeak() { if (tts != null) tts.stop(); }
    }
}
