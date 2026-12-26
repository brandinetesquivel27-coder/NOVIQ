const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_01";
const BOB_UID = "bob_student_02";
const TODAY_KEY = "2026-11-29";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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
  }
});

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("daily_usage")
      .doc(TODAY_KEY)
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("study_sessions")
      .get()
  );
});

test("UserProfile: owner can create and update allowed fields, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Lucia Quispe",
      gradeLevel: "4° Secundaria",
      preferredSubject: "FISICA",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredSubject: "MATEMATICA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isPro: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user access
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("DailyUsage: per-user quota enforces limits and prevents client quota tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const usageRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("daily_usage")
    .doc(TODAY_KEY);

  await assertSucceeds(
    usageRef.set({
      userId: ALICE_UID,
      dateKey: TODAY_KEY,
      textMessagesUsed: 1,
      voiceTurnsUsed: 0,
      dailyTextLimit: 30,
      dailyVoiceLimit: 15,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid increment by +1
  await assertSucceeds(
    usageRef.update({
      textMessagesUsed: 2,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Reject tampering dailyTextLimit
  await assertFails(
    usageRef.update({
      dailyTextLimit: 999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject decrementing usage counter
  await assertFails(
    usageRef.update({
      textMessagesUsed: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("daily_usage")
      .doc(TODAY_KEY)
      .get()
  );
});

test("StudySessions and Messages: owner CRUD succeeds, parent gate & cross-user isolation hold", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const sessionRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("study_sessions")
    .doc("session_1");

  await assertSucceeds(
    sessionRef.set({
      userId: ALICE_UID,
      title: "Leyes de Newton",
      subject: "FISICA",
      mode: "TEXT",
      messageCount: 1,
      lastPreview: "¿Por qué se mueve el bloque?",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    sessionRef.collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      sender: "USER",
      content: "¿Por qué se mueve un bloque si aplico fuerza?",
      pedagogicalMode: "STEP_BY_STEP",
      hasImageAttachment: false,
      createdAt: created,
    })
  );

  // Orphaned message under non-existent session fails parent exists() gate
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("study_sessions")
      .doc("non_existent_session")
      .collection("messages")
      .doc("msg_orphan")
      .set({
        userId: ALICE_UID,
        sender: "USER",
        content: "Orphan message",
        pedagogicalMode: "GENERAL",
        hasImageAttachment: false,
        createdAt: created,
      })
  );

  // List sessions and messages works for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("study_sessions").get()
  );
  await assertSucceeds(sessionRef.collection("messages").get());

  // Tutor message with visual guide and voice metadata succeeds
  await assertSucceeds(
    sessionRef.collection("messages").doc("msg_tutor_visual").set({
      userId: ALICE_UID,
      sender: "TUTOR",
      content: "Diagrama de cuerpo libre paso a paso.",
      pedagogicalMode: "GUIDED_LEARNING",
      hasImageAttachment: false,
      wasVoiceInput: true,
      visualGuidePath: "/data/user/0/com.example/files/noviq_visual_guides/u1/guide_1.png",
      visualGuideCaption: "Guía visual educativa",
      createdAt: created,
    })
  );

  // Owner can update visual guide fields and edit content while immutable fields remain fixed
  await assertSucceeds(
    sessionRef.collection("messages").doc("msg_tutor_visual").update({
      visualGuidePath: "",
      visualGuideCaption: "",
      visualGuideError: "Servicio ocupado temporalmente.",
    })
  );
  await assertSucceeds(
    sessionRef.collection("messages").doc("msg_1").update({
      content: "¿Por qué se acelera un bloque si aplico fuerza?",
      isEdited: true,
    })
  );

  // Reject mutating immutable sender or cross-user update
  await assertFails(
    sessionRef.collection("messages").doc("msg_1").update({
      sender: "TUTOR",
    })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("study_sessions")
      .doc("session_1")
      .collection("messages")
      .doc("msg_1")
      .update({
        content: "Tampered",
      })
  );

  // Cross-user list denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("study_sessions").get()
  );
});

test("LibraryItems: owner can create, list, and delete; cross-user and ghost fields denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 4000);

  const itemRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("library_items")
    .doc("note_1");

  await assertSucceeds(
    itemRef.set({
      userId: ALICE_UID,
      title: "Fórmula cuadrática",
      content: "x = (-b ± √(b² - 4ac)) / 2a",
      subject: "MATEMATICA",
      sourceSessionId: "session_1",
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("library_items").get()
  );

  // Cross-user read & delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("library_items").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("library_items")
      .doc("note_1")
      .delete()
  );

  await assertSucceeds(itemRef.delete());
});

test("QuotaWindows: enforces 5-hour rechargeable, daily, and weekly quotas without tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const sixHoursAgoMillis = Date.now() - 6 * 3600 * 1000;
  const weekKey = "2026-W48";

  const quotaRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("quota_windows")
    .doc("active");

  await assertSucceeds(
    quotaRef.set({
      userId: ALICE_UID,
      windowStartMillis: sixHoursAgoMillis,
      windowTextUsed: 1,
      windowVoiceUsed: 0,
      windowTextLimit: 12,
      windowVoiceLimit: 6,
      dateKey: TODAY_KEY,
      dailyTextUsed: 1,
      dailyVoiceUsed: 0,
      dailyTextLimit: 30,
      dailyVoiceLimit: 15,
      weekKey,
      weeklyTextUsed: 1,
      weeklyVoiceUsed: 0,
      weeklyTextLimit: 140,
      weeklyVoiceLimit: 70,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Increment by +1 in the same 5h/day/week window
  await assertSucceeds(
    quotaRef.update({
      windowTextUsed: 2,
      dailyTextUsed: 2,
      weeklyTextUsed: 2,
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Reject tampering with daily or weekly limits
  await assertFails(
    quotaRef.update({
      dailyTextLimit: 999,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertFails(
    quotaRef.update({
      weeklyTextLimit: 999,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Reject premature 5-hour reset (less than 5 hours since windowStartMillis)
  await assertFails(
    quotaRef.update({
      windowStartMillis: sixHoursAgoMillis + 60 * 1000,
      windowTextUsed: 1,
      windowVoiceUsed: 0,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Valid 5-hour recharge (>= 18,000,000 ms later) resets 5h counters cleanly
  await assertSucceeds(
    quotaRef.update({
      windowStartMillis: sixHoursAgoMillis + 18000000 + 5000,
      windowTextUsed: 1,
      windowVoiceUsed: 0,
      dailyTextUsed: 3,
      weeklyTextUsed: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject far-future windowStartMillis tampering
  await assertFails(
    quotaRef.update({
      windowStartMillis: Date.now() + 10 * 60 * 1000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quota_windows")
      .doc("active")
      .get()
  );
});

test("UnifiedQuotaWindow: enforces 1-100% pool, 6h window, and mode-specific recharge", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const eightHoursAgo = Date.now() - 8 * 3600 * 1000;
  const weekKey = "2026-W48";

  const unifiedRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("quota_windows")
    .doc("unified");

  await assertSucceeds(
    unifiedRef.set({
      userId: ALICE_UID,
      windowStartMillis: eightHoursAgo,
      usedPercent: 2,
      maxPercent: 100,
      cooldownStartMillis: 0,
      fastBlockedUntilMillis: 0,
      autoBlockedUntilMillis: 0,
      deepBlockedUntilMillis: 0,
      dateKey: TODAY_KEY,
      dailyUsedPercent: 2,
      dailyLimitPercent: 400,
      weekKey,
      weeklyUsedPercent: 2,
      weeklyLimitPercent: 2400,
      textTurnsUsed: 1,
      voiceTurnsUsed: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid +3% Auto step
  await assertSucceeds(
    unifiedRef.update({
      usedPercent: 5,
      dailyUsedPercent: 5,
      weeklyUsedPercent: 5,
      textTurnsUsed: 2,
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Reject tampering maxPercent
  await assertFails(
    unifiedRef.update({
      maxPercent: 500,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Valid reset after 6h + 1h15m (26,100,000 ms)
  await assertSucceeds(
    unifiedRef.update({
      windowStartMillis: eightHoursAgo + 26100000 + 5000,
      usedPercent: 2,
      dailyUsedPercent: 7,
      weeklyUsedPercent: 7,
      textTurnsUsed: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quota_windows")
      .doc("unified")
      .get()
  );

  // Google account unified quota with maxPercent 300 succeeds
  const unified300Ref = bobDb
    .collection("users")
    .doc(BOB_UID)
    .collection("quota_windows")
    .doc("unified");
  await assertSucceeds(
    unified300Ref.set({
      userId: BOB_UID,
      windowStartMillis: eightHoursAgo,
      usedPercent: 3,
      maxPercent: 300,
      cooldownStartMillis: 0,
      fastBlockedUntilMillis: 0,
      autoBlockedUntilMillis: 0,
      deepBlockedUntilMillis: 0,
      dateKey: TODAY_KEY,
      dailyUsedPercent: 3,
      dailyLimitPercent: 400,
      weekKey,
      weeklyUsedPercent: 3,
      weeklyLimitPercent: 2400,
      textTurnsUsed: 1,
      voiceTurnsUsed: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("StudyStats: owner tracks monotonic subject seconds and activity; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const statsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("study_stats")
    .doc(TODAY_KEY);

  await assertSucceeds(
    statsRef.set({
      userId: ALICE_UID,
      dateKey: TODAY_KEY,
      mathSeconds: 300,
      scienceSeconds: 120,
      physicsSeconds: 180,
      communicationSeconds: 60,
      messagesCount: 4,
      voiceTurnsCount: 1,
      diagramsCreatedCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Monotonic increase succeeds
  await assertSucceeds(
    statsRef.update({
      mathSeconds: 420,
      messagesCount: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Decreasing study seconds fails
  await assertFails(
    statsRef.update({
      mathSeconds: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & write denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("study_stats")
      .doc(TODAY_KEY)
      .get()
  );
});

test("TutorMemories: owner CRUD + pinning/upsert succeed, cross-user & ghost fields denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 8000);
  const nowMillis = Date.now() - 5000;

  // Also verify Admisión UNI / Universitario fits UserProfile gradeLevel validation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Camila Paredes",
      gradeLevel: "Admisión UNI / Universitario",
      preferredSubject: "FISICA",
      createdAt: created,
      updatedAt: created,
    })
  );

  const memRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("tutor_memories")
    .doc("mem_1");

  await assertSucceeds(
    memRef.set({
      userId: ALICE_UID,
      topic: "Segunda ley de Newton en plano inclinado",
      summary: "Descomponer el peso en mg·sin(θ) y mg·cos(θ).",
      subject: "FISICA",
      masteryHint: "Fórmula y procedimiento clave",
      isPinned: false,
      sourceSessionId: "session_1",
      updatedAtMillis: nowMillis,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Pinning/re-upsert via set() succeeds
  await assertSucceeds(
    memRef.set({
      userId: ALICE_UID,
      topic: "Segunda ley de Newton en plano inclinado",
      summary: "Descomponer el peso en mg·sin(θ) y mg·cos(θ).",
      subject: "FISICA",
      masteryHint: "Fórmula y procedimiento clave",
      isPinned: true,
      sourceSessionId: "session_1",
      updatedAtMillis: nowMillis + 1000,
      createdAt: created,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tutor_memories").get()
  );

  // Ghost field denied
  await assertFails(
    memRef.set({
      userId: ALICE_UID,
      topic: "Hack",
      summary: "Resumen",
      subject: "FISICA",
      masteryHint: "",
      isPinned: true,
      sourceSessionId: "",
      updatedAtMillis: nowMillis,
      extraSecret: "invalid",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read & delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tutor_memories").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tutor_memories")
      .doc("mem_1")
      .delete()
  );

  await assertSucceeds(memRef.delete());
});


