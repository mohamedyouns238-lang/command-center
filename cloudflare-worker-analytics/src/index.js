/**
 * MSH Command Center — Secure Visit Analytics Ingestion Gateway (Cloudflare Workers Free)
 *
 * Security Architecture:
 * 1. Zero direct client writes to Firestore; this Worker is the sole ingestion gateway.
 * 2. Strict source separation:
 *    - POST /v1/collect/android -> verifies Firebase App Check JWT (sub == FIREBASE_ANDROID_APP_ID)
 *      + server-signed X-Device-Token, then authenticates to Firestore as UID
 *      `cf_worker_android_ingestor` with custom claim `ingest_source = "ANDROID_APP"`.
 *    - POST /v1/collect/web -> verifies strict Origin + Sec-Fetch-Site + bot filter + optional
 *      Cloudflare Turnstile, then authenticates to Firestore as UID `cf_worker_web_ingestor`
 *      with custom claim `ingest_source = "PUBLIC_WEB"`.
 * 3. Server-side HMAC-SHA256 eventId derivation using secret daily key (`SERVER_MASTER_SECRET`
 *    + server `Africa/Cairo` date). Clients NEVER supply eventId, source, or cairoDate.
 * 4. Least-privilege Firebase Auth Custom Tokens minted via Web Crypto RS256 -> exchanged
 *    for standard Firebase ID Tokens -> subject to `firestore.rules` (NO IAM admin bypass).
 * 5. Multi-layer rate limiting: per-colo Cloudflare Cache API + optional free Workers KV
 *    (`RATE_LIMIT_KV`) + globally consistent Firestore `exists: false` uniqueness on `eventId`.
 *    NOTE: Cache API is per-datacenter and KV is eventually consistent; global daily
 *    uniqueness per verified actor/target is enforced by Firestore document creation semantics.
 * 6. Zero logging of secrets, tokens, or plaintext IP addresses.
 */

const APPROVED_APP_SCREENS = new Set([
  "PUBLIC_HOME",
  "ABOUT_US",
  "PUBLIC_NEWS",
  "PUBLIC_SERVICES",
  "PUBLIC_CONTACT",
  "NATIONAL_INITIATIVES",
  "CITIZEN_TOOLS",
  "DAILY_WISDOM",
  "PRIVACY_POLICY",
  "MEDIA_UNION_PORTAL",
  "RADIO_EGYPT_NOW",
]);

const APPROVED_OFFICIAL_ENTITIES = new Set([
  "entity_anfaakum",
  "entity_anti_corruption",
  "entity_future_leaders_2030",
  "entity_enn_network",
  "entity_egypt_without_cancer",
  "entity_egyptian_leaders_party",
  "entity_anti_harassment",
  "entity_together_for_change",
  "entity_lessa_eldonia_bkhair",
  "entity_radio_rnn",
  "entity_media_union",
  "entity_tawazon",
]);

const APPROVED_BIO_PROFILES = new Set(["counselor_hanafy_official"]);
const SAFE_ID_REGEX = /^[A-Za-z0-9_-]{1,120}$/;
const BOT_UA_REGEX = /(bot|crawler|spider|headless|curl|wget|python-requests|go-http-client|scrapy)/i;

const APP_CHECK_JWKS_URL = "https://firebaseappcheck.googleapis.com/v1/jwks";
const IDENTITY_TOOLKIT_AUD =
  "https://identitytoolkit.googleapis.com/google.identity.identitytoolkit.v1.IdentityToolkit";

// In-isolate caches (short-lived, non-secret public JWKS & 50-min Firebase ID tokens)
let cachedJwks = null;
let cachedJwksExpiresAt = 0;
const cachedIdTokens = new Map(); // uid -> { idToken, expiresAt }

const encoder = new TextEncoder();

export function base64UrlEncode(bytes) {
  let binary = "";
  const view = bytes instanceof Uint8Array ? bytes : new Uint8Array(bytes);
  for (let i = 0; i < view.length; i++) {
    binary += String.fromCharCode(view[i]);
  }
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

export function base64UrlDecode(str) {
  const padded = str.replace(/-/g, "+").replace(/_/g, "/") + "=".repeat((4 - (str.length % 4)) % 4);
  const binary = atob(padded);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

export function hexEncode(buffer) {
  const bytes = new Uint8Array(buffer);
  let out = "";
  for (let i = 0; i < bytes.length; i++) {
    out += bytes[i].toString(16).padStart(2, "0");
  }
  return out;
}

export function timingSafeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) {
    return false;
  }
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

export function getCairoDateString(nowDate = new Date()) {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Africa/Cairo",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).formatToParts(nowDate);
  const year = parts.find((p) => p.type === "year")?.value || "2026";
  const month = parts.find((p) => p.type === "month")?.value || "01";
  const day = parts.find((p) => p.type === "day")?.value || "01";
  return `${year}-${month}-${day}`;
}

export function validateTarget(targetType, targetId) {
  if (typeof targetType !== "string" || typeof targetId !== "string") {
    return { valid: false, reason: "INVALID_TYPES" };
  }
  const cleanType = targetType.trim();
  const cleanId = targetId.trim();
  if (!SAFE_ID_REGEX.test(cleanId)) {
    return { valid: false, reason: "INVALID_TARGET_ID_FORMAT" };
  }
  switch (cleanType) {
    case "APP_SCREEN":
      return APPROVED_APP_SCREENS.has(cleanId)
        ? { valid: true, targetType: cleanType, targetId: cleanId, targetKey: `${cleanType}__${cleanId}` }
        : { valid: false, reason: "UNAPPROVED_SCREEN" };
    case "OFFICIAL_ENTITY":
      return APPROVED_OFFICIAL_ENTITIES.has(cleanId)
        ? { valid: true, targetType: cleanType, targetId: cleanId, targetKey: `${cleanType}__${cleanId}` }
        : { valid: false, reason: "UNAPPROVED_ENTITY" };
    case "BIO_PROFILE":
      return APPROVED_BIO_PROFILES.has(cleanId)
        ? { valid: true, targetType: cleanType, targetId: cleanId, targetKey: `${cleanType}__${cleanId}` }
        : { valid: false, reason: "UNAPPROVED_BIO_PROFILE" };
    case "NEWS_POST":
      return { valid: true, targetType: cleanType, targetId: cleanId, targetKey: `${cleanType}__${cleanId}` };
    default:
      return { valid: false, reason: "UNSUPPORTED_TARGET_TYPE" };
  }
}

async function hmacSha256Raw(keyMaterial, message) {
  const keyBytes = typeof keyMaterial === "string" ? encoder.encode(keyMaterial) : keyMaterial;
  const cryptoKey = await crypto.subtle.importKey(
    "raw",
    keyBytes,
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"]
  );
  return crypto.subtle.sign("HMAC", cryptoKey, encoder.encode(message));
}

export async function computeDailyEventId({
  serverMasterSecret,
  cairoDate,
  source,
  targetType,
  targetId,
  verifiedActorId,
}) {
  if (!serverMasterSecret || serverMasterSecret.length < 16) {
    throw new Error("SERVER_MASTER_SECRET is not configured securely.");
  }
  const dailyKey = new Uint8Array(await hmacSha256Raw(serverMasterSecret, `daily-salt:${cairoDate}`));
  const payload = `${source}|${targetType}|${targetId}|${verifiedActorId}`;
  const digest = await hmacSha256Raw(dailyKey, payload);
  return hexEncode(digest);
}

export async function signDeviceToken(deviceUuid, deviceSigningSecret) {
  if (!deviceSigningSecret || deviceSigningSecret.length < 16) {
    throw new Error("DEVICE_SIGNING_SECRET is not configured securely.");
  }
  const sig = base64UrlEncode(await hmacSha256Raw(deviceSigningSecret, `device:${deviceUuid}`));
  return `${deviceUuid}.${sig}`;
}

export async function verifyDeviceToken(token, deviceSigningSecret) {
  if (typeof token !== "string" || !deviceSigningSecret) return null;
  const dotIdx = token.indexOf(".");
  if (dotIdx <= 8 || dotIdx !== token.lastIndexOf(".")) return null;
  const deviceUuid = token.slice(0, dotIdx);
  const providedSig = token.slice(dotIdx + 1);
  if (!/^[a-f0-9-]{16,64}$/i.test(deviceUuid)) return null;
  const expectedSig = base64UrlEncode(
    await hmacSha256Raw(deviceSigningSecret, `device:${deviceUuid}`)
  );
  return timingSafeEqual(providedSig, expectedSig) ? deviceUuid : null;
}

export function checkConfigurationStatus(env) {
  const missing = [];
  const required = [
    "FIREBASE_PROJECT_ID",
    "FIREBASE_PROJECT_NUMBER",
    "FIREBASE_DATABASE_ID",
    "FIREBASE_ANDROID_APP_ID",
    "FIREBASE_WEB_API_KEY",
    "FIREBASE_SA_CLIENT_EMAIL",
    "FIREBASE_SA_PRIVATE_KEY",
    "SERVER_MASTER_SECRET",
    "DEVICE_SIGNING_SECRET",
  ];
  for (const key of required) {
    if (!env || typeof env[key] !== "string" || env[key].trim().length === 0) {
      missing.push(key);
    }
  }
  return {
    configured: missing.length === 0,
    missingCount: missing.length,
    appCheckConfigured:
      Boolean(env?.FIREBASE_PROJECT_NUMBER?.trim()) &&
      Boolean(env?.FIREBASE_ANDROID_APP_ID?.trim()),
    kvRateLimitBound: Boolean(env?.RATE_LIMIT_KV),
  };
}

function parsePemPrivateKey(pem) {
  const normalized = pem
    .replace(/\\n/g, "\n")
    .replace(/-----BEGIN PRIVATE KEY-----/g, "")
    .replace(/-----END PRIVATE KEY-----/g, "")
    .replace(/\s+/g, "");
  const binary = atob(normalized);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes.buffer;
}

async function mintFirebaseCustomToken(env, uid, claims) {
  const nowSec = Math.floor(Date.now() / 1000);
  const header = { alg: "RS256", typ: "JWT" };
  const payload = {
    iss: env.FIREBASE_SA_CLIENT_EMAIL,
    sub: env.FIREBASE_SA_CLIENT_EMAIL,
    aud: IDENTITY_TOOLKIT_AUD,
    iat: nowSec,
    exp: nowSec + 3600,
    uid,
    claims,
  };
  const signingInput = `${base64UrlEncode(encoder.encode(JSON.stringify(header)))}.${base64UrlEncode(
    encoder.encode(JSON.stringify(payload))
  )}`;
  const privateKey = await crypto.subtle.importKey(
    "pkcs8",
    parsePemPrivateKey(env.FIREBASE_SA_PRIVATE_KEY),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const signature = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    privateKey,
    encoder.encode(signingInput)
  );
  return `${signingInput}.${base64UrlEncode(signature)}`;
}

async function getIngestorIdToken(env, uid, ingestSource, fetchImpl = fetch) {
  const cached = cachedIdTokens.get(uid);
  if (cached && cached.expiresAt > Date.now() + 60_000) {
    return cached.idToken;
  }
  const customToken = await mintFirebaseCustomToken(env, uid, { ingest_source: ingestSource });
  const resp = await fetchImpl(
    `https://identitytoolkit.googleapis.com/v1/accounts:signInWithCustomToken?key=${encodeURIComponent(
      env.FIREBASE_WEB_API_KEY
    )}`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ token: customToken, returnSecureToken: true }),
    }
  );
  if (!resp.ok) {
    throw new Error(`AUTH_TOKEN_EXCHANGE_FAILED_${resp.status}`);
  }
  const data = await resp.json();
  const ttlMs = Math.min(Number(data.expiresIn || 3600), 3000) * 1000;
  cachedIdTokens.set(uid, { idToken: data.idToken, expiresAt: Date.now() + ttlMs });
  return data.idToken;
}

export async function verifyAppCheckJwt(token, env, fetchImpl = fetch, nowEpochSec = Math.floor(Date.now() / 1000)) {
  if (typeof token !== "string" || token.split(".").length !== 3) {
    return { ok: false, reason: "MALFORMED_APP_CHECK_TOKEN" };
  }
  const [headerB64, payloadB64, sigB64] = token.split(".");
  let header;
  let payload;
  try {
    header = JSON.parse(new TextDecoder().decode(base64UrlDecode(headerB64)));
    payload = JSON.parse(new TextDecoder().decode(base64UrlDecode(payloadB64)));
  } catch {
    return { ok: false, reason: "INVALID_JWT_ENCODING" };
  }

  if (header.alg !== "RS256" || !header.kid) {
    return { ok: false, reason: "UNSUPPORTED_JWT_ALG" };
  }

  const expectedIss = `https://firebaseappcheck.googleapis.com/${env.FIREBASE_PROJECT_NUMBER}`;
  const expectedAud = `projects/${env.FIREBASE_PROJECT_NUMBER}`;
  const audList = Array.isArray(payload.aud) ? payload.aud : [payload.aud];

  if (payload.iss !== expectedIss) {
    return { ok: false, reason: "ISSUER_MISMATCH" };
  }
  if (!audList.includes(expectedAud)) {
    return { ok: false, reason: "AUDIENCE_MISMATCH" };
  }
  if (payload.sub !== env.FIREBASE_ANDROID_APP_ID) {
    return { ok: false, reason: "APP_ID_MISMATCH" };
  }
  if (typeof payload.exp !== "number" || payload.exp <= nowEpochSec) {
    return { ok: false, reason: "APP_CHECK_EXPIRED" };
  }

  // Fetch and cache Google's public App Check JWKS
  if (!cachedJwks || cachedJwksExpiresAt <= Date.now()) {
    const jwksResp = await fetchImpl(APP_CHECK_JWKS_URL);
    if (!jwksResp.ok) {
      return { ok: false, reason: "JWKS_FETCH_FAILED" };
    }
    const jwksBody = await jwksResp.json();
    cachedJwks = jwksBody.keys || [];
    cachedJwksExpiresAt = Date.now() + 6 * 60 * 60 * 1000;
  }

  const jwk = cachedJwks.find((k) => k.kid === header.kid);
  if (!jwk) {
    return { ok: false, reason: "JWKS_KEY_NOT_FOUND" };
  }

  const publicKey = await crypto.subtle.importKey(
    "jwk",
    jwk,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["verify"]
  );
  const verified = await crypto.subtle.verify(
    "RSASSA-PKCS1-v1_5",
    publicKey,
    base64UrlDecode(sigB64),
    encoder.encode(`${headerB64}.${payloadB64}`)
  );
  return verified ? { ok: true, appId: payload.sub } : { ok: false, reason: "INVALID_SIGNATURE" };
}

export function buildFirestoreCreateCommitBody({
  projectId,
  databaseId,
  eventId,
  targetType,
  targetId,
  targetKey,
  source,
  cairoDate,
}) {
  const docName = `projects/${projectId}/databases/${databaseId}/documents/analytics_visit_events/${eventId}`;
  return {
    writes: [
      {
        update: {
          name: docName,
          fields: {
            eventId: { stringValue: eventId },
            targetType: { stringValue: targetType },
            targetId: { stringValue: targetId },
            targetKey: { stringValue: targetKey },
            source: { stringValue: source },
            cairoDate: { stringValue: cairoDate },
            state: { stringValue: "PENDING" },
            processedAt: { nullValue: null },
            processedByBatchId: { nullValue: null },
          },
        },
        updateTransforms: [
          {
            fieldPath: "createdAt",
            setToServerValue: "REQUEST_TIME",
          },
        ],
        currentDocument: {
          exists: false,
        },
      },
    ],
  };
}

async function checkEdgeRateLimit(env, bucketKey, maxRequests, ttlSeconds) {
  // Layer 1: Optional Workers KV Free (eventually consistent across PoPs)
  if (env?.RATE_LIMIT_KV) {
    const raw = await env.RATE_LIMIT_KV.get(bucketKey);
    const current = raw ? parseInt(raw, 10) : 0;
    if (current >= maxRequests) {
      return { allowed: false, layer: "KV" };
    }
    await env.RATE_LIMIT_KV.put(bucketKey, String(current + 1), { expirationTtl: ttlSeconds });
    return { allowed: true, layer: "KV" };
  }

  // Layer 2: Per-colo Cloudflare Cache API fast absorber (NOT globally consistent across PoPs;
  // global daily uniqueness is still strictly enforced by Firestore `exists: false` on `eventId`).
  if (typeof caches !== "undefined" && caches.default) {
    const cacheUrl = new Request(`https://ratelimit.internal/${encodeURIComponent(bucketKey)}`);
    const cached = await caches.default.match(cacheUrl);
    const current = cached ? parseInt(await cached.text(), 10) || 0 : 0;
    if (current >= maxRequests) {
      return { allowed: false, layer: "EDGE_CACHE_COLO" };
    }
    await caches.default.put(
      cacheUrl,
      new Response(String(current + 1), {
        headers: { "Cache-Control": `max-age=${ttlSeconds}` },
      })
    );
  }
  return { allowed: true, layer: "EDGE_CACHE_COLO" };
}

async function checkEventAlreadySeenInEdgeCache(eventId) {
  if (typeof caches === "undefined" || !caches.default) return false;
  const cacheUrl = new Request(`https://eventdedupe.internal/${eventId}`);
  const hit = await caches.default.match(cacheUrl);
  return Boolean(hit);
}

async function markEventSeenInEdgeCache(eventId) {
  if (typeof caches === "undefined" || !caches.default) return;
  const cacheUrl = new Request(`https://eventdedupe.internal/${eventId}`);
  await caches.default.put(
    cacheUrl,
    new Response("1", { headers: { "Cache-Control": "max-age=86400" } })
  );
}

function jsonResponse(body, status = 200, extraHeaders = {}) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store",
      ...extraHeaders,
    },
  });
}

async function writePendingEventToFirestore(env, idToken, eventPayload, fetchImpl = fetch) {
  const commitUrl = `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(
    env.FIREBASE_PROJECT_ID
  )}/databases/${encodeURIComponent(env.FIREBASE_DATABASE_ID)}/documents:commit`;

  const body = buildFirestoreCreateCommitBody({
    projectId: env.FIREBASE_PROJECT_ID,
    databaseId: env.FIREBASE_DATABASE_ID,
    ...eventPayload,
  });

  const resp = await fetchImpl(commitUrl, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${idToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify(body),
  });

  if (resp.status === 409 || resp.status === 412) {
    return { status: "DUPLICATE" };
  }
  if (!resp.ok) {
    const errText = await resp.text();
    if (errText.includes("ALREADY_EXISTS") || errText.includes("FAILED_PRECONDITION")) {
      return { status: "DUPLICATE" };
    }
    return { status: "ERROR", httpStatus: resp.status };
  }
  return { status: "RECORDED" };
}

export async function handleRequest(request, env, deps = {}) {
  const fetchImpl = deps.fetchImpl || fetch;
  const verifyAppCheck = deps.verifyAppCheck || verifyAppCheckJwt;
  const getIdToken = deps.getIdToken || getIngestorIdToken;
  const nowDate = deps.nowDate || new Date();

  const url = new URL(request.url);
  const config = checkConfigurationStatus(env);

  if (request.method === "GET" && url.pathname === "/health") {
    return jsonResponse({
      ok: true,
      configured: config.configured,
      appCheckConfigured: config.appCheckConfigured,
      kvRateLimitBound: config.kvRateLimitBound,
    });
  }

  if (!config.configured) {
    return jsonResponse(
      {
        status: "STANDBY_UNCONFIGURED",
        message: "Gateway secrets/configuration not provisioned yet.",
      },
      503
    );
  }

  const clientIp = request.headers.get("CF-Connecting-IP") || "0.0.0.0";
  const cairoDate = getCairoDateString(nowDate);
  const hashedIp = hexEncode(await hmacSha256Raw(env.SERVER_MASTER_SECRET, `ip:${cairoDate}:${clientIp}`)).slice(0, 24);

  // ---------------- Route 1: Android Device Token Registration ----------------
  if (request.method === "POST" && url.pathname === "/v1/device/register") {
    const appCheckToken = request.headers.get("X-Firebase-AppCheck") || "";
    const appCheckResult = await verifyAppCheck(appCheckToken, env, fetchImpl);
    if (!appCheckResult.ok) {
      return jsonResponse({ error: "APP_CHECK_REQUIRED", reason: appCheckResult.reason }, 401);
    }

    const regRate = await checkEdgeRateLimit(env, `reg:${cairoDate}:${hashedIp}`, 5, 86400);
    if (!regRate.allowed) {
      return jsonResponse({ error: "RATE_LIMITED" }, 429);
    }

    const deviceUuid = crypto.randomUUID();
    const deviceToken = await signDeviceToken(deviceUuid, env.DEVICE_SIGNING_SECRET);
    return jsonResponse({ status: "REGISTERED", deviceToken }, 201);
  }

  // ---------------- Route 2: Android App Visit Collection ----------------
  if (request.method === "POST" && url.pathname === "/v1/collect/android") {
    const appCheckToken = request.headers.get("X-Firebase-AppCheck") || "";
    const appCheckResult = await verifyAppCheck(appCheckToken, env, fetchImpl);
    if (!appCheckResult.ok) {
      return jsonResponse({ error: "APP_CHECK_REQUIRED", reason: appCheckResult.reason }, 401);
    }

    const deviceToken = request.headers.get("X-Device-Token") || "";
    const verifiedDeviceUuid = await verifyDeviceToken(deviceToken, env.DEVICE_SIGNING_SECRET);
    if (!verifiedDeviceUuid) {
      return jsonResponse({ error: "INVALID_DEVICE_TOKEN" }, 401);
    }

    let body;
    try {
      body = await request.json();
    } catch {
      return jsonResponse({ error: "INVALID_JSON" }, 400);
    }

    // Reject client attempts to spoof source or inject eventId
    if (body.source && body.source !== "ANDROID_APP") {
      return jsonResponse({ error: "SOURCE_SPOOFING_REJECTED" }, 403);
    }

    const targetCheck = validateTarget(body.targetType, body.targetId);
    if (!targetCheck.valid) {
      return jsonResponse({ error: targetCheck.reason }, 400);
    }

    const ipRate = await checkEdgeRateLimit(
      env,
      `android:${cairoDate}:${Math.floor(nowDate.getTime() / 3600000)}:${hashedIp}`,
      40,
      3600
    );
    if (!ipRate.allowed) {
      return jsonResponse({ error: "RATE_LIMITED" }, 429);
    }

    const eventId = await computeDailyEventId({
      serverMasterSecret: env.SERVER_MASTER_SECRET,
      cairoDate,
      source: "ANDROID_APP",
      targetType: targetCheck.targetType,
      targetId: targetCheck.targetId,
      verifiedActorId: verifiedDeviceUuid,
    });

    if (await checkEventAlreadySeenInEdgeCache(eventId)) {
      return jsonResponse({ status: "DUPLICATE_CACHED" }, 200);
    }

    const idToken = await getIdToken(env, "cf_worker_android_ingestor", "ANDROID_APP", fetchImpl);
    const writeResult = await writePendingEventToFirestore(
      env,
      idToken,
      {
        eventId,
        targetType: targetCheck.targetType,
        targetId: targetCheck.targetId,
        targetKey: targetCheck.targetKey,
        source: "ANDROID_APP",
        cairoDate,
      },
      fetchImpl
    );

    if (writeResult.status === "RECORDED" || writeResult.status === "DUPLICATE") {
      await markEventSeenInEdgeCache(eventId);
      return jsonResponse({ status: writeResult.status }, writeResult.status === "RECORDED" ? 201 : 200);
    }
    return jsonResponse({ error: "UPSTREAM_WRITE_FAILED" }, 502);
  }

  // ---------------- Route 3: Future Cloudflare Pages Public Web Collection ----------------
  if (request.method === "POST" && url.pathname === "/v1/collect/web") {
    const allowedOrigins = (env.ALLOWED_WEB_ORIGINS || "")
      .split(",")
      .map((s) => s.trim())
      .filter(Boolean);
    const origin = request.headers.get("Origin") || "";
    if (!origin || !allowedOrigins.includes(origin)) {
      return jsonResponse({ error: "ORIGIN_NOT_ALLOWED" }, 403);
    }

    const secFetchSite = request.headers.get("Sec-Fetch-Site") || "";
    if (secFetchSite && secFetchSite !== "same-origin" && secFetchSite !== "same-site") {
      return jsonResponse({ error: "CROSS_SITE_REJECTED" }, 403);
    }

    const ua = request.headers.get("User-Agent") || "";
    if (!ua || BOT_UA_REGEX.test(ua)) {
      return jsonResponse({ error: "BOT_FILTERED" }, 403);
    }

    let body;
    try {
      body = await request.json();
    } catch {
      return jsonResponse({ error: "INVALID_JSON" }, 400);
    }

    if (body.source && body.source !== "PUBLIC_WEB") {
      return jsonResponse({ error: "SOURCE_SPOOFING_REJECTED" }, 403);
    }

    // Optional Cloudflare Turnstile verification (Free unlimited)
    if (env.TURNSTILE_SECRET_KEY) {
      const turnstileToken = typeof body.turnstileToken === "string" ? body.turnstileToken : "";
      if (!turnstileToken) {
        return jsonResponse({ error: "TURNSTILE_REQUIRED" }, 401);
      }
      const verifyResp = await fetchImpl("https://challenges.cloudflare.com/turnstile/v0/siteverify", {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body: new URLSearchParams({
          secret: env.TURNSTILE_SECRET_KEY,
          response: turnstileToken,
          remoteip: clientIp,
        }),
      });
      const verifyJson = await verifyResp.json();
      if (!verifyJson.success) {
        return jsonResponse({ error: "TURNSTILE_FAILED" }, 403);
      }
    }

    const targetCheck = validateTarget(body.targetType, body.targetId);
    if (!targetCheck.valid) {
      return jsonResponse({ error: targetCheck.reason }, 400);
    }

    const ipRate = await checkEdgeRateLimit(
      env,
      `web:${cairoDate}:${Math.floor(nowDate.getTime() / 3600000)}:${hashedIp}`,
      30,
      3600
    );
    if (!ipRate.allowed) {
      return jsonResponse({ error: "RATE_LIMITED" }, 429);
    }

    const uaFamily = ua.slice(0, 64).replace(/\d+/g, "X");
    const eventId = await computeDailyEventId({
      serverMasterSecret: env.SERVER_MASTER_SECRET,
      cairoDate,
      source: "PUBLIC_WEB",
      targetType: targetCheck.targetType,
      targetId: targetCheck.targetId,
      verifiedActorId: `${hashedIp}|${uaFamily}`,
    });

    if (await checkEventAlreadySeenInEdgeCache(eventId)) {
      return jsonResponse(
        { status: "DUPLICATE_CACHED" },
        200,
        { "Access-Control-Allow-Origin": origin }
      );
    }

    const idToken = await getIdToken(env, "cf_worker_web_ingestor", "PUBLIC_WEB", fetchImpl);
    const writeResult = await writePendingEventToFirestore(
      env,
      idToken,
      {
        eventId,
        targetType: targetCheck.targetType,
        targetId: targetCheck.targetId,
        targetKey: targetCheck.targetKey,
        source: "PUBLIC_WEB",
        cairoDate,
      },
      fetchImpl
    );

    if (writeResult.status === "RECORDED" || writeResult.status === "DUPLICATE") {
      await markEventSeenInEdgeCache(eventId);
      return jsonResponse(
        { status: writeResult.status },
        writeResult.status === "RECORDED" ? 201 : 200,
        { "Access-Control-Allow-Origin": origin }
      );
    }
    return jsonResponse({ error: "UPSTREAM_WRITE_FAILED" }, 502);
  }

  return jsonResponse({ error: "NOT_FOUND" }, 404);
}

export default {
  async fetch(request, env) {
    return handleRequest(request, env);
  },
};
