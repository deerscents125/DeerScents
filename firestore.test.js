const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const path = require("node:path");
const crypto = require("node:crypto");
const rulesUnitBase = path.dirname(require.resolve("@firebase/rules-unit-testing"));
const firebaseCompat = require(require.resolve("firebase/compat/app", { paths: [rulesUnitBase, path.join(rulesUnitBase, "..")] }));
require(require.resolve("firebase/compat/firestore", { paths: [rulesUnitBase, path.join(rulesUnitBase, "..")] }));
const { FieldValue } = firebaseCompat.firestore;

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "super_admin_789";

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

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: "founder@example.com",
    email_verified: true,
  });
}

function unverifiedContext() {
  return testEnv.authenticatedContext("unverified_001", {
    email: "unverified@example.com",
    email_verified: false,
  });
}

function sha256Hex(str) {
  return crypto.createHash("sha256").update(str, "utf8").digest("hex").toLowerCase();
}

async function setupAndUnlockOwnerSession(adminDb, fieldValue) {
  const salt = "0123456789abcdef0123456789abcdef"; // 32 chars
  const proofHex = "a".repeat(64);
  const serverHash = sha256Hex(proofHex);

  // Initial Super Admin atomic claim (no hardcoded email in rules!)
  const claimBatch = adminDb.batch();
  claimBatch.set(adminDb.collection("adminSecurity").doc("super_admin"), {
    superAdminUid: ADMIN_UID,
    email: "founder@example.com",
    roleLabel: "Super Admin",
    createdAt: fieldValue.serverTimestamp(),
  });
  claimBatch.set(adminDb.collection("adminSecurity").doc("bootstrap_status"), {
    claimed: true,
    updatedAt: fieldValue.serverTimestamp(),
  });
  claimBatch.set(adminDb.collection("admins").doc(ADMIN_UID), {
    userId: ADMIN_UID,
    email: "founder@example.com",
    roleLabel: "Super Admin",
    permissions: ["all", "catalog", "orders", "gifts", "coins", "security"],
    createdAt: fieldValue.serverTimestamp(),
  });
  claimBatch.set(adminDb.collection("adminSecurity").doc("owner_meta"), {
    initialized: true,
    kdfSalt: salt,
    attemptCount: 0,
    failedAttempts: 0,
    updatedAt: fieldValue.serverTimestamp(),
  });
  claimBatch.set(adminDb.collection("adminSecurity").doc("owner_secret"), {
    ownerUid: ADMIN_UID,
    pinServerHash: serverHash,
    updatedAt: fieldValue.serverTimestamp(),
  });
  await assertSucceeds(claimBatch.commit());

  // Even Super Admin cannot read owner_secret back
  await assertFails(adminDb.collection("adminSecurity").doc("owner_secret").get());

  // Server rate-limit attempt tick (attempt 1)
  await assertSucceeds(
    adminDb.collection("adminSecurity").doc("owner_meta").update({
      initialized: true,
      kdfSalt: salt,
      attemptCount: 1,
      failedAttempts: 1,
      lastAttemptAt: fieldValue.serverTimestamp(),
      updatedAt: fieldValue.serverTimestamp(),
    })
  );

  // Wrong PIN proof fails server verification
  const twoHoursLater = new Date(Date.now() + 120 * 60 * 1000);
  await assertFails(
    adminDb.collection("adminSessions").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      sessionNonce: 1,
      unlocked: true,
      verifierProof: "b".repeat(64),
      expiresAt: twoHoursLater,
      updatedAt: fieldValue.serverTimestamp(),
    })
  );

  // Correct PIN proof unlocks server admin session
  await assertSucceeds(
    adminDb.collection("adminSessions").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      sessionNonce: 1,
      unlocked: true,
      verifierProof: proofHex,
      expiresAt: twoHoursLater,
      updatedAt: fieldValue.serverTimestamp(),
    })
  );

  // Clear failedAttempts once unlocked
  await assertSucceeds(
    adminDb.collection("adminSecurity").doc("owner_meta").update({
      failedAttempts: 0,
      updatedAt: fieldValue.serverTimestamp(),
    })
  );
}

function validProductPayload(createdAt, updatedAt) {
  return {
    name: "MEGAMARE",
    subtitle: "DEER SCENTS Official Collection • 50ml",
    description: "Official DEER SCENTS luxury fragrance.",
    category: "Marine Reserve",
    bottleSize: "50ml",
    sizeOptions: ["50ml"],
    fragranceNotes: [],
    imageKey: "megamare",
    featured: true,
    newArrival: true,
    bestSeller: true,
    archived: false,
    ratingAvg: 0.0,
    reviewCount: 0,
    createdAt,
    updatedAt,
  };
}

function validZeroUser(uid, name, createdAt) {
  return {
    userId: uid,
    displayName: name,
    deerCoins: 0,
    purchasedCoins: 0,
    rewardCoins: 0,
    totalCoinsEarned: 0,
    totalPurchasedCoins: 0,
    totalRedeemedCoins: 0,
    eligibleGiftCoins: 0,
    dailyCoinsEarned: 0,
    dailyCoinsDate: "2026-12-18",
    gamesPlayed: 0,
    totalPlaytimeSec: 0,
    wishlistIds: [],
    referralCode: `DS-${uid.slice(0, 6).toUpperCase()}`,
    referralClaimed: false,
    walletFrozen: false,
    accountRestricted: false,
    suspiciousFlag: false,
    vipLevel: "Bronze",
    megaDeerChampionUnlocked: false,
    createdAt,
    updatedAt: createdAt,
  };
}

test("Unauthenticated user cannot read or write products, users, ludoRooms, orders, or adminSecurity", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("ludoRooms").where("status", "==", "waiting").get());
  await assertFails(unauthDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("adminSecurity").doc("owner_meta").get());
  await assertFails(unauthDb.collection("adminSecurity").doc("bootstrap_status").get());
});

test("Initial Super Admin claim binds once, blocks subsequent hijackers, and requires 2FA PIN unlock", async () => {
  const now = new Date(Date.now() - 1000);
  const adminDb = adminContext().firestore();
  const unverifiedDb = unverifiedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  // Unverified user cannot claim Super Admin
  await assertFails(
    unverifiedDb.collection("adminSecurity").doc("super_admin").set({
      superAdminUid: "unverified_001",
      email: "unverified@example.com",
      roleLabel: "Super Admin",
      createdAt: FieldValue.serverTimestamp(),
    })
  );

  // Legitimate verified founder claims initial Super Admin and unlocks 2FA PIN session
  await setupAndUnlockOwnerSession(adminDb, FieldValue);

  // Second user cannot re-claim super_admin or bootstrap_status
  await assertFails(
    aliceDb.collection("adminSecurity").doc("super_admin").set({
      superAdminUid: ALICE_UID,
      email: "alice@example.com",
      roleLabel: "Super Admin",
      createdAt: FieldValue.serverTimestamp(),
    })
  );
  await assertFails(
    aliceDb.collection("adminSecurity").doc("bootstrap_status").set({
      claimed: true,
      updatedAt: FieldValue.serverTimestamp(),
    })
  );

  // Normal customer cannot create admin records or write products
  await assertFails(aliceDb.collection("products").doc("megamare_50ml").set(validProductPayload(now, now)));

  // Unlocked Super Admin manages catalog, configs, appSettings, and immutable audit logs
  await assertSucceeds(adminDb.collection("products").doc("megamare_50ml").set(validProductPayload(now, now)));
  await assertSucceeds(
    adminDb.collection("appSettings").doc("admob_global").set({
      bannerEnabled: true,
      interstitialEnabled: true,
      rewardedEnabled: true,
      interstitialFrequency: 3,
      dailyCoinCap: 250,
      giftCoinThreshold: 5000,
      coinEarningEnabled: true,
      coinBuyingEnabled: false,
      coinTransfersEnabled: true,
      allowRewardCoinTransfers: false,
      allowPurchasedCoinTransfers: false,
      coinRedemptionEnabled: true,
      cashWithdrawalEnabled: false,
      updatedAt: now,
    })
  );

  // Even Super Admin cannot enable cashWithdrawalEnabled == true in rules
  await assertFails(
    adminDb.collection("appSettings").doc("admob_global").update({
      cashWithdrawalEnabled: true,
      updatedAt: FieldValue.serverTimestamp(),
    })
  );

  // Audit logs remain immutable
  await assertSucceeds(
    adminDb.collection("adminAuditLogs").doc("log_1").set({
      adminUid: ADMIN_UID,
      adminEmail: "founder@example.com",
      action: "UPDATE_MASTER_CONTROLS",
      targetPath: "appSettings/admob_global",
      details: "Saved initial Master Control switches",
      createdAt: now,
    })
  );
  await assertFails(adminDb.collection("adminAuditLogs").doc("log_1").update({ details: "Tampered" }));
  await assertFails(adminDb.collection("adminAuditLogs").doc("log_1").delete());

  // Locking session revokes admin write access again
  await assertSucceeds(adminDb.collection("adminSessions").doc(ADMIN_UID).delete());
  await assertFails(
    adminDb.collection("categories").doc("blocked_after_logout").set({
      name: "Blocked",
      sortOrder: 2,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Deer Coins exact rules: 0 welcome coins, +1 per unique stage, promo claims, duplicate block, and P2P atomic transfers", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = adminContext().firestore();

  await setupAndUnlockOwnerSession(adminDb, FieldValue);
  await assertSucceeds(
    adminDb.collection("appSettings").doc("admob_global").set({
      bannerEnabled: true,
      interstitialEnabled: true,
      rewardedEnabled: true,
      interstitialFrequency: 3,
      dailyCoinCap: 250,
      giftCoinThreshold: 5000,
      coinEarningEnabled: true,
      coinBuyingEnabled: false,
      coinTransfersEnabled: true,
      allowRewardCoinTransfers: true,
      allowPurchasedCoinTransfers: false,
      coinRedemptionEnabled: true,
      cashWithdrawalEnabled: false,
      dailyLoginRewardCoins: 5,
      maxSingleTransferCoins: 250,
      dailyTransferLimitCoins: 500,
      updatedAt: now,
    })
  );

  // Welcome coins prohibited on profile creation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validZeroUser(ALICE_UID, "Alice Khan", now),
      deerCoins: 100,
    })
  );

  // Valid 0-coin profile creation + walletDirectory
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validZeroUser(ALICE_UID, "Alice Khan", now)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validZeroUser(BOB_UID, "Bob Ali", now)));
  await assertSucceeds(
    bobDb.collection("walletDirectory").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Ali",
      referralCode: "DS-BOB456",
      walletFrozen: false,
      accountRestricted: false,
      vipLevel: "Bronze",
      updatedAt: now,
    })
  );

  // Valid initial gameStat + atomic batch completing Stage 1 (+1 Deer Coin)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gameStats").doc("deer_runner").set({
      gameId: "deer_runner",
      highScore: 950,
      unlockedStage: 2,
      completedStages: 1,
      playsCount: 1,
      totalPlaytimeSec: 60,
      totalCoinsFromGame: 1,
      achievements: ["DEER RUN: First Run"],
      createdAt: now,
      updatedAt: now,
    })
  );

  const batch1 = aliceDb.batch();
  const stage1Ref = aliceDb.collection("users").doc(ALICE_UID).collection("stageCompletions").doc("deer_runner_s1");
  const tx1Ref = aliceDb.collection("users").doc(ALICE_UID).collection("coinTransactions").doc("stage_deer_runner_s1");
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);
  batch1.set(stage1Ref, {
    gameId: "deer_runner",
    stageNumber: 1,
    coinsAwarded: 1,
    completedAt: FieldValue.serverTimestamp(),
  });
  batch1.set(tx1Ref, {
    title: "DEER RUN • Stage 1 Cleared",
    amount: 1,
    txType: "EARN",
    coinType: "REWARD",
    source: "deer_runner",
    createdAt: now,
  });
  batch1.update(aliceRef, {
    deerCoins: 1,
    rewardCoins: 1,
    totalCoinsEarned: 1,
    eligibleGiftCoins: 1,
    lastAwardedStageKey: "deer_runner_s1",
    gamesPlayed: 1,
    updatedAt: FieldValue.serverTimestamp(),
  });
  await assertSucceeds(batch1.commit());

  // Replaying Stage 1 fails
  await assertFails(stage1Ref.update({ coinsAwarded: 5 }));

  // Daily Login Promotional Claim (+5 REWARD coins) via idempotent rewardClaims doc
  const dailyKey = "daily_login_2026-12-18";
  const promoBatch = aliceDb.batch();
  promoBatch.set(aliceRef.collection("rewardClaims").doc(dailyKey), {
    claimType: "DAILY_LOGIN",
    coinsAwarded: 5,
    claimedAt: FieldValue.serverTimestamp(),
  });
  promoBatch.set(aliceRef.collection("coinTransactions").doc(`reward_${dailyKey}`), {
    title: "Daily Login Reward",
    amount: 5,
    txType: "EARN",
    coinType: "REWARD",
    source: "daily_login",
    referenceId: dailyKey,
    createdAt: FieldValue.serverTimestamp(),
  });
  promoBatch.update(aliceRef, {
    deerCoins: 6,
    rewardCoins: 6,
    totalCoinsEarned: 6,
    lastClaimedRewardKey: dailyKey,
    updatedAt: FieldValue.serverTimestamp(),
  });
  await assertSucceeds(promoBatch.commit());

  // Duplicate daily login claim fails
  await assertFails(
    aliceRef.collection("rewardClaims").doc(dailyKey).set({
      claimType: "DAILY_LOGIN",
      coinsAwarded: 5,
      claimedAt: FieldValue.serverTimestamp(),
    })
  );

  // User cannot self-mint purchasedCoins
  await assertFails(
    aliceRef.update({
      deerCoins: 106,
      purchasedCoins: 100,
      updatedAt: FieldValue.serverTimestamp(),
    })
  );

  // User cannot submit coinPurchaseRequests while coinBuyingEnabled == false
  await assertFails(
    aliceDb.collection("coinPurchaseRequests").doc("buy_test_1").set({
      userId: ALICE_UID,
      userName: "Alice Khan",
      packageId: "pkg_100",
      packageTitle: "Starter Stag Pack",
      provider: "JAZZCASH",
      amountPkr: 100,
      coinsRequested: 100,
      idempotencyKey: "buy_test_1",
      status: "pending_server_verification",
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    })
  );

  // Atomic P2P transfer of 3 REWARD coins from Alice to Bob succeeds when REWARD transfers enabled
  const trId = "tr_1001";
  const trBatch = aliceDb.batch();
  trBatch.set(aliceDb.collection("coinTransfers").doc(trId), {
    senderUid: ALICE_UID,
    senderName: "Alice Khan",
    recipientUid: BOB_UID,
    recipientName: "Bob Ali",
    coinType: "REWARD",
    amount: 3,
    note: "Gift split",
    idempotencyKey: trId,
    status: "completed",
    suspiciousFlag: false,
    disputeStatus: "none",
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });
  trBatch.update(aliceRef, {
    deerCoins: 3,
    rewardCoins: 3,
    lastTransferId: trId,
    updatedAt: FieldValue.serverTimestamp(),
  });
  trBatch.update(aliceDb.collection("users").doc(BOB_UID), {
    deerCoins: 3,
    rewardCoins: 3,
    lastTransferId: trId,
    updatedAt: FieldValue.serverTimestamp(),
  });
  trBatch.set(aliceRef.collection("coinTransactions").doc(`transfer_out_${trId}`), {
    title: "Sent REWARD Coins to Bob Ali",
    amount: -3,
    txType: "TRANSFER_OUT",
    coinType: "REWARD",
    source: "p2p_transfer",
    referenceId: trId,
    createdAt: FieldValue.serverTimestamp(),
  });
  trBatch.set(aliceDb.collection("users").doc(BOB_UID).collection("coinTransactions").doc(`transfer_in_${trId}`), {
    title: "Received REWARD Coins from Alice Khan",
    amount: 3,
    txType: "TRANSFER_IN",
    coinType: "REWARD",
    source: "p2p_transfer",
    referenceId: trId,
    createdAt: FieldValue.serverTimestamp(),
  });
  await assertSucceeds(trBatch.commit());

  // Cannot claim 5,000-coin Mega Deer Champion gift when eligibleGiftCoins < 5000 even if purchased coins exist
  await assertFails(
    aliceDb.collection("giftRedemptions").doc("gift_req_1").set({
      userId: ALICE_UID,
      customerName: "Alice Khan",
      customerPhone: "+923001234567",
      shippingAddress: "Gulberg III, Lahore",
      perfumeId: "aroma_50ml",
      perfumeName: "DEER SCENTS AROMA",
      coinsSpent: 5000,
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Real-time Ludo multiplayer room creation, join, and turn updates", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const initialTokens = Array(16).fill(-1);

  await assertSucceeds(
    aliceDb.collection("ludoRooms").doc("room_abc123").set({
      roomCode: "ABC123",
      hostUserId: ALICE_UID,
      status: "waiting",
      privateRoom: false,
      maxPlayers: 4,
      playerUids: [ALICE_UID],
      playerNames: ["Alice"],
      turnIndex: 0,
      diceValue: 0,
      hasRolled: false,
      tokens: initialTokens,
      lastMoveText: "Room created",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("ludoRooms").where("privateRoom", "==", false).where("status", "==", "waiting").get()
  );

  await assertSucceeds(
    bobDb.collection("ludoRooms").doc("room_abc123").update({
      playerUids: [ALICE_UID, BOB_UID],
      playerNames: ["Alice", "Bob"],
      status: "playing",
      lastMoveText: "Bob joined",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("ludoRooms").doc("room_abc123").update({
      diceValue: 6,
      hasRolled: true,
      lastMoveText: "Alice rolled 6",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Leaderboard filtered list query succeeds; unfiltered query and cross-user writes fail", async () => {
  const now = new Date(Date.now() - 1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Khan",
      totalScore: 2400,
      totalStagesCleared: 12,
      gamesPlayed: 5,
      totalPlaytimeSec: 360,
      updatedAt: now,
    })
  );

  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      totalScore: 9999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    unauthDb.collection("leaderboard").where("totalScore", ">=", 0).orderBy("totalScore", "desc").limit(30).get()
  );
  await assertFails(
    bobDb.collection("leaderboard").orderBy("totalScore", "desc").limit(30).get()
  );
  await assertSucceeds(
    bobDb.collection("leaderboard").where("totalScore", ">=", 0).orderBy("totalScore", "desc").limit(30).get()
  );
});

test("Product management and COD order workflow", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await setupAndUnlockOwnerSession(adminDb, FieldValue);

  await assertSucceeds(
    adminDb.collection("products").doc("aroma_2_50ml").set({
      ...validProductPayload(now, now),
      name: "AROMA (2)",
      imageKey: "attached_aroma_2",
      imageUrls: [
        "https://firebasestorage.googleapis.com/v0/b/example/o/a1.jpg",
        "https://firebasestorage.googleapis.com/v0/b/example/o/a2.jpg"
      ]
    })
  );

  await assertSucceeds(
    adminDb.collection("products").doc("aroma_2_50ml").update({
      pricePkr: 4800,
      salePricePkr: 3900,
      stockCount: 25,
      archived: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("products").doc("aroma_2_50ml").update({
      salePricePkr: 100,
      archived: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("orders").doc("cod_order_1").set({
      userId: ALICE_UID,
      customerName: "Alice Khan",
      customerPhone: "+923001234567",
      shippingAddress: "Model Town, Lahore",
      itemsSummary: "AROMA (2) (50ml) x1",
      itemCount: 1,
      subtotalPkr: 3900,
      coinsRedeemed: 0,
      discountPkr: 0,
      totalPkr: 3900,
      status: "pending",
      paymentStatus: "Cash on Delivery",
      channel: "IN_APP",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("orders").doc("cod_order_1").update({
      status: "shipped",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  await assertSucceeds(
    adminDb.collection("orders").doc("cod_order_1").update({
      status: "delivered",
      paymentStatus: "Paid",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Super Admin wallet governance (freeze/unfreeze, purchased coin credit) and payment request gating", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  await setupAndUnlockOwnerSession(adminDb, FieldValue);
  await assertSucceeds(
    adminDb.collection("appSettings").doc("admob_global").set({
      bannerEnabled: true,
      interstitialEnabled: true,
      rewardedEnabled: true,
      interstitialFrequency: 3,
      dailyCoinCap: 250,
      giftCoinThreshold: 5000,
      coinEarningEnabled: true,
      coinBuyingEnabled: true,
      coinTransfersEnabled: true,
      allowRewardCoinTransfers: true,
      allowPurchasedCoinTransfers: false,
      coinRedemptionEnabled: true,
      cashWithdrawalEnabled: false,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validZeroUser(ALICE_UID, "Alice Khan", now)));

  // User can create a pending purchase request ONLY when coinBuyingEnabled == true, never directly verified_credited
  await assertFails(
    aliceDb.collection("coinPurchaseRequests").doc("buy_spoof_1").set({
      userId: ALICE_UID,
      userName: "Alice Khan",
      packageId: "pkg_500",
      packageTitle: "Royal Reserve Pack",
      provider: "EASYPAISA",
      amountPkr: 500,
      coinsRequested: 500,
      idempotencyKey: "buy_spoof_1",
      status: "verified_credited",
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("coinPurchaseRequests").doc("buy_real_1").set({
      userId: ALICE_UID,
      userName: "Alice Khan",
      packageId: "pkg_500",
      packageTitle: "Royal Reserve Pack",
      provider: "JAZZCASH",
      amountPkr: 500,
      coinsRequested: 500,
      idempotencyKey: "buy_real_1",
      status: "pending_server_verification",
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    })
  );

  // Super Admin freezes Alice's wallet
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      walletFrozen: true,
      restrictionReason: "Compliance review",
      updatedAt: FieldValue.serverTimestamp(),
    })
  );

  // Frozen user cannot redeem rewards or create purchase requests
  await assertFails(
    aliceDb.collection("coinPurchaseRequests").doc("buy_while_frozen").set({
      userId: ALICE_UID,
      userName: "Alice Khan",
      packageId: "pkg_100",
      packageTitle: "Starter Stag Pack",
      provider: "JAZZCASH",
      amountPkr: 100,
      coinsRequested: 100,
      idempotencyKey: "buy_while_frozen",
      status: "pending_server_verification",
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    })
  );

  // Super Admin unfreezes and credits 500 purchasedCoins (eligibleGiftCoins stays 0!)
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      walletFrozen: false,
      restrictionReason: "",
      deerCoins: 500,
      purchasedCoins: 500,
      totalPurchasedCoins: 500,
      updatedAt: FieldValue.serverTimestamp(),
    })
  );

  // Duplicate verification on already-credited request or unauthenticated user tampering fails
  await assertSucceeds(
    adminDb.collection("coinPurchaseRequests").doc("buy_real_1").update({
      status: "verified_credited",
      verifiedBy: ADMIN_UID,
      updatedAt: FieldValue.serverTimestamp(),
    })
  );
  await assertFails(
    adminDb.collection("coinPurchaseRequests").doc("buy_real_1").update({
      status: "verified_credited",
      updatedAt: FieldValue.serverTimestamp(),
    })
  );
});

