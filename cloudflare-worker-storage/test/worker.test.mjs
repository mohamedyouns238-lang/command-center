import test from "node:test";
import assert from "node:assert/strict";
import { handleRequest } from "../src/index.js";

const TEST_ENV = {
  B2_KEY_ID: "  test-scoped-key-id  ",
  B2_APPLICATION_KEY: "test-scoped-app-secret-never-leaked\n",
  B2_BUCKET_ID: "bucket-id-2026",
  B2_BUCKET_NAME: "msh-command-center-vault-2026",
  FIREBASE_PROJECT_ID: "gen-lang-client-0811284519",
  OWNER_UID: "CNafwbZtPpNLNpIbHeYQcLgvKp83",
  OWNER_EMAIL: "mohamed4saleh9@gmail.com",
  APK_PUBLIC_OBJECT_KEY: "releases/msh-command-center-latest.apk",
  ALLOWED_WEB_ORIGINS: "https://msh-official-portal.pages.dev"
};

function createMockB2Fetch(store, config = {}) {
  const {
    capabilities = ["writeFiles", "readFiles", "listFiles"],
    bucketId = "bucket-id-2026",
    bucketName = "msh-command-center-vault-2026",
    authStatus = 200,
    failFirstUploadWith401 = false
  } = config;
  let uploadAttempts = 0;

  return async (url, init = {}) => {
    const u = String(url);
    if (u.endsWith("/b2_authorize_account")) {
      // Verify exact trimmed Basic auth header formatting
      const expectedBasic =
        "Basic " + btoa("test-scoped-key-id:test-scoped-app-secret-never-leaked");
      if (authStatus !== 200 || init.headers?.Authorization !== expectedBasic) {
        return new Response(JSON.stringify({ code: "bad_auth_token", status: 401 }), {
          status: 401,
          headers: { "Content-Type": "application/json" }
        });
      }
      return new Response(
        JSON.stringify({
          apiUrl: "https://api001.backblazeb2.com",
          downloadUrl: "https://f001.backblazeb2.com",
          authorizationToken: "b2_internal_auth_token_secret",
          allowed: {
            bucketId,
            bucketName,
            capabilities
          }
        }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    if (u.endsWith("/b2_get_upload_url")) {
      return new Response(
        JSON.stringify({
          uploadUrl: "https://pod.backblazeb2.com/b2api/v2/b2_upload_file/123",
          authorizationToken: "b2_upload_token_secret"
        }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    if (u.includes("/b2_upload_file/")) {
      uploadAttempts++;
      if (failFirstUploadWith401 && uploadAttempts === 1) {
        return new Response(JSON.stringify({ code: "expired_auth_token" }), { status: 401 });
      }
      const encodedName = init.headers["X-Bz-File-Name"];
      const key = encodedName.split("/").map(decodeURIComponent).join("/");
      const bytes = new Uint8Array(init.body);
      store.set(key, {
        bytes,
        contentType: init.headers["Content-Type"],
        sha1: init.headers["X-Bz-Content-Sha1"]
      });
      return new Response(
        JSON.stringify({ fileId: "4_z_file_1", fileName: key }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    if (u.endsWith("/b2_list_file_names")) {
      const body = JSON.parse(init.body);
      const files = [];
      for (const [k, v] of store.entries()) {
        if (k.startsWith(body.prefix)) {
          files.push({
            fileName: k,
            contentLength: v.bytes.byteLength,
            contentType: v.contentType
          });
        }
      }
      return new Response(JSON.stringify({ files }), {
        status: 200,
        headers: { "Content-Type": "application/json" }
      });
    }
    if (u.includes("/file/msh-command-center-vault-2026/")) {
      const rawPath = u.split("/file/msh-command-center-vault-2026/")[1];
      const key = rawPath.split("/").map(decodeURIComponent).join("/");
      const item = store.get(key);
      if (!item) return new Response("Not Found", { status: 404 });
      return new Response(init.method === "HEAD" ? null : item.bytes, {
        status: 200,
        headers: {
          "Content-Type": item.contentType,
          "Content-Length": String(item.bytes.byteLength)
        }
      });
    }
    return new Response("Unexpected URL", { status: 500 });
  };
}

const mockVerifyToken = async (token) => {
  if (token === "owner-jwt") {
    return {
      uid: TEST_ENV.OWNER_UID,
      email: TEST_ENV.OWNER_EMAIL,
      emailVerified: true
    };
  }
  if (token === "citizen-jwt") {
    return {
      uid: "citizen-uid-42",
      email: "citizen@example.com",
      emailVerified: true
    };
  }
  return null;
};

test("Unconfigured Worker returns safe 503 without leaking secrets", async () => {
  const req = new Request(
    "https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/exists?key=complaints/a.pdf"
  );
  const resp = await handleRequest(req, { B2_BUCKET_NAME: "msh-command-center-vault-2026" });
  assert.equal(resp.status, 503);
  const text = await resp.text();
  assert.match(text, /Service is not configured yet/);
  assert.doesNotMatch(text, /secret|token|key_id/i);
});

test("Rejects missing or invalid Firebase JWT with 401 across protected routes", async () => {
  const store = new Map();
  const opts = { fetchImpl: createMockB2Fetch(store), verifyTokenImpl: mockVerifyToken };
  for (const path of ["/v1/files/exists?key=complaints/1/doc.pdf", "/v1/files/health-b2"]) {
    const resp = await handleRequest(
      new Request(`https://msh-storage-gateway.mohamed4saleh9.workers.dev${path}`),
      TEST_ENV,
      opts
    );
    assert.equal(resp.status, 401);
  }
});

test("Rejects unscoped Master Key (bucketId: null), over-privileged keys, and bad B2 credentials without leaking secrets", async () => {
  const store = new Map();

  // 1. Unscoped Master Key (bucketId == null)
  const masterResp = await handleRequest(
    new Request("https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/health-b2", {
      headers: { Authorization: "Bearer owner-jwt" }
    }),
    TEST_ENV,
    {
      fetchImpl: createMockB2Fetch(store, { bucketId: null }),
      verifyTokenImpl: mockVerifyToken
    }
  );
  assert.equal(masterResp.status, 503);
  const masterText = await masterResp.text();
  assert.match(masterText, /b2_master_key_forbidden/);
  assert.doesNotMatch(masterText, /test-scoped-app-secret-never-leaked|b2_internal_auth_token_secret/);

  // 2. Over-privileged admin capabilities
  const adminResp = await handleRequest(
    new Request("https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/health-b2", {
      headers: { Authorization: "Bearer owner-jwt" }
    }),
    TEST_ENV,
    {
      fetchImpl: createMockB2Fetch(store, {
        capabilities: ["writeFiles", "readFiles", "listFiles", "writeKeys", "deleteBuckets"]
      }),
      verifyTokenImpl: mockVerifyToken
    }
  );
  assert.equal(adminResp.status, 503);
  assert.match(await adminResp.text(), /b2_overprivileged_key_rejected/);

  // 3. B2 401 bad_auth_token
  const badAuthResp = await handleRequest(
    new Request("https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/health-b2", {
      headers: { Authorization: "Bearer owner-jwt" }
    }),
    TEST_ENV,
    {
      fetchImpl: createMockB2Fetch(store, { authStatus: 401 }),
      verifyTokenImpl: mockVerifyToken
    }
  );
  assert.equal(badAuthResp.status, 502);
  const badAuthText = await badAuthResp.text();
  assert.match(badAuthText, /b2_bad_auth_token/);
  assert.doesNotMatch(badAuthText, /test-scoped-app-secret-never-leaked/);
});

test("OWNER health-b2 succeeds with trimmed credentials and bucket-locked least-privilege key; non-owner gets 403", async () => {
  const store = new Map();
  const opts = { fetchImpl: createMockB2Fetch(store), verifyTokenImpl: mockVerifyToken };

  const nonOwner = await handleRequest(
    new Request("https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/health-b2", {
      headers: { Authorization: "Bearer citizen-jwt" }
    }),
    TEST_ENV,
    opts
  );
  assert.equal(nonOwner.status, 403);

  const owner = await handleRequest(
    new Request("https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/health-b2", {
      headers: { Authorization: "Bearer owner-jwt" }
    }),
    TEST_ENV,
    opts
  );
  assert.equal(owner.status, 200);
  const json = await owner.json();
  assert.equal(json.ok, true);
  assert.equal(json.b2Authorized, true);
  assert.equal(json.bucketScoped, true);
  assert.equal(json.deleteCapabilityWarning, false);
});

test("Blocks path traversal, disallowed MIME types, and oversized uploads", async () => {
  const store = new Map();
  const opts = { fetchImpl: createMockB2Fetch(store), verifyTokenImpl: mockVerifyToken };

  const travResp = await handleRequest(
    new Request(
      "https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/exists?key=complaints/../releases/secret.apk",
      { headers: { Authorization: "Bearer owner-jwt" } }
    ),
    TEST_ENV,
    opts
  );
  assert.equal(travResp.status, 400);

  const badMimeResp = await handleRequest(
    new Request("https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/upload", {
      method: "POST",
      headers: {
        Authorization: "Bearer citizen-jwt",
        "Content-Type": "text/html",
        "X-File-Folder": "complaints",
        "X-File-Name": "xss.html"
      },
      body: "<script>alert(1)</script>"
    }),
    TEST_ENV,
    opts
  );
  assert.equal(badMimeResp.status, 415);

  const bigResp = await handleRequest(
    new Request("https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/upload", {
      method: "POST",
      headers: {
        Authorization: "Bearer owner-jwt",
        "Content-Type": "image/jpeg",
        "X-File-Folder": "news_images",
        "X-File-Name": "huge.jpg"
      },
      body: new Uint8Array(64)
    }),
    { ...TEST_ENV, MAX_IMAGE_BYTES: "32" },
    opts
  );
  assert.equal(bigResp.status, 413);
});

test("Full upload (with transient 401 retry) -> exists -> download integrity cycle + private isolation from non-owner", async () => {
  const store = new Map();
  const opts = {
    fetchImpl: createMockB2Fetch(store, { failFirstUploadWith401: true }),
    verifyTokenImpl: mockVerifyToken
  };
  const fileBytes = new TextEncoder().encode("MSH-VERIFIED-ATTACHMENT-CONTENT-2026");

  // 1. Authenticated citizen uploads complaint attachment (succeeds via retry after transient B2 upload 401)
  const uploadResp = await handleRequest(
    new Request("https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/upload", {
      method: "POST",
      headers: {
        Authorization: "Bearer citizen-jwt",
        "Content-Type": "application/pdf",
        "X-File-Folder": "complaints",
        "X-Entity-Id": "cmp-55",
        "X-File-Name": "receipt.pdf"
      },
      body: fileBytes
    }),
    TEST_ENV,
    opts
  );
  assert.equal(uploadResp.status, 201);
  const uploadJson = await uploadResp.json();
  assert.equal(uploadJson.ok, true);
  assert.match(uploadJson.objectKey, /^complaints\/cmp-55\/\d+_receipt\.pdf$/);
  assert.equal(uploadJson.sizeBytes, fileBytes.byteLength);

  // 2. Non-owner is FORBIDDEN from downloading private complaints/ file
  const citizenReadResp = await handleRequest(
    new Request(
      `https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/download?key=${encodeURIComponent(uploadJson.objectKey)}`,
      { headers: { Authorization: "Bearer citizen-jwt" } }
    ),
    TEST_ENV,
    opts
  );
  assert.equal(citizenReadResp.status, 403);

  // 3. OWNER checks existence
  const existsResp = await handleRequest(
    new Request(
      `https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/exists?key=${encodeURIComponent(uploadJson.objectKey)}`,
      { headers: { Authorization: "Bearer owner-jwt" } }
    ),
    TEST_ENV,
    opts
  );
  assert.equal(existsResp.status, 200);
  const existsJson = await existsResp.json();
  assert.equal(existsJson.exists, true);
  assert.equal(existsJson.sizeBytes, fileBytes.byteLength);

  // 4. OWNER downloads and verifies byte-for-byte integrity without leaking B2 tokens
  const ownerDownloadResp = await handleRequest(
    new Request(
      `https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/download?key=${encodeURIComponent(uploadJson.objectKey)}`,
      { headers: { Authorization: "Bearer owner-jwt" } }
    ),
    TEST_ENV,
    opts
  );
  assert.equal(ownerDownloadResp.status, 200);
  const downloadedText = await ownerDownloadResp.text();
  assert.equal(downloadedText, "MSH-VERIFIED-ATTACHMENT-CONTENT-2026");
  assert.equal(ownerDownloadResp.headers.get("Authorization"), null);
});

test("Public zero-login APK download serves ONLY pinned release object and blocks private file escape", async () => {
  const store = new Map();
  const opts = { fetchImpl: createMockB2Fetch(store), verifyTokenImpl: mockVerifyToken };
  const fakeApkBytes = new Uint8Array([0x50, 0x4b, 0x03, 0x04, 0x14, 0x00, 0x00, 0x00]);

  const citizenUploadApk = await handleRequest(
    new Request("https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/upload", {
      method: "POST",
      headers: {
        Authorization: "Bearer citizen-jwt",
        "Content-Type": "application/vnd.android.package-archive",
        "X-File-Folder": "releases"
      },
      body: fakeApkBytes
    }),
    TEST_ENV,
    opts
  );
  assert.equal(citizenUploadApk.status, 403);

  const ownerUploadApk = await handleRequest(
    new Request("https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/upload", {
      method: "POST",
      headers: {
        Authorization: "Bearer owner-jwt",
        "Content-Type": "application/vnd.android.package-archive",
        "X-File-Folder": "releases"
      },
      body: fakeApkBytes
    }),
    TEST_ENV,
    opts
  );
  assert.equal(ownerUploadApk.status, 201);

  store.set("complaints/1/private.pdf", {
    bytes: new TextEncoder().encode("TOP-SECRET-COMPLAINT"),
    contentType: "application/pdf",
    sha1: "abc"
  });

  const publicApkResp = await handleRequest(
    new Request(
      "https://msh-storage-gateway.mohamed4saleh9.workers.dev/download/latest-apk?key=complaints/1/private.pdf"
    ),
    TEST_ENV,
    opts
  );
  assert.equal(publicApkResp.status, 200);
  assert.equal(publicApkResp.headers.get("Content-Type"), "application/vnd.android.package-archive");
  assert.match(publicApkResp.headers.get("Content-Disposition"), /MSH-Command-Center\.apk/);
  const downloadedBytes = new Uint8Array(await publicApkResp.arrayBuffer());
  assert.deepEqual(downloadedBytes, fakeApkBytes);
});
