const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const ADMIN_UID = "admin_uid_0";
const ADMIN_EMAIL = "sahid50534@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

function futureDate(msOffset = 86400000) {
  return new Date(Date.now() + msOffset);
}

function makeUserPayload(uid, username = "alice_king") {
  const now = pastDate();
  return {
    userId: uid,
    username,
    email: `${username}@example.com`,
    ageBracket: "ADULT_18_PLUS",
    guardianConsent: true,
    emailVerified: true,
    accountStatus: "ACTIVE",
    role: "MEMBER",
    approvedPoints: 0,
    pendingPoints: 0,
    completedTasksCount: 0,
    streakDays: 0,
    badges: [],
    privacyPublicLeaderboard: true,
    notificationsEnabled: true,
    termsAccepted: true,
    suspiciousFlags: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function makeLeaderboardPayload(uid, username = "alice_king") {
  return {
    userId: uid,
    username,
    tierBadge: "CHALLENGER",
    approvedPoints: 0,
    weeklyPoints: 0,
    monthlyPoints: 0,
    dailyPoints: 0,
    completedTasksCount: 0,
    visible: true,
    updatedAt: pastDate(),
  };
}

function makeTaskPayload(adminUid) {
  const now = pastDate();
  return {
    title: "Daily Security Check-In",
    description: "Complete your verified daily check-in to stay active.",
    category: "DAILY",
    taskType: "CHECK_IN",
    instructions: "Open the task and submit your verified daily confirmation.",
    rewardPoints: 50,
    sponsorId: "sponsor_platform",
    sponsorName: "Task King Foundation",
    deadlineAt: futureDate(),
    eligibilityNote: "Active members 13+",
    minAge: 13,
    requiresProof: false,
    proofHint: "Automatic verification confirmation",
    quizOptions: [],
    quizCorrectIndex: -1,
    status: "ACTIVE",
    createdBy: adminUid,
    createdAt: now,
    updatedAt: now,
  };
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("tasks").get());
  await assertFails(unauthDb.collection("task_submissions").get());
  await assertFails(unauthDb.collection("reward_ledger").get());
  await assertFails(unauthDb.collection("leaderboard").get());
  await assertFails(unauthDb.collection("audit_logs").get());
});

test("User registration enforces zero points, MEMBER role, and blocks PII cross-read or self-credit", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  // Valid registration succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "alice_king")));
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).set(makeLeaderboardPayload(ALICE_UID, "alice_king")));

  // Self-elevation or self-credit on create fails
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "bob_king"),
      approvedPoints: 5000,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "bob_king"),
      role: "ADMIN",
    })
  );

  // Ghost field rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "bob_king"),
      isVerified: true,
    })
  );

  // PII isolation: Bob cannot read Alice's user doc or list users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Public leaderboard (PII-free) is readable by signed-in Bob
  await assertSucceeds(bobDb.collection("leaderboard").get());

  // Alice can update allowed profile fields only, cannot modify approvedPoints
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Verified task challenger",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      approvedPoints: 9999,
      updatedAt: pastDate(500),
    })
  );
});

test("Email spoofing with unverified admin email is rejected; verified admin succeeds", async () => {
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertFails(spoofAdminDb.collection("tasks").doc("task_spoof").set(makeTaskPayload("spoof_uid")));
  await assertSucceeds(realAdminDb.collection("tasks").doc("task_1").set(makeTaskPayload(ADMIN_UID)));
});

test("Task submission & reward ledger enforce atomic pending creation, anti-tamper amounts, and user query filters", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "alice_king"));
    await db.collection("tasks").doc("task_1").set(makeTaskPayload(ADMIN_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const subId = `${ALICE_UID}_task_1`;
  const ledgerId = `tx_${subId}`;
  const now = pastDate();

  // Tampered reward amount rejected
  await assertFails(
    aliceDb.collection("task_submissions").doc(subId).set({
      userId: ALICE_UID,
      username: "alice_king",
      taskId: "task_1",
      taskTitle: "Daily Security Check-In",
      taskCategory: "DAILY",
      rewardPoints: 9999,
      sponsorId: "sponsor_platform",
      sponsorName: "Task King Foundation",
      status: "SUBMITTED",
      proofText: "Checked in",
      quizSelectedIndex: -1,
      transactionRef: "TK-TX-1001",
      submittedAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Atomic batch creating submission + PENDING ledger entry succeeds
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("task_submissions").doc(subId), {
    userId: ALICE_UID,
    username: "alice_king",
    taskId: "task_1",
    taskTitle: "Daily Security Check-In",
    taskCategory: "DAILY",
    rewardPoints: 50,
    sponsorId: "sponsor_platform",
    sponsorName: "Task King Foundation",
    status: "SUBMITTED",
    proofText: "Daily check-in confirmed",
    quizSelectedIndex: -1,
    transactionRef: "TK-TX-1001",
    submittedAt: now,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("reward_ledger").doc(ledgerId), {
    transactionId: "TK-TX-1001",
    userId: ALICE_UID,
    username: "alice_king",
    taskId: "task_1",
    taskTitle: "Daily Security Check-In",
    submissionId: subId,
    sponsorId: "sponsor_platform",
    sponsorName: "Task King Foundation",
    amountPoints: 50,
    status: "PENDING",
    note: "Pending admin verification",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // User cannot approve their own submission or ledger entry
  await assertFails(
    aliceDb.collection("task_submissions").doc(subId).update({
      status: "APPROVED",
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    aliceDb.collection("reward_ledger").doc(ledgerId).update({
      status: "APPROVED",
      updatedAt: pastDate(200),
    })
  );

  // Scoped user queries succeed; unfiltered list fails for non-admin
  await assertSucceeds(aliceDb.collection("task_submissions").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("reward_ledger").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("task_submissions").get());
  await assertFails(bobDb.collection("task_submissions").where("userId", "==", ALICE_UID).get());

  // Admin can approve submission and ledger
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(
    adminDb.collection("task_submissions").doc(subId).update({
      status: "APPROVED",
      reviewedBy: ADMIN_UID,
      reviewedAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );
  await assertSucceeds(
    adminDb.collection("reward_ledger").doc(ledgerId).update({
      status: "APPROVED",
      verifiedBy: ADMIN_UID,
      note: "Approved by admin",
      updatedAt: pastDate(100),
    })
  );
});

test("Support tickets, notifications, and immutable audit logs enforce role boundaries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = pastDate();

  // User creates OPEN support ticket, cannot inject adminReply
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("ticket_1").set({
      userId: ALICE_UID,
      username: "alice_king",
      subject: "Question about sponsor verification",
      category: "REWARD_LEDGER",
      message: "How long does manual review take for sponsored tasks?",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("support_tickets").doc("ticket_2").set({
      userId: ALICE_UID,
      username: "alice_king",
      subject: "Fake reply",
      category: "OTHER",
      message: "Testing reply injection",
      status: "OPEN",
      adminReply: "Spoofed",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin replies & resolves ticket
  await assertSucceeds(
    adminDb.collection("support_tickets").doc("ticket_1").update({
      status: "RESOLVED",
      adminReply: "Reviews typically complete within 24 hours.",
      repliedBy: ADMIN_UID,
      updatedAt: pastDate(200),
    })
  );

  // Audit logs: user can create allowed registration log, cannot read/update/delete audit logs
  await assertSucceeds(
    aliceDb.collection("audit_logs").doc("log_1").set({
      actorUid: ALICE_UID,
      actorEmail: "alice@example.com",
      action: "USER_REGISTERED",
      targetCollection: "users",
      targetId: ALICE_UID,
      details: "Completed onboarding registration",
      severity: "INFO",
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("audit_logs").get());
  await assertSucceeds(adminDb.collection("audit_logs").get());
  await assertFails(adminDb.collection("audit_logs").doc("log_1").delete());
});
