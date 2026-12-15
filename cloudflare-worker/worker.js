/**
 * Chat AI Cloudflare Worker — Gemini multimodal gateway
 *
 * Required secret: GEMINI_API_KEY
 * Optional vars: GEMINI_MODEL=gemini-3.5-flash-lite
 *                GEMINI_IMAGE_MODEL=gemini-3.1-flash-image
 *
 * POST JSON:
 * { message, history?, system?, files?: [{name,mimeType,data}], action?: "chat"|"generate_image" }
 * data is raw base64 (without data: prefix). Keep each request under 18 MiB.
 */
const CHAT_MODEL_DEFAULT = "gemini-3.5-flash-lite";
const IMAGE_MODEL_DEFAULT = "gemini-3.1-flash-image";
const MAX_INLINE_BYTES = 18 * 1024 * 1024;
const ALLOWED_MIME = new Set([
  "image/png", "image/jpeg", "image/webp", "image/heic", "image/heif",
  "video/mp4", "video/mpeg", "video/mov", "video/quicktime", "video/avi", "video/x-flv",
  "video/webm", "video/wmv", "video/3gpp",
  "application/pdf",
  "audio/wav", "audio/mp3", "audio/mpeg", "audio/aiff", "audio/aac",
  "audio/ogg", "audio/flac", "audio/webm", "audio/mp4", "audio/3gpp", "text/plain", "text/csv", "text/markdown", "text/html", "text/css", "text/javascript", "application/javascript", "application/json"
]);

export default {
  async fetch(request, env) {
    const cors = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type, Authorization",
      "Access-Control-Max-Age": "86400"
    };
    const json = (data, status = 200) => new Response(JSON.stringify(data), {
      status,
      headers: { ...cors, "Content-Type": "application/json; charset=utf-8" }
    });

    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: cors });
    if (request.method === "GET") return json({
      success: true,
      name: "Chat AI Worker",
      status: "online",
      version: "2.2-cloudinary",
      chatModel: env.GEMINI_MODEL || CHAT_MODEL_DEFAULT,
      imageModel: env.GEMINI_IMAGE_MODEL || IMAGE_MODEL_DEFAULT
    });
    if (request.method !== "POST") return json({ success: false, error: "POST required" }, 405);
    try {
      const rawLength = Number(request.headers.get("content-length") || 0);
      if (rawLength > 25 * 1024 * 1024) return json({ error: "Request too large. Maximum request size is 25 MiB." }, 413);
      const rawBody = await request.text();
      if (new TextEncoder().encode(rawBody).byteLength > 25 * 1024 * 1024) {
        return json({ error: "Request too large. Maximum request size is 25 MiB." }, 413);
      }
      let body;
      try { body = JSON.parse(rawBody); }
      catch { return json({ error: "Invalid JSON request body." }, 400); }
      if (!body || typeof body !== "object" || Array.isArray(body)) {
        return json({ error: "Request body must be a JSON object." }, 400);
      }
      const action = body.action || "chat";
      const message = String(body.message || body.prompt || "").trim();
      const files = Array.isArray(body.files) ? body.files : [];

      if (action === "profile_upload") {
        if (!env.CLOUDINARY_CLOUD_NAME || !env.CLOUDINARY_API_KEY || !env.CLOUDINARY_API_SECRET) {
          return json({ error: "Cloudinary credentials are not configured in Worker Secrets." }, 503);
        }
        if (!env.FIREBASE_API_KEY) return json({ error: "FIREBASE_API_KEY Worker variable is not configured" }, 503);
        const authHeader = request.headers.get("Authorization") || "";
        const token = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
        if (!token) return json({ error: "سجّل الدخول أولاً." }, 401);
        const identityResponse = await fetch("https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=" + encodeURIComponent(env.FIREBASE_API_KEY), {
          method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ idToken: token })
        });
        const identity = await identityResponse.json().catch(() => ({}));
        const uid = identity.users?.[0]?.localId;
        if (!identityResponse.ok || !uid) return json({ error: "جلسة الحساب غير صالحة. سجّل الدخول مجدداً." }, 401);

        const kind = body.kind === "avatar" ? "avatar" : body.kind === "cover" ? "cover" : "";
        const mimeType = String(body.mimeType || "").toLowerCase();
        const ext = mimeType === "image/jpeg" ? "jpg" : mimeType === "image/png" ? "png" : mimeType === "image/webp" ? "webp" : "";
        const encoded = String(body.data || "").replace(/^data:[^,]+,/, "").replace(/\s/g, "");
        if (!kind || !ext || !encoded || !/^[A-Za-z0-9+/]*={0,2}$/.test(encoded)) return json({ error: "بيانات الصورة أو نوعها غير صالح." }, 400);
        const bytesLength = Math.floor(encoded.length * 3 / 4) - (encoded.endsWith("==") ? 2 : encoded.endsWith("=") ? 1 : 0);
        if (bytesLength < 1 || bytesLength > 4 * 1024 * 1024) return json({ error: "حجم الصورة يجب ألا يتجاوز 4 ميجابايت." }, 413);
        const binary = atob(encoded);
        const bytes = new Uint8Array(binary.length);
        for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
        const signatureOK = mimeType === "image/jpeg" ? bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff : mimeType === "image/png" ? bytes[0] === 0x89 && bytes[1] === 0x50 && bytes[2] === 0x4e && bytes[3] === 0x47 : bytes[0] === 0x52 && bytes[1] === 0x49 && bytes[2] === 0x46 && bytes[3] === 0x46 && String.fromCharCode(...bytes.slice(8, 12)) === "WEBP";
        if (!signatureOK) return json({ error: "محتوى الصورة لا يطابق نوع الملف." }, 415);

        const timestamp = Math.floor(Date.now() / 1000).toString();
        const folder = "chat-ai/users/" + uid + "/profile";
        const publicId = kind + "-" + Date.now() + "-" + crypto.randomUUID().replace(/-/g, "").slice(0, 8);
        const signingText = "folder=" + folder + "&public_id=" + publicId + "&timestamp=" + timestamp + env.CLOUDINARY_API_SECRET;
        const digest = await crypto.subtle.digest("SHA-1", new TextEncoder().encode(signingText));
        const signature = Array.from(new Uint8Array(digest), byte => byte.toString(16).padStart(2, "0")).join("");
        const form = new FormData();
        form.append("file", new Blob([bytes], { type: mimeType }), publicId + "." + ext);
        form.append("api_key", env.CLOUDINARY_API_KEY);
        form.append("timestamp", timestamp);
        form.append("folder", folder);
        form.append("public_id", publicId);
        form.append("signature", signature);
        const cloudinaryResponse = await fetch("https://api.cloudinary.com/v1_1/" + encodeURIComponent(env.CLOUDINARY_CLOUD_NAME) + "/image/upload", {
          method: "POST", body: form
        });
        const uploaded = await cloudinaryResponse.json().catch(() => ({}));
        if (!cloudinaryResponse.ok || !uploaded.secure_url) {
          return json({ error: uploaded.error?.message || "تعذر رفع الصورة إلى Cloudinary." }, 502);
        }
        return json({ success: true, url: uploaded.secure_url, path: uploaded.public_id });
      }
      if (!env.GEMINI_API_KEY) return json({ error: "GEMINI_API_KEY is not configured in Worker Secrets" }, 503);

      if (action === "generate_image" || action === "edit_image") {
        if (action === "edit_image" && !files.some(file => String(file.mimeType || file.mime_type || "").toLowerCase().startsWith("image/"))) {
          return json({ error: "أرفق صورة أولاً حتى أتمكن من تعديلها." }, 400);
        }
        if (!message) return json({ error: "اكتب وصف الصورة أولاً." }, 400);
        const model = env.GEMINI_IMAGE_MODEL || IMAGE_MODEL_DEFAULT;
        const imageParts = [{ text: "Generate or edit an image based on the user's description. If an input image is attached, use it as the source image and apply the requested edits. Return the generated image." + "\n\n" + message }];
        let imageBytes = 0;
        for (const file of files) {
          const mimeType = String(file.mimeType || file.mime_type || "").toLowerCase();
          const data = String(file.data || "").replace(/^data:[^,]+,/, "").replace(/\s/g, "");
          if (!mimeType.startsWith("image/") || !["image/png", "image/jpeg", "image/webp"].includes(mimeType)) {
            return json({ error: "تعديل الصور يقبل حالياً PNG أو JPEG أو WEBP فقط." }, 415);
          }
          if (!data || !/^[A-Za-z0-9+/]*={0,2}$/.test(data)) return json({ error: "بيانات الصورة غير صالحة." }, 400);
          imageBytes += Math.floor(data.length * 3 / 4);
          if (imageBytes > MAX_INLINE_BYTES) return json({ error: "حجم الصور يتجاوز 18 MiB." }, 413);
          imageParts.push({ inlineData: { mimeType, data } });
        }
        const result = await callGemini(env.GEMINI_API_KEY, model, {
          contents: [{ role: "user", parts: imageParts }],
          generationConfig: { responseModalities: ["IMAGE", "TEXT"] }
        });
        if (!result.ok) return json({ error: result.error }, result.status);
        const parts = result.data.candidates?.[0]?.content?.parts || [];
        const images = parts.filter(p => p.inlineData?.data).map(p => ({
          mimeType: p.inlineData.mimeType || "image/png",
          data: p.inlineData.data
        }));
        const text = parts.map(p => p.text || "").filter(Boolean).join("\n");
        if (!images.length) return json({ error: text || "لم يرجع نموذج الصور صورة. تحقق من تفعيل النموذج في مشروع Gemini." }, 502);
        return json({ answer: text || "تم إنشاء الصورة.", images, model });
      }

      if (action !== "chat" && action !== "analyze_media") return json({ error: "Unsupported action" }, 400);
      if (!message && !files.length) return json({ error: "Empty message" }, 400);
      if (files.length > 5) return json({ error: "يمكن إرفاق 5 ملفات كحد أقصى." }, 400);

      const mediaParts = [];
      let totalBytes = 0;
      for (const file of files) {
        const mimeType = String(file.mimeType || file.mime_type || "").toLowerCase();
        const data = String(file.data || "").replace(/^data:[^,]+,/, "").replace(/\s/g, "");
        if (!ALLOWED_MIME.has(mimeType)) return json({ error: "نوع الملف غير مدعوم: " + mimeType }, 415);
        if (!data || !/^[A-Za-z0-9+/]*={0,2}$/.test(data)) return json({ error: "بيانات الملف غير صالحة." }, 400);
        const bytes = Math.floor(data.length * 3 / 4);
        totalBytes += bytes;
        if (totalBytes > MAX_INLINE_BYTES) return json({ error: "حجم المرفقات يتجاوز 18 MiB. قلّل حجم الملفات وحاول مجدداً." }, 413);
        mediaParts.push({ inlineData: { mimeType, data } });
      }

      const history = Array.isArray(body.history) ? body.history : [];
      const system = String(body.system || "أنت Chat AI، مساعد عربي ذكي ودقيق. أجب بوضوح، ولا تختلق معلومات أو مصادر. عند تحليل الملفات، استند إلى محتواها واذكر حدود ما تمكنت من قراءته.");
      const contents = history.slice(-12).map(item => ({
        role: item.role === "model" || item.role === "assistant" ? "model" : "user",
        parts: [{ text: String(item.text || item.content || "") }]
      })).filter(item => item.parts[0].text.trim());

      const userParts = [];
      if (message) userParts.push({ text: message });
      userParts.push(...mediaParts);
      contents.push({ role: "user", parts: userParts });

      const model = env.GEMINI_MODEL || CHAT_MODEL_DEFAULT;
      const result = await callGemini(env.GEMINI_API_KEY, model, {
        systemInstruction: { parts: [{ text: system }] },
        contents,
        generationConfig: { temperature: 0.7, maxOutputTokens: 8192 }
      });
      if (!result.ok) return json({ error: result.error }, result.status);

      const parts = result.data.candidates?.[0]?.content?.parts || [];
      const answer = parts.map(part => part.text || "").filter(Boolean).join("\n").trim();
      const images = parts.filter(part => part.inlineData?.data).map(part => ({
        mimeType: part.inlineData.mimeType || "image/png",
        data: part.inlineData.data
      }));
      if (!answer && !images.length) return json({ error: "No answer returned" }, 502);
      return json({ answer, images, sources: [], model });
    } catch (error) {
      return json({ error: "Server error: " + String(error?.message || error).slice(0, 300) }, 500);
    }
  }
};

async function callGemini(apiKey, model, payload) {
  const response = await fetch(
    "https://generativelanguage.googleapis.com/v1beta/models/" + encodeURIComponent(model) + ":generateContent",
    {
      method: "POST",
      headers: { "Content-Type": "application/json", "x-goog-api-key": apiKey },
      body: JSON.stringify(payload)
    }
  );
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    const message = data.error?.message || "Gemini request failed";
    return { ok: false, status: response.status, error: message.slice(0, 500) };
  }
  return { ok: true, data };
}
