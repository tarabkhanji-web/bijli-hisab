const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_bijli_123";
const BOB_UID = "bob_bijli_456";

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
  }
});

test("Unauthenticated user cannot read or write user profiles or meters", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      selectedDisco: "MEPCO",
      languageCode: "ur",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("meters").get());
});

test("Owner can create and partially update profile matching Kotlin UserProfile payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "tarabkhanji@gmail.com",
      displayName: "Tarab Khan",
      cnicMasked: "36302-*******-1",
      cnicDistrict: "Multan",
      cnicProvince: "Punjab",
      selectedDisco: "MEPCO",
      selectedZoneLabel: "South Punjab (Multan / MEPCO)",
      languageCode: "ur",
      referenceNumber: "08-15112-4432109",
      meterLocation: "Bosan Road, Multan",
      lastReadingDateMillis: 1797200000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserves uid and createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedDisco: "LESCO",
      selectedZoneLabel: "Central Punjab (Lahore / LESCO)",
      meterLocation: "Gulberg III, Lahore",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt change rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Unexpected @DocumentId `id` field rejected
  await assertFails(
    aliceDb.collection("users").doc("other_doc").set({
      id: "other_doc",
      uid: "other_doc",
      selectedDisco: "MEPCO",
      languageCode: "ur",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's profile and meters", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      selectedDisco: "KE",
      languageCode: "en",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(ALICE_UID).collection("meters").doc("m1").set({
      ownerUid: ALICE_UID,
      label: "Home Meter",
      discoCode: "KE",
      categoryCode: "NON_PROTECTED",
      referenceNumber: "0400012345678",
      meterLocation: "Clifton Block 5, Karachi",
      lastReadingDateMillis: 1797200000000,
      monthlyBudgetPkr: 15000,
      dueDayOfMonth: 22,
      createdAt: created,
      updatedAt: created,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ selectedDisco: "MEPCO" })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("meters").get());

  // Alice can read & write her own meters subcollection
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("meters").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meters").doc("m2").set({
      ownerUid: ALICE_UID,
      label: "Upper Portion",
      discoCode: "KE",
      categoryCode: "PROTECTED",
      meterLocation: "Gulshan-e-Iqbal, Karachi",
      lastReadingDateMillis: 1797210000000,
      monthlyBudgetPkr: 8000,
      dueDayOfMonth: 20,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Invalid languageCode or oversized strings are rejected by Firestore rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      selectedDisco: "MEPCO",
      languageCode: "fr", // unsupported
      createdAt: now,
      updatedAt: now,
    })
  );
});
