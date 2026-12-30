const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "cust_alice";
const TECH_UID = "tech_bob";
const OTHER_UID = "other_eve";
const ADMIN_UID = "admin_fixivo";
const ADMIN_EMAIL = "adithyanr350@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

test("Unauthenticated users are denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(db.collection("verifications").where("userId", "==", TECH_UID).get());
  await assertFails(db.collection("bookings").where("status", "==", "REQUESTED").get());
});

test("User profile prevents self-promotion to ADMIN or APPROVED", async () => {
  const now = new Date(Date.now() - 2000);
  const bobDb = testEnv.authenticatedContext(TECH_UID).firestore();

  // Valid technician create
  await assertSucceeds(
    bobDb.collection("users").doc(TECH_UID).set({
      uid: TECH_UID,
      displayName: "Bob Tech",
      email: "bob@example.com",
      role: "TECHNICIAN",
      verificationStatus: "UNVERIFIED",
      online: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot self-approve
  await assertFails(
    bobDb.collection("users").doc(TECH_UID).update({
      verificationStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot self-create as ADMIN
  const eveDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertFails(
    eveDb.collection("users").doc(OTHER_UID).set({
      uid: OTHER_UID,
      displayName: "Eve",
      email: "eve@example.com",
      role: "ADMIN",
      verificationStatus: "UNVERIFIED",
      online: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unverified spoofed admin email fails
  const spoofDb = testEnv.authenticatedContext("spoof", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofDb.collection("users").get());
});

test("Verification requests allow owner AI updates and admin approval only", async () => {
  const now = new Date(Date.now() - 5000);
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const eveDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const admDb = adminCtx().firestore();

  await assertSucceeds(
    techDb.collection("verifications").doc("ver_1").set({
      userId: TECH_UID,
      applicantName: "Bob Tech",
      applicantEmail: "bob@example.com",
      documentType: "GOVERNMENT_ID",
      aiStatus: "ANALYZING",
      aiRiskFlags: [],
      adminStatus: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner updates AI results
  await assertSucceeds(
    techDb.collection("verifications").doc("ver_1").update({
      aiStatus: "COMPLETED",
      aiConfidenceScore: 92,
      aiRecommendation: "APPROVE",
      aiSummary: "Looks authentic and legible.",
      aiRiskFlags: [],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner cannot self-approve verification
  await assertFails(
    techDb.collection("verifications").doc("ver_1").update({
      adminStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Other user cannot read verification
  await assertFails(eveDb.collection("verifications").doc("ver_1").get());

  // Verified admin can list and approve
  await assertSucceeds(admDb.collection("verifications").get());
  await assertSucceeds(
    admDb.collection("verifications").doc("ver_1").update({
      adminStatus: "APPROVED",
      adminNotes: "Verified ID matches profile.",
      reviewedByUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Bookings enforce ownership, approved-tech claiming, live GPS update, and terminal lock", async () => {
  const now = new Date(Date.now() - 5000);
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();

  // Seed approved tech profile
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(TECH_UID).set({
      uid: TECH_UID,
      displayName: "Bob Tech",
      email: "bob@example.com",
      role: "TECHNICIAN",
      verificationStatus: "APPROVED",
      online: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Customer creates booking with OTP completion gate closed
  await assertSucceeds(
    custDb.collection("bookings").doc("bk_1").set({
      customerId: CUSTOMER_UID,
      customerName: "Alice",
      deviceCategory: "SMARTPHONE",
      deviceModel: "Pixel 9 Pro",
      issueDescription: "Cracked OLED display",
      urgency: "EXPRESS",
      estimatedPriceUsd: 599,
      status: "REQUESTED",
      addressLabel: "123 Market St",
      customerLat: 37.7749,
      customerLng: -122.4194,
      customerConfirmedCompletion: false,
      advanceAmountInr: 99,
      confirmedAdvanceInr: 0,
      paymentStatus: "PENDING",
      statusHistory: ["REQUESTED"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered queries match rules
  await assertSucceeds(custDb.collection("bookings").where("customerId", "==", CUSTOMER_UID).get());
  await assertSucceeds(techDb.collection("bookings").where("status", "==", "REQUESTED").get());
  await assertFails(custDb.collection("bookings").get());

  // Approved technician claims booking
  await assertSucceeds(
    techDb.collection("bookings").doc("bk_1").update({
      technicianId: TECH_UID,
      technicianName: "Bob Tech",
      status: "ASSIGNED",
      techLat: 37.78,
      techLng: -122.41,
      etaMinutes: 14,
      statusNote: "Technician assigned",
      statusHistory: ["REQUESTED", "ASSIGNED"],
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Worker CANNOT mark booking COMPLETED before customer OTP confirmation
  await assertFails(
    techDb.collection("bookings").doc("bk_1").update({
      status: "COMPLETED",
      etaMinutes: 0,
      statusNote: "Repair finished",
      statusHistory: ["REQUESTED", "ASSIGNED", "COMPLETED"],
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Customer confirms completion (OTP verified in client/backend)
  await assertSucceeds(
    custDb.collection("bookings").doc("bk_1").update({
      customerConfirmedCompletion: true,
      status: "COMPLETED",
      statusNote: "Customer confirmed work completion via OTP",
      statusHistory: ["REQUESTED", "ASSIGNED", "COMPLETED"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock blocks further non-admin edits
  await assertFails(
    custDb.collection("bookings").doc("bk_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can confirm verified advance & mark paymentStatus SUCCESS
  await assertSucceeds(
    adminCtx().firestore().collection("bookings").doc("bk_1").update({
      confirmedAdvanceInr: 99,
      paymentStatus: "SUCCESS",
      updatedAt: new Date(Date.now() - 250),
    })
  );
});

test("Verified experts directory restricts creation to admins and allows approved owner online toggle", async () => {
  const now = new Date(Date.now() - 2000);
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const admDb = adminCtx().firestore();

  // Seed approved tech user
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(TECH_UID).set({
      uid: TECH_UID,
      displayName: "Bob Electrician",
      email: "bob@example.com",
      role: "TECHNICIAN",
      verificationStatus: "APPROVED",
      online: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Unauthenticated denied
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("experts").where("verified", "==", true).get());

  // Non-admin cannot create expert doc
  await assertFails(
    techDb.collection("experts").doc(TECH_UID).set({
      uid: TECH_UID,
      displayName: "Bob Electrician",
      specialty: "Home Electrical & Wiring",
      skillTag: "Electrical",
      experienceYears: 5,
      rating: 4.9,
      online: true,
      verified: true,
      updatedAt: now,
    })
  );

  // Admin creates verified non-PII expert doc
  await assertSucceeds(
    admDb.collection("experts").doc(TECH_UID).set({
      uid: TECH_UID,
      displayName: "Bob Electrician",
      specialty: "Home Electrical & Wiring",
      skillTag: "Electrical",
      experienceYears: 5,
      rating: 4.9,
      online: true,
      verified: true,
      updatedAt: now,
    })
  );

  // Signed-in customer can browse verified experts
  await assertSucceeds(custDb.collection("experts").where("verified", "==", true).get());

  // Approved owner can toggle online status
  await assertSucceeds(
    techDb.collection("experts").doc(TECH_UID).update({
      online: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Customer can book ELECTRICAL emergency service with INR estimate
  await assertSucceeds(
    custDb.collection("bookings").doc("bk_elec").set({
      customerId: CUSTOMER_UID,
      customerName: "Alice",
      deviceCategory: "ELECTRICAL",
      deviceModel: "Electrical Service",
      issueDescription: "Full Power Cut",
      urgency: "SAME_DAY",
      estimatedPriceUsd: 598,
      status: "REQUESTED",
      addressLabel: "Thana, Kannur",
      customerLat: 11.8745,
      customerLng: 75.3704,
      statusHistory: ["REQUESTED"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner cannot tamper with rating or verified flag
  await assertFails(
    techDb.collection("experts").doc(TECH_UID).update({
      rating: 5.0,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Master admin can add/revoke delegated staff and co-admins with real-time rule enforcement", async () => {
  const now = new Date(Date.now() - 2000);
  const staffEmail = "rahul.staff@gmail.com";
  const admDb = adminCtx().firestore();
  const staffDb = testEnv.authenticatedContext("staff_rahul", {
    email: "Rahul.Staff@gmail.com",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, {
    email: "eve@gmail.com",
    email_verified: true,
  }).firestore();

  // Regular user cannot self-add to /staff
  await assertFails(
    otherDb.collection("staff").doc("eve@gmail.com").set({
      email: "eve@gmail.com",
      displayName: "Eve",
      role: "CO_ADMIN",
      active: true,
      addedByEmail: "eve@gmail.com",
      addedByUid: OTHER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user cannot list /verifications
  await assertFails(staffDb.collection("verifications").get());

  // Master Admin adds Rahul as CO_ADMIN
  await assertSucceeds(
    admDb.collection("staff").doc(staffEmail).set({
      email: staffEmail,
      displayName: "Rahul Nair",
      role: "CO_ADMIN",
      active: true,
      addedByEmail: ADMIN_EMAIL,
      addedByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Delegated staff can read their own membership doc (case-insensitive email claim)
  await assertSucceeds(staffDb.collection("staff").doc(staffEmail).get());

  // Delegated CO_ADMIN can now list verifications and users
  await assertSucceeds(staffDb.collection("verifications").get());
  await assertSucceeds(staffDb.collection("users").get());
  await assertSucceeds(staffDb.collection("staff").get());

  // Delegated CO_ADMIN CANNOT add or delete staff (Master Admin exclusive)
  await assertFails(
    staffDb.collection("staff").doc("another@gmail.com").set({
      email: "another@gmail.com",
      displayName: "Another",
      role: "STAFF",
      active: true,
      addedByEmail: staffEmail,
      addedByUid: "staff_rahul",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(staffDb.collection("staff").doc(staffEmail).delete());

  // Master Admin pauses Rahul's access -> immediately denied from admin lists
  await assertSucceeds(
    admDb.collection("staff").doc(staffEmail).update({
      active: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(staffDb.collection("verifications").get());
  await assertFails(staffDb.collection("users").get());
});

test("Hardened rules block spoofed prices, shrinking statusHistory, late cancels, and invalid staff emails", async () => {
  const now = new Date(Date.now() - 5000);
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const admDb = adminCtx().firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(TECH_UID).set({
      uid: TECH_UID,
      displayName: "Bob Tech",
      email: "bob@example.com",
      role: "TECHNICIAN",
      verificationStatus: "APPROVED",
      online: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Spoofed ₹1 and below-floor ₹298 prices are denied
  for (const badPrice of [1, 298]) {
    await assertFails(
      custDb.collection("bookings").doc(`bk_bad_${badPrice}`).set({
        customerId: CUSTOMER_UID,
        customerName: "Alice",
        deviceCategory: "PLUMBING",
        deviceModel: "Kitchen Sink",
        issueDescription: "Pipe leaking badly",
        urgency: "STANDARD",
        estimatedPriceUsd: badPrice,
        status: "REQUESTED",
        addressLabel: "Thana, Kannur",
        customerLat: 11.8745,
        customerLng: 75.3704,
        statusHistory: ["REQUESTED"],
        createdAt: now,
        updatedAt: now,
      })
    );
  }

  // Valid minimum floor ₹299 succeeds
  await assertSucceeds(
    custDb.collection("bookings").doc("bk_sec").set({
      customerId: CUSTOMER_UID,
      customerName: "Alice",
      deviceCategory: "PLUMBING",
      deviceModel: "Kitchen Sink",
      issueDescription: "Pipe leaking badly",
      urgency: "STANDARD",
      estimatedPriceUsd: 299,
      status: "REQUESTED",
      addressLabel: "Thana, Kannur",
      customerLat: 11.8745,
      customerLng: 75.3704,
      statusHistory: ["REQUESTED"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Tech claims and advances to REPAIRING
  await assertSucceeds(
    techDb.collection("bookings").doc("bk_sec").update({
      technicianId: TECH_UID,
      technicianName: "Bob Tech",
      status: "ASSIGNED",
      statusHistory: ["REQUESTED", "ASSIGNED"],
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Shrinking statusHistory is denied
  await assertFails(
    techDb.collection("bookings").doc("bk_sec").update({
      status: "EN_ROUTE",
      statusHistory: ["EN_ROUTE"],
      updatedAt: new Date(Date.now() - 2500),
    })
  );

  await assertSucceeds(
    techDb.collection("bookings").doc("bk_sec").update({
      status: "REPAIRING",
      statusHistory: ["REQUESTED", "ASSIGNED", "REPAIRING"],
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Customer cannot cancel once active REPAIRING has started
  await assertFails(
    custDb.collection("bookings").doc("bk_sec").update({
      status: "CANCELLED",
      statusNote: "Cancelled by customer",
      statusHistory: ["REQUESTED", "ASSIGNED", "REPAIRING", "CANCELLED"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Master Admin cannot add malformed staff email IDs
  for (const badEmail of ["not-an-email", "user@domain", "a@b.c"]) {
    await assertFails(
      admDb.collection("staff").doc(badEmail).set({
        email: badEmail,
        displayName: "Bad Entry",
        role: "STAFF",
        active: true,
        addedByEmail: ADMIN_EMAIL,
        addedByUid: ADMIN_UID,
        createdAt: now,
        updatedAt: now,
      })
    );
  }
});

test("Worker KYC lock, bank privacy, OTP isolation, payment anti-tamper, and immutable audit logs", async () => {
  const now = new Date(Date.now() - 5000);
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const eveDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const admDb = adminCtx().firestore();

  // 1. Worker submits one-time registration application
  await assertSucceeds(
    techDb.collection("workerApplications").doc(TECH_UID).set({
      uid: TECH_UID,
      applicationId: "FIX-APP-2026-123456",
      fullName: "Bob Electrician",
      contactNumber: "+919876543210",
      email: "bob@example.com",
      address: "Thana, Kannur, Kerala",
      yearsExperience: 6,
      serviceCategory: "ELECTRICAL",
      skills: ["Electrical Wiring", "Fan Repair", "Home Appliance Repair"],
      bankAccountPresent: true,
      bankLast4: "7890",
      status: "PENDING_VERIFICATION",
      submissionCount: 1,
      history: ["Submitted v1"],
      aiStatus: "ANALYZING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Duplicate / self-approval is blocked while PENDING_VERIFICATION
  await assertFails(
    techDb.collection("workerApplications").doc(TECH_UID).update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 3000),
    })
  );
  await assertFails(
    techDb.collection("workerApplications").doc(TECH_UID).update({
      fullName: "Tampered Name",
      updatedAt: new Date(Date.now() - 3000),
    })
  );
  // Other users cannot read worker application
  await assertFails(eveDb.collection("workerApplications").doc(TECH_UID).get());

  // Admin requests correction -> worker may resubmit with submissionCount == existing + 1
  await assertSucceeds(
    admDb.collection("workerApplications").doc(TECH_UID).update({
      status: "CORRECTION_REQUIRED",
      requestedCorrections: "Upload clearer ID proof",
      reviewedByUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 2500),
    })
  );
  await assertSucceeds(
    techDb.collection("workerApplications").doc(TECH_UID).update({
      fullName: "Bob Electrician",
      address: "Thana, Kannur, Kerala 670012",
      status: "PENDING_VERIFICATION",
      submissionCount: 2,
      history: ["Submitted v1", "Resubmitted v2"],
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // 2. Bank details strictly owner & admin only
  await assertSucceeds(
    techDb.collection("workerBankAccounts").doc(TECH_UID).set({
      uid: TECH_UID,
      accountHolderName: "Bob Electrician",
      accountNumber: "12345678907890",
      ifscCode: "HDFC0001234",
      bankName: "HDFC Bank",
      updatedAt: now,
    })
  );
  await assertFails(eveDb.collection("workerBankAccounts").doc(TECH_UID).get());
  await assertFails(custDb.collection("workerBankAccounts").doc(TECH_UID).get());
  await assertSucceeds(admDb.collection("workerBankAccounts").doc(TECH_UID).get());

  // 3. Booking OTP secret hidden from workers & immutable once created
  await assertSucceeds(
    custDb.collection("bookingSecrets").doc("bk_otp").set({
      bookingId: "bk_otp",
      customerId: CUSTOMER_UID,
      completionOtp: "482913",
      createdAt: now,
    })
  );
  await assertSucceeds(custDb.collection("bookingSecrets").doc("bk_otp").get());
  await assertSucceeds(admDb.collection("bookingSecrets").doc("bk_otp").get());
  await assertFails(techDb.collection("bookingSecrets").doc("bk_otp").get());
  await assertFails(custDb.collection("bookingSecrets").doc("bk_otp").update({ completionOtp: "000000" }));

  // 4. Payments cannot be self-marked SUCCESS by customers or workers
  await assertFails(
    custDb.collection("payments").doc("pay_spoof").set({
      bookingId: "bk_otp",
      workCode: "FIX-WK-2026-100200",
      customerId: CUSTOMER_UID,
      customerName: "Alice",
      paymentType: "ADVANCE_RAZORPAY",
      method: "RAZORPAY",
      amountInr: 99,
      status: "SUCCESS",
      customerConfirmed: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    custDb.collection("payments").doc("pay_ok").set({
      bookingId: "bk_otp",
      workCode: "FIX-WK-2026-100200",
      customerId: CUSTOMER_UID,
      customerName: "Alice",
      paymentType: "ADVANCE_RAZORPAY",
      method: "RAZORPAY",
      amountInr: 99,
      status: "PENDING",
      customerConfirmed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    custDb.collection("payments").doc("pay_ok").update({
      status: "SUCCESS",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    admDb.collection("payments").doc("pay_ok").update({
      status: "SUCCESS",
      adminVerifiedByUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 5. Audit logs are append-only & admin-only
  await assertFails(
    techDb.collection("auditLogs").doc("log_spoof").set({
      actorUid: TECH_UID,
      actorEmail: "bob@example.com",
      action: "FAKE",
      targetType: "payment",
      targetId: "pay_ok",
      summary: "Spoof",
      createdAt: now,
    })
  );
  await assertSucceeds(
    admDb.collection("auditLogs").doc("log_1").set({
      actorUid: ADMIN_UID,
      actorEmail: ADMIN_EMAIL,
      action: "PAYMENT_VERIFIED",
      targetType: "payment",
      targetId: "pay_ok",
      summary: "Verified ₹99 advance",
      createdAt: now,
    })
  );
  await assertFails(admDb.collection("auditLogs").doc("log_1").update({ summary: "Altered" }));
  await assertFails(admDb.collection("auditLogs").doc("log_1").delete());
});

test("Star reviews enforce 1:1 completed booking ownership, rating bounds, immutability, and admin delete", async () => {
  const now = new Date(Date.now() - 5000);
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const eveDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const admDb = adminCtx().firestore();

  // Seed one COMPLETED booking and one ASSIGNED (incomplete) booking
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("bookings").doc("bk_done").set({
      customerId: CUSTOMER_UID,
      customerName: "Alice",
      technicianId: TECH_UID,
      technicianName: "Bob Electrician",
      workCode: "FIX-WK-2026-500001",
      deviceCategory: "ELECTRICAL",
      deviceModel: "MCB Panel",
      issueDescription: "Breaker tripping",
      urgency: "EXPRESS",
      estimatedPriceUsd: 499,
      status: "COMPLETED",
      addressLabel: "Thana, Kannur",
      customerLat: 11.8745,
      customerLng: 75.3704,
      statusHistory: ["REQUESTED", "ASSIGNED", "COMPLETED"],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("bookings").doc("bk_open").set({
      customerId: CUSTOMER_UID,
      customerName: "Alice",
      technicianId: TECH_UID,
      technicianName: "Bob Electrician",
      workCode: "FIX-WK-2026-500002",
      deviceCategory: "ELECTRICAL",
      deviceModel: "Fan Repair",
      issueDescription: "Fan stopped",
      urgency: "STANDARD",
      estimatedPriceUsd: 399,
      status: "ASSIGNED",
      addressLabel: "Thana, Kannur",
      customerLat: 11.8745,
      customerLng: 75.3704,
      statusHistory: ["REQUESTED", "ASSIGNED"],
      createdAt: now,
      updatedAt: now,
    });
  });

  const baseReview = (overrides = {}) => ({
    bookingId: "bk_done",
    workCode: "FIX-WK-2026-500001",
    customerId: CUSTOMER_UID,
    customerName: "Alice",
    workerId: TECH_UID,
    workerName: "Bob Electrician",
    serviceCategory: "ELECTRICAL",
    rating: 5,
    feedback: "Punctual and neat wiring repair!",
    createdAt: now,
    ...overrides,
  });

  // Unauthenticated cannot read reviews
  await assertFails(testEnv.unauthenticatedContext().firestore().collection("reviews").get());

  // Cannot review an uncompleted booking
  await assertFails(
    custDb.collection("reviews").doc("bk_open").set(baseReview({ bookingId: "bk_open", workCode: "FIX-WK-2026-500002" }))
  );

  // Cannot spoof another customer or wrong workerId
  await assertFails(eveDb.collection("reviews").doc("bk_done").set(baseReview({ customerId: OTHER_UID })));
  await assertFails(custDb.collection("reviews").doc("bk_done").set(baseReview({ workerId: OTHER_UID })));

  // Out-of-range ratings (0 or 6) denied
  await assertFails(custDb.collection("reviews").doc("bk_done").set(baseReview({ rating: 0 })));
  await assertFails(custDb.collection("reviews").doc("bk_done").set(baseReview({ rating: 6 })));

  // Valid 5-star review on customer's COMPLETED booking succeeds
  await assertSucceeds(custDb.collection("reviews").doc("bk_done").set(baseReview()));

  // Signed-in users (worker & other customers) can read leaderboard reviews
  await assertSucceeds(techDb.collection("reviews").get());
  await assertSucceeds(eveDb.collection("reviews").doc("bk_done").get());

  // Immutable: cannot update or overwrite existing review
  await assertFails(custDb.collection("reviews").doc("bk_done").update({ rating: 1 }));
  await assertFails(techDb.collection("reviews").doc("bk_done").update({ feedback: "Fake edit" }));

  // Only admin can delete reviews
  await assertFails(custDb.collection("reviews").doc("bk_done").delete());
  await assertFails(techDb.collection("reviews").doc("bk_done").delete());
  await assertSucceeds(admDb.collection("reviews").doc("bk_done").delete());
});
