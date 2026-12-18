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

test("Unauthenticated user: cannot read or write accounts, transactions, or proofs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("accounts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("proofs").get());

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("accounts").doc("acc_1").set({
      userId: ALICE_UID,
      name: "Cash",
      accountType: "CASH",
      openingBalance: 1000.0,
      currencySymbol: "$",
      colorHex: "#0F4C5C",
      archived: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated owner: valid Account create, list, partial update, and negative checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("acc_1").set({
      userId: ALICE_UID,
      name: "Primary Bank",
      accountType: "BANK",
      openingBalance: 5000.5,
      currencySymbol: "$",
      colorHex: "#0F4C5C",
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("acc_1").update({
      name: "Business Bank",
      openingBalance: 5500.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject extra @DocumentId 'id' field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("acc_2").set({
      id: "acc_2",
      userId: ALICE_UID,
      name: "Cash",
      accountType: "CASH",
      openingBalance: 100,
      currencySymbol: "$",
      colorHex: "#0D7A5F",
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("acc_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("acc_3").set({
      userId: ALICE_UID,
      name: "Future",
      accountType: "CASH",
      openingBalance: 0,
      currencySymbol: "$",
      colorHex: "#0D7A5F",
      archived: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Authenticated owner: LedgerTransaction create, account existence check, partial updates, and monthly query", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Orphaned transaction without existing account must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_orphan").set({
      userId: ALICE_UID,
      accountId: "missing_acc",
      accountName: "Missing",
      type: "OUTWARD",
      amount: 50.0,
      title: "Lunch",
      category: "Food",
      transactionEpochMs: Date.now() - 5000,
      yearMonth: "2026-12",
      hasPaymentProof: false,
      hasPurchaseProof: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create valid account first
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("acc_1").set({
      userId: ALICE_UID,
      name: "Cash Drawer",
      accountType: "CASH",
      openingBalance: 1000,
      currencySymbol: "$",
      colorHex: "#0F4C5C",
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid transaction create with tags (omitting optional null fields)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      accountId: "acc_1",
      accountName: "Cash Drawer",
      type: "OUTWARD",
      amount: 245.75,
      title: "Office Supplies",
      category: "Supplies",
      tags: ["Reimbursable", "Office"],
      notes: "Paper and toner",
      paymentMethod: "UPI",
      counterparty: "Staples",
      transactionEpochMs: Date.now() - 5000,
      yearMonth: "2026-12",
      hasPaymentProof: false,
      hasPurchaseProof: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Monthly report query succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .where("yearMonth", "==", "2026-12")
      .get()
  );

  // Partial update: details and tags
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      amount: 250.0,
      title: "Office Supplies & Ink",
      tags: ["Reimbursable"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject oversized tags list (> 10)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      tags: ["t1", "t2", "t3", "t4", "t5", "t6", "t7", "t8", "t9", "t10", "t11"],
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Reject zero or negative amount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      amount: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner: Categories and Tags create, list, update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_1").set({
      userId: ALICE_UID,
      name: "Equipment",
      directionScope: "OUTWARD",
      colorHex: "#0F4C5C",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_1").update({
      name: "Office Equipment",
      directionScope: "BOTH",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_bad").set({
      userId: ALICE_UID,
      name: "Invalid",
      directionScope: "INVALID",
      colorHex: "#0F4C5C",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tags").doc("tag_1").set({
      userId: ALICE_UID,
      name: "Tax-Deductible",
      colorHex: "#0D7A5F",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tags").doc("tag_1").update({
      name: "GST-Claim",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("categories").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tags").get());
});

test("Authenticated owner: Separate PAYMENT and PURCHASE proofs with atomic/linked validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("acc_1").set({
      userId: ALICE_UID,
      name: "HDFC Bank",
      accountType: "BANK",
      openingBalance: 10000,
      currencySymbol: "$",
      colorHex: "#0F4C5C",
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      accountId: "acc_1",
      accountName: "HDFC Bank",
      type: "OUTWARD",
      amount: 1200,
      title: "Hardware Purchase",
      category: "Equipment",
      transactionEpochMs: Date.now() - 5000,
      yearMonth: "2026-12",
      hasPaymentProof: false,
      hasPurchaseProof: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Upload PAYMENT proof separately
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("proofs").doc("proof_pay_1").set({
      userId: ALICE_UID,
      transactionId: "tx_1",
      proofKind: "PAYMENT",
      fileName: "upi_transfer.jpg",
      mimeType: "image/jpeg",
      imageBase64: "ZmFrZV9iYXNlNjRfcGF5bWVudA==",
      byteSize: 28,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Upload PURCHASE proof separately
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("proofs").doc("proof_pur_1").set({
      userId: ALICE_UID,
      transactionId: "tx_1",
      proofKind: "PURCHASE",
      fileName: "vendor_invoice.jpg",
      mimeType: "image/jpeg",
      imageBase64: "ZmFrZV9iYXNlNjRfcHVyY2hhc2U=",
      byteSize: 28,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update transaction proof flags
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      hasPaymentProof: true,
      hasPurchaseProof: true,
      paymentProofId: "proof_pay_1",
      purchaseProofId: "proof_pur_1",
      paymentProofName: "upi_transfer.jpg",
      purchaseProofName: "vendor_invoice.jpg",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Replace proof image without changing proofKind or transactionId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("proofs").doc("proof_pay_1").update({
      fileName: "upi_transfer_v2.jpg",
      imageBase64: "dXBkYXRlZF9wYXltZW50",
      byteSize: 20,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mutating proofKind
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("proofs").doc("proof_pay_1").update({
      proofKind: "PURCHASE",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject oversized image (> 450000)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("proofs").doc("proof_oversize").set({
      userId: ALICE_UID,
      transactionId: "tx_1",
      proofKind: "PAYMENT",
      fileName: "huge.jpg",
      mimeType: "image/jpeg",
      imageBase64: "A".repeat(450001),
      byteSize: 450001,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's data", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(ALICE_UID).collection("accounts").doc("acc_alice").set({
      userId: ALICE_UID,
      name: "Alice Bank",
      accountType: "BANK",
      openingBalance: 500,
      currencySymbol: "$",
      colorHex: "#0F4C5C",
      archived: false,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_alice").set({
      userId: ALICE_UID,
      accountId: "acc_alice",
      accountName: "Alice Bank",
      type: "INWARD",
      amount: 300,
      title: "Client Retainer",
      category: "Income",
      transactionEpochMs: Date.now() - 5000,
      yearMonth: "2026-12",
      hasPaymentProof: false,
      hasPurchaseProof: false,
      createdAt: created,
      updatedAt: created,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("accounts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("accounts").doc("acc_alice").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_alice").update({
      amount: 99999,
    })
  );
});
