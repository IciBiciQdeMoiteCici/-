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
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validServicePayload(ownerId, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    ownerId,
    ownerName: "Иван Георгиев",
    ownerTitle: "Майстор плочки",
    ownerCity: "София",
    title: "Полагане на гранитогрес и фаянс",
    category: "CONSTRUCTION",
    description: "Професионално полагане на плочки с лазерно нивелиране и гаранция.",
    tags: ["Плочки", "Баня"],
    basicTitle: "Базов оглед",
    basicDesc: "Оглед и смяна на до 3 плочки",
    basicPriceBgn: 80,
    basicDays: 1,
    standardTitle: "Баня стандарт",
    standardDesc: "Пълно лепене до 15 кв.м.",
    standardPriceBgn: 480,
    standardDays: 5,
    premiumTitle: "Баня до ключ",
    premiumDesc: "Хидроизолация, плочки и монтаж",
    premiumPriceBgn: 1450,
    premiumDays: 10,
    active: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("services").where("active", "==", true).get());
  await assertFails(unauthDb.collection("services").doc("svc_1").set(validServicePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("User profiles isolate PII strictly to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Алиса",
      headline: "Програмист",
      city: "София",
      bio: "Kotlin и Android",
      skills: ["Kotlin"],
      hourlyRateBgn: 75,
      phone: "0888123456",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Services: create, active query, owner update, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("services").doc("svc_1").set(validServicePayload(ALICE_UID)));

  // Reject @DocumentId `id` field inside payload
  await assertFails(
    aliceDb.collection("services").doc("svc_2").set(validServicePayload(ALICE_UID, { id: "svc_2" }))
  );

  // Filtered active query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("services").where("active", "==", true).get());
  await assertFails(bobDb.collection("services").get());

  // Non-owner cannot edit or delete
  await assertFails(
    bobDb.collection("services").doc("svc_1").update({
      title: "Хакната обява",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("services").doc("svc_1").delete());

  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("services").doc("svc_1").update({
      title: "Нова обновена услуга за плочки",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Orders: buyer creates, seller progresses, terminal state locks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("services").doc("svc_1").set(validServicePayload(ALICE_UID)));

  await assertSucceeds(
    bobDb.collection("orders").doc("ord_1").set({
      serviceId: "svc_1",
      serviceTitle: "Полагане на гранитогрес и фаянс",
      sellerId: ALICE_UID,
      sellerName: "Алиса",
      buyerId: BOB_UID,
      buyerName: "Боб",
      participantUids: [BOB_UID, ALICE_UID],
      packageTier: "Стандартен",
      priceBgn: 480,
      deliveryDays: 5,
      requirements: "Баня 5 кв.м. в Лозенец",
      status: "PENDING",
      reviewed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Outsider cannot read or list
  await assertFails(charlieDb.collection("orders").doc("ord_1").get());
  await assertFails(bobDb.collection("orders").get());
  await assertSucceeds(bobDb.collection("orders").where("participantUids", "array-contains", BOB_UID).get());

  // Seller cannot skip PENDING -> COMPLETED
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid progression: PENDING -> IN_PROGRESS -> DELIVERED -> COMPLETED
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "IN_PROGRESS",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "DELIVERED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("orders").doc("ord_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locked except one-time review flag by buyer
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    bobDb.collection("orders").doc("ord_1").update({
      reviewed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Onboarding fields, OTHER customCategory, and image gallery bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Алиса",
      city: "Пловдив",
      phone: "+359888112233",
      phoneConfirmed: true,
      role: "PROVIDER",
      interestedCategories: ["PROGRAMMING", "OTHER"],
      customServices: ["3D принтиране"],
      portfolioDescription: "Изработка на прототипи и детайли.",
      portfolioImages: ["data:image/jpeg;base64,AAAA"],
      onboardingCompleted: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject invalid role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Accept OTHER category with customCategory and galleryImages
  await assertSucceeds(
    aliceDb.collection("services").doc("svc_custom").set(
      validServicePayload(ALICE_UID, {
        category: "OTHER",
        customCategory: "3D принтиране",
        galleryImages: ["data:image/jpeg;base64,BBBB"],
      })
    )
  );

  // Reject more than 4 galleryImages
  await assertFails(
    aliceDb.collection("services").doc("svc_too_many_imgs").set(
      validServicePayload(ALICE_UID, {
        galleryImages: ["a", "b", "c", "d", "e"],
      })
    )
  );
});

test("ListingType OFFER/REQUEST validation and missing-doc get safety", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Create a REQUEST listing ("Търся услуга")
  await assertSucceeds(
    aliceDb.collection("services").doc("req_1").set(
      validServicePayload(ALICE_UID, {
        listingType: "REQUEST",
        title: "Търся майстор за плочки в баня",
      })
    )
  );

  // Reject invalid listingType
  await assertFails(
    aliceDb.collection("services").doc("req_bad").set(
      validServicePayload(ALICE_UID, {
        listingType: "SPAM",
      })
    )
  );

  // Reading a non-existent service or thread must succeed cleanly (no PERMISSION_DENIED crash)
  await assertSucceeds(bobDb.collection("services").doc("missing_service").get());
  const threadId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(aliceDb.collection("threads").doc(threadId).get());

  // Creating thread and first message succeeds for participants
  await assertSucceeds(
    aliceDb.collection("threads").doc(threadId).set({
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Алиса", [BOB_UID]: "Боб" },
      serviceTitle: "Търся майстор за плочки в баня",
      lastMessage: "Здравейте, свободен ли сте тази седмица?",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("threads").doc(threadId).collection("messages").doc("msg_1").set({
      senderId: ALICE_UID,
      senderName: "Алиса",
      participantUids: [ALICE_UID, BOB_UID],
      text: "Здравейте, свободен ли сте тази седмица?",
      createdAt: now,
    })
  );

  // Outsider still cannot read an existing thread
  await assertFails(charlieDb.collection("threads").doc(threadId).get());

  // Submitting an Оферта order against a REQUEST listing succeeds
  await assertSucceeds(
    bobDb.collection("orders").doc("ord_offer_1").set({
      serviceId: "req_1",
      serviceTitle: "Търся майстор за плочки в баня",
      sellerId: ALICE_UID,
      sellerName: "Алиса",
      buyerId: BOB_UID,
      buyerName: "Боб",
      participantUids: [BOB_UID, ALICE_UID],
      packageTier: "Оферта",
      priceBgn: 350,
      deliveryDays: 4,
      requirements: "Имам 10 години опит, мога да започна в понеделник.",
      status: "PENDING",
      reviewed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Public profiles, ownerPhone on services, and thread unread tracking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Alice publishes her publicProfile; Bob can get it directly, cannot list all or edit it
  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Алиса",
      city: "София",
      phone: "+359888112233",
      phoneConfirmed: true,
      role: "PROVIDER",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("publicProfiles").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("publicProfiles").get());
  await assertFails(
    bobDb.collection("publicProfiles").doc(ALICE_UID).update({
      displayName: "Хакнат",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Service with ownerPhone succeeds
  await assertSucceeds(
    aliceDb.collection("services").doc("svc_phone").set(
      validServicePayload(ALICE_UID, {
        ownerPhone: "+359888112233",
      })
    )
  );

  // Thread with lastSenderId & readByUids, plus participant mark-as-read update
  const threadId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("threads").doc(threadId).set({
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Алиса", [BOB_UID]: "Боб" },
      serviceTitle: "Ремонт на баня",
      lastMessage: "Здравейте, интересувам се!",
      lastSenderId: ALICE_UID,
      readByUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("threads").doc(threadId).update({
      readByUids: [ALICE_UID, BOB_UID],
    })
  );
});

test("Subscription fields succeed on /users and /publicProfiles while bank card fields are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const trialUntil = Date.now() + 30 * 24 * 60 * 60 * 1000;

  // Create /users and /publicProfiles with default inactive subscription
  const validProfile = {
    userId: ALICE_UID,
    displayName: "Алиса",
    city: "София",
    onboardingCompleted: false,
    subscriptionActive: false,
    subscriptionTrialUntil: 0,
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile));
  await assertSucceeds(aliceDb.collection("publicProfiles").doc(ALICE_UID).set(validProfile));

  // Owner can activate and later deactivate subscription status without card fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionActive: true,
      subscriptionTrialUntil: trialUntil,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).update({
      subscriptionActive: true,
      subscriptionTrialUntil: trialUntil,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionActive: false,
      subscriptionTrialUntil: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user subscription update must fail
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      subscriptionActive: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Writing removed bank card fields must fail on both create and update
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Боб",
      city: "Варна",
      billingCardNumber: "4532000011114242",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      billingCardholderName: "Alice",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).update({
      billingExpDate: "12/28",
      billingPostalCode: "1000",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Profile reviews: 1-5 stars, no self-review, deterministic ID, update, delete, and filtered query", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const threadId = `${ALICE_UID}_${BOB_UID}`;

  // Before service completion confirmation, Bob cannot review Alice
  await assertFails(
    bobDb.collection("profileReviews").doc(`${ALICE_UID}_${BOB_UID}`).set({
      targetUserId: ALICE_UID,
      authorId: BOB_UID,
      authorName: "Боб",
      rating: 5,
      orderContext: "Монтаж на плочки в баня",
      comment: "Много коректен изпълнител.",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice marks "Свърших услугата" (still awaiting Bob's confirmation) — Bob STILL cannot review
  await assertSucceeds(
    aliceDb.collection("threads").doc(threadId).set({
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Алиса", [BOB_UID]: "Боб" },
      serviceTitle: "Монтаж на плочки в баня",
      lastMessage: "✅ Алиса отбеляза: Свърших услугата",
      lastSenderId: ALICE_UID,
      readByUids: [ALICE_UID],
      completionRequestedBy: ALICE_UID,
      completionConfirmedBy: [ALICE_UID],
      completionRatedByUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("profileReviews").doc(`${ALICE_UID}_${BOB_UID}`).set({
      targetUserId: ALICE_UID,
      authorId: BOB_UID,
      authorName: "Боб",
      rating: 5,
      orderContext: "Монтаж на плочки в баня",
      comment: "Опит за предварителен отзив",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob confirms completion -> both sides confirmed
  await assertSucceeds(
    bobDb.collection("threads").doc(threadId).update({
      lastMessage: "✅ Боб потвърди изпълнението на услугата",
      lastSenderId: BOB_UID,
      readByUids: [BOB_UID],
      completionConfirmedBy: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Self-review must fail
  await assertFails(
    aliceDb.collection("profileReviews").doc(`${ALICE_UID}_${ALICE_UID}`).set({
      targetUserId: ALICE_UID,
      authorId: ALICE_UID,
      authorName: "Алиса",
      rating: 5,
      orderContext: "Сама си писах",
      comment: "Най-добрата съм",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Out-of-range rating (0 or 6) must fail
  await assertFails(
    bobDb.collection("profileReviews").doc(`${ALICE_UID}_${BOB_UID}`).set({
      targetUserId: ALICE_UID,
      authorId: BOB_UID,
      authorName: "Боб",
      rating: 6,
      orderContext: "Ремонт",
      comment: "Супер работа",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid 5-star profile review from Bob -> Alice succeeds after full confirmation
  await assertSucceeds(
    bobDb.collection("profileReviews").doc(`${ALICE_UID}_${BOB_UID}`).set({
      targetUserId: ALICE_UID,
      authorId: BOB_UID,
      authorName: "Боб",
      rating: 5,
      orderContext: "Монтаж на плочки в баня",
      comment: "Много коректен изпълнител, завърши в срок и чисто.",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query matching Kotlin repository succeeds; unfiltered fails
  await assertSucceeds(
    charlieDb.collection("profileReviews").where("rating", ">=", 1).get()
  );
  await assertFails(charlieDb.collection("profileReviews").get());

  // Author Bob can update rating/comment while preserving createdAt
  await assertSucceeds(
    bobDb.collection("profileReviews").doc(`${ALICE_UID}_${BOB_UID}`).update({
      authorName: "Боб",
      rating: 4,
      orderContext: "Монтаж на плочки в баня",
      comment: "Добра работа и коректно отношение.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-author (Alice or Charlie) cannot modify or delete Bob's review
  await assertFails(
    aliceDb.collection("profileReviews").doc(`${ALICE_UID}_${BOB_UID}`).update({
      rating: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    charlieDb.collection("profileReviews").doc(`${ALICE_UID}_${BOB_UID}`).delete()
  );

  // Author Bob can delete their own review
  await assertSucceeds(
    bobDb.collection("profileReviews").doc(`${ALICE_UID}_${BOB_UID}`).delete()
  );
});

test("Threads: two-party service completion confirmation and rating prompt state", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const threadId = `${ALICE_UID}_${BOB_UID}`;

  // Alice marks "Свърших услугата" (creating thread if needed)
  await assertSucceeds(
    aliceDb.collection("threads").doc(threadId).set({
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Алиса", [BOB_UID]: "Боб" },
      serviceTitle: "Ремонт на баня",
      lastMessage: "✅ Алиса отбеляза: Свърших услугата",
      lastSenderId: ALICE_UID,
      readByUids: [ALICE_UID],
      completionRequestedBy: ALICE_UID,
      completionConfirmedBy: [ALICE_UID],
      completionRatedByUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob confirms completion
  await assertSucceeds(
    bobDb.collection("threads").doc(threadId).update({
      lastMessage: "✅ Боб потвърди изпълнението на услугата",
      lastSenderId: BOB_UID,
      readByUids: [BOB_UID],
      completionConfirmedBy: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Participants can record that they handled the rating prompt without changing updatedAt
  await assertSucceeds(
    bobDb.collection("threads").doc(threadId).update({
      completionRatedByUids: [BOB_UID],
    })
  );

  // Outsider Charlie cannot modify completion fields
  await assertFails(
    charlieDb.collection("threads").doc(threadId).update({
      completionConfirmedBy: [ALICE_UID, BOB_UID, CHARLIE_UID],
    })
  );
});

