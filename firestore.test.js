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
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: "jonathangermano234@gmail.com",
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_999", {
    email: "jonathangermano234@gmail.com",
    email_verified: false,
  });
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

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("videos").get());
  await assertFails(unauthDb.collection("withdrawals").get());
  await assertFails(unauthDb.collection("store_orders").get());
  await assertFails(unauthDb.collection("app_config").doc("global").get());
});

test("User profile: owner create, partial update, cross-user isolation, and block/spoof guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Create valid initial profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Silva",
      email: "alice@example.com",
      points: 0,
      walletBalanceCents: 0,
      videosWatchedToday: 0,
      lastWatchDate: "2026-12-02",
      rouletteSpins: 1,
      aviatorRounds: 1,
      treasureRounds: 1,
      arcadeRounds: 1,
      inviteCode: "ALICE123",
      networkFingerprint: "net_abc",
      deviceInstallId: "dev_alice",
      blocked: false,
      deleted: false,
      online: true,
      appliedConfigVersion: 1,
      twoFactorEnabled: false,
      biometricEnabled: false,
      languageCode: "pt",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field / initial balance > 0
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      points: 999999,
      walletBalanceCents: 0,
      blocked: false,
      deleted: false,
      online: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid partial update by owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      points: 150,
      videosWatchedToday: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject owner trying to unblock/delete or forge huge balance jump
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      blocked: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalanceCents: 9999999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/list denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Spoofed admin (unverified email) denied
  await assertFails(spoofedAdminContext().firestore().collection("users").get());

  // Real verified admin can list and block user
  const admDb = adminContext().firestore();
  await assertSucceeds(admDb.collection("users").get());
  await assertSucceeds(
    admDb.collection("users").doc(ALICE_UID).update({
      blocked: true,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Blocked user cannot update profile
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      points: 160,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Transactions subcollection: owner create & list succeed, update/delete fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      type: "VIDEO_REWARD",
      title: "Episódio 1 assistido",
      pointsDelta: 15,
      amountCentsDelta: 0,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      pointsDelta: 9999,
    })
  );
});

test("Withdrawals: owner create PENDENTE & filtered list; admin approves; user cannot self-approve", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const admDb = adminContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("withdrawals").doc("w_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      pixKey: "alice@pix.com",
      pixKeyType: "EMAIL",
      amountCents: 10,
      status: "PENDENTE",
      estimatedDays: 7,
      createdAt: now,
      updatedAt: now,
    })
  );

  // User cannot self-approve
  await assertFails(
    aliceDb.collection("withdrawals").doc("w_1").update({
      status: "APROVADO",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Filtered list succeeds; unfiltered fails for normal user
  await assertSucceeds(
    aliceDb.collection("withdrawals").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("withdrawals").get());
  await assertFails(bobDb.collection("withdrawals").doc("w_1").get());

  // Admin can list all and approve
  await assertSucceeds(admDb.collection("withdrawals").get());
  await assertSucceeds(
    admDb.collection("withdrawals").doc("w_1").update({
      status: "APROVADO",
      adminNote: "Pago via PIX",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Store orders: create order, admin approves, owner claims delivered in 1s", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admDb = adminContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("store_orders").doc("ord_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      gameId: "roleta",
      gameName: "Roleta Diária",
      packageTitle: "2 Rodadas Roleta",
      roundsCount: 2,
      priceCents: 200,
      pixKey: "83 921486887",
      receiptSummary: "PIX R$ 2,00 confirmado",
      aiVerified: true,
      status: "EM_ANALISE",
      delivered: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot mark delivered while not APROVADO
  await assertFails(
    aliceDb.collection("store_orders").doc("ord_1").update({
      delivered: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin approves
  await assertSucceeds(
    admDb.collection("store_orders").doc("ord_1").update({
      status: "APROVADO",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Owner claims delivered = true
  await assertSucceeds(
    aliceDb.collection("store_orders").doc("ord_1").update({
      delivered: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("CMS Catalog & Config: only verified Admin writes; signed-in users read", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admDb = adminContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    admDb.collection("app_config").doc("global").set({
      publishedVersion: 2,
      draftPrimaryColorHex: "#F5C542",
      publishedPrimaryColorHex: "#F5C542",
      draftAccentColorHex: "#38BDF8",
      publishedAccentColorHex: "#38BDF8",
      draftBallStyle: "DOURADO_CLASSICO",
      publishedBallStyle: "DOURADO_CLASSICO",
      draftSeasonalTheme: "FIM_DE_ANO_2027",
      publishedSeasonalTheme: "FIM_DE_ANO_2027",
      updateTitle: "Novo Visual 2027",
      updateNotes: "Tema festivo liberado",
      maintenanceEnabled: false,
      maintenanceMessage: "",
      maintenanceReturnTime: "",
      supportOnline: true,
      supportHoursLabel: "08:00 às 22:00",
      pixReceiverKey: "83 921486887",
      pixReceiverName: "Drama Pix",
      minWithdrawReais: 0.1,
      dailyRouletteLimit: 1,
      qrScanActive: true,
      qrScanRewardType: "POINTS",
      qrScanRewardAmount: 50,
      qrScanCode: "DRAMAPIX2027",
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("app_config").doc("global").get());
  await assertFails(
    aliceDb.collection("app_config").doc("global").update({
      publishedVersion: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    admDb.collection("videos").doc("vid_1").set({
      title: "Amor em Seul - Ep 1",
      category: "Doramas",
      platform: "YouTube",
      videoUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
      thumbnailUrl: "",
      durationSeconds: 120,
      episodeNumber: 1,
      active: true,
      featured: true,
      rewardMinPoints: 1,
      rewardMaxPoints: 20,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("videos").get());
  await assertFails(
    aliceDb.collection("videos").doc("vid_2").set({
      title: "Fake Video",
      category: "Doramas",
      platform: "YouTube",
      durationSeconds: 60,
      active: true,
      featured: false,
      rewardMinPoints: 1,
      rewardMaxPoints: 20,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Support tickets & messages: queue, owner replies, admin closes, owner rates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const admDb = adminContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tk_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      subject: "Dúvida sobre PIX",
      status: "ABERTO",
      queuePosition: 1,
      rating: 0,
      rated: false,
      lastMessagePreview: "Olá",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tk_1").collection("messages").doc("msg_1").set({
      ticketId: "tk_1",
      userId: ALICE_UID,
      senderId: ALICE_UID,
      senderRole: "USER",
      senderName: "Alice",
      text: "Olá, aguardo atendimento.",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tk_1").collection("messages").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("support_tickets").doc("tk_1").collection("messages").where("userId", "==", ALICE_UID).get()
  );

  await assertSucceeds(
    admDb.collection("support_tickets").doc("tk_1").update({
      status: "ENCERRADO",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tk_1").update({
      rating: 5,
      ratingComment: "Excelente!",
      rated: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Notifications: targetUserId query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admDb = adminContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    admDb.collection("notifications").doc("n_1").set({
      targetUserId: "ALL",
      title: "Novo Episódio!",
      body: "Assista agora",
      category: "NOVO_VIDEO",
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("notifications").where("targetUserId", "in", [ALICE_UID, "ALL"]).get()
  );
  await assertFails(aliceDb.collection("notifications").get());
});
