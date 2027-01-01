package com.mohsen.chatai;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.media.AudioAttributes;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.speech.SpeechRecognizer;
import android.speech.RecognizerIntent;
import android.speech.RecognitionListener;
import android.speech.tts.UtteranceProgressListener;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.view.ViewGroup;
import android.graphics.Color;
import android.widget.Toast;
import java.io.OutputStream;
import java.io.IOException;
import java.util.Locale;
import android.util.Base64;
import org.json.JSONObject;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;

public class MainActivity extends Activity {
    private static final int FILE_CHOOSER_REQUEST = 4101;
    private static final int AUDIO_PERMISSION_REQUEST = 4102;
    private static final int CAMERA_PERMISSION_REQUEST = 4103;
    private static final int GOOGLE_SIGN_IN_REQUEST = 4104;
    private GoogleSignInClient googleSignInClient;
    private Uri cameraOutputUri;
    private WebView web;
    private ValueCallback<Uri[]> fileCallback;
    private PermissionRequest pendingWebPermission;
    private TextToSpeech textToSpeech;
    private SpeechRecognizer speechRecognizer;
    private boolean pendingNativeSpeechPermission = false;
    private boolean ttsReady = false;
    private boolean ttsFailed = false;
    private String pendingSpeech;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            GoogleSignInOptions options = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
            googleSignInClient = GoogleSignIn.getClient(this, options);
        } catch (Exception authConfigError) {
            googleSignInClient = null;
        }
        getWindow().setStatusBarColor(Color.rgb(9,10,18));
        getWindow().setNavigationBarColor(Color.rgb(9,10,18));
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(9,10,18));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new NativeBridge(), "AndroidBridge");
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                boolean wantsImage = false;
                String[] accepted = params.getAcceptTypes();
                if (accepted != null) for (String type : accepted) if (type != null && type.toLowerCase().contains("image")) wantsImage = true;
                if (params.isCaptureEnabled() && wantsImage) {
                    try {
                        ContentValues values = new ContentValues();
                        values.put(MediaStore.Images.Media.DISPLAY_NAME, "Chat-AI-Camera-" + System.currentTimeMillis() + ".jpg");
                        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                        cameraOutputUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                        Intent camera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                        if (cameraOutputUri != null) {
                            camera.putExtra(MediaStore.EXTRA_OUTPUT, cameraOutputUri);
                            camera.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                        }
                        startActivityForResult(camera, FILE_CHOOSER_REQUEST);
                        return true;
                    } catch (Exception cameraError) {
                        if (cameraOutputUri != null) getContentResolver().delete(cameraOutputUri, null, null);
                        cameraOutputUri = null;
                    }
                }
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                String[] accept = params.getAcceptTypes();
                if (accept != null && accept.length > 0) intent.putExtra(Intent.EXTRA_MIME_TYPES, accept);
                try {
                    startActivityForResult(Intent.createChooser(intent, "اختر الملفات"), FILE_CHOOSER_REQUEST);
                    return true;
                } catch (Exception e) {
                    fileCallback = null;
                    callback.onReceiveValue(null);
                    Toast.makeText(MainActivity.this, "تعذر فتح مدير الملفات", Toast.LENGTH_SHORT).show();
                    return false;
                }
            }
            @Override public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> {
                    boolean wantsAudio = false, wantsVideo = false;
                    for (String resource : request.getResources()) {
                        if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resource)) wantsAudio = true;
                        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)) wantsVideo = true;
                    }
                    java.util.ArrayList<String> missing = new java.util.ArrayList<>();
                    if (wantsAudio && Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) missing.add(Manifest.permission.RECORD_AUDIO);
                    if (wantsVideo && Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) missing.add(Manifest.permission.CAMERA);
                    if (!missing.isEmpty()) {
                        pendingWebPermission = request;
                        requestPermissions(missing.toArray(new String[0]), wantsVideo ? CAMERA_PERMISSION_REQUEST : AUDIO_PERMISSION_REQUEST);
                    } else request.grant(request.getResources());
                });
            }
        });
        setContentView(web, new ViewGroup.LayoutParams(-1, -1));
        initializeTextToSpeech();
        if (state == null) web.loadUrl("file:///android_asset/index.html");
        else web.restoreState(state);
    }

    public class NativeBridge {
        @JavascriptInterface public void signInGoogle() {
            runOnUiThread(() -> {
                if (googleSignInClient == null) {
                    sendAuthResult("google", null, "إعداد Google OAuth غير مكتمل في Firebase");
                    return;
                }
                try {
                    startActivityForResult(googleSignInClient.getSignInIntent(), GOOGLE_SIGN_IN_REQUEST);
                } catch (Exception e) {
                    sendAuthResult("google", null, e.getMessage());
                }
            });
        }
        @JavascriptInterface public void setSpeechRate(float rate) {
            final float safeRate = Math.max(0.75f, Math.min(1.5f, rate));
            runOnUiThread(() -> {
                if (textToSpeech != null && ttsReady) textToSpeech.setSpeechRate(safeRate);
            });
        }
        @JavascriptInterface public boolean speakText(String text) {
            if (text == null || text.trim().isEmpty() || ttsFailed) return false;
            runOnUiThread(() -> {
                if (textToSpeech == null || !ttsReady) pendingSpeech = text;
                else speakNative(text);
            });
            return true;
        }
        @JavascriptInterface public void startListening() {
            runOnUiThread(() -> startNativeSpeechRecognition());
        }
        @JavascriptInterface public void stopListening() {
            runOnUiThread(() -> stopNativeSpeechRecognition());
        }
        @JavascriptInterface public boolean isNativeTtsAvailable() {
            return ttsReady && !ttsFailed;
        }
        @JavascriptInterface public void stopSpeech() {
            runOnUiThread(() -> {
                pendingSpeech = null;
                if (textToSpeech != null) textToSpeech.stop();
            });
        }
        @JavascriptInterface public void openUrl(String url) {
            runOnUiThread(() -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "تعذر فتح الرابط", Toast.LENGTH_SHORT).show();
                }
            });
        }
        @JavascriptInterface public void saveJpeg(String base64, String name) {
            runOnUiThread(() -> {
                try {
                    Uri uri = writeJpeg(base64, name);
                    Toast.makeText(MainActivity.this, uri == null ? "تعذر حفظ الصورة" : "تم حفظ الصورة في Pictures/Chat AI", Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "تعذر حفظ الصورة: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        }
        @JavascriptInterface public void shareJpeg(String base64, String name) {
            runOnUiThread(() -> {
                try {
                    Uri uri = writeJpeg(base64, name);
                    if (uri == null) throw new IOException("تعذر إنشاء ملف الصورة");
                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType("image/jpeg");
                    share.putExtra(Intent.EXTRA_STREAM, uri);
                    share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(share, "مشاركة صورة Chat AI"));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "تعذرت مشاركة الصورة: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        }
    }


    private void startNativeSpeechRecognition() {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pendingNativeSpeechPermission = true;
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, AUDIO_PERMISSION_REQUEST);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            notifyNativeRecognitionError("خدمة التعرف على الكلام غير متاحة. ثبّت تطبيق Google للتعرّف على الكلام أو حدّثه.");
            return;
        }
        stopNativeSpeechRecognition();
        try {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
            speechRecognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle params) { }
                @Override public void onBeginningOfSpeech() { }
                @Override public void onRmsChanged(float rmsdB) { }
                @Override public void onBufferReceived(byte[] buffer) { }
                @Override public void onEndOfSpeech() { }
                @Override public void onError(int error) {
                    stopNativeSpeechRecognition();
                    notifyNativeRecognitionError(speechErrorMessage(error));
                }
                @Override public void onResults(Bundle results) {
                    java.util.ArrayList<String> matches = results == null ? null : results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    String spoken = matches == null || matches.isEmpty() ? "" : matches.get(0);
                    stopNativeSpeechRecognition();
                    if (spoken.trim().isEmpty()) notifyNativeRecognitionError("لم أسمع كلاماً واضحاً، حاول مرة أخرى.");
                    else notifyNativeRecognitionResult(spoken);
                }
                @Override public void onPartialResults(Bundle partialResults) { }
                @Override public void onEvent(int eventType, Bundle params) { }
            });
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA");
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA");
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            speechRecognizer.startListening(intent);
        } catch (Exception e) {
            stopNativeSpeechRecognition();
            notifyNativeRecognitionError("تعذر تشغيل الميكروفون: " + e.getMessage());
        }
    }

    private String speechErrorMessage(int error) {
        switch (error) {
            case SpeechRecognizer.ERROR_AUDIO: return "تعذر استقبال صوت الميكروفون.";
            case SpeechRecognizer.ERROR_CLIENT: return "توقفت خدمة التعرف على الكلام. حاول مجدداً.";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS: return "إذن الميكروفون غير متاح. فعّله من إعدادات التطبيق.";
            case SpeechRecognizer.ERROR_NETWORK: case SpeechRecognizer.ERROR_NETWORK_TIMEOUT: return "تحقق من اتصال الإنترنت وخدمة التعرف على الكلام.";
            case SpeechRecognizer.ERROR_NO_MATCH: case SpeechRecognizer.ERROR_SPEECH_TIMEOUT: return "لم أسمع كلاماً واضحاً، حاول مرة أخرى.";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY: return "الميكروفون مشغول؛ انتظر لحظة ثم تحدث.";
            default: return "تعذر التعرف على الكلام. حاول مرة أخرى.";
        }
    }

    private void stopNativeSpeechRecognition() {
        if (speechRecognizer != null) {
            try { speechRecognizer.cancel(); } catch (Exception ignored) { }
            try { speechRecognizer.destroy(); } catch (Exception ignored) { }
            speechRecognizer = null;
        }
    }

    private void notifyNativeRecognitionResult(String text) {
        if (web == null) return;
        String js = "window.onNativeRecognitionResult && window.onNativeRecognitionResult(" + JSONObject.quote(text) + ")";
        runOnUiThread(() -> { if (web != null) web.evaluateJavascript(js, null); });
    }

    private void notifyNativeRecognitionError(String message) {
        if (web == null) return;
        String js = "window.onNativeRecognitionError && window.onNativeRecognitionError(" + JSONObject.quote(message) + ")";
        runOnUiThread(() -> { if (web != null) web.evaluateJavascript(js, null); });
    }

    private void initializeTextToSpeech() {
        textToSpeech = new TextToSpeech(this, status -> {
            if (status != TextToSpeech.SUCCESS || textToSpeech == null) {
                ttsFailed = true;
                notifyNativeSpeechError("تعذر تشغيل محرك الصوت في الهاتف");
                return;
            }
            int languageStatus = textToSpeech.setLanguage(new Locale("ar", "SA"));
            if (languageStatus < TextToSpeech.LANG_AVAILABLE) {
                languageStatus = textToSpeech.setLanguage(new Locale("ar"));
            }
            if (languageStatus < TextToSpeech.LANG_AVAILABLE) {
                ttsFailed = true;
                notifyNativeSpeechError("محرك الصوت لا يحتوي على بيانات عربية. افتح إعدادات تحويل النص إلى كلام وثبّت الصوت العربي، ثم أعد فتح التطبيق.");
                return;
            }
            textToSpeech.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build());
            textToSpeech.setSpeechRate(0.96f);
            textToSpeech.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String utteranceId) { }
                @Override public void onDone(String utteranceId) {
                    notifyNativeSpeechDone();
                }
                @Override public void onError(String utteranceId) {
                    notifyNativeSpeechError("تعذر نطق رد Chat AI");
                }
                @Override public void onError(String utteranceId, int errorCode) {
                    notifyNativeSpeechError("تعذر نطق رد Chat AI");
                }
                @Override public void onStop(String utteranceId, boolean interrupted) {
                    if (interrupted) notifyNativeSpeechDone();
                }
            });
            ttsReady = true;
            if (pendingSpeech != null) {
                String text = pendingSpeech;
                pendingSpeech = null;
                speakNative(text);
            }
        });
    }

    private void speakNative(String text) {
        if (textToSpeech == null || !ttsReady || text == null || text.trim().isEmpty()) return;
        int result = textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, null,
            "chat-ai-reply-" + System.currentTimeMillis());
        if (result == TextToSpeech.ERROR) notifyNativeSpeechError("تعذر تشغيل الصوت العربي");
    }

    private void notifyNativeSpeechDone() {
        runOnUiThread(() -> {
            if (web != null) web.evaluateJavascript(
                "window.onNativeSpeechDone && window.onNativeSpeechDone()", null);
        });
    }

    private void notifyNativeSpeechError(String message) {
        String js = "window.onNativeSpeechError && window.onNativeSpeechError("
            + JSONObject.quote(message) + ")";
        runOnUiThread(() -> {
            if (web != null) web.evaluateJavascript(js, null);
        });
    }

    private void sendAuthResult(String provider, String token, String error) {
        if (web == null) return;
        String js = "window.onNativeAuthResult && window.onNativeAuthResult("
            + JSONObject.quote(provider) + ","
            + (token == null ? "null" : JSONObject.quote(token)) + ","
            + (error == null ? "null" : JSONObject.quote(error)) + ")";
        runOnUiThread(() -> { if (web != null) web.evaluateJavascript(js, null); });
    }

    private Uri writeJpeg(String base64, String name) throws IOException {
        byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
        String filename = (name == null || name.trim().isEmpty()) ? "Chat-AI-" + System.currentTimeMillis() + ".jpg" : name.replaceAll("[^A-Za-z0-9._-]", "_");
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, filename);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        if (Build.VERSION.SDK_INT >= 29) values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Chat AI");
        Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) throw new IOException("تعذر الوصول إلى معرض الصور");
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) throw new IOException("تعذر فتح ملف الصورة");
            out.write(bytes);
            out.flush();
        } catch (Exception e) {
            getContentResolver().delete(uri, null, null);
            throw new IOException(e);
        }
        return uri;
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == GOOGLE_SIGN_IN_REQUEST) {
            Task<com.google.android.gms.auth.api.signin.GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                com.google.android.gms.auth.api.signin.GoogleSignInAccount account = task.getResult(ApiException.class);
                String token = account == null ? null : account.getIdToken();
                if (token == null || token.isEmpty()) sendAuthResult("google", null, "لم يصل رمز Google؛ راجع إعداد OAuth وبصمة SHA-1");
                else sendAuthResult("google", token, null);
            } catch (ApiException e) {
                int status = e.getStatusCode();
                String message;
                if (status == 10) {
                    message = "إعداد Google OAuth غير صحيح. أضف بصمة SHA-1 الخاصة بهذا الإصدار في إعدادات تطبيق Android داخل Firebase، ثم نزّل google-services.json من جديد.";
                } else if (status == 12501) {
                    message = "تم إلغاء تسجيل الدخول باستخدام Google.";
                } else {
                    message = "تعذر تسجيل Google (رمز " + status + "). تحقق من اتصال الإنترنت وإعداد OAuth.";
                }
                sendAuthResult("google", null, message);
            } catch (Exception e) {
                sendAuthResult("google", null, e.getMessage() == null ? "حدث خطأ أثناء تسجيل Google." : e.getMessage());
            }
            return;
        }
        if (requestCode == FILE_CHOOSER_REQUEST && fileCallback != null) {
            Uri[] results = null;
            if (resultCode == RESULT_OK && cameraOutputUri != null) {
                results = new Uri[]{cameraOutputUri};
                cameraOutputUri = null;
            } else if (resultCode == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    int count = data.getClipData().getItemCount();
                    results = new Uri[count];
                    for (int i = 0; i < count; i++) results[i] = data.getClipData().getItemAt(i).getUri();
                } else if (data.getData() != null) results = new Uri[]{data.getData()};
            }
            fileCallback.onReceiveValue(results);
            fileCallback = null;
            if (cameraOutputUri != null) {
                if (resultCode != RESULT_OK) getContentResolver().delete(cameraOutputUri, null, null);
                cameraOutputUri = null;
            }
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == AUDIO_PERMISSION_REQUEST && pendingNativeSpeechPermission) {
            pendingNativeSpeechPermission = false;
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted) startNativeSpeechRecognition();
            else notifyNativeRecognitionError("إذن الميكروفون مرفوض. فعّله من إعدادات التطبيق.");
        }
        if ((requestCode == AUDIO_PERMISSION_REQUEST || requestCode == CAMERA_PERMISSION_REQUEST) && pendingWebPermission != null) {
            boolean allGranted = grantResults.length > 0;
            for (int result : grantResults) if (result != PackageManager.PERMISSION_GRANTED) allGranted = false;
            if (allGranted) pendingWebPermission.grant(pendingWebPermission.getResources());
            else pendingWebPermission.deny();
            pendingWebPermission = null;
        }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (web != null) web.saveState(out);
    }
    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        if (fileCallback != null) { fileCallback.onReceiveValue(null); fileCallback = null; }
        stopNativeSpeechRecognition();
        if (web != null) { web.destroy(); web = null; }
        if (textToSpeech != null) { textToSpeech.stop(); textToSpeech.shutdown(); textToSpeech = null; }
        super.onDestroy();
    }
}