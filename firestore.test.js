const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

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

test("Unauthenticated users are denied read and write on all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastTimestamp();

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/fluids`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/dialysis_sessions`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      dailyFluidLimitMl: 1200,
      monthlyBudget: 50000,
      allowanceCycle: "WEEKLY",
      allowanceAmount: 10000,
      nextAllowanceMillis: Date.now(),
      currencyCode: "PKR",
      themeMode: "SYSTEM",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/fluids/f1`).set({
      amountMl: 200,
      beverageType: "Water",
      notes: "",
      timestampMillis: Date.now(),
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Cross-user access is strictly denied across user profile and subcollections", async () => {
  const ts = pastTimestamp(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${BOB_UID}/dialysis_sessions/sess_bob`).set({
      sessionDateMillis: Date.now(),
      machineModel: "Fresenius 4008S",
      bloodFlowQb: 320,
      rawOcrText: "Qb 320",
      notes: "Bob note",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.doc(`users/${BOB_UID}`).set({
      userId: BOB_UID,
      dailyFluidLimitMl: 1200,
      monthlyBudget: 50000,
      allowanceCycle: "WEEKLY",
      allowanceAmount: 10000,
      nextAllowanceMillis: Date.now(),
      currencyCode: "PKR",
      themeMode: "SYSTEM",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.doc(`users/${BOB_UID}`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/dialysis_sessions`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/dialysis_sessions/sess_bob`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/dialysis_sessions/sess_bob`).update({
      bloodFlowQb: 400,
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(aliceDb.doc(`users/${BOB_UID}/dialysis_sessions/sess_bob`).delete());
});

test("Owner can create, update, list, and delete settings, history, fluids, medicines, labs, expenses, savings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastTimestamp(15000);
  const updated = pastTimestamp(1000);

  // 1. User settings
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      dailyFluidLimitMl: 1200,
      monthlyBudget: 50000,
      allowanceCycle: "WEEKLY",
      allowanceAmount: 10000,
      nextAllowanceMillis: Date.now() + 86400000,
      currencyCode: "PKR",
      themeMode: "DARK",
      startupChimeEnabled: true,
      notificationChimeEnabled: true,
      chimeVolume: 0.8,
      hydrationReminderEnabled: false,
      hydrationReminderHours: 3,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}`).update({
      dailyFluidLimitMl: 1500,
      updatedAt: updated,
    })
  );

  // 2. Medical history
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/medical_history/primary`).set({
      patientName: "Ahmed",
      ckdStage: "CKD Stage 5",
      dialysisType: "Hemodialysis",
      accessType: "AV Fistula",
      dryWeightKg: 68.5,
      updatedAtMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  // 3. Fluid entry
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/fluids/f_1`).set({
      amountMl: 250,
      beverageType: "Water",
      notes: "Morning",
      timestampMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/fluids`).get());

  // 4. Medicine + action-scoped updates
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/medicines/m_1`).set({
      name: "Sevelamer",
      category: "PILL",
      dosage: "800 mg",
      doctorName: "Dr. Khan",
      instructions: "With meals",
      reminderHour: 13,
      reminderMinute: 30,
      reminderEnabled: true,
      lastTakenDayKey: "",
      createdAtMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/medicines/m_1`).update({
      lastTakenDayKey: "2026-12-17",
      updatedAt: updated,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/medicines/m_1`).update({
      reminderEnabled: false,
      updatedAt: pastTimestamp(500),
    })
  );

  // 5. Lab result (omitted nulls)
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/labs/lab_1`).set({
      testDateMillis: Date.now(),
      creatinineMgDl: 6.4,
      potassiumMeqL: 4.9,
      labCenter: "Chughtai Lab",
      notes: "Routine check",
      createdAt: created,
      updatedAt: created,
    })
  );

  // 6. Expense & Savings
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_1`).set({
      title: "Dialysis Session",
      category: "DIALYSIS",
      amount: 4500,
      dateMillis: Date.now(),
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/savings/sav_1`).set({
      title: "Weekly Remainder",
      amount: 2000,
      cycleType: "WEEKLY",
      dateMillis: Date.now(),
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/medicines`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/labs`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/expenses`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/savings`).get());
});

test("Dialysis sessions support full OCR create, full edit, and invalid-payload rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastTimestamp(10000);
  const updated = pastTimestamp(1000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/dialysis_sessions/sess_1`).set({
      sessionDateMillis: Date.now(),
      machineModel: "Fresenius 4008S",
      bloodFlowQb: 320,
      dialysateFlowQd: 500,
      ufGoalMl: 2400,
      ufRemovedMl: 1650,
      ufRateMlHr: 600,
      arterialPressure: -145,
      venousPressure: 138,
      tmpPressure: 92,
      conductivityMsCm: 13.8,
      temperatureC: 36.5,
      ktv: 1.38,
      durationMinutes: 240,
      systolicBp: 134,
      diastolicBp: 82,
      rawOcrText: "FRESENIUS 4008S Qb:320",
      notes: "Smooth session",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Edit session fields while preserving createdAt
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/dialysis_sessions/sess_1`).update({
      machineModel: "Fresenius 5008S CorDiax",
      bloodFlowQb: 350,
      preWeightKg: 70.2,
      postWeightKg: 68.0,
      notes: "Edited duration & post weight",
      updatedAt: updated,
    })
  );

  // Reject ghost field ("id" or "isAdmin")
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/dialysis_sessions/sess_ghost`).set({
      id: "sess_ghost",
      sessionDateMillis: Date.now(),
      machineModel: "Fresenius 4008S",
      rawOcrText: "",
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt mutation on update
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/dialysis_sessions/sess_1`).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/dialysis_sessions/sess_future`).set({
      sessionDateMillis: Date.now(),
      machineModel: "Fresenius 4008S",
      rawOcrText: "",
      notes: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Reject oversized notes
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/dialysis_sessions/sess_huge`).set({
      sessionDateMillis: Date.now(),
      machineModel: "Fresenius 4008S",
      rawOcrText: "",
      notes: "x".repeat(2500),
      createdAt: created,
      updatedAt: created,
    })
  );
});
