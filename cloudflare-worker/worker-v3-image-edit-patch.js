/*
 * PATCH FOR THE LIVE WORKER v3.0 PROVIDED IN CHAT
 * Keep handleGenerateImage()/FLUX untouched.
 *
 * 1) Add this function after handleGenerateImage().
 * 2) Add the route shown at the bottom inside fetch(), before the unknown-action response.
 * 3) Optional Worker variable: GEMINI_IMAGE_MODEL (default below).
 */

async function handleEditImage(body, env) {
  if (!env.GEMINI_API_KEY) {
    return jsonResponse({
      success: false,
      error: "مفتاح Gemini غير مضبوط في إعدادات Worker."
    }, 503);
  }

  const prompt = String(body.message || body.prompt || "").trim();
  if (!prompt) {
    return jsonResponse({
      success: false,
      error: "اكتب وصف التعديل المطلوب."
    }, 400);
  }
  if (prompt.length > 4000) {
    return jsonResponse({
      success: false,
      error: "وصف التعديل طويل جدًا. اختصره ثم حاول مجددًا."
    }, 400);
  }

  const files = Array.isArray(body.files) ? body.files : [];
  const imageFiles = files.filter(file => getFileMime(file).startsWith("image/"));

  if (!imageFiles.length) {
    return jsonResponse({
      success: false,
      error: "أرفق صورة PNG أو JPEG أو WEBP أولاً."
    }, 400);
  }
  if (imageFiles.length > 4) {
    return jsonResponse({
      success: false,
      error: "يمكن تعديل 4 صور كحد أقصى في الطلب الواحد."
    }, 400);
  }

  const parts = [{
    text:
      "Edit the attached source image according to the user's instructions. " +
      "Preserve the subject and important details unless asked to change them. " +
      "Return an edited image, not only a text description.\n\n" +
      "User instructions: " + prompt
  }];

  let totalBytes = 0;
  for (const file of imageFiles) {
    const part = fileToPart(file);
    const mime = part.inline_data.mime_type;
    if (!["image/png", "image/jpeg", "image/webp"].includes(mime)) {
      return jsonResponse({
        success: false,
        error: "تعديل الصور يدعم PNG وJPEG وWEBP فقط. حوّل HEIC أولاً."
      }, 415);
    }
    totalBytes += Math.floor(part.inline_data.data.length * 0.75);
    if (totalBytes > MAX_INLINE_BYTES) {
      return jsonResponse({
        success: false,
        error: "إجمالي حجم الصور يتجاوز 15 MiB."
      }, 413);
    }
    parts.push(part);
  }

  // Image generation models may reject maxOutputTokens; intentionally omit it.
  const model = String(env.GEMINI_IMAGE_MODEL || "gemini-3.1-flash-image");
  const url =
    "https://generativelanguage.googleapis.com/v1beta/models/" +
    encodeURIComponent(model) + ":generateContent";

  const response = await fetch(url, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "x-goog-api-key": env.GEMINI_API_KEY
    },
    body: JSON.stringify({
      contents: [{ role: "user", parts }],
      generationConfig: {
        responseModalities: ["IMAGE", "TEXT"]
      }
    })
  });

  const result = await response.json().catch(() => ({}));
  if (!response.ok) {
    const message = result.error?.message || "فشل نموذج تعديل الصور.";
    return jsonResponse({
      success: false,
      error: message,
      model
    }, response.status >= 400 && response.status < 600 ? response.status : 502);
  }

  const images = extractImages(result);
  const text = extractText(result);
  if (!images.length) {
    return jsonResponse({
      success: false,
      error: text || "لم يُرجع نموذج الصور صورة معدّلة. تحقق من تفعيل النموذج ومفتاح Gemini.",
      model
    }, 502);
  }

  return jsonResponse({
    success: true,
    text: text || "تم تعديل الصورة بنجاح.",
    images,
    model
  });
}

/*
 * Add this route in export default.fetch(), after parsing action
 * and before the final "unknown action" response:
 *
 * if (action === "edit_image") {
 *   return await handleEditImage(body, env);
 * }
 *
 * Do not change the existing generate_image/image route: it must continue
 * calling handleGenerateImage(body, env), which uses Cloudflare FLUX.
 */
