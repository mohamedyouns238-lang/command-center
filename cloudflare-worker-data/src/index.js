// MSH Data Gateway — Cloudflare Worker + D1 (free tier).
// Generic JSON document store. Every data route requires a valid Firebase ID token
// belonging to the OWNER (same rule as msh-storage-gateway). No secrets live here.

const GOOGLE_JWKS_URL =
  "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";
const NAME_RE = /^[A-Za-z0-9_-]{1,64}$/;
const ID_RE = /^[A-Za-z0-9_.-]{1,128}$/;
const MAX_BODY_BYTES = 256 * 1024;
const MAX_LIMIT = 100;

let cachedJwks = null;
let cachedJwksExpiresAt = 0;

const clean = (v) => (typeof v === "string" ? v.trim() : "");

function json(body, status = 200, extra = {}) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store",
      "X-Content-Type-Options": "nosniff",
      "Referrer-Policy": "no-referrer",
      ...extra
    }
  });
}

function cors(request, env) {
  const origin = request.headers.get("Origin");
  if (!origin) return {};
  const allowed = clean(env?.ALLOWED_WEB_ORIGINS)
    .split(",")
    .map((o) => o.trim())
    .filter((o) => o.startsWith("https://") || o.startsWith("http://localhost"));
  if (!allowed.includes(origin)) return {};
  return {
    "Access-Control-Allow-Origin": origin,
    "Access-Control-Allow-Methods": "GET, POST, PUT, DELETE, OPTIONS",
    "Access-Control-Allow-Headers": "Authorization, Content-Type",
    "Access-Control-Max-Age": "600",
    Vary: "Origin"
  };
}

function b64urlToBytes(s) {
  const b64 = s.replace(/-/g, "+").replace(/_/g, "/").padEnd(Math.ceil(s.length / 4) * 4, "=");
  const bin = atob(b64);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

async function fetchJwks(fetchImpl) {
  const now = Date.now();
  if (cachedJwks && now < cachedJwksExpiresAt) return cachedJwks;
  const resp = await fetchImpl(GOOGLE_JWKS_URL, { method: "GET" });
  if (!resp.ok) throw new Error("JWKS_FETCH_FAILED");
  const data = await resp.json();
  if (!Array.isArray(data?.keys)) throw new Error("JWKS_INVALID");
  cachedJwks = data.keys;
  cachedJwksExpiresAt = now + 5 * 60 * 1000;
  return cachedJwks;
}

export async function verifyFirebaseIdToken(token, env, options = {}) {
  if (typeof options.verifyTokenImpl === "function") return options.verifyTokenImpl(token, env);
  if (!token) return null;
  const parts = token.split(".");
  if (parts.length !== 3) return null;
  let header, payload;
  try {
    const dec = new TextDecoder();
    header = JSON.parse(dec.decode(b64urlToBytes(parts[0])));
    payload = JSON.parse(dec.decode(b64urlToBytes(parts[1])));
  } catch {
    return null;
  }
  if (header?.alg !== "RS256" || !header?.kid) return null;
  const projectId = clean(env.FIREBASE_PROJECT_ID);
  const now = Math.floor(Date.now() / 1000);
  if (!projectId || payload.aud !== projectId) return null;
  if (payload.iss !== `https://securetoken.google.com/${projectId}`) return null;
  if (typeof payload.sub !== "string" || !payload.sub || payload.sub.length > 128) return null;
  if (typeof payload.exp !== "number" || payload.exp <= now) return null;
  if (typeof payload.iat !== "number" || payload.iat > now + 300) return null;
  let keys;
  try {
    keys = await fetchJwks(options.fetchImpl || fetch);
  } catch {
    return null;
  }
  const jwk = keys.find((k) => k.kid === header.kid);
  if (!jwk) return null;
  try {
    const key = await crypto.subtle.importKey(
      "jwk", jwk, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]
    );
    const ok = await crypto.subtle.verify(
      "RSASSA-PKCS1-v1_5", key, b64urlToBytes(parts[2]),
      new TextEncoder().encode(`${parts[0]}.${parts[1]}`)
    );
    if (!ok) return null;
  } catch {
    return null;
  }
  return {
    uid: payload.sub,
    email: typeof payload.email === "string" ? payload.email : "",
    emailVerified: payload.email_verified === true
  };
}

function isOwner(p, env) {
  if (!p?.uid) return false;
  const uid = clean(env?.OWNER_UID);
  if (!uid || p.uid !== uid) return false;
  const email = clean(env?.OWNER_EMAIL).toLowerCase();
  return email ? p.emailVerified === true && p.email.toLowerCase() === email : true;
}

async function readJsonBody(request) {
  const text = await request.text();
  if (new TextEncoder().encode(text).length > MAX_BODY_BYTES) {
    return { error: json({ error: "payload_too_large" }, 413) };
  }
  let value;
  try {
    value = JSON.parse(text);
  } catch {
    return { error: json({ error: "invalid_json" }, 400) };
  }
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    return { error: json({ error: "body_must_be_object" }, 400) };
  }
  return { value };
}

const row = (r) => ({
  id: r.id,
  data: JSON.parse(r.data),
  createdAt: r.created_at,
  updatedAt: r.updated_at
});

export async function handleRequest(request, env, options = {}) {
  const url = new URL(request.url);
  const method = request.method.toUpperCase();
  const c = cors(request, env);

  if (method === "OPTIONS") return new Response(null, { status: 204, headers: c });

  if (url.pathname === "/health" && method === "GET") {
    return json({ ok: true, service: "msh-data-gateway", dbBound: !!env?.DB }, 200, c);
  }

  const m = url.pathname.match(/^\/v1\/data\/([^/]+)(?:\/([^/]+))?$/);
  if (!m) return json({ error: "not_found" }, 404, c);

  if (!env?.DB || !clean(env.FIREBASE_PROJECT_ID) || !clean(env.OWNER_UID)) {
    return json({ error: "service_not_configured" }, 503, c);
  }

  const auth = request.headers.get("Authorization") || "";
  if (!auth.startsWith("Bearer ")) return json({ error: "unauthorized" }, 401, c);
  const principal = await verifyFirebaseIdToken(auth.slice(7).trim(), env, options);
  if (!principal) return json({ error: "invalid_token" }, 401, c);
  if (!isOwner(principal, env)) return json({ error: "forbidden" }, 403, c);

  const collection = decodeURIComponent(m[1]);
  const id = m[2] ? decodeURIComponent(m[2]) : null;
  if (!NAME_RE.test(collection)) return json({ error: "invalid_collection" }, 400, c);
  if (id !== null && !ID_RE.test(id)) return json({ error: "invalid_id" }, 400, c);

  const db = env.DB;
  try {
    // List
    if (!id && method === "GET") {
      const limit = Math.min(Math.max(parseInt(url.searchParams.get("limit") || "50", 10) || 50, 1), MAX_LIMIT);
      const before = parseInt(url.searchParams.get("before") || "", 10);
      const res = Number.isFinite(before)
        ? await db.prepare(
            "SELECT id, data, created_at, updated_at FROM documents WHERE collection = ? AND updated_at < ? ORDER BY updated_at DESC LIMIT ?"
          ).bind(collection, before, limit).all()
        : await db.prepare(
            "SELECT id, data, created_at, updated_at FROM documents WHERE collection = ? ORDER BY updated_at DESC LIMIT ?"
          ).bind(collection, limit).all();
      const items = (res.results || []).map(row);
      return json({ items, nextBefore: items.length === limit ? items[items.length - 1].updatedAt : null }, 200, c);
    }
    // Create
    if (!id && method === "POST") {
      const { value, error } = await readJsonBody(request);
      if (error) return error;
      const newId = crypto.randomUUID();
      const now = Date.now();
      await db.prepare(
        "INSERT INTO documents (collection, id, data, created_at, updated_at) VALUES (?, ?, ?, ?, ?)"
      ).bind(collection, newId, JSON.stringify(value), now, now).run();
      return json({ id: newId, data: value, createdAt: now, updatedAt: now }, 201, c);
    }
    // Get
    if (id && method === "GET") {
      const r = await db.prepare(
        "SELECT id, data, created_at, updated_at FROM documents WHERE collection = ? AND id = ?"
      ).bind(collection, id).first();
      return r ? json(row(r), 200, c) : json({ error: "not_found" }, 404, c);
    }
    // Upsert
    if (id && method === "PUT") {
      const { value, error } = await readJsonBody(request);
      if (error) return error;
      const now = Date.now();
      await db.prepare(
        `INSERT INTO documents (collection, id, data, created_at, updated_at) VALUES (?, ?, ?, ?, ?)
         ON CONFLICT(collection, id) DO UPDATE SET data = excluded.data, updated_at = excluded.updated_at`
      ).bind(collection, id, JSON.stringify(value), now, now).run();
      const r = await db.prepare(
        "SELECT id, data, created_at, updated_at FROM documents WHERE collection = ? AND id = ?"
      ).bind(collection, id).first();
      return json(row(r), 200, c);
    }
    // Delete
    if (id && method === "DELETE") {
      await db.prepare("DELETE FROM documents WHERE collection = ? AND id = ?").bind(collection, id).run();
      return json({ ok: true }, 200, c);
    }
    return json({ error: "method_not_allowed" }, 405, c);
  } catch {
    return json({ error: "gateway_internal_error" }, 500, c);
  }
}

export default {
  async fetch(request, env) {
    return handleRequest(request, env);
  }
};
