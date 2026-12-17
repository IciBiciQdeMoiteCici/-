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



