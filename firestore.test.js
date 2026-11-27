const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_uid_1";
const EDITOR_UID = "editor_uid_2";
const EDITORIAL_MGR_UID = "manager_uid_3";
const SECRETARY_UID = "secretary_uid_4";
const RANDOM_USER_UID = "user_uid_5";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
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
    // Seed staff roles via admin context
    await testEnv.withSecurityRulesDisabled(async (context) => {
      const db = context.firestore();
      await db.collection("staff_roles").doc(OWNER_UID).set({
        role: "OWNER",
        fullName: "المستشار د. محمد صالح حنفي",
        isActive: true,
      });
      await db.collection("staff_roles").doc(EDITORIAL_MGR_UID).set({
        role: "EDITORIAL_MANAGER",
        fullName: "المدير التحريري",
        isActive: true,
      });
      await db.collection("staff_roles").doc(EDITOR_UID).set({
        role: "EDITOR",
        fullName: "المحرر الصحفي",
        isActive: true,
      });
      await db.collection("staff_roles").doc(SECRETARY_UID).set({
        role: "SECRETARY",
        fullName: "سكرتير المكتب",
        isActive: true,
      });
      // Seed a draft news and a published news
      await db.collection("news").doc("published_1").set({
        title: "بيان رسمي منشور",
        summary: "ملخص البيان",
        isDraft: false,
      });
      await db.collection("news").doc("draft_1").set({
        title: "مسودة داخلية",
        summary: "ملخص المسودة",
        isDraft: true,
      });
    });
  }
});

test("Public: can read published news", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("news").doc("published_1").get());
});

test("Public: CANNOT read draft news", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("news").doc("draft_1").get());
});

test("Public: CANNOT read citizen complaints", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("citizen_complaints").get());
});

test("Public: CANNOT read internal office tasks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("office_tasks").get());
});

test("Public: CAN create consultation with valid payload", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(
    unauthDb.collection("consultations").add({
      clientName: "أحمد بن عبد العزيز",
      details: "طلب استشارة إعلامية لإدارة السمعة والمخاطر",
    })
  );
});

test("Public: CANNOT create consultation with oversized name (>100 chars)", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("consultations").add({
      clientName: "أ".repeat(105),
      details: "تفاصيل عادية",
    })
  );
});

test("Non-owner: CANNOT create or elevate role in staff_roles", async () => {
  const randomDb = testEnv.authenticatedContext(RANDOM_USER_UID).firestore();
  await assertFails(
    randomDb.collection("staff_roles").doc(RANDOM_USER_UID).set({
      role: "OWNER",
      isActive: true,
    })
  );
});

test("Editor: can create a draft news", async () => {
  const editorDb = testEnv.authenticatedContext(EDITOR_UID).firestore();
  await assertSucceeds(
    editorDb.collection("news").add({
      title: "خبر صحفي جديد",
      summary: "ملخص الخبر",
      isDraft: true,
    })
  );
});

test("Editor: CANNOT publish a news item directly (isDraft must be true)", async () => {
  const editorDb = testEnv.authenticatedContext(EDITOR_UID).firestore();
  await assertFails(
    editorDb.collection("news").add({
      title: "محاولة نشر مباشر غير مصرح",
      summary: "ملخص",
      isDraft: false,
    })
  );
});

test("Editorial Manager: CAN publish news (isDraft: false)", async () => {
  const managerDb = testEnv.authenticatedContext(EDITORIAL_MGR_UID).firestore();
  await assertSucceeds(
    managerDb.collection("news").doc("draft_1").update({
      isDraft: false,
    })
  );
});

test("Daily Wisdom: Public can read published wisdom, CANNOT read unpublished draft", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("daily_wisdom").doc("w_pub").set({
      text: "حكمة منشورة للجميع",
      author: "المستشار د. محمد صالح حنفي",
      category: "الحكمة الإنسانية",
      isPublished: true,
      sequenceOrder: 1,
    });
    await db.collection("daily_wisdom").doc("w_draft").set({
      text: "حكمة قيد المعاينة",
      author: "غير منشور",
      category: "القيادة",
      isPublished: false,
      sequenceOrder: 2,
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("daily_wisdom").doc("w_pub").get());
  await assertFails(unauthDb.collection("daily_wisdom").doc("w_draft").get());
});

test("Daily Wisdom: Non-owner CANNOT create, update, or delete wisdom; OWNER CAN", async () => {
  const secretaryDb = testEnv.authenticatedContext(SECRETARY_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();

  await assertFails(
    secretaryDb.collection("daily_wisdom").doc("w_new").set({
      text: "محاولة إضافة من غير المالك",
      isPublished: true,
    })
  );

  await assertSucceeds(
    ownerDb.collection("daily_wisdom").doc("w_owner").set({
      text: "حكمة جديدة معتمدة من المالك",
      author: "المستشار د. محمد صالح حنفي",
      category: "القيادة",
      dailyMessage: "رسالة إنسانية واضحة تربط الفكرة بواقع اليوم.",
      dailyChallenge: "أنجز خطوة واحدة مؤجلة في 15 دقيقة اليوم.",
      motivationalClosing: "الخطوة الهادئة المستمرة تصنع فارقاً حقيقياً.",
      challengeCategory: "الانضباط وإدارة الوقت",
      isPublished: true,
      sequenceOrder: 10,
    })
  );

  await assertFails(
    secretaryDb.collection("daily_wisdom").doc("w_owner").delete()
  );

  await assertSucceeds(
    ownerDb.collection("daily_wisdom").doc("w_owner").delete()
  );
});

