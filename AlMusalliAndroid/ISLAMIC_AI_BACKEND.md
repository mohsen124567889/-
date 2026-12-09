# Islamic AI assistant integration

The AlMusalli Android app keeps prayer calculations, Quran text, adhkar, tasbeeh and local reminders offline. The optional AI assistant uses a separately hosted HTTPS backend.

## Why the app does not contain a Gemini API key

A key embedded in an APK can be extracted. Do not put a Gemini key in JavaScript, Android resources, GitHub source, or a public APK. Store the key as a server-side secret in the backend deployment environment.

## Endpoint contract

Configure the endpoint URL in the assistant screen. The app sends:

```json
{
  "message": "ما معنى الإحسان؟",
  "history": [{"role": "user", "content": "..."}, {"role": "assistant", "content": "..."}],
  "language": "ar",
  "systemInstruction": "..."
}
```

The server must enforce its own system prompt and safety rules; never trust the client-supplied systemInstruction. The server should authenticate/rate-limit requests, call Gemini using a server-side secret, ground religious answers in trusted Quran/hadith sources, and return:

```json
{
  "answer": "نص الإجابة باللغة العربية...",
  "sources": [
    {"title": "اسم المصدر", "url": "https://example.org/reference", "reference": "رقم الحديث أو الآية"}
  ]
}
```

Only HTTPS source links are rendered. The endpoint must support CORS for the Android WebView's local-file origin (commonly Origin: null) and allow POST with Content-Type: application/json. Prefer a narrowly scoped CORS policy where possible.

## Important

The chat interface and secure endpoint client are implemented, but the live AI service is not yet provisioned. Until a real backend endpoint is configured, the app will not generate AI answers. Do not present the assistant as operational until the backend is deployed and tested.
