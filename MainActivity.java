package com.example.voicedialer;   // لازم يطابق اسم الباكدج في مشروعك

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import org.json.JSONObject;
import java.util.ArrayList;

public class MainActivity extends Activity {
    private WebView web;
    private SpeechRecognizer recognizer;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);   // لحفظ الأرقام
        web.addJavascriptInterface(new Bridge(), "AndroidApp");
        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);
        requestPermissions(new String[]{
                Manifest.permission.RECORD_AUDIO, Manifest.permission.CALL_PHONE}, 1);
    }

    private void send(String function, String text) {
        web.evaluateJavascript(function + "(" + JSONObject.quote(text) + ")", null);
    }

    class Bridge {
        @JavascriptInterface
        public void call(String number) {
            runOnUiThread(() -> {
                boolean allowed = checkSelfPermission(Manifest.permission.CALL_PHONE)
                        == PackageManager.PERMISSION_GRANTED;
                // لو مفيش إذن، يفتح لوحة الاتصال بالرقم
                String action = allowed ? Intent.ACTION_CALL : Intent.ACTION_DIAL;
                startActivity(new Intent(action, Uri.parse("tel:" + Uri.encode(number))));
            });
        }

        @JavascriptInterface
        public void listen() {
            runOnUiThread(() -> startListening());
        }
    }

    private void startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
            send("onVoiceError", "اسمح بالميكروفون وجرب تاني");
            return;
        }
        if (recognizer != null) recognizer.destroy();
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onResults(Bundle results) {
                ArrayList<String> list = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (list != null && !list.isEmpty()) send("onVoiceResult", list.get(0));
                else send("onVoiceError", "مسمعتش كويس، جرب تاني");
            }
            @Override public void onError(int error) {
                send("onVoiceError", "مشكلة في التعرف على الصوت (" + error + ")");
            }
            @Override public void onReadyForSpeech(Bundle b) {}
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float v) {}
            @Override public void onBufferReceived(byte[] b) {}
            @Override public void onEndOfSpeech() {}
            @Override public void onPartialResults(Bundle b) {}
            @Override public void onEvent(int i, Bundle b) {}
        });
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG");
        recognizer.startListening(intent);
    }

    @Override
    protected void onDestroy() {
        if (recognizer != null) recognizer.destroy();
        super.onDestroy();
    }
}
