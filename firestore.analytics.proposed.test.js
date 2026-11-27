const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const crypto = require("node:crypto");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

// Exact hardened OWNER constants aligned with AuthRepository.KNOWN_OWNER_UID & OFFICIAL_OWNER_EMAIL
const OWNER_UID = "CNafwbZtPpNLNpIbHeYQcLgvKp83";
const OWNER_EMAIL = "mohamed4saleh9@gmail.com";
const WRONG_OWNER_UID = "spoofed_uid_claiming_owner_email";
const STAFF_UID = "staff_editor_uid";
const GUEST_UID = "random_citizen_uid";
const ANDROID_INGESTOR_UID = "cf_worker_android_ingestor";
const WEB_INGESTOR_UID = "cf_worker_web_ingestor";

const APPROVED_SCREENS = [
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

const APPROVED_ENTITIES = [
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

function sha256Hex(input) {
  return crypto.createHash("sha256").update(input).digest("hex");
}

function makePendingEvent(eventId, overrides = {}) {
  const targetType = overrides.targetType || "OFFICIAL_ENTITY";
  const targetId = overrides.targetId || "entity_enn_network";
  return {
    eventId,
    targetType,
    targetId,
    targetKey: overrides.targetKey || `${targetType}__${targetId}`,
    source: overrides.source || "ANDROID_APP",
    cairoDate: overrides.cairoDate || "2026-11-24",
    createdAt: overrides.createdAt || new Date(Date.now() - 1500),
    state: overrides.state || "PENDING",
    processedAt: overrides.processedAt !== undefined ? overrides.processedAt : null,
    processedByBatchId:
      overrides.processedByBatchId !== undefined ? overrides.processedByBatchId : null,
  };
}

async function seedOwnerStaffRole(uid = OWNER_UID, overrides = {}) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("staff_roles").doc(uid).set({
      role: "OWNER",
      isActive: true,
      status: "ACTIVE",
      email: OWNER_EMAIL,
      ...overrides,
    });
  });
}

function getLegitimateOwnerDb() {
  return testEnv
    .authenticatedContext(OWNER_UID, {
      email: OWNER_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function getAndroidIngestorDb() {
  return testEnv
    .authenticatedContext(ANDROID_INGESTOR_UID, { ingest_source: "ANDROID_APP" })
    .firestore();
}

function getWebIngestorDb() {
  return testEnv
    .authenticatedContext(WEB_INGESTOR_UID, { ingest_source: "PUBLIC_WEB" })
    .firestore();
}

before(async () => {
  const rules = fs.readFileSync("./firestore.analytics.proposed.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

// ==================== 1. Guest & Non-Owner Isolation ====================

test("Unauthenticated guest CANNOT create, read, or list visit events or stats", async () => {
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const eventId = sha256Hex("guest-attempt-1");

  await assertFails(
    guestDb.collection("analytics_visit_events").doc(eventId).set(makePendingEvent(eventId))
  );
  await assertFails(guestDb.collection("analytics_visit_events").get());
  await assertFails(guestDb.collection("analytics_content_stats").get());
  await assertFails(guestDb.collection("analytics_daily_stats").get());
  await assertFails(guestDb.collection("analytics_meta").doc("global_summary").get());
  await assertFails(guestDb.collection("analytics_rollup_batches").get());
});

// ==================== 2. Hardened OWNER Privilege Enforcement ====================

test("Hardened OWNER rule rejects unverified email, wrong UID, missing/disabled/suspended staff doc, and non-owner staff", async () => {
  // Seed active OWNER doc for legitimate OWNER_UID AND also test spoofed UID with OWNER doc
  await seedOwnerStaffRole(OWNER_UID);
  await seedOwnerStaffRole(WRONG_OWNER_UID);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("staff_roles").doc(STAFF_UID).set({
      role: "EDITOR",
      isActive: true,
      status: "ACTIVE",
    });
  });

  // A. Legitimate OWNER (correct UID + verified email + active staff_roles OWNER doc) -> SUCCEEDS
  const ownerDb = getLegitimateOwnerDb();
  await assertSucceeds(ownerDb.collection("analytics_content_stats").get());
  await assertSucceeds(ownerDb.collection("analytics_visit_events").get());

  // B. Correct UID + official email WITHOUT email_verified claim -> FAILS
  const missingVerifiedDb = testEnv
    .authenticatedContext(OWNER_UID, { email: OWNER_EMAIL })
    .firestore();
  await assertFails(missingVerifiedDb.collection("analytics_content_stats").get());

  // C. Correct UID + official email with email_verified: false -> FAILS
  const unverifiedEmailDb = testEnv
    .authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: false })
    .firestore();
  await assertFails(unverifiedEmailDb.collection("analytics_content_stats").get());

  // D. Official email + email_verified: true + active staff doc, but WRONG UID -> FAILS
  const wrongUidDb = testEnv
    .authenticatedContext(WRONG_OWNER_UID, { email: OWNER_EMAIL, email_verified: true })
    .firestore();
  await assertFails(wrongUidDb.collection("analytics_content_stats").get());
  await assertFails(wrongUidDb.collection("analytics_visit_events").get());

  // E. Active non-owner staff (EDITOR) & regular citizen -> FAIL
  const staffDb = testEnv
    .authenticatedContext(STAFF_UID, { email: "editor@example.com", email_verified: true })
    .firestore();
  const citizenDb = testEnv
    .authenticatedContext(GUEST_UID, { email: "citizen@example.com", email_verified: true })
    .firestore();
  await assertFails(staffDb.collection("analytics_content_stats").get());
  await assertFails(staffDb.collection("analytics_daily_stats").get());
  await assertFails(staffDb.collection("analytics_visit_events").get());
  await assertFails(citizenDb.collection("analytics_content_stats").get());

  // F. Disabled OWNER (isActive: false) -> FAILS
  await seedOwnerStaffRole(OWNER_UID, { isActive: false });
  await assertFails(ownerDb.collection("analytics_content_stats").get());

  // G. Suspended OWNER (isActive: true, status: SUSPENDED) -> FAILS
  await seedOwnerStaffRole(OWNER_UID, { isActive: true, status: "SUSPENDED" });
  await assertFails(ownerDb.collection("analytics_content_stats").get());

  // H. Demoted role (isActive: true, role: EDITOR) -> FAILS
  await seedOwnerStaffRole(OWNER_UID, { isActive: true, status: "ACTIVE", role: "EDITOR" });
  await assertFails(ownerDb.collection("analytics_content_stats").get());

  // I. Missing staff_roles/{OWNER_UID} document altogether -> FAILS
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("staff_roles").doc(OWNER_UID).delete();
  });
  await assertFails(ownerDb.collection("analytics_content_stats").get());
});

// ==================== 3. Source Isolation & Worker Identity Spoofing ====================

test("Source isolation: Android and Web ingestors are strictly locked to their own source and cannot spoof or read", async () => {
  const androidIngestorDb = getAndroidIngestorDb();
  const webIngestorDb = getWebIngestorDb();

  // Valid Android event
  const validAndroidId = sha256Hex("android-valid-1");
  await assertSucceeds(
    androidIngestorDb
      .collection("analytics_visit_events")
      .doc(validAndroidId)
      .set(makePendingEvent(validAndroidId, { source: "ANDROID_APP" }))
  );

  // Android ingestor spoofing PUBLIC_WEB -> FAILS
  const spoofWebId = sha256Hex("android-spoof-web-1");
  await assertFails(
    androidIngestorDb
      .collection("analytics_visit_events")
      .doc(spoofWebId)
      .set(makePendingEvent(spoofWebId, { source: "PUBLIC_WEB" }))
  );

  // Valid Web event using canonical BIO_PROFILE ID: counselor_hanafy_official
  const validWebId = sha256Hex("web-valid-bio-1");
  await assertSucceeds(
    webIngestorDb
      .collection("analytics_visit_events")
      .doc(validWebId)
      .set(
        makePendingEvent(validWebId, {
          source: "PUBLIC_WEB",
          targetType: "BIO_PROFILE",
          targetId: "counselor_hanafy_official",
        })
      )
  );

  // Web ingestor spoofing ANDROID_APP -> FAILS
  const spoofAndroidId = sha256Hex("web-spoof-android-1");
  await assertFails(
    webIngestorDb
      .collection("analytics_visit_events")
      .doc(spoofAndroidId)
      .set(makePendingEvent(spoofAndroidId, { source: "ANDROID_APP" }))
  );

  // Forged Worker identity (Android UID with Web claim, or random UID with ingest_source claim) -> FAILS
  const mismatchedClaimDb = testEnv
    .authenticatedContext(ANDROID_INGESTOR_UID, { ingest_source: "PUBLIC_WEB" })
    .firestore();
  const randomClaimDb = testEnv
    .authenticatedContext("attacker_uid", { ingest_source: "ANDROID_APP" })
    .firestore();
  const forgedId1 = sha256Hex("forged-worker-1");
  const forgedId2 = sha256Hex("forged-worker-2");
  await assertFails(
    mismatchedClaimDb
      .collection("analytics_visit_events")
      .doc(forgedId1)
      .set(makePendingEvent(forgedId1, { source: "PUBLIC_WEB" }))
  );
  await assertFails(
    randomClaimDb
      .collection("analytics_visit_events")
      .doc(forgedId2)
      .set(makePendingEvent(forgedId2, { source: "ANDROID_APP" }))
  );

  // Ingestors CANNOT read, update, delete events, or touch stats/batches
  await assertFails(androidIngestorDb.collection("analytics_visit_events").doc(validAndroidId).get());
  await assertFails(
    androidIngestorDb.collection("analytics_visit_events").doc(validAndroidId).update({ state: "COMMITTED" })
  );
  await assertFails(androidIngestorDb.collection("analytics_visit_events").doc(validAndroidId).delete());
  await assertFails(
    androidIngestorDb.collection("analytics_content_stats").doc("OFFICIAL_ENTITY__entity_enn_network").set({ totalViews: 1 })
  );
});

// ==================== 4. Canonical Target Allowlist & Event Schema Parity ====================

test("Canonical target allowlist accepts all 11 screens, 12 entities, counselor_hanafy_official, and rejects unapproved/legacy IDs", async () => {
  const androidIngestorDb = getAndroidIngestorDb();

  // Verify legacy/wrong BIO_PROFILE ID ("counselor_profile") is REJECTED
  const legacyBioId = sha256Hex("legacy-bio-profile");
  await assertFails(
    androidIngestorDb
      .collection("analytics_visit_events")
      .doc(legacyBioId)
      .set(
        makePendingEvent(legacyBioId, {
          targetType: "BIO_PROFILE",
          targetId: "counselor_profile",
        })
      )
  );

  // Verify unapproved screen & unapproved entity & path traversal are REJECTED
  const badScreenId = sha256Hex("bad-screen");
  const badEntityId = sha256Hex("bad-entity");
  const badNewsId = sha256Hex("bad-news");
  await assertFails(
    androidIngestorDb
      .collection("analytics_visit_events")
      .doc(badScreenId)
      .set(makePendingEvent(badScreenId, { targetType: "APP_SCREEN", targetId: "ADMIN_DASHBOARD" }))
  );
  await assertFails(
    androidIngestorDb
      .collection("analytics_visit_events")
      .doc(badEntityId)
      .set(makePendingEvent(badEntityId, { targetType: "OFFICIAL_ENTITY", targetId: "entity_unknown_fake" }))
  );
  await assertFails(
    androidIngestorDb
      .collection("analytics_visit_events")
      .doc(badNewsId)
      .set(makePendingEvent(badNewsId, { targetType: "NEWS_POST", targetId: "../traversal" }))
  );

  // Verify all 11 approved screens and all 12 official entities are ACCEPTED
  for (const screen of APPROVED_SCREENS) {
    const eid = sha256Hex(`screen-${screen}`);
    await assertSucceeds(
      androidIngestorDb
        .collection("analytics_visit_events")
        .doc(eid)
        .set(makePendingEvent(eid, { targetType: "APP_SCREEN", targetId: screen }))
    );
  }
  for (const entity of APPROVED_ENTITIES) {
    const eid = sha256Hex(`entity-${entity}`);
    await assertSucceeds(
      androidIngestorDb
        .collection("analytics_visit_events")
        .doc(eid)
        .set(makePendingEvent(eid, { targetType: "OFFICIAL_ENTITY", targetId: entity }))
    );
  }

  // Verify duplicate overwrite, invalid eventId, future/stale timestamps, pre-committed state, and extra fields FAIL
  const dupId = sha256Hex("dup-event-1");
  await assertSucceeds(
    androidIngestorDb.collection("analytics_visit_events").doc(dupId).set(makePendingEvent(dupId))
  );
  await assertFails(
    androidIngestorDb.collection("analytics_visit_events").doc(dupId).set(makePendingEvent(dupId))
  );
  await assertFails(
    androidIngestorDb.collection("analytics_visit_events").doc("short_id").set(makePendingEvent("short_id"))
  );
  const futureId = sha256Hex("future-ts");
  await assertFails(
    androidIngestorDb
      .collection("analytics_visit_events")
      .doc(futureId)
      .set(makePendingEvent(futureId, { createdAt: new Date(Date.now() + 120000) }))
  );
  const staleId = sha256Hex("stale-ts");
  await assertFails(
    androidIngestorDb
      .collection("analytics_visit_events")
      .doc(staleId)
      .set(makePendingEvent(staleId, { createdAt: new Date(Date.now() - 10 * 60 * 1000) }))
  );
  const preCommittedId = sha256Hex("pre-committed");
  await assertFails(
    androidIngestorDb
      .collection("analytics_visit_events")
      .doc(preCommittedId)
      .set(makePendingEvent(preCommittedId, { state: "COMMITTED" }))
  );
  const extraFieldId = sha256Hex("extra-field");
  await assertFails(
    androidIngestorDb
      .collection("analytics_visit_events")
      .doc(extraFieldId)
      .set({ ...makePendingEvent(extraFieldId), rawIp: "1.2.3.4" })
  );
});

// ==================== 5. Full Atomic Multi-Doc Aggregation Commit ====================

test("Atomic multi-document aggregation batch commits stats, events, summary, lock, and receipt together; standalone updates fail", async () => {
  await seedOwnerStaffRole(OWNER_UID);
  const androidDb = getAndroidIngestorDb();
  const webDb = getWebIngestorDb();
  const ownerDb = getLegitimateOwnerDb();

  const ev1 = sha256Hex("atomic-ev-1");
  const ev2 = sha256Hex("atomic-ev-2");
  const ev3 = sha256Hex("atomic-ev-3");

  await assertSucceeds(
    androidDb
      .collection("analytics_visit_events")
      .doc(ev1)
      .set(makePendingEvent(ev1, { source: "ANDROID_APP", targetType: "OFFICIAL_ENTITY", targetId: "entity_enn_network" }))
  );
  await assertSucceeds(
    webDb
      .collection("analytics_visit_events")
      .doc(ev2)
      .set(makePendingEvent(ev2, { source: "PUBLIC_WEB", targetType: "OFFICIAL_ENTITY", targetId: "entity_enn_network" }))
  );
  await assertSucceeds(
    webDb
      .collection("analytics_visit_events")
      .doc(ev3)
      .set(makePendingEvent(ev3, { source: "PUBLIC_WEB", targetType: "BIO_PROFILE", targetId: "counselor_hanafy_official" }))
  );

  // Standalone event update WITHOUT atomic batch receipt & global_summary MUST FAIL
  await assertFails(
    ownerDb.collection("analytics_visit_events").doc(ev1).update({
      state: "COMMITTED",
      processedAt: new Date(Date.now() - 1000),
      processedByBatchId: "batch_orphan_001",
    })
  );

  // Atomic batch #1 matching OwnerAnalyticsAggregator.kt exact schema
  const now = Date.now() - 1000;
  const batchId1 = "batch_20261124_001";
  const batch1 = ownerDb.batch();

  batch1.set(ownerDb.collection("analytics_meta").doc("aggregator_lock"), {
    lockOwnerDeviceId: "owner_phone_primary",
    acquiredAtMillis: now,
    leaseExpiresAtMillis: now + 90_000,
  });

  batch1.set(ownerDb.collection("analytics_content_stats").doc("OFFICIAL_ENTITY__entity_enn_network"), {
    targetKey: "OFFICIAL_ENTITY__entity_enn_network",
    targetType: "OFFICIAL_ENTITY",
    targetId: "entity_enn_network",
    displayName: "شبكة أخبار مصر الآن (ENN)",
    totalViews: 2,
    androidViews: 1,
    webViews: 1,
    lastViewedAtMillis: now,
    lastBatchId: batchId1,
  });

  batch1.set(ownerDb.collection("analytics_content_stats").doc("BIO_PROFILE__counselor_hanafy_official"), {
    targetKey: "BIO_PROFILE__counselor_hanafy_official",
    targetType: "BIO_PROFILE",
    targetId: "counselor_hanafy_official",
    displayName: "الملف المهني الرسمي — المستشار د. محمد صالح حنفي",
    totalViews: 1,
    androidViews: 0,
    webViews: 1,
    lastViewedAtMillis: now,
    lastBatchId: batchId1,
  });

  batch1.set(ownerDb.collection("analytics_daily_stats").doc("2026-11-24__OFFICIAL_ENTITY__entity_enn_network"), {
    docId: "2026-11-24__OFFICIAL_ENTITY__entity_enn_network",
    cairoDate: "2026-11-24",
    targetKey: "OFFICIAL_ENTITY__entity_enn_network",
    targetType: "OFFICIAL_ENTITY",
    targetId: "entity_enn_network",
    totalViews: 2,
    androidViews: 1,
    webViews: 1,
    lastBatchId: batchId1,
  });

  batch1.set(ownerDb.collection("analytics_daily_stats").doc("2026-11-24__BIO_PROFILE__counselor_hanafy_official"), {
    docId: "2026-11-24__BIO_PROFILE__counselor_hanafy_official",
    cairoDate: "2026-11-24",
    targetKey: "BIO_PROFILE__counselor_hanafy_official",
    targetType: "BIO_PROFILE",
    targetId: "counselor_hanafy_official",
    totalViews: 1,
    androidViews: 0,
    webViews: 1,
    lastBatchId: batchId1,
  });

  batch1.set(ownerDb.collection("analytics_meta").doc("global_summary"), {
    totalViews: 3,
    androidViews: 1,
    webViews: 2,
    lastCommittedBatchId: batchId1,
    lastAggregatedAtMillis: now,
    totalCommittedBatches: 1,
  });

  for (const eid of [ev1, ev2, ev3]) {
    batch1.update(ownerDb.collection("analytics_visit_events").doc(eid), {
      state: "COMMITTED",
      processedAt: new Date(now),
      processedByBatchId: batchId1,
    });
  }

  batch1.set(ownerDb.collection("analytics_rollup_batches").doc(batchId1), {
    batchId: batchId1,
    eventCount: 3,
    committedEventCount: 3,
    ignoredEventCount: 0,
    totalViewsDelta: 3,
    androidViewsDelta: 1,
    webViewsDelta: 2,
    committedAt: new Date(now),
    deviceId: "owner_phone_primary",
    processedEventIds: [ev1, ev2, ev3],
  });

  await assertSucceeds(batch1.commit());

  // Atomic batch #2 (monotonic update on existing content/daily/global_summary) -> SUCCEEDS
  const ev4 = sha256Hex("atomic-ev-4");
  await assertSucceeds(
    androidDb
      .collection("analytics_visit_events")
      .doc(ev4)
      .set(makePendingEvent(ev4, { source: "ANDROID_APP", targetType: "OFFICIAL_ENTITY", targetId: "entity_enn_network" }))
  );

  const now2 = now + 500;
  const batchId2 = "batch_20261124_002";
  const batch2 = ownerDb.batch();

  batch2.set(ownerDb.collection("analytics_content_stats").doc("OFFICIAL_ENTITY__entity_enn_network"), {
    targetKey: "OFFICIAL_ENTITY__entity_enn_network",
    targetType: "OFFICIAL_ENTITY",
    targetId: "entity_enn_network",
    displayName: "شبكة أخبار مصر الآن (ENN)",
    totalViews: 3,
    androidViews: 2,
    webViews: 1,
    lastViewedAtMillis: now2,
    lastBatchId: batchId2,
  });
  batch2.set(ownerDb.collection("analytics_daily_stats").doc("2026-11-24__OFFICIAL_ENTITY__entity_enn_network"), {
    docId: "2026-11-24__OFFICIAL_ENTITY__entity_enn_network",
    cairoDate: "2026-11-24",
    targetKey: "OFFICIAL_ENTITY__entity_enn_network",
    targetType: "OFFICIAL_ENTITY",
    targetId: "entity_enn_network",
    totalViews: 3,
    androidViews: 2,
    webViews: 1,
    lastBatchId: batchId2,
  });
  batch2.set(ownerDb.collection("analytics_meta").doc("global_summary"), {
    totalViews: 4,
    androidViews: 2,
    webViews: 2,
    lastCommittedBatchId: batchId2,
    lastAggregatedAtMillis: now2,
    totalCommittedBatches: 2,
  });
  batch2.update(ownerDb.collection("analytics_visit_events").doc(ev4), {
    state: "COMMITTED",
    processedAt: new Date(now2),
    processedByBatchId: batchId2,
  });
  batch2.set(ownerDb.collection("analytics_rollup_batches").doc(batchId2), {
    batchId: batchId2,
    eventCount: 1,
    committedEventCount: 1,
    ignoredEventCount: 0,
    totalViewsDelta: 1,
    androidViewsDelta: 1,
    webViewsDelta: 0,
    committedAt: new Date(now2),
    deviceId: "owner_phone_primary",
    processedEventIds: [ev4],
  });

  await assertSucceeds(batch2.commit());

  // Re-transitioning an already COMMITTED event MUST FAIL even inside a batch
  const replayBatch = ownerDb.batch();
  replayBatch.set(ownerDb.collection("analytics_meta").doc("global_summary"), {
    totalViews: 5,
    androidViews: 3,
    webViews: 2,
    lastCommittedBatchId: "batch_replay_999",
    lastAggregatedAtMillis: now2 + 100,
    totalCommittedBatches: 3,
  });
  replayBatch.update(ownerDb.collection("analytics_visit_events").doc(ev4), {
    state: "COMMITTED",
    processedAt: new Date(now2 + 100),
    processedByBatchId: "batch_replay_999",
  });
  replayBatch.set(ownerDb.collection("analytics_rollup_batches").doc("batch_replay_999"), {
    batchId: "batch_replay_999",
    eventCount: 1,
    committedEventCount: 1,
    ignoredEventCount: 0,
    totalViewsDelta: 1,
    androidViewsDelta: 1,
    webViewsDelta: 0,
    committedAt: new Date(now2 + 100),
    deviceId: "owner_phone_primary",
    processedEventIds: [ev4],
  });
  await assertFails(replayBatch.commit());
});

// ==================== 6. Stats Monotonicity, Anti-Replay, Lock Bounds & Immutability ====================

test("Stats rules reject negative values, decrements, sum mismatches, >20 jumps, replayed batchIds, and receipt/stats deletion", async () => {
  await seedOwnerStaffRole(OWNER_UID);
  const ownerDb = getLegitimateOwnerDb();
  const now = Date.now() - 1000;

  // Seed baseline valid stats + receipt + summary
  const baseBatchId = "batch_base_0001";
  const baseEv = sha256Hex("base-ev-1");
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("analytics_content_stats").doc("APP_SCREEN__PUBLIC_HOME").set({
      targetKey: "APP_SCREEN__PUBLIC_HOME",
      targetType: "APP_SCREEN",
      targetId: "PUBLIC_HOME",
      displayName: "الصفحة الرئيسية",
      totalViews: 10,
      androidViews: 8,
      webViews: 2,
      lastViewedAtMillis: now,
      lastBatchId: baseBatchId,
    });
    await db.collection("analytics_meta").doc("global_summary").set({
      totalViews: 10,
      androidViews: 8,
      webViews: 2,
      lastCommittedBatchId: baseBatchId,
      lastAggregatedAtMillis: now,
      totalCommittedBatches: 1,
    });
    await db.collection("analytics_rollup_batches").doc(baseBatchId).set({
      batchId: baseBatchId,
      eventCount: 1,
      committedEventCount: 1,
      ignoredEventCount: 0,
      totalViewsDelta: 1,
      androidViewsDelta: 1,
      webViewsDelta: 0,
      committedAt: new Date(now),
      deviceId: "owner_phone_1",
      processedEventIds: [baseEv],
    });
  });

  // Helper to attempt a malformed content_stats update paired with a receipt
  async function attemptContentStatsUpdate(batchId, contentPatch, summaryPatch = null) {
    const b = ownerDb.batch();
    b.set(ownerDb.collection("analytics_content_stats").doc("APP_SCREEN__PUBLIC_HOME"), {
      targetKey: "APP_SCREEN__PUBLIC_HOME",
      targetType: "APP_SCREEN",
      targetId: "PUBLIC_HOME",
      displayName: "الصفحة الرئيسية",
      totalViews: 11,
      androidViews: 9,
      webViews: 2,
      lastViewedAtMillis: now + 100,
      lastBatchId: batchId,
      ...contentPatch,
    });
    b.set(ownerDb.collection("analytics_meta").doc("global_summary"), {
      totalViews: 11,
      androidViews: 9,
      webViews: 2,
      lastCommittedBatchId: batchId,
      lastAggregatedAtMillis: now + 100,
      totalCommittedBatches: 2,
      ...(summaryPatch || {}),
    });
    if (batchId !== baseBatchId) {
      b.set(ownerDb.collection("analytics_rollup_batches").doc(batchId), {
        batchId,
        eventCount: 1,
        committedEventCount: 1,
        ignoredEventCount: 0,
        totalViewsDelta: 1,
        androidViewsDelta: 1,
        webViewsDelta: 0,
        committedAt: new Date(now + 100),
        deviceId: "owner_phone_1",
        processedEventIds: [sha256Hex(`ev-${batchId}`)],
      });
    }
    return b.commit();
  }

  // A. Negative views -> FAILS
  await assertFails(attemptContentStatsUpdate("batch_neg_001", { totalViews: -5, androidViews: -5, webViews: 0 }));

  // B. Decrementing views (10 -> 9) -> FAILS
  await assertFails(attemptContentStatsUpdate("batch_dec_001", { totalViews: 9, androidViews: 7, webViews: 2 }));

  // C. Sum mismatch (totalViews != androidViews + webViews) -> FAILS
  await assertFails(attemptContentStatsUpdate("batch_sum_001", { totalViews: 15, androidViews: 9, webViews: 2 }));

  // D. Single-batch jump > 20 views (10 -> 50) -> FAILS
  await assertFails(attemptContentStatsUpdate("batch_jump_001", { totalViews: 50, androidViews: 48, webViews: 2 }));

  // E. Replaying the same lastBatchId -> FAILS
  await assertFails(attemptContentStatsUpdate(baseBatchId, { totalViews: 11, androidViews: 9, webViews: 2 }));

  // F. Global summary delta mismatch vs batch receipt -> FAILS
  await assertFails(
    attemptContentStatsUpdate(
      "batch_delta_mismatch",
      { totalViews: 11, androidViews: 9, webViews: 2 },
      { totalViews: 25, androidViews: 23, webViews: 2 }
    )
  );

  // G. Aggregator lock lease exceeding 5 minutes (300,000 ms) -> FAILS
  await assertFails(
    ownerDb.collection("analytics_meta").doc("aggregator_lock").set({
      lockOwnerDeviceId: "owner_phone_1",
      acquiredAtMillis: now,
      leaseExpiresAtMillis: now + 600_000,
    })
  );

  // H. Receipt immutability & non-deletable stats/summary
  await assertFails(ownerDb.collection("analytics_rollup_batches").doc(baseBatchId).update({ eventCount: 99 }));
  await assertFails(ownerDb.collection("analytics_rollup_batches").doc(baseBatchId).delete());
  await assertFails(ownerDb.collection("analytics_content_stats").doc("APP_SCREEN__PUBLIC_HOME").delete());
  await assertFails(ownerDb.collection("analytics_meta").doc("global_summary").delete());
});

// ==================== 7. Event-to-Batch-Receipt Membership on Safe Deletion ====================

test("Safe deletion REQUIRES eventId membership inside analytics_rollup_batches/{processedByBatchId}.processedEventIds", async () => {
  await seedOwnerStaffRole(OWNER_UID);
  const androidDb = getAndroidIngestorDb();
  const ownerDb = getLegitimateOwnerDb();
  const now = Date.now() - 1000;

  const pendingEventId = sha256Hex("delete-pending-ev");
  const unlinkedCommittedId = sha256Hex("delete-unlinked-ev");
  const verifiedCommittedId = sha256Hex("delete-verified-ev");
  const otherReceiptEventId = sha256Hex("other-receipt-ev");

  // 1. Pending event CANNOT be deleted
  await assertSucceeds(
    androidDb.collection("analytics_visit_events").doc(pendingEventId).set(makePendingEvent(pendingEventId))
  );
  await assertFails(ownerDb.collection("analytics_visit_events").doc(pendingEventId).delete());

  // 2. Seed a COMMITTED event pointing to a REAL receipt that does NOT list this eventId
  const unrelatedBatchId = "batch_unrelated_001";
  const validBatchId = "batch_verified_002";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("analytics_rollup_batches").doc(unrelatedBatchId).set({
      batchId: unrelatedBatchId,
      eventCount: 1,
      committedEventCount: 1,
      ignoredEventCount: 0,
      totalViewsDelta: 1,
      androidViewsDelta: 1,
      webViewsDelta: 0,
      committedAt: new Date(now),
      deviceId: "owner_phone_1",
      processedEventIds: [otherReceiptEventId], // NOTE: unlinkedCommittedId is NOT here!
    });
    await db.collection("analytics_visit_events").doc(unlinkedCommittedId).set(
      makePendingEvent(unlinkedCommittedId, {
        state: "COMMITTED",
        processedAt: new Date(now),
        processedByBatchId: unrelatedBatchId,
      })
    );

    await db.collection("analytics_rollup_batches").doc(validBatchId).set({
      batchId: validBatchId,
      eventCount: 1,
      committedEventCount: 1,
      ignoredEventCount: 0,
      totalViewsDelta: 1,
      androidViewsDelta: 1,
      webViewsDelta: 0,
      committedAt: new Date(now),
      deviceId: "owner_phone_1",
      processedEventIds: [verifiedCommittedId],
    });
    await db.collection("analytics_visit_events").doc(verifiedCommittedId).set(
      makePendingEvent(verifiedCommittedId, {
        state: "COMMITTED",
        processedAt: new Date(now),
        processedByBatchId: validBatchId,
      })
    );
  });

  // Deletion MUST FAIL when receipt exists but does NOT include unlinkedCommittedId
  await assertFails(ownerDb.collection("analytics_visit_events").doc(unlinkedCommittedId).delete());

  // Deletion MUST SUCCEED when receipt exists AND explicitly lists verifiedCommittedId
  await assertSucceeds(ownerDb.collection("analytics_visit_events").doc(verifiedCommittedId).delete());

  // Verify Kotlin repository queries succeed for legitimate OWNER
  await assertSucceeds(
    ownerDb.collection("analytics_visit_events").where("state", "==", "PENDING").limit(20).get()
  );
  await assertSucceeds(
    ownerDb
      .collection("analytics_visit_events")
      .where("processedAt", "<", new Date(Date.now() - 7 * 24 * 60 * 60 * 1000))
      .limit(50)
      .get()
  );
});
