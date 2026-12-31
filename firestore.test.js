const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_sukawangi";
const ADMIN_EMAIL = "lindaskw005@gmail.com";
const ALICE_UID = "alice_pegawai";
const BOB_UID = "bob_pegawai";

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

function validAttendancePayload(uid, date = "2026-12-23") {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    employeeId: "pd_01",
    employeeName: "H. ROYADI SOPIYAN S.E. M.M",
    jabatan: "Kepala Desa",
    kategori: "PERANGKAT_DESA",
    unitKerja: "Pimpinan & Operator",
    date,
    status: "HADIR",
    checkInTime: "07:45:10",
    checkInLat: -6.1432,
    checkInLng: 107.0751,
    distanceMeters: 18.5,
    inRadius: true,
    accuracyMeters: 5.0,
    notes: "Hadir tepat waktu",
    adminVerified: false,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write attendance or settings", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("attendance").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(
    unauthDb.collection("settings").doc("office_config").get()
  );
  await assertFails(
    unauthDb
      .collection("attendance")
      .doc("2026-12-23_pd_01")
      .set(validAttendancePayload(ALICE_UID))
  );
});

test("Employee can save own user profile and cannot read another user profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice Pegawai",
      employeeId: "pd_01",
      employeeName: "H. ROYADI SOPIYAN S.E. M.M",
      jabatan: "Kepala Desa",
      kategori: "PERANGKAT_DESA",
      unitKerja: "Pimpinan & Operator",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Employee can create own attendance, check out once, and query own records only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection("attendance").doc("2026-12-23_pd_01");

  await assertSucceeds(docRef.set(validAttendancePayload(ALICE_UID)));

  // Check-out update succeeds once
  await assertSucceeds(
    docRef.update({
      checkOutTime: "16:05:00",
      checkOutLat: -6.1433,
      checkOutLng: 107.0752,
      checkOutDistanceMeters: 22.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Second check-out rejected
  await assertFails(
    docRef.update({
      checkOutTime: "17:00:00",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner cannot self-verify
  await assertFails(
    docRef.update({
      adminVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Filtered query matches rule
  await assertSucceeds(
    aliceDb.collection("attendance").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered query rejected for non-admin
  await assertFails(aliceDb.collection("attendance").get());
});

test("Employee cannot spoof userId, set adminVerified on create, or pass @DocumentId id key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  const spoofed = validAttendancePayload(BOB_UID);
  await assertFails(
    aliceDb.collection("attendance").doc("2026-12-23_pd_02").set(spoofed)
  );

  const selfVerified = {
    ...validAttendancePayload(ALICE_UID),
    adminVerified: true,
  };
  await assertFails(
    aliceDb.collection("attendance").doc("2026-12-23_pd_03").set(selfVerified)
  );

  const withIdKey = {
    ...validAttendancePayload(ALICE_UID),
    id: "2026-12-23_pd_04",
  };
  await assertFails(
    aliceDb.collection("attendance").doc("2026-12-23_pd_04").set(withIdKey)
  );

  const futureTs = {
    ...validAttendancePayload(ALICE_UID),
    createdAt: new Date(Date.now() + 60000),
    updatedAt: new Date(Date.now() + 60000),
  };
  await assertFails(
    aliceDb.collection("attendance").doc("2026-12-23_pd_05").set(futureTs)
  );
});

test("Email spoofing with email_verified=false is rejected for admin access", async () => {
  const spoofedAdminDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofedAdminDb
      .collection("attendance")
      .where("date", "==", "2026-12-23")
      .get()
  );
});

test("Verified admin can list all attendance by date, verify records, manage invites, and update office_config", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb
      .collection("attendance")
      .doc("2026-12-23_pd_01")
      .set(validAttendancePayload(ALICE_UID))
  );

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    adminDb.collection("attendance").where("date", "==", "2026-12-23").get()
  );

  await assertSucceeds(
    adminDb.collection("attendance").doc("2026-12-23_pd_01").update({
      adminVerified: true,
      notes: "Terverifikasi Admin Desa",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    adminDb.collection("admin_invites").doc("sekdes@gmail.com").set({
      email: "sekdes@gmail.com",
      addedByUid: ADMIN_UID,
      addedByEmail: ADMIN_EMAIL,
      note: "Admin cadangan",
      createdAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    adminDb.collection("settings").doc("office_config").set({
      officeName: "Kantor Desa Sukawangi",
      address: "Jl. Raya Sukawangi, Kec. Sukawangi, Kab. Bekasi",
      latitude: -6.1432,
      longitude: 107.0751,
      radiusMeters: 150,
      workStartHour: 8,
      workStartMinute: 0,
      lateToleranceMinutes: 15,
      updatedByUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Regular user can read office_config doc but cannot list or write settings
  await assertSucceeds(
    aliceDb.collection("settings").doc("office_config").get()
  );
  await assertFails(aliceDb.collection("settings").get());
});
