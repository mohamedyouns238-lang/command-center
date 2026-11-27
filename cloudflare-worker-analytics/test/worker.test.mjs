import { test } from "node:test";
import assert from "node:assert/strict";
import {
  computeDailyEventId,
  signDeviceToken,
  verifyDeviceToken,
  validateTarget,
  getCairoDateString,
  buildFirestoreCreateCommitBody,
  handleRequest,
} from "../src/index.js";

const TEST_ENV = {
  FIREBASE_PROJECT_ID: "demo-msh-project",
  FIREBASE_PROJECT_NUMBER: "123456789012",
  FIREBASE_DATABASE_ID: "ai-studio-android-6c554af4-1ed9-4190-91aa-59ea65fdb437",
  FIREBASE_ANDROID_APP_ID: "1:123456789012:android:abcdef123456",
  FIREBASE_WEB_API_KEY: "test-only-api-key",
  FIREBASE_SA_CLIENT_EMAIL: "analytics-token-minter@demo-msh-project.iam.gserviceaccount.com",
  FIREBASE_SA_PRIVATE_KEY: "TEST_ONLY_UNUSED_IN_MOCKED_TOKEN_DEP",
  SERVER_MASTER_SECRET: "unit-test-server-master-secret-32chars-minimum",
  DEVICE_SIGNING_SECRET: "unit-test-device-signing-secret-32chars-minimum",
  ALLOWED_WEB_ORIGINS: "https://msh-official.pages.dev",
};

test("HMAC-SHA256 eventId is deterministic for same Cairo day and rotates on next day", async () => {
  const idDay1a = await computeDailyEventId({
    serverMasterSecret: TEST_ENV.SERVER_MASTER_SECRET,
    cairoDate: "2026-11-24",
    source: "ANDROID_APP",
    targetType: "OFFICIAL_ENTITY",
    targetId: "entity_enn_network",
    verifiedActorId: "device-uuid-001",
  });
  const idDay1b = await computeDailyEventId({
    serverMasterSecret: TEST_ENV.SERVER_MASTER_SECRET,
    cairoDate: "2026-11-24",
    source: "ANDROID_APP",
    targetType: "OFFICIAL_ENTITY",
    targetId: "entity_enn_network",
    verifiedActorId: "device-uuid-001",
  });
  const idDay2 = await computeDailyEventId({
    serverMasterSecret: TEST_ENV.SERVER_MASTER_SECRET,
    cairoDate: "2026-11-25",
    source: "ANDROID_APP",
    targetType: "OFFICIAL_ENTITY",
    targetId: "entity_enn_network",
    verifiedActorId: "device-uuid-001",
  });

  assert.match(idDay1a, /^[a-f0-9]{64}$/);
  assert.equal(idDay1a, idDay1b);
  assert.notEqual(idDay1a, idDay2);
});

test("Server-signed deviceToken rejects forged or tampered tokens", async () => {
  const validUuid = "11111111-2222-3333-4444-555555555555";
  const token = await signDeviceToken(validUuid, TEST_ENV.DEVICE_SIGNING_SECRET);

  assert.equal(await verifyDeviceToken(token, TEST_ENV.DEVICE_SIGNING_SECRET), validUuid);
  assert.equal(
    await verifyDeviceToken(`${validUuid}.forgedsignature`, TEST_ENV.DEVICE_SIGNING_SECRET),
    null
  );
  assert.equal(
    await verifyDeviceToken("99999999-2222-3333-4444-555555555555." + token.split(".")[1], TEST_ENV.DEVICE_SIGNING_SECRET),
    null
  );
});

test("Target allowlist accepts all 11 screens, 12 entities, canonical counselor_hanafy_official, and rejects arbitrary/legacy IDs", () => {
  const approvedScreens = [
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
  ];
  const approvedEntities = [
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
  ];
  for (const s of approvedScreens) {
    assert.equal(validateTarget("APP_SCREEN", s).valid, true);
  }
  for (const e of approvedEntities) {
    assert.equal(validateTarget("OFFICIAL_ENTITY", e).valid, true);
  }
  assert.equal(validateTarget("BIO_PROFILE", "counselor_hanafy_official").valid, true);
  assert.equal(validateTarget("BIO_PROFILE", "counselor_profile").valid, false);
  assert.equal(validateTarget("OFFICIAL_ENTITY", "entity_fake_injected").valid, false);
  assert.equal(validateTarget("APP_SCREEN", "ADMIN_DASHBOARD").valid, false);
  assert.equal(validateTarget("NEWS_POST", "news_2026_01").valid, true);
  assert.equal(validateTarget("NEWS_POST", "../evil/path").valid, false);
});

test("Unconfigured Worker stays in safe STANDBY_UNCONFIGURED (503) without faking success", async () => {
  const req = new Request("https://analytics.example.workers.dev/v1/collect/android", {
    method: "POST",
    body: JSON.stringify({ targetType: "APP_SCREEN", targetId: "PUBLIC_HOME" }),
  });
  const resp = await handleRequest(req, {});
  assert.equal(resp.status, 503);
  const body = await resp.json();
  assert.equal(body.status, "STANDBY_UNCONFIGURED");
});

test("Android route rejects missing App Check, forged deviceToken, and source spoofing", async () => {
  const validDeviceToken = await signDeviceToken(
    "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee",
    TEST_ENV.DEVICE_SIGNING_SECRET
  );

  // 1. Missing/invalid App Check -> 401
  const respNoAppCheck = await handleRequest(
    new Request("https://analytics.example.workers.dev/v1/collect/android", {
      method: "POST",
      headers: { "X-Device-Token": validDeviceToken },
      body: JSON.stringify({ targetType: "APP_SCREEN", targetId: "PUBLIC_HOME" }),
    }),
    TEST_ENV,
    { verifyAppCheck: async () => ({ ok: false, reason: "APP_ID_MISMATCH" }) }
  );
  assert.equal(respNoAppCheck.status, 401);

  // 2. Spoofing source = PUBLIC_WEB on Android route -> 403
  const respSpoof = await handleRequest(
    new Request("https://analytics.example.workers.dev/v1/collect/android", {
      method: "POST",
      headers: {
        "X-Firebase-AppCheck": "valid.mock.jwt",
        "X-Device-Token": validDeviceToken,
      },
      body: JSON.stringify({
        targetType: "APP_SCREEN",
        targetId: "PUBLIC_HOME",
        source: "PUBLIC_WEB",
      }),
    }),
    TEST_ENV,
    { verifyAppCheck: async () => ({ ok: true, appId: TEST_ENV.FIREBASE_ANDROID_APP_ID }) }
  );
  assert.equal(respSpoof.status, 403);
});

test("Android & Web routes mint isolated ingestor identities and write conditional PENDING events", async () => {
  const validDeviceToken = await signDeviceToken(
    "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee",
    TEST_ENV.DEVICE_SIGNING_SECRET
  );

  let mintedUid = null;
  let mintedSource = null;
  let writtenCommit = null;

  const androidResp = await handleRequest(
    new Request("https://analytics.example.workers.dev/v1/collect/android", {
      method: "POST",
      headers: {
        "X-Firebase-AppCheck": "valid.mock.jwt",
        "X-Device-Token": validDeviceToken,
        "CF-Connecting-IP": "198.51.100.10",
      },
      body: JSON.stringify({ targetType: "OFFICIAL_ENTITY", targetId: "entity_enn_network" }),
    }),
    TEST_ENV,
    {
      verifyAppCheck: async () => ({ ok: true, appId: TEST_ENV.FIREBASE_ANDROID_APP_ID }),
      getIdToken: async (_env, uid, source) => {
        mintedUid = uid;
        mintedSource = source;
        return "mock-id-token";
      },
      fetchImpl: async (_url, init) => {
        writtenCommit = JSON.parse(init.body);
        return new Response(JSON.stringify({ writeResults: [{}] }), { status: 200 });
      },
      nowDate: new Date("2026-11-24T12:00:00Z"),
    }
  );

  assert.equal(androidResp.status, 201);
  assert.equal(mintedUid, "cf_worker_android_ingestor");
  assert.equal(mintedSource, "ANDROID_APP");
  assert.equal(writtenCommit.writes[0].currentDocument.exists, false);
  assert.equal(writtenCommit.writes[0].update.fields.source.stringValue, "ANDROID_APP");
  assert.equal(writtenCommit.writes[0].update.fields.state.stringValue, "PENDING");

  // Web route uses separate UID & PUBLIC_WEB source and rejects foreign origins
  const foreignWebResp = await handleRequest(
    new Request("https://analytics.example.workers.dev/v1/collect/web", {
      method: "POST",
      headers: {
        Origin: "https://evil-site.example",
        "User-Agent": "Mozilla/5.0",
      },
      body: JSON.stringify({ targetType: "BIO_PROFILE", targetId: "counselor_hanafy_official" }),
    }),
    TEST_ENV
  );
  assert.equal(foreignWebResp.status, 403);

  const validWebResp = await handleRequest(
    new Request("https://analytics.example.workers.dev/v1/collect/web", {
      method: "POST",
      headers: {
        Origin: "https://msh-official.pages.dev",
        "Sec-Fetch-Site": "same-site",
        "User-Agent": "Mozilla/5.0 (Linux; Android 15)",
        "CF-Connecting-IP": "198.51.100.22",
      },
      body: JSON.stringify({ targetType: "BIO_PROFILE", targetId: "counselor_hanafy_official" }),
    }),
    TEST_ENV,
    {
      getIdToken: async (_env, uid, source) => {
        mintedUid = uid;
        mintedSource = source;
        return "mock-web-id-token";
      },
      fetchImpl: async (_url, init) => {
        writtenCommit = JSON.parse(init.body);
        return new Response(JSON.stringify({ writeResults: [{}] }), { status: 200 });
      },
      nowDate: new Date("2026-11-24T12:00:00Z"),
    }
  );
  assert.equal(validWebResp.status, 201);
  assert.equal(mintedUid, "cf_worker_web_ingestor");
  assert.equal(mintedSource, "PUBLIC_WEB");
  assert.equal(writtenCommit.writes[0].update.fields.source.stringValue, "PUBLIC_WEB");
});

test("Cairo date formatter and Firestore commit builder produce valid schemas", () => {
  const cairoDate = getCairoDateString(new Date("2026-11-24T22:30:00Z"));
  assert.equal(cairoDate, "2026-11-25"); // UTC+2 midnight rollover in Cairo

  const body = buildFirestoreCreateCommitBody({
    projectId: "p1",
    databaseId: "db1",
    eventId: "a".repeat(64),
    targetType: "APP_SCREEN",
    targetId: "PUBLIC_HOME",
    targetKey: "APP_SCREEN__PUBLIC_HOME",
    source: "ANDROID_APP",
    cairoDate: "2026-11-25",
  });
  assert.equal(body.writes[0].updateTransforms[0].setToServerValue, "REQUEST_TIME");
  assert.equal(body.writes[0].currentDocument.exists, false);
});
