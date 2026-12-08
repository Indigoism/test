package com.tagalog.survie;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.util.Locale;

public class MainActivity extends Activity {
  WebView web;
  TextToSpeech tts;
  boolean ready = false;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    web = new WebView(this);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setMediaPlaybackRequiresUserGesture(false);
    s.setAllowFileAccess(true);
    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, String u) {
        if (u.startsWith("file:")) return false;
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); } catch (Exception e) {}
        return true;
      }
    });
    tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
      @Override public void onInit(int status) {
        ready = status == TextToSpeech.SUCCESS;
        if (!ready) return;
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
          @Override public void onStart(String id) {}
          @Override public void onDone(String id) { done(id, true); }
          @Override public void onError(String id) { done(id, false); }
        });
      }
    });
    web.addJavascriptInterface(new Bridge(), "AndroidTTS");
    web.loadUrl("file:///android_asset/index.html");
    setContentView(web);
  }

  void done(final String id, final boolean ok) {
    web.post(new Runnable() { public void run() {
      web.evaluateJavascript("window.__ttsDone&&window.__ttsDone('" + id + "'," + ok + ")", null);
    }});
  }

  class Bridge {
    @JavascriptInterface public void speak(String id, String text, String lang, float rate) {
      if (!ready) { done(id, false); return; }
      int r = tts.setLanguage(Locale.forLanguageTag(lang));
      if (r < 0 && lang.startsWith("fil")) r = tts.setLanguage(new Locale("tl", "PH"));
      tts.setSpeechRate(rate);
      if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, new Bundle(), id) != TextToSpeech.SUCCESS) done(id, false);
    }
    @JavascriptInterface public void stop() { if (ready) tts.stop(); }
  }

  @Override public void onBackPressed() {
    web.evaluateJavascript("(typeof view!=='undefined'&&view!=='home')?(go('home'),'1'):'0'", new ValueCallback<String>() {
      public void onReceiveValue(String v) { if (!"\"1\"".equals(v)) finish(); }
    });
  }

  @Override protected void onDestroy() { if (tts != null) tts.shutdown(); super.onDestroy(); }
}
