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

async function seedUser(uid, overrides = {}) {
  const now = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(uid).set({
      userId: uid,
      displayName: "Тест Потребител",
      city: "София",
      createdAt: now,
      updatedAt: now,
      ...overrides,
    });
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
  await seedUser(ALICE_UID);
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
  await seedUser(ALICE_UID);
  await seedUser(BOB_UID);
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

test("Onboarding without phone requirement, new categories, subcategory, pricingType, and gallery bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Алиса",
      city: "София — Лозенец",
      role: "PROVIDER",
      interestedCategories: ["REPAIRS_APPLIANCES", "GARDEN_LANDSCAPING", "OTHER"],
      customServices: ["Монтаж на климатици", "Триизмерно принтиране"],
      portfolioDescription: "Монтаж и поддръжка с гаранция.",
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

  // Accept expanded category, subcategory, and HOURLY pricingType
  await assertSucceeds(
    aliceDb.collection("services").doc("svc_hourly").set(
      validServicePayload(ALICE_UID, {
        category: "GARDEN_LANDSCAPING",
        subcategory: "Косене на трева и поддръжка на тревни площи",
        pricingType: "HOURLY",
        ownerPhone: "+359888112233",
        galleryImages: ["data:image/jpeg;base64,BBBB"],
      })
    )
  );

  // Reject invalid pricingType
  await assertFails(
    aliceDb.collection("services").doc("svc_bad_pricing").set(
      validServicePayload(ALICE_UID, {
        pricingType: "WEEKLY",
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
  await seedUser(ALICE_UID);
  await seedUser(BOB_UID);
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
  await seedUser(ALICE_UID);
  await seedUser(BOB_UID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Alice publishes her publicProfile; Bob can get it directly, cannot list all or edit it
  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Алиса",
      city: "София",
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

test("Free marketplace: any authenticated user can publish listings and send chat messages without subscription", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Алиса",
      city: "София",
      onboardingCompleted: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("services").doc("svc_free").set(
      validServicePayload(ALICE_UID, {
        category: "CONSTRUCTION",
        subcategory: "Монтаж на гипсокартон",
        pricingType: "TOTAL",
        ownerPhone: "+359888112233",
      })
    )
  );

  const threadId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("threads").doc(threadId).set({
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Алиса", [BOB_UID]: "Боб" },
      serviceTitle: "Монтаж на гипсокартон",
      lastMessage: "Здравейте, свободен ли сте?",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("threads").doc(threadId).collection("messages").doc("msg_1").set({
      senderId: ALICE_UID,
      senderName: "Алиса",
      participantUids: [ALICE_UID, BOB_UID],
      text: "Здравейте, свободен ли сте?",
      createdAt: now,
    })
  );
});

test("Profile reviews: 1-5 stars, no self-review, deterministic ID, update, delete, and filtered query", async () => {
  await seedUser(ALICE_UID);
  await seedUser(BOB_UID);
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
  await seedUser(ALICE_UID);
  await seedUser(BOB_UID);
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

test("Services support multi-city ownerCities, nationwide scope, and 0-day unlimited deadline", async () => {
  await seedUser(ALICE_UID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("services").doc("svc_multi_city").set(
      validServicePayload(ALICE_UID, {
        ownerCity: "София, Пловдив и още 1 района",
        ownerCities: ["София", "Пловдив", "Варна"],
        basicDays: 0,
        standardDays: 0,
        premiumDays: 0,
      })
    )
  );

  await assertSucceeds(
    aliceDb.collection("services").doc("svc_nationwide").set(
      validServicePayload(ALICE_UID, {
        ownerCity: "Цяла България",
        ownerCities: ["Цяла България"],
        basicDays: 0,
        standardDays: 0,
        premiumDays: 0,
      })
    )
  );
});

test("FCM tokens: owner registers, refreshes, and deletes; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const sampleToken = "fcm_token_example_1234567890";

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_1").set({
      token: sampleToken,
      platform: "android",
      updatedAt: now,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_2").set({
      token: sampleToken,
      platform: "android",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_1").delete()
  );
});

test("User notifications: authenticated sender creates for recipient, owner reads/marks read/deletes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Bob sends notification to Alice for a new order
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      recipientUid: ALICE_UID,
      senderId: BOB_UID,
      senderName: "Боб",
      type: "ORDER_NEW",
      title: "Нова заявка",
      body: "Боб изпрати запитване за вашата обява.",
      read: false,
      targetType: "orders",
      targetId: "ord_1",
      peerId: BOB_UID,
      peerName: "Боб",
      serviceId: "svc_1",
      serviceTitle: "Ремонт на баня",
      createdAt: now,
    })
  );

  // Spoofed senderId fails
  await assertFails(
    charlieDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_spoof").set({
      recipientUid: ALICE_UID,
      senderId: BOB_UID,
      senderName: "Боб",
      type: "ORDER_NEW",
      title: "Спам",
      body: "Фалшив изпращач",
      read: false,
      targetType: "orders",
      createdAt: now,
    })
  );

  // Bob & Charlie cannot read or mark read Alice's notifications
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").get()
  );
  await assertFails(
    charlieDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({ read: true })
  );

  // Alice can read, mark as read, and delete her notification
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({ read: true })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").delete()
  );
});

test("Services: multi-select subcategories array and listingStatus lifecycle transitions", async () => {
  await seedUser(ALICE_UID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("services").doc("svc_multi_sub").set(
      validServicePayload(ALICE_UID, {
        category: "CONSTRUCTION",
        subcategory: "Монтаж на гипсокартон",
        subcategories: [
          "Монтаж на гипсокартон",
          "Окачени тавани",
          "Шпакловка и финишно изравняване",
          "Вътрешно боядисване",
        ],
        listingStatus: "ACTIVE",
        active: true,
      })
    )
  );

  // Exceeding 25 subcategories fails
  await assertFails(
    aliceDb.collection("services").doc("svc_too_many_subs").set(
      validServicePayload(ALICE_UID, {
        subcategories: Array.from({ length: 26 }, (_, i) => `Услуга ${i + 1}`),
      })
    )
  );

  // Owner updates status to IN_PROGRESS -> COMPLETED -> PAUSED -> ACTIVE
  await assertSucceeds(
    aliceDb.collection("services").doc("svc_multi_sub").update({
      listingStatus: "IN_PROGRESS",
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("services").doc("svc_multi_sub").update({
      listingStatus: "COMPLETED",
      active: false,
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertSucceeds(
    aliceDb.collection("services").doc("svc_multi_sub").update({
      listingStatus: "PAUSED",
      active: false,
      updatedAt: new Date(Date.now() - 600),
    })
  );
  await assertSucceeds(
    aliceDb.collection("services").doc("svc_multi_sub").update({
      listingStatus: "ACTIVE",
      active: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Invalid listingStatus and non-owner status updates fail
  await assertFails(
    aliceDb.collection("services").doc("svc_multi_sub").update({
      listingStatus: "ARCHIVED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    bobDb.collection("services").doc("svc_multi_sub").update({
      listingStatus: "PAUSED",
      active: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Services: COMPANY listingType accepts company metadata and negotiable 0 pricing, enforces rules", async () => {
  await seedUser(ALICE_UID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Valid COMPANY listing with negotiable (0) pricing and website
  await assertSucceeds(
    aliceDb.collection("services").doc("svc_company_1").set(
      validServicePayload(ALICE_UID, {
        listingType: "COMPANY",
        companyName: "Строй Ремонт БГ ЕООД",
        companyAddress: "ул. Витоша 45, София",
        companyWebsite: "https://stroybg.bg",
        workingHours: "Пон – Пет, 08:30 – 18:00",
        basicPriceBgn: 0,
        standardPriceBgn: 0,
        premiumPriceBgn: 0,
      })
    )
  );

  // Missing companyAddress on COMPANY listing must fail
  await assertFails(
    aliceDb.collection("services").doc("svc_company_no_addr").set(
      validServicePayload(ALICE_UID, {
        listingType: "COMPANY",
        companyName: "Строй Ремонт БГ ЕООД",
        companyAddress: "",
      })
    )
  );

  // Invalid website on COMPANY listing must fail
  await assertFails(
    aliceDb.collection("services").doc("svc_company_bad_web").set(
      validServicePayload(ALICE_UID, {
        listingType: "COMPANY",
        companyName: "Строй Ремонт БГ ЕООД",
        companyAddress: "ул. Витоша 45, София",
        companyWebsite: "not-a-url",
      })
    )
  );

  // 0 pricing on OFFER listing must fail
  await assertFails(
    aliceDb.collection("services").doc("svc_offer_zero_price").set(
      validServicePayload(ALICE_UID, {
        listingType: "OFFER",
        basicPriceBgn: 0,
        standardPriceBgn: 0,
        premiumPriceBgn: 0,
      })
    )
  );
});

test("Subscriptions: allows BASIC active and PRO/BUSINESS pending verification, blocks direct ACTIVE paid plan", async () => {
  await seedUser(ALICE_UID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid BASIC self-activation
  await assertSucceeds(
    aliceDb.collection("subscriptions").doc(ALICE_UID).set({
      userId: ALICE_UID,
      plan: "BASIC",
      status: "ACTIVE",
      playProductId: "",
      purchaseToken: "",
      orderId: "",
      startedAtMillis: Date.now(),
      expiresAtMillis: 0,
      autoRenewing: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Client cannot directly mark PRO or BUSINESS as ACTIVE or inject expiry
  await assertFails(
    aliceDb.collection("subscriptions").doc(ALICE_UID).set({
      userId: ALICE_UID,
      plan: "PRO",
      status: "ACTIVE",
      playProductId: "uslugi_pro_monthly",
      purchaseToken: "tok_1234567890",
      orderId: "GPA.1234",
      startedAtMillis: Date.now(),
      expiresAtMillis: Date.now() + 86400000,
      autoRenewing: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Client CAN submit PENDING_VERIFICATION with Play token
  await assertSucceeds(
    aliceDb.collection("subscriptions").doc(ALICE_UID).set({
      userId: ALICE_UID,
      plan: "PRO",
      status: "PENDING_VERIFICATION",
      playProductId: "uslugi_pro_monthly",
      purchaseToken: "tok_play_pro_12345",
      orderId: "GPA.9999",
      startedAtMillis: Date.now(),
      expiresAtMillis: 0,
      autoRenewing: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or overwrite Alice's subscription
  await assertFails(bobDb.collection("subscriptions").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("subscriptions").doc(ALICE_UID).set({
      userId: ALICE_UID,
      plan: "BASIC",
      status: "ACTIVE",
      playProductId: "",
      purchaseToken: "",
      orderId: "",
      startedAtMillis: Date.now(),
      expiresAtMillis: 0,
      autoRenewing: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("BoostCampaigns: enforces owned listing, exact package pricing, PENDING_PAYMENT creation, and PAUSED updates", async () => {
  await seedUser(ALICE_UID);
  await seedUser(BOB_UID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("services").doc("svc_alice_1").set(validServicePayload(ALICE_UID))
  );

  // Valid boost submission for owned listing starts in PENDING_VERIFICATION / PENDING_PAYMENT
  await assertSucceeds(
    aliceDb.collection("boostCampaigns").doc("camp_1").set({
      listingId: "svc_alice_1",
      ownerId: ALICE_UID,
      listingTitle: "Полагане на гранитогрес и фаянс",
      packageKey: "DAYS_7",
      durationDays: 7,
      priceCents: 249,
      playProductId: "boost_7d",
      purchaseToken: "tok_boost_123456",
      orderId: "GPA.777",
      paymentStatus: "PENDING_VERIFICATION",
      campaignStatus: "PENDING_PAYMENT",
      startAtMillis: 0,
      endAtMillis: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Client cannot self-activate campaignStatus=ACTIVE or spoof price
  await assertFails(
    aliceDb.collection("boostCampaigns").doc("camp_cheat").set({
      listingId: "svc_alice_1",
      ownerId: ALICE_UID,
      listingTitle: "Чит",
      packageKey: "DAYS_30",
      durationDays: 30,
      priceCents: 1,
      playProductId: "boost_30d",
      purchaseToken: "tok_boost_123456",
      orderId: "GPA.778",
      paymentStatus: "CONFIRMED",
      campaignStatus: "ACTIVE",
      startAtMillis: 0,
      endAtMillis: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot boost Alice's listing
  await assertFails(
    bobDb.collection("boostCampaigns").doc("camp_bob_hijack").set({
      listingId: "svc_alice_1",
      ownerId: BOB_UID,
      listingTitle: "Крадена",
      packageKey: "DAYS_7",
      durationDays: 7,
      priceCents: 249,
      playProductId: "boost_7d",
      purchaseToken: "tok_boost_999999",
      orderId: "GPA.779",
      paymentStatus: "PENDING_VERIFICATION",
      campaignStatus: "PENDING_PAYMENT",
      startAtMillis: 0,
      endAtMillis: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner can pause their campaign, cannot activate it
  await assertFails(
    aliceDb.collection("boostCampaigns").doc("camp_1").update({
      campaignStatus: "ACTIVE",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("boostCampaigns").doc("camp_1").update({
      campaignStatus: "PAUSED",
      updatedAt: now,
    })
  );
});

test("AnalyticsEvents: blocks self-events, blocks reading others' events, allows daily impression dedup", async () => {
  await seedUser(ALICE_UID);
  await seedUser(BOB_UID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Owner cannot record analytics on own listing (actorUid == ownerId)
  await assertFails(
    aliceDb.collection("analyticsEvents").doc("ev_self").set({
      eventType: "LISTING_VIEW",
      ownerId: ALICE_UID,
      listingId: "svc_alice_1",
      campaignId: "",
      actorUid: ALICE_UID,
      dayKey: "2026-12-18",
      occurredAtMillis: Date.now(),
      metadata: "",
      createdAt: now,
    })
  );

  // Bob can record an impression & view on Alice's listing
  const impId = `imp_${BOB_UID}_svc_alice_1_2026-12-18`;
  await assertSucceeds(
    bobDb.collection("analyticsEvents").doc(impId).set({
      eventType: "IMPRESSION",
      ownerId: ALICE_UID,
      listingId: "svc_alice_1",
      campaignId: "",
      actorUid: BOB_UID,
      dayKey: "2026-12-18",
      occurredAtMillis: Date.now(),
      metadata: "",
      createdAt: now,
    })
  );
  // Idempotent update on same-day impression doc succeeds
  await assertSucceeds(
    bobDb.collection("analyticsEvents").doc(impId).set({
      eventType: "IMPRESSION",
      ownerId: ALICE_UID,
      listingId: "svc_alice_1",
      campaignId: "",
      actorUid: BOB_UID,
      dayKey: "2026-12-18",
      occurredAtMillis: Date.now(),
      metadata: "",
      createdAt: now,
    })
  );

  // Alice can query her analytics, Bob cannot query Alice's analytics
  await assertSucceeds(aliceDb.collection("analyticsEvents").where("ownerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("analyticsEvents").where("ownerId", "==", ALICE_UID).get());
});

test("PortfolioProjects, AvailabilitySettings, and Bookings: ownership & state transitions", async () => {
  await seedUser(ALICE_UID);
  await seedUser(BOB_UID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Portfolio
  await assertSucceeds(
    aliceDb.collection("portfolioProjects").doc("proj_1").set({
      ownerId: ALICE_UID,
      title: "Ремонт на баня",
      category: "CONSTRUCTION",
      description: "Цялостно обновление",
      beforeImages: ["https://example.com/b.jpg"],
      afterImages: ["https://example.com/a.jpg"],
      galleryImages: [],
      durationLabel: "7 дни",
      priceLabel: "900 €",
      createdAtMillis: 1000,
      updatedAtMillis: 1000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("portfolioProjects").where("ownerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("portfolioProjects").doc("proj_1").delete());

  // Availability
  await assertSucceeds(
    aliceDb.collection("availabilitySettings").doc(ALICE_UID).set({
      providerId: ALICE_UID,
      calendarEnabled: true,
      phoneContactEnabled: true,
      chatContactEnabled: true,
      bookingContactEnabled: true,
      workingDays: [1, 2, 3, 4, 5],
      startHour: 9,
      endHour: 18,
      slotMinutes: 60,
      note: "Свободни часове",
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("availabilitySettings").doc(ALICE_UID).set({
      providerId: ALICE_UID,
      calendarEnabled: false,
      phoneContactEnabled: false,
      chatContactEnabled: false,
      bookingContactEnabled: false,
      workingDays: [1],
      startHour: 9,
      endHour: 18,
      slotMinutes: 60,
      note: "",
      updatedAt: now,
    })
  );

  // Bookings: Bob requests slot at Alice
  const t1 = Date.now() + 3600000;
  await assertSucceeds(
    bobDb.collection("bookings").doc("book_1").set({
      providerId: ALICE_UID,
      providerName: "Алиса",
      clientId: BOB_UID,
      clientName: "Боб",
      participantUids: [BOB_UID, ALICE_UID],
      listingId: "svc_1",
      listingTitle: "Плочки",
      startAtMillis: t1,
      endAtMillis: t1 + 3600000,
      notes: "Оглед",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Client Bob cannot self-confirm booking; provider Alice can confirm and complete
  await assertFails(bobDb.collection("bookings").doc("book_1").update({ status: "CONFIRMED", updatedAt: now }));
  await assertFails(charlieDb.collection("bookings").doc("book_1").update({ status: "CANCELLED", updatedAt: now }));
  await assertSucceeds(aliceDb.collection("bookings").doc("book_1").update({ status: "CONFIRMED", updatedAt: now }));
  await assertSucceeds(aliceDb.collection("bookings").doc("book_1").update({ status: "COMPLETED", updatedAt: now }));
});

test("AiRequests & Offers: matched provider offer creation and client acceptance", async () => {
  await seedUser(ALICE_UID);
  await seedUser(BOB_UID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("aiRequests").doc("req_1").set({
      clientId: ALICE_UID,
      clientName: "Алиса",
      problemDescription: "Теч под мивката в кухнята",
      category: "PLUMBING_ELECTRIC",
      subcategory: "ВиК",
      city: "София",
      budgetEur: 80,
      timeframe: "Днес",
      clarifyingAnswers: "Блок на 4 етаж",
      matchedProviderIds: [BOB_UID],
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unmatched Charlie cannot read or submit offer
  await assertFails(charlieDb.collection("aiRequests").doc("req_1").get());
  await assertFails(
    charlieDb.collection("offers").doc("off_bad").set({
      requestId: "req_1",
      providerId: CHARLIE_UID,
      providerName: "Чарли",
      clientId: ALICE_UID,
      listingId: "svc_c",
      priceEur: 50,
      timelineLabel: "Утре",
      message: "Мога",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Matched Bob submits offer, Alice accepts
  await assertSucceeds(
    bobDb.collection("offers").doc("off_1").set({
      requestId: "req_1",
      providerId: BOB_UID,
      providerName: "Боб",
      clientId: ALICE_UID,
      listingId: "svc_b",
      priceEur: 65,
      timelineLabel: "Днес след 16:00",
      message: "Смяна на сифон и уплътнение.",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("offers").doc("off_1").update({ status: "ACCEPTED", updatedAt: now }));
  await assertSucceeds(aliceDb.collection("offers").doc("off_1").update({ status: "ACCEPTED", updatedAt: now }));
});

test("Referrals & PromoWallets: blocks self-referral, client reward spoofing, and promoWallet writes", async () => {
  await seedUser(ALICE_UID);
  await seedUser(BOB_UID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("referrals").doc(ALICE_UID).set({
      userId: ALICE_UID,
      referralCode: "UBG-ALICE1",
      invitedCount: 0,
      qualifyingCount: 0,
      referredByCode: "",
      referredByUid: "",
      usedReferral: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("referrals").doc(BOB_UID).set({
      userId: BOB_UID,
      referralCode: "UBG-BOB456",
      invitedCount: 0,
      qualifyingCount: 0,
      referredByCode: "",
      referredByUid: "",
      usedReferral: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Self-referral fails
  await assertFails(
    aliceDb.collection("referralInvites").doc(`inv_${ALICE_UID}`).set({
      inviterUid: ALICE_UID,
      referralCode: "UBG-ALICE1",
      inviteeUid: ALICE_UID,
      inviteeDisplayName: "Алиса",
      deviceFingerprint: "dev1",
      step1Installed: true,
      step2ProfileVerified: true,
      step3FirstActionDone: true,
      step4Completed: false,
      status: "AWAITING_STEP_4",
      rewardCredited: false,
      rewardCents: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Client spoofing step4Completed=true or rewardCredited=true fails
  await assertFails(
    bobDb.collection("referralInvites").doc(`inv_${BOB_UID}`).set({
      inviterUid: ALICE_UID,
      referralCode: "UBG-ALICE1",
      inviteeUid: BOB_UID,
      inviteeDisplayName: "Боб",
      deviceFingerprint: "dev2",
      step1Installed: true,
      step2ProfileVerified: true,
      step3FirstActionDone: true,
      step4Completed: true,
      status: "REWARD_ISSUED",
      rewardCredited: true,
      rewardCents: 300,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid invite stops at AWAITING_STEP_4 with zero reward
  await assertSucceeds(
    bobDb.collection("referralInvites").doc(`inv_${BOB_UID}`).set({
      inviterUid: ALICE_UID,
      referralCode: "UBG-ALICE1",
      inviteeUid: BOB_UID,
      inviteeDisplayName: "Боб",
      deviceFingerprint: "dev2",
      step1Installed: true,
      step2ProfileVerified: true,
      step3FirstActionDone: false,
      step4Completed: false,
      status: "IN_PROGRESS",
      rewardCredited: false,
      rewardCents: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob marks his referral profile used; cannot inflate invitedCount
  await assertSucceeds(
    bobDb.collection("referrals").doc(BOB_UID).update({
      userId: BOB_UID,
      referralCode: "UBG-BOB456",
      referredByCode: "UBG-ALICE1",
      referredByUid: ALICE_UID,
      usedReferral: true,
      updatedAt: now,
    })
  );

  // Client cannot write or inflate promoWallets
  await assertFails(
    aliceDb.collection("promoWallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      balanceCents: 9900,
      totalEarnedCents: 9900,
      totalSpentOnBoostCents: 0,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("promoWallets").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("promoWallets").doc(ALICE_UID).get());
});



