/**
 * MSH Command Center — Hardened Cloudflare Worker Storage Gateway for Backblaze B2
 *
 * Security & Least-Privilege Guarantees:
 * - Zero Backblaze credentials in Android APK, Git, responses, or logs.
 * - Reads B2_KEY_ID, B2_APPLICATION_KEY, B2_BUCKET_ID, B2_BUCKET_NAME exclusively from Worker Secrets/Vars.
 * - Uses Backblaze B2 Native API v2 (`b2_authorize_account`, `b2_get_upload_url`, `b2_upload_file`,
 *   `b2_list_file_names`, `b2_download_file_by_name`) — NO delete endpoints implemented.
 * - Enforces least-privilege bucket-scoped Application Key:
 *   * Strictly rejects Master Application Keys (no bucketId lock or admin capabilities).
 *   * Strictly enforces allowed.bucketId === B2_BUCKET_ID and bucketName === B2_BUCKET_NAME.
 *   * Strictly verifies required minimal capabilities: writeFiles, readFiles, listFiles.
 *   * Rejects dangerous account/key/bucket-admin capabilities (writeKeys, deleteKeys, writeBuckets,
 *     deleteBuckets, bypassGovernance, writeBucketRetentions, writeBucketEncryption).
 * - Verifies Firebase Auth ID Tokens (RS256 JWT via Google JWKS) on every upload, exists, private download,
 *   and OWNER diagnostic health-b2 check.
 * - Keeps bucket msh-command-center-vault-2026 completely PRIVATE while exposing a dedicated pinned
 *   zero-login APK download route (GET /download/latest-apk).
 */

const B2_AUTHORIZE_URL = "https://api.backblazeb2.com/b2api/v2/b2_authorize_account";
const GOOGLE_JWKS_URL =
  "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";

const REQUIRED_B2_CAPABILITIES = ["writeFiles", "readFiles", "listFiles"];

const FORBIDDEN_ADMIN_CAPABILITIES = new Set([
  "writeKeys",
  "deleteKeys",
  "writeBuckets",
  "deleteBuckets",
  "bypassGovernance",
  "writeBucketRetentions",
  "writeBucketEncryption"
]);

const ALLOWED_UPLOAD_FOLDERS = new Set([
  "complaints",
  "membership_docs",
  "news_submissions",
  "news_images",
  "releases"
]);

const OWNER_ONLY_UPLOAD_FOLDERS = new Set(["news_images", "releases"]);
const OWNER_ONLY_READ_FOLDERS = new Set([
  "complaints",
  "membership_docs",
  "news_submissions",
  "releases"
]);

const ALLOWED_IMAGE_MIMES = new Set([
  "image/jpeg",
  "image/jpg",
  "image/png",
  "image/webp"
]);

const ALLOWED_ATTACHMENT_MIMES = new Set([
  ...ALLOWED_IMAGE_MIMES,
  "application/pdf",
  "application/msword",
  "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
]);

const ALLOWED_APK_MIMES = new Set([
  "application/vnd.android.package-archive",
  "application/octet-stream"
]);

const DEFAULT_MAX_IMAGE_BYTES = 5 * 1024 * 1024;
const DEFAULT_MAX_ATTACHMENT_BYTES = 8 * 1024 * 1024;
const DEFAULT_MAX_APK_BYTES = 100 * 1024 * 1024;

let cachedJwks = null;
let cachedJwksExpiresAt = 0;

function jsonResponse(body, status = 200, extraHeaders = {}) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store",
      "X-Content-Type-Options": "nosniff",
      "Referrer-Policy": "no-referrer",
      ...extraHeaders
    }
  });
}

function cleanEnvValue(value) {
  return typeof value === "string" ? value.trim() : "";
}

function getMissingConfigKeys(env) {
  const missing = [];
  if (!cleanEnvValue(env?.B2_KEY_ID)) missing.push("B2_KEY_ID");
  if (!cleanEnvValue(env?.B2_APPLICATION_KEY)) missing.push("B2_APPLICATION_KEY");
  if (!cleanEnvValue(env?.B2_BUCKET_ID)) missing.push("B2_BUCKET_ID");
  if (!cleanEnvValue(env?.B2_BUCKET_NAME)) missing.push("B2_BUCKET_NAME");
  if (!cleanEnvValue(env?.FIREBASE_PROJECT_ID)) missing.push("FIREBASE_PROJECT_ID");
  if (!cleanEnvValue(env?.OWNER_UID)) missing.push("OWNER_UID");
  return missing;
}

function isServiceConfigured(env) {
  return getMissingConfigKeys(env).length === 0;
}

function parseAllowedOrigins(env) {
  return cleanEnvValue(env?.ALLOWED_WEB_ORIGINS)
    .split(",")
    .map((o) => o.trim())
    .filter((o) => o.startsWith("https://") || o.startsWith("http://localhost"));
}

function buildCorsHeaders(request, env, isPublicUnauthenticated = false) {
  const origin = request.headers.get("Origin");
  if (!origin) return {};
  const allowed = parseAllowedOrigins(env);
  if (!allowed.includes(origin)) return {};
  if (isPublicUnauthenticated) {
    return {
      "Access-Control-Allow-Origin": origin,
      "Access-Control-Allow-Methods": "GET, HEAD, OPTIONS",
      Vary: "Origin"
    };
  }
  return {
    "Access-Control-Allow-Origin": origin,
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
    "Access-Control-Allow-Headers":
      "Authorization, Content-Type, X-File-Folder, X-Entity-Id, X-File-Name",
    "Access-Control-Max-Age": "600",
    Vary: "Origin"
  };
}

function base64UrlToUint8Array(base64Url) {
  const padded =
    base64Url.replace(/-/g, "+").replace(/_/g, "/") +
    "=".repeat((4 - (base64Url.length % 4)) % 4);
  const binary = atob(padded);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

function toBase64(str) {
  const bytes = new TextEncoder().encode(str);
  let binary = "";
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary);
}

async function sha1Hex(arrayBuffer) {
  const digest = await crypto.subtle.digest("SHA-1", arrayBuffer);
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function validateObjectKey(rawKey) {
  if (typeof rawKey !== "string") return null;
  const key = rawKey.trim();
  if (!key || key.length > 220) return null;
  if (key.startsWith("/") || key.includes("\\") || key.includes("..") || key.includes("//")) {
    return null;
  }
  if (/[\x00-\x1f\x7f%]/.test(key)) return null;
  if (!/^[a-z0-9_]+\/[A-Za-z0-9._\/-]{1,200}$/.test(key)) return null;
  const folder = key.split("/")[0];
  if (!ALLOWED_UPLOAD_FOLDERS.has(folder)) return null;
  return { key, folder };
}

function sanitizeFileSegment(raw, maxLen = 80) {
  const cleaned = String(raw || "")
    .trim()
    .replace(/[^A-Za-z0-9._-]/g, "_")
    .replace(/\.{2,}/g, "_")
    .replace(/^\.+/, "")
    .slice(0, maxLen);
  return cleaned || `file_${Date.now()}`;
}

function encodeB2Path(objectKey) {
  return objectKey
    .split("/")
    .map((segment) => encodeURIComponent(segment))
    .join("/");
}

async function fetchGoogleJwks(fetchImpl) {
  const now = Date.now();
  if (cachedJwks && now < cachedJwksExpiresAt) {
    return cachedJwks;
  }
  const resp = await fetchImpl(GOOGLE_JWKS_URL, { method: "GET" });
  if (!resp.ok) {
    throw new Error("JWKS_FETCH_FAILED");
  }
  const data = await resp.json();
  if (!Array.isArray(data?.keys)) {
    throw new Error("JWKS_INVALID");
  }
  cachedJwks = data.keys;
  cachedJwksExpiresAt = now + 5 * 60 * 1000;
  return cachedJwks;
}

export async function verifyFirebaseIdToken(token, env, options = {}) {
  if (typeof options.verifyTokenImpl === "function") {
    return options.verifyTokenImpl(token, env);
  }
  if (!token || typeof token !== "string") return null;
  const parts = token.split(".");
  if (parts.length !== 3) return null;

  let header;
  let payload;
  try {
    header = JSON.parse(new TextDecoder().decode(base64UrlToUint8Array(parts[0])));
    payload = JSON.parse(new TextDecoder().decode(base64UrlToUint8Array(parts[1])));
  } catch {
    return null;
  }

  if (header?.alg !== "RS256" || !header?.kid) return null;

  const projectId = cleanEnvValue(env.FIREBASE_PROJECT_ID);
  const nowSec = Math.floor(Date.now() / 1000);
  if (!projectId) return null;
  if (payload.aud !== projectId) return null;
  if (payload.iss !== `https://securetoken.google.com/${projectId}`) return null;
  if (typeof payload.sub !== "string" || payload.sub.length === 0 || payload.sub.length > 128) {
    return null;
  }
  if (typeof payload.exp !== "number" || payload.exp <= nowSec) return null;
  if (typeof payload.iat !== "number" || payload.iat > nowSec + 300) return null;

  const fetchImpl = options.fetchImpl || fetch;
  let keys;
  try {
    keys = await fetchGoogleJwks(fetchImpl);
  } catch {
    return null;
  }
  const jwk = keys.find((k) => k.kid === header.kid);
  if (!jwk) return null;

  try {
    const cryptoKey = await crypto.subtle.importKey(
      "jwk",
      jwk,
      { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
      false,
      ["verify"]
    );
    const data = new TextEncoder().encode(`${parts[0]}.${parts[1]}`);
    const signature = base64UrlToUint8Array(parts[2]);
    const valid = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", cryptoKey, signature, data);
    if (!valid) return null;
  } catch {
    return null;
  }

  return {
    uid: payload.sub,
    email: typeof payload.email === "string" ? payload.email : "",
    emailVerified: payload.email_verified === true
  };
}

function isOwnerPrincipal(principal, env) {
  if (!principal || !principal.uid) return false;
  const expectedUid = cleanEnvValue(env?.OWNER_UID);
  if (!expectedUid || principal.uid !== expectedUid) return false;
  const expectedEmail = cleanEnvValue(env?.OWNER_EMAIL).toLowerCase();
  if (expectedEmail) {
    return principal.emailVerified === true && principal.email.toLowerCase() === expectedEmail;
  }
  return true;
}

/**
 * Authorizes against Backblaze B2 Native API v2 using Basic base64(B2_KEY_ID:B2_APPLICATION_KEY).
 * Enforces least-privilege bucket-scoped Application Key and refuses Master Keys or broad admin scopes.
 */
async function authorizeB2(env, fetchImpl) {
  const keyId = cleanEnvValue(env.B2_KEY_ID);
  const appKey = cleanEnvValue(env.B2_APPLICATION_KEY);
  const expectedBucketId = cleanEnvValue(env.B2_BUCKET_ID);
  const expectedBucketName = cleanEnvValue(env.B2_BUCKET_NAME);

  const basic = toBase64(`${keyId}:${appKey}`);
  const resp = await fetchImpl(B2_AUTHORIZE_URL, {
    method: "GET",
    headers: {
      Authorization: `Basic ${basic}`
    }
  });

  if (!resp.ok) {
    const err = new Error("B2_AUTH_FAILED");
    err.httpStatus = 502;
    err.code = resp.status === 401 ? "b2_bad_auth_token" : "b2_upstream_unavailable";
    throw err;
  }

  const data = await resp.json();
  const allowed = data?.allowed || {};
  const capabilities = Array.isArray(allowed.capabilities) ? allowed.capabilities : [];

  // Guardrail 1: Reject unscoped Master Application Key (bucketId must be pinned to the single target bucket)
  if (!allowed.bucketId) {
    const err = new Error("B2_MASTER_KEY_FORBIDDEN");
    err.httpStatus = 503;
    err.code = "b2_master_key_forbidden";
    throw err;
  }

  // Guardrail 2: Reject over-privileged account/key/bucket-management capabilities
  const forbiddenFound = capabilities.filter((cap) => FORBIDDEN_ADMIN_CAPABILITIES.has(cap));
  if (forbiddenFound.length > 0) {
    const err = new Error("B2_OVERPRIVILEGED_KEY");
    err.httpStatus = 503;
    err.code = "b2_overprivileged_key_rejected";
    throw err;
  }

  // Guardrail 3: Enforce strict bucket ID & bucket name match
  if (allowed.bucketId !== expectedBucketId) {
    const err = new Error("B2_BUCKET_SCOPE_MISMATCH");
    err.httpStatus = 503;
    err.code = "b2_bucket_scope_mismatch";
    throw err;
  }
  if (allowed.bucketName && allowed.bucketName !== expectedBucketName) {
    const err = new Error("B2_BUCKET_NAME_MISMATCH");
    err.httpStatus = 503;
    err.code = "b2_bucket_scope_mismatch";
    throw err;
  }

  // Guardrail 4: Verify minimal required capabilities exist
  const missingCaps = REQUIRED_B2_CAPABILITIES.filter((reqCap) => !capabilities.includes(reqCap));
  if (missingCaps.length > 0) {
    const err = new Error("B2_MISSING_CAPABILITIES");
    err.httpStatus = 503;
    err.code = "b2_missing_required_capabilities";
    throw err;
  }

  if (!data?.apiUrl || !data?.downloadUrl || !data?.authorizationToken) {
    const err = new Error("B2_MALFORMED_AUTH");
    err.httpStatus = 502;
    err.code = "b2_upstream_invalid";
    throw err;
  }

  return {
    apiUrl: data.apiUrl,
    downloadUrl: data.downloadUrl,
    authorizationToken: data.authorizationToken,
    capabilities,
    hasDeleteCapability: capabilities.includes("deleteFiles")
  };
}

async function handleHealth(request, env, corsHeaders) {
  const missing = getMissingConfigKeys(env);
  const configured = missing.length === 0;
  return jsonResponse(
    {
      service: "msh-storage-gateway",
      status: configured ? "ready" : "not_configured",
      configured,
      bucketName: cleanEnvValue(env?.B2_BUCKET_NAME) || "msh-command-center-vault-2026",
      publicApkRoute: "/download/latest-apk",
      missingVarCount: missing.length
    },
    configured ? 200 : 503,
    corsHeaders
  );
}

async function handleOwnerB2Health(request, env, principal, corsHeaders, fetchImpl) {
  if (!isOwnerPrincipal(principal, env)) {
    return jsonResponse(
      { error: "forbidden_owner_only", message: "فحص الاتصال المباشر بـ Backblaze مقصور على المالك OWNER." },
      403,
      corsHeaders
    );
  }
  const b2Auth = await authorizeB2(env, fetchImpl);
  return jsonResponse(
    {
      ok: true,
      b2Authorized: true,
      bucketScoped: true,
      bucketName: cleanEnvValue(env.B2_BUCKET_NAME),
      requiredCapabilitiesVerified: REQUIRED_B2_CAPABILITIES,
      deleteCapabilityWarning: b2Auth.hasDeleteCapability
    },
    200,
    corsHeaders
  );
}

async function handleUpload(request, env, principal, corsHeaders, fetchImpl) {
  const folder = cleanEnvValue(request.headers.get("X-File-Folder")).toLowerCase();
  if (!ALLOWED_UPLOAD_FOLDERS.has(folder)) {
    return jsonResponse(
      { error: "invalid_folder", message: "المجلد المطلوب غير مسموح به." },
      400,
      corsHeaders
    );
  }

  if (OWNER_ONLY_UPLOAD_FOLDERS.has(folder) && !isOwnerPrincipal(principal, env)) {
    return jsonResponse(
      { error: "forbidden_owner_only", message: "هذا المسار مقصور على المالك OWNER فقط." },
      403,
      corsHeaders
    );
  }

  const contentType = String(request.headers.get("Content-Type") || "")
    .split(";")[0]
    .trim()
    .toLowerCase();

  let allowedMimes = ALLOWED_ATTACHMENT_MIMES;
  let maxBytes = Number(env.MAX_ATTACHMENT_BYTES || DEFAULT_MAX_ATTACHMENT_BYTES);

  if (folder === "news_images" || folder === "news_submissions") {
    allowedMimes = ALLOWED_IMAGE_MIMES;
    maxBytes = Number(env.MAX_IMAGE_BYTES || DEFAULT_MAX_IMAGE_BYTES);
  } else if (folder === "releases") {
    allowedMimes = ALLOWED_APK_MIMES;
    maxBytes = Number(env.MAX_APK_BYTES || DEFAULT_MAX_APK_BYTES);
  }

  if (!allowedMimes.has(contentType)) {
    return jsonResponse(
      { error: "unsupported_media_type", message: "نوع الملف غير مسموح به لهذا المسار." },
      415,
      corsHeaders
    );
  }

  const bodyBytes = await request.arrayBuffer();
  if (!bodyBytes || bodyBytes.byteLength === 0) {
    return jsonResponse(
      { error: "empty_payload", message: "لا يمكن رفع ملف فارغ." },
      400,
      corsHeaders
    );
  }
  if (bodyBytes.byteLength > maxBytes) {
    return jsonResponse(
      { error: "payload_too_large", message: "حجم الملف يتجاوز الحد الأقصى المسموح به." },
      413,
      corsHeaders
    );
  }

  let objectKey;
  if (folder === "releases") {
    objectKey = cleanEnvValue(env.APK_PUBLIC_OBJECT_KEY) || "releases/msh-command-center-latest.apk";
  } else {
    const entityId = sanitizeFileSegment(request.headers.get("X-Entity-Id") || principal.uid, 48);
    const rawName = sanitizeFileSegment(request.headers.get("X-File-Name") || "attachment.bin", 72);
    objectKey = `${folder}/${entityId}/${Date.now()}_${rawName}`;
  }

  const validated = validateObjectKey(objectKey);
  if (!validated) {
    return jsonResponse(
      { error: "invalid_object_key", message: "مسار الملف الناتج غير صالح." },
      400,
      corsHeaders
    );
  }

  const b2Auth = await authorizeB2(env, fetchImpl);
  const sha1 = await sha1Hex(bodyBytes);

  // Single safe retry if B2 upload URL returns transient 401/503 per Backblaze B2 upload spec
  let uploaded = null;
  for (let attempt = 0; attempt < 2; attempt++) {
    const uploadUrlResp = await fetchImpl(`${b2Auth.apiUrl}/b2api/v2/b2_get_upload_url`, {
      method: "POST",
      headers: {
        Authorization: b2Auth.authorizationToken,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({ bucketId: cleanEnvValue(env.B2_BUCKET_ID) })
    });
    if (!uploadUrlResp.ok) {
      return jsonResponse(
        { error: "b2_upload_init_failed", message: "تعذر تهيئة رابط الرفع الآمن." },
        502,
        corsHeaders
      );
    }
    const uploadUrlData = await uploadUrlResp.json();

    const uploadResp = await fetchImpl(uploadUrlData.uploadUrl, {
      method: "POST",
      headers: {
        Authorization: uploadUrlData.authorizationToken,
        "X-Bz-File-Name": encodeB2Path(validated.key),
        "Content-Type": contentType,
        "Content-Length": String(bodyBytes.byteLength),
        "X-Bz-Content-Sha1": sha1
      },
      body: bodyBytes
    });

    if (uploadResp.ok) {
      uploaded = await uploadResp.json();
      break;
    }
    if (attempt === 0 && (uploadResp.status === 401 || uploadResp.status === 503)) {
      continue;
    }
    return jsonResponse(
      { error: "b2_upload_failed", message: "تعذر إتمام رفع الملف إلى المخزن السحابي." },
      502,
      corsHeaders
    );
  }

  const origin = new URL(request.url).origin;
  const downloadPath =
    folder === "releases"
      ? `${origin}/download/latest-apk`
      : `${origin}/v1/files/download?key=${encodeURIComponent(validated.key)}`;

  return jsonResponse(
    {
      ok: true,
      objectKey: validated.key,
      fileId: uploaded?.fileId || "",
      sizeBytes: bodyBytes.byteLength,
      contentType,
      sha1,
      downloadUrl: downloadPath
    },
    201,
    corsHeaders
  );
}

async function handleExists(request, env, principal, corsHeaders, fetchImpl) {
  const url = new URL(request.url);
  const validated = validateObjectKey(url.searchParams.get("key") || "");
  if (!validated) {
    return jsonResponse(
      { error: "invalid_key", message: "مسار الملف غير صالح أو مرفوض أمنياً." },
      400,
      corsHeaders
    );
  }
  if (OWNER_ONLY_READ_FOLDERS.has(validated.folder) && !isOwnerPrincipal(principal, env)) {
    return jsonResponse(
      { error: "forbidden_private_file", message: "غير مصرح بالوصول إلى هذا الملف الخاص." },
      403,
      corsHeaders
    );
  }

  const b2Auth = await authorizeB2(env, fetchImpl);
  const listResp = await fetchImpl(`${b2Auth.apiUrl}/b2api/v2/b2_list_file_names`, {
    method: "POST",
    headers: {
      Authorization: b2Auth.authorizationToken,
      "Content-Type": "application/json"
    },
    body: JSON.stringify({
      bucketId: cleanEnvValue(env.B2_BUCKET_ID),
      prefix: validated.key,
      maxFileCount: 5
    })
  });
  if (!listResp.ok) {
    return jsonResponse(
      { error: "b2_list_failed", message: "تعذر التحقق من وجود الملف." },
      502,
      corsHeaders
    );
  }
  const listData = await listResp.json();
  const match = Array.isArray(listData.files)
    ? listData.files.find((f) => f.fileName === validated.key)
    : null;

  return jsonResponse(
    {
      exists: Boolean(match),
      objectKey: validated.key,
      sizeBytes: match?.contentLength ?? 0,
      contentType: match?.contentType ?? ""
    },
    200,
    corsHeaders
  );
}

async function handleDownload(request, env, principal, corsHeaders, fetchImpl) {
  const url = new URL(request.url);
  const validated = validateObjectKey(url.searchParams.get("key") || "");
  if (!validated) {
    return jsonResponse(
      { error: "invalid_key", message: "مسار الملف غير صالح أو مرفوض أمنياً." },
      400,
      corsHeaders
    );
  }

  if (OWNER_ONLY_READ_FOLDERS.has(validated.folder) && !isOwnerPrincipal(principal, env)) {
    return jsonResponse(
      { error: "forbidden_private_file", message: "غير مصرح بتنزيل الملفات الخاصة." },
      403,
      corsHeaders
    );
  }

  const b2Auth = await authorizeB2(env, fetchImpl);
  const bucketName = encodeURIComponent(cleanEnvValue(env.B2_BUCKET_NAME));
  const fileResp = await fetchImpl(
    `${b2Auth.downloadUrl}/file/${bucketName}/${encodeB2Path(validated.key)}`,
    {
      method: "GET",
      headers: {
        Authorization: b2Auth.authorizationToken
      }
    }
  );

  if (fileResp.status === 404) {
    return jsonResponse({ error: "not_found", message: "الملف غير موجود." }, 404, corsHeaders);
  }
  if (!fileResp.ok) {
    return jsonResponse(
      { error: "b2_download_failed", message: "تعذر تنزيل الملف من المخزن السحابي." },
      502,
      corsHeaders
    );
  }

  const contentType = fileResp.headers.get("Content-Type") || "application/octet-stream";
  const fileName = validated.key.split("/").pop() || "download";
  return new Response(fileResp.body, {
    status: 200,
    headers: {
      "Content-Type": contentType,
      "Content-Disposition": `inline; filename="${sanitizeFileSegment(fileName, 80)}"`,
      "Cache-Control": "private, no-store",
      "X-Content-Type-Options": "nosniff",
      ...corsHeaders
    }
  });
}

async function handlePublicLatestApk(request, env, corsHeaders, fetchImpl) {
  const pinnedKey =
    cleanEnvValue(env.APK_PUBLIC_OBJECT_KEY) || "releases/msh-command-center-latest.apk";
  const validated = validateObjectKey(pinnedKey);
  if (!validated || validated.folder !== "releases") {
    return jsonResponse(
      { error: "invalid_release_config", message: "إعداد مسار ملف APK غير صالح." },
      503,
      corsHeaders
    );
  }

  const b2Auth = await authorizeB2(env, fetchImpl);
  const bucketName = encodeURIComponent(cleanEnvValue(env.B2_BUCKET_NAME));
  const fileResp = await fetchImpl(
    `${b2Auth.downloadUrl}/file/${bucketName}/${encodeB2Path(validated.key)}`,
    {
      method: request.method === "HEAD" ? "HEAD" : "GET",
      headers: {
        Authorization: b2Auth.authorizationToken
      }
    }
  );

  if (fileResp.status === 404) {
    return jsonResponse(
      { error: "release_not_published", message: "لم يتم رفع نسخة الإصدار النهائي APK بعد." },
      404,
      corsHeaders
    );
  }
  if (!fileResp.ok) {
    return jsonResponse(
      { error: "release_download_unavailable", message: "تعذر تحميل ملف APK حالياً." },
      502,
      corsHeaders
    );
  }

  const headers = new Headers({
    "Content-Type": "application/vnd.android.package-archive",
    "Content-Disposition": 'attachment; filename="MSH-Command-Center.apk"',
    "Cache-Control": "public, max-age=300",
    "X-Content-Type-Options": "nosniff",
    ...corsHeaders
  });
  const contentLength = fileResp.headers.get("Content-Length");
  if (contentLength) headers.set("Content-Length", contentLength);

  return new Response(request.method === "HEAD" ? null : fileResp.body, {
    status: 200,
    headers
  });
}

export async function handleRequest(request, env, options = {}) {
  const fetchImpl = options.fetchImpl || fetch;
  const url = new URL(request.url);
  const path = url.pathname;
  const method = request.method.toUpperCase();
  const isPublicRoute = path === "/health" || path === "/download/latest-apk";
  const corsHeaders = buildCorsHeaders(request, env, isPublicRoute);

  if (method === "OPTIONS") {
    return new Response(null, { status: 204, headers: corsHeaders });
  }

  if (path === "/health" && (method === "GET" || method === "HEAD")) {
    return handleHealth(request, env, corsHeaders);
  }

  if (!isServiceConfigured(env)) {
    return jsonResponse(
      {
        error: "service_not_configured",
        message: "Service is not configured yet"
      },
      503,
      corsHeaders
    );
  }

  try {
    if (path === "/download/latest-apk" && (method === "GET" || method === "HEAD")) {
      return await handlePublicLatestApk(request, env, corsHeaders, fetchImpl);
    }

    if (
      path === "/v1/files/upload" ||
      path === "/v1/files/exists" ||
      path === "/v1/files/download" ||
      path === "/v1/files/health-b2"
    ) {
      const authHeader = request.headers.get("Authorization") || "";
      if (!authHeader.startsWith("Bearer ")) {
        return jsonResponse(
          { error: "unauthorized", message: "مطلوب رمز مصادقة صالح لتنفيذ هذه العملية." },
          401,
          corsHeaders
        );
      }
      const token = authHeader.slice(7).trim();
      const principal = await verifyFirebaseIdToken(token, env, options);
      if (!principal) {
        return jsonResponse(
          { error: "invalid_token", message: "رمز المصادقة غير صالح أو منتهي الصلاحية." },
          401,
          corsHeaders
        );
      }

      if (path === "/v1/files/health-b2" && method === "GET") {
        return await handleOwnerB2Health(request, env, principal, corsHeaders, fetchImpl);
      }
      if (path === "/v1/files/upload" && method === "POST") {
        return await handleUpload(request, env, principal, corsHeaders, fetchImpl);
      }
      if (path === "/v1/files/exists" && method === "GET") {
        return await handleExists(request, env, principal, corsHeaders, fetchImpl);
      }
      if (path === "/v1/files/download" && method === "GET") {
        return await handleDownload(request, env, principal, corsHeaders, fetchImpl);
      }
      return jsonResponse({ error: "method_not_allowed" }, 405, corsHeaders);
    }

    return jsonResponse({ error: "not_found" }, 404, corsHeaders);
  } catch (err) {
    const status = typeof err?.httpStatus === "number" ? err.httpStatus : 500;
    const code = typeof err?.code === "string" ? err.code : "gateway_internal_error";
    const safeMessages = {
      b2_bad_auth_token:
        "رفضت Backblaze B2 بيانات الاعتماد (401). تحقق من تطابق B2_KEY_ID وB2_APPLICATION_KEY دون مسافات زائدة وتأكد أن المفتاح غير ملغى.",
      b2_master_key_forbidden:
        "ممنوع استخدام Master Application Key. أنشئ Application Key مقيداً بالحاوية msh-command-center-vault-2026 فقط.",
      b2_overprivileged_key_rejected:
        "مفتاح Backblaze يحتوي على صلاحيات إدارية واسعة محظورة. استخدم Application Key مقيداً بالحاوية فقط.",
      b2_bucket_scope_mismatch:
        "معرف الحاوية B2_BUCKET_ID أو اسمها لا يطابق الحاوية المقيد بها مفتاح التطبيق.",
      b2_missing_required_capabilities:
        "مفتاح Backblaze يفتقد إحدى الصلاحيات الدنيا المطلوبة (writeFiles, readFiles, listFiles)."
    };
    return jsonResponse(
      {
        error: code,
        message: safeMessages[code] || "تعذر إتمام الطلب عبر بوابة التخزين الآمنة."
      },
      status,
      corsHeaders
    );
  }
}

export default {
  async fetch(request, env) {
    return handleRequest(request, env);
  }
};
