// Security rules for deleting an account, reports, blocked people and accepted terms, and for entries
// that would break the app for other people.
// Run with the Firestore emulator, next to firestore.test.js:
//   firebase emulators:exec --only firestore "node --test --test-concurrency=1 firestore.test.js firestore.directory.test.js firestore.reviews.test.js firestore.safety.test.js"
const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const firebase = require("firebase/compat/app").default;
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert");
const fs = require("node:fs");
require("firebase/compat/firestore");

// Invented people. Anna is the one who deletes her account.
const ANNA = "anna";
const BORIS = "boris";
const VERA = "vera";
const MODERATOR = "moderator_1";
const SECOND_MODERATOR = "moderator_2";
const CHAT = "threads/anna_boris";

const [host, port] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const now = () => firebase.firestore.FieldValue.serverTimestamp();
const earlier = (seconds = 60) => new Date(Date.now() - seconds * 1000);

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: process.env.GCP_PROJECT || "demo-no-project",
    firestore: { rules: fs.readFileSync("./firestore.rules", "utf8"), host, port: parseInt(port, 10) },
  });
});
after(async () => { if (testEnv) await testEnv.cleanup(); });
beforeEach(async () => {
  await testEnv.clearFirestore();
  for (const uid of [MODERATOR, SECOND_MODERATOR]) await seed(`directory_moderators/${uid}`, { addedOn: "2026-12-15" });
});

const contexts = new Map();
const as = (uid) => {
  if (!contexts.has(uid)) contexts.set(uid, (uid ? testEnv.authenticatedContext(uid) : testEnv.unauthenticatedContext()).firestore());
  return contexts.get(uid);
};
const seed = (path, data) => testEnv.withSecurityRulesDisabled((context) => context.firestore().doc(path).set(data));
async function stored(path) {
  let data;
  await testEnv.withSecurityRulesDisabled(async (context) => { data = (await context.firestore().doc(path).get()).data(); });
  return data;
}

// ── Sample data, written the way the app writes it ──────────────────────────

const profile = (uid, extra = {}) => ({ userId: uid, displayName: "Примерно име", city: "София", createdAt: earlier(), updatedAt: earlier(), ...extra });
const listing = (ownerId, extra = {}) => ({
  ownerId, ownerName: "Примерно име", ownerCity: "София", title: "Примерна обява за ремонт", category: "CONSTRUCTION",
  description: "Примерно описание на услугата.", tags: [],
  basicTitle: "Базов", basicDesc: "Вариант", basicPriceBgn: 10, basicDays: 1,
  standardTitle: "Стандартен", standardDesc: "Вариант", standardPriceBgn: 20, standardDays: 2,
  premiumTitle: "Разширен", premiumDesc: "Вариант", premiumPriceBgn: 30, premiumDays: 3,
  active: true, listingStatus: "ACTIVE", createdAt: earlier(), updatedAt: earlier(), ...extra,
});
const hiddenListing = (ownerId, extra = {}) => listing(ownerId, {
  active: false, hiddenByModerator: true, hiddenReason: "Подвеждаща цена", moderationId: "old_entry", ...extra,
});
const order = (buyerId, sellerId, extra = {}) => ({
  serviceId: "l1", serviceTitle: "Примерна обява за ремонт", sellerId, sellerName: "Продавач", buyerId, buyerName: "Клиент",
  participantUids: [buyerId, sellerId], packageTier: "Базов", priceBgn: 10, deliveryDays: 1, requirements: "Моят адрес е в описанието",
  status: "PENDING", reviewed: false, createdAt: earlier(), updatedAt: earlier(), ...extra,
});
const chat = ({ participantUids: [first, second] = [ANNA, BORIS], ...extra } = {}) => ({
  participantUids: [first, second], participantNames: { [first]: "Анна", [second]: "Борис" }, serviceTitle: "Проба",
  lastMessage: "Здравейте", lastSenderId: second, readByUids: [second], createdAt: earlier(), updatedAt: earlier(), ...extra,
});
const message = (senderId, extra = {}) => ({
  senderId, senderName: "Име", participantUids: [ANNA, BORIS], text: "Примерно съобщение", createdAt: earlier(), ...extra,
});
const notification = (recipientUid, senderId) => ({
  recipientUid, senderId, senderName: "Име", type: "MESSAGE", title: "Отговор", body: "Текст", read: false, targetType: "chat", createdAt: earlier(),
});
const listingReview = (authorId, extra = {}) => ({ authorId, authorName: "Име", rating: 2, comment: "Примерен отзив", createdAt: earlier(), ...extra });
const profileReview = (targetUserId, authorId, extra = {}) => ({
  targetUserId, authorId, authorName: "Име", rating: 2, comment: "Примерен отзив", createdAt: earlier(), updatedAt: earlier(), ...extra,
});

/** Tells which of many steps went wrong. */
const named = (name) => (error) => { throw new Error(`${name}: ${error.message}`); };

/** Anna's deletion has started: her profile is gone and the note is there. */
const annaIsLeaving = () => seed(`account_deletions/${ANNA}`, { startedAt: earlier() });
const annaBlocksBoris = () => seed(`users/${ANNA}/blocked/${BORIS}`, { createdAt: earlier() });

// ── The note that an account is being deleted ───────────────────────────────

/** The first step of the app: both profiles and the note, all at once. */
function startDeletion(uid, { deleted = ["users", "publicProfiles"], note = { startedAt: now() }, by = uid } = {}) {
  const db = as(by);
  const batch = db.batch();
  deleted.forEach((name) => batch.delete(db.doc(`${name}/${uid}`)));
  batch.set(db.doc(`account_deletions/${uid}`), note);
  return batch.commit();
}

test("the deletion starts only together with the end of the own profile", async () => {
  await seed(`users/${ANNA}`, profile(ANNA));
  await seed(`publicProfiles/${ANNA}`, profile(ANNA));
  await assertFails(startDeletion(ANNA, { deleted: [] }));
  await assertFails(startDeletion(ANNA, { deleted: ["users"] }));
  await assertFails(startDeletion(ANNA, { deleted: ["publicProfiles"] }));
  await assertFails(startDeletion(ANNA, { note: { startedAt: earlier() } }));
  await assertFails(startDeletion(ANNA, { note: { startedAt: now(), reason: "x" } }));
  await assertFails(startDeletion(ANNA, { note: { startedAt: now(), finishedAt: now() } }));
  assert.ok(await stored(`users/${ANNA}`));
  await assertSucceeds(startDeletion(ANNA));
  assert.equal(await stored(`users/${ANNA}`), undefined);
  assert.equal(await stored(`publicProfiles/${ANNA}`), undefined);
});

test("nobody starts the deletion of another person, and nobody takes the note back", async () => {
  await assertFails(as(BORIS).doc(`account_deletions/${ANNA}`).set({ startedAt: now() }));
  await assertFails(as(null).doc(`account_deletions/${ANNA}`).set({ startedAt: now() }));
  await annaIsLeaving();
  const note = as(ANNA).doc(`account_deletions/${ANNA}`);
  await assertFails(note.delete());
  await assertFails(note.set({ startedAt: now() }));
  await assertFails(note.update({ finishedAt: earlier() }));
  await assertFails(note.update({ finishedAt: now(), startedAt: now() }));
  await assertFails(as(BORIS).doc(`account_deletions/${ANNA}`).update({ finishedAt: now() }));
  await assertSucceeds(note.update({ finishedAt: now() }));
  await assertFails(note.update({ finishedAt: now() }));
});

test("only the person sees the note", async () => {
  await annaIsLeaving();
  await assertSucceeds(as(ANNA).doc(`account_deletions/${ANNA}`).get());
  await assertSucceeds(as(BORIS).doc(`account_deletions/${BORIS}`).get());
  await assertFails(as(BORIS).doc(`account_deletions/${ANNA}`).get());
  await assertFails(as(MODERATOR).doc(`account_deletions/${ANNA}`).get());
  await assertFails(as(ANNA).collection("account_deletions").get());
});

test("an account that is being deleted writes nothing new, also from a second phone, and others still can", async () => {
  await seed("services/l1", listing(VERA));
  await seed("directory_providers/free", business({ claimStatus: "UNCLAIMED", ownerUid: "" }));
  for (const uid of [ANNA, BORIS]) {
    await seed(`services/of_${uid}`, listing(uid));
    await seed(`orders/of_${uid}`, order(uid, VERA));
    await seed(`threads/${uid}_vera`, chat({ participantUids: [uid, VERA], completionConfirmedBy: [uid, VERA] }));
    await seed(`directory_providers/of_${uid}`, business({ ownerUid: uid }));
  }
  await annaIsLeaving();
  // On a second phone the old sign-in still works for up to an hour after the deletion.
  const steps = (uid) => {
    const db = as(uid);
    return {
      profile: () => db.doc(`users/${uid}`).set(profile(uid)),
      "public profile": () => db.doc(`publicProfiles/${uid}`).set(profile(uid)),
      "number for notifications": () => db.doc(`users/${uid}/fcmTokens/t1`).set({ token: "token-0123456789", platform: "android", updatedAt: earlier() }),
      favourite: () => db.doc(`users/${uid}/favorites/l1`).set({ serviceId: "l1", createdAt: earlier() }),
      "blocked person": () => db.doc(`users/${uid}/blocked/${VERA}`).set({ createdAt: now() }),
      "accepted terms": () => db.doc(`users/${uid}/consents/terms-2026-12`).set({ acceptedAt: now() }),
      "new listing": () => db.doc(`services/new_${uid}`).set(listing(uid)),
      "changed listing": () => db.doc(`services/of_${uid}`).update({ title: "Друго заглавие", updatedAt: earlier() }),
      "review of a listing": () => db.doc(`services/l1/reviews/new_${uid}`).set(listingReview(uid)),
      "review of a person": () => db.doc(`profileReviews/vera_${uid}`).set(profileReview(VERA, uid)),
      "new order": () => db.doc(`orders/new_${uid}`).set(order(uid, VERA)),
      "cancelled order": () => db.doc(`orders/of_${uid}`).update({ status: "CANCELLED", updatedAt: earlier(1) }),
      message: () => db.doc(`threads/${uid}_vera/messages/new`).set(message(uid, { participantUids: [uid, VERA] })),
      "last message": () => db.doc(`threads/${uid}_vera`).update({ lastMessage: "Ново", lastSenderId: uid, readByUids: [uid], updatedAt: earlier(1) }),
      notification: () => db.doc(`users/${VERA}/notifications/of_${uid}`).set(notification(VERA, uid)),
      report: () => db.doc(`reports/${uid}_LISTING_l1`).set(report(uid, "LISTING", { targetOwnerId: VERA })),
      "claim on a business": () => db.doc(`directory_claim_requests/free_${uid}`).set(claim({
        providerId: "free", userId: uid, status: "PENDING", lastAuditId: "", createdAt: now(), updatedAt: now(),
      })),
      "correction of a business": () => db.doc(`directory_moderation/free_${uid}_CORRECTION`).set({
        providerId: "free", providerName: "Примерна фирма", userId: uid, type: "CORRECTION", field: "NAME", proposedValue: "Вярно име",
        reason: "", details: "", status: "PENDING", decisionNote: "", lastAuditId: "", createdAt: now(), updatedAt: now(),
      }),
      "own business": () => {
        const id = `edited${++number}`;
        const changes = { website: "https://example.com/uslugi", checkedOn: new Date().toISOString().slice(0, 10) };
        const batch = db.batch();
        batch.update(db.doc(`directory_providers/of_${uid}`), { ...changes, lastAuditId: id, updatedAt: now() });
        batch.set(db.doc(`directory_audit_logs/${id}`), {
          action: "OWNER_EDITED", providerId: `of_${uid}`, requestId: "", actorUid: uid, actorRole: "OWNER", note: "",
          changedFields: Object.keys(changes), createdAt: now(),
        });
        return batch.commit();
      },
    };
  };
  for (const [name, step] of Object.entries(steps(ANNA))) await assertFails(step()).catch(named(name));
  for (const [name, step] of Object.entries(steps(BORIS))) await assertSucceeds(step()).catch(named(name));
  await assertSucceeds(as(ANNA).doc(`services/of_${ANNA}`).delete());
});

test("nobody reaches a person who is leaving or the name that deleted people get", async () => {
  for (const uid of [ANNA, VERA]) await seed(`services/of_${uid}`, listing(uid));
  const reach = (uid) => {
    const both = [BORIS, uid].sort();
    return [
      () => as(BORIS).doc(`threads/${both.join("_")}`).set(chat({ participantUids: both })),
      () => as(BORIS).doc(`orders/from_${uid}`).set(order(BORIS, uid, { serviceId: "of_vera" })),
      () => as(BORIS).doc(`users/${uid}/notifications/n1`).set(notification(uid, BORIS)),
    ];
  };
  await annaIsLeaving();
  for (const step of [...reach(ANNA), ...reach("deleted")]) await assertFails(step());
  for (const step of reach(VERA)) await assertSucceeds(step());
  await assertFails(as(ANNA).doc(CHAT).set(chat()));
});

test("a listing of a person who is leaving can be taken down, but never changed or brought back", async () => {
  await seed("services/l1", listing(ANNA));
  await annaIsLeaving();
  await seed(`account_deletions/${VERA}`, { startedAt: earlier() });
  const mine = as(ANNA).doc("services/l1");
  await assertFails(mine.update({ active: false, title: "Друго заглавие" }));
  await assertFails(mine.update({ active: false, hiddenByModerator: false }));
  for (const uid of [BORIS, VERA]) await assertFails(as(uid).doc("services/l1").update({ active: false }));
  await assertSucceeds(mine.update({ active: false }));
  await assertFails(mine.update({ active: true }));
  await assertFails(mine.update({ active: true, listingStatus: "ACTIVE", updatedAt: earlier(1) }));
  await assertSucceeds(mine.delete());
});

// ── What a person who is leaving may delete ─────────────────────────────────

test("a chat with all its messages is deleted only by somebody in it who is leaving", async () => {
  await seed(CHAT, chat());
  await seed(`${CHAT}/messages/m1`, message(ANNA));
  await seed(`${CHAT}/messages/m2`, message(BORIS));
  for (const uid of [ANNA, BORIS, VERA, MODERATOR]) {
    await assertFails(as(uid).doc(CHAT).delete());
    await assertFails(as(uid).doc(`${CHAT}/messages/m1`).delete());
  }
  await seed(`account_deletions/${VERA}`, { startedAt: earlier() });
  await assertFails(as(VERA).doc(CHAT).delete());
  await assertFails(as(VERA).doc(`${CHAT}/messages/m1`).delete());
  await annaIsLeaving();
  await assertFails(as(BORIS).doc(CHAT).delete());
  await assertFails(as(ANNA).doc(`${CHAT}/messages/m2`).update({ text: "Друг текст" }));
  await assertSucceeds(as(ANNA).doc(`${CHAT}/messages/m1`).delete());
  await assertSucceeds(as(ANNA).doc(CHAT).delete());
  // Messages that arrived at the last moment can still go, and the other person cannot write any more.
  await assertSucceeds(as(ANNA).doc(`${CHAT}/messages/m2`).delete());
  await assertFails(as(BORIS).doc(`${CHAT}/messages/m3`).set(message(BORIS)));
});

const buyerLeft = (extra = {}) => ({
  buyerId: "deleted", buyerName: "Изтрит потребител", requirements: "Изтрито заедно с акаунта.",
  participantUids: [BORIS, "deleted"], status: "CANCELLED", updatedAt: now(), ...extra,
});
const sellerLeft = (extra = {}) => ({
  sellerId: "deleted", sellerName: "Изтрит потребител", participantUids: [BORIS, "deleted"], status: "CANCELLED", updatedAt: now(), ...extra,
});

test("a buyer who is leaving takes name, ID and text out of the order, and nothing else", async () => {
  await seed("orders/o1", order(ANNA, BORIS));
  const mine = as(ANNA).doc("orders/o1");
  await assertFails(mine.update(buyerLeft()));
  await annaIsLeaving();
  await assertFails(mine.update(buyerLeft({ buyerName: "Друго име" })));
  await assertFails(mine.update(buyerLeft({ buyerId: VERA })));
  await assertFails(mine.update(buyerLeft({ requirements: "Обидно съобщение" })));
  await assertFails(mine.update({ buyerId: "deleted", buyerName: "Изтрит потребител", participantUids: [BORIS, "deleted"], status: "CANCELLED", updatedAt: now() }));
  await assertFails(mine.update(buyerLeft({ participantUids: [VERA, "deleted"] })));
  await assertFails(mine.update(buyerLeft({ status: "PENDING" })));
  await assertFails(mine.update(buyerLeft({ status: "COMPLETED" })));
  await assertFails(mine.update(buyerLeft({ sellerName: "Друго име" })));
  await assertFails(mine.update(buyerLeft({ priceBgn: 99 })));
  await assertFails(mine.update(buyerLeft({ updatedAt: earlier(1) })));
  await assertFails(mine.delete());
  await assertSucceeds(mine.update(buyerLeft()));
  const left = await stored("orders/o1");
  assert.deepEqual([left.sellerId, left.sellerName, left.priceBgn, left.serviceTitle], [BORIS, "Продавач", 10, "Примерна обява за ремонт"]);
  assert.ok(!JSON.stringify(left).includes(ANNA) && !JSON.stringify(left).includes("адрес"));
});

test("a seller who is leaving does the same, and a finished order stays finished", async () => {
  await seed("orders/o1", order(BORIS, ANNA, { status: "COMPLETED", reviewed: true }));
  await seed("orders/o2", order(BORIS, ANNA, { status: "DELIVERED" }));
  await annaIsLeaving();
  const db = as(ANNA);
  await assertFails(db.doc("orders/o1").update(sellerLeft()));
  await assertFails(db.doc("orders/o1").update(sellerLeft({ status: "COMPLETED", requirements: "Изтрито заедно с акаунта." })));
  await assertFails(db.doc("orders/o1").update(sellerLeft({ status: "COMPLETED", reviewed: false })));
  await assertFails(db.doc("orders/o1").update(sellerLeft({ status: "COMPLETED", sellerId: VERA })));
  await assertFails(db.doc("orders/o1").update(sellerLeft({ status: "COMPLETED", sellerName: "Друго име" })));
  await assertSucceeds(db.doc("orders/o1").update(sellerLeft({ status: "COMPLETED" })));
  await assertSucceeds(db.doc("orders/o2").update(sellerLeft()));
  assert.equal((await stored("orders/o1")).requirements, "Моят адрес е в описанието");
  // The other person still sees the order but can no longer be impersonated or removed.
  await assertSucceeds(as(BORIS).doc("orders/o1").get());
  await assertFails(as(ANNA).doc("orders/o1").get());
  await assertFails(as(BORIS).doc("orders/o1").delete());
  await assertFails(as(BORIS).doc("orders/o2").update({ status: "COMPLETED", updatedAt: earlier(1) }));
});

test("people outside an order cannot change it, and only the last one who leaves deletes it", async () => {
  await seed("orders/o1", order(BORIS, VERA));
  await annaIsLeaving();
  await assertFails(as(ANNA).doc("orders/o1").update(sellerLeft()));
  // Also not with exactly the values that the rule would expect from somebody in the order.
  await assertFails(as(ANNA).doc("orders/o1").update(buyerLeft({ participantUids: [BORIS, VERA, "deleted"] })));
  await assertFails(as(ANNA).doc("orders/o1").delete());
  await seed("orders/o2", order("deleted", ANNA, { buyerName: "Изтрит потребител", participantUids: [ANNA, "deleted"], status: "CANCELLED" }));
  await assertFails(as(BORIS).doc("orders/o2").delete());
  await assertFails(as(ANNA).doc("orders/o2").update({ sellerId: "deleted", sellerName: "Изтрит потребител", participantUids: ["deleted", "deleted"], updatedAt: now() }));
  // Somebody else who is leaving has nothing to do with this order either.
  await seed(`account_deletions/${VERA}`, { startedAt: now() });
  await assertFails(as(VERA).doc("orders/o2").delete());
  await assertSucceeds(as(ANNA).doc("orders/o2").delete());
});

test("reviews about a person who is leaving go, other reviews stay", async () => {
  await seed("services/l1", listing(ANNA));
  await seed("services/l2", listing(VERA, { active: false, listingStatus: "PAUSED" }));
  await seed("services/l1/reviews/r1", listingReview(BORIS));
  await seed("services/l2/reviews/r2", listingReview(BORIS));
  await seed("profileReviews/anna_boris", profileReview(ANNA, BORIS));
  await seed("profileReviews/vera_boris", profileReview(VERA, BORIS));
  await assertFails(as(ANNA).doc("services/l1/reviews/r1").delete());
  await assertFails(as(ANNA).doc("profileReviews/anna_boris").delete());
  await annaIsLeaving();
  await assertFails(as(ANNA).doc("services/l2/reviews/r2").delete());
  await assertFails(as(ANNA).doc("profileReviews/vera_boris").delete());
  await assertSucceeds(as(ANNA).collection("services/l1/reviews").where("rating", ">=", 1).get());
  // Never while other people still see the listing. Otherwise the bad reviews could go and the business go on.
  await assertFails(as(ANNA).doc("services/l1/reviews/r1").delete());
  await assertSucceeds(as(ANNA).doc("services/l1").update({ active: false }));
  await assertSucceeds(as(ANNA).doc("services/l1/reviews/r1").delete());
  await assertSucceeds(as(ANNA).collection("profileReviews").where("targetUserId", "==", ANNA).where("rating", ">=", 1).get());
  await assertSucceeds(as(ANNA).doc("profileReviews/anna_boris").delete());
});

test("people always may delete the reviews that they wrote", async () => {
  await seed("services/l1", listing(BORIS));
  await seed("services/l1/reviews/r1", listingReview(ANNA));
  await seed("profileReviews/boris_anna", profileReview(BORIS, ANNA));
  await assertFails(as(VERA).doc("services/l1/reviews/r1").delete());
  await assertFails(as(BORIS).doc("services/l1/reviews/r1").delete());
  await assertSucceeds(as(ANNA).doc("services/l1/reviews/r1").delete());
  await assertSucceeds(as(ANNA).doc("profileReviews/boris_anna").delete());
});

test("a person who is leaving finds and deletes the notifications they caused, and no others", async () => {
  await seed(`users/${BORIS}/notifications/n1`, notification(BORIS, ANNA));
  await seed(`users/${BORIS}/notifications/n2`, notification(BORIS, VERA));
  const inbox = as(ANNA).collection(`users/${BORIS}/notifications`);
  await assertFails(inbox.where("senderId", "==", ANNA).get());
  await assertFails(inbox.doc("n1").delete());
  await annaIsLeaving();
  await assertFails(inbox.get());
  await assertFails(inbox.where("senderId", "==", VERA).get());
  await assertFails(inbox.doc("n2").get());
  await assertFails(inbox.doc("n2").delete());
  const mine = await assertSucceeds(inbox.where("senderId", "==", ANNA).get());
  assert.deepEqual(mine.docs.map((doc) => doc.id), ["n1"]);
  await assertSucceeds(inbox.doc("n1").delete());
  await assertFails(as(VERA).collection(`users/${BORIS}/notifications`).where("senderId", "==", VERA).get());
});

// ── Giving up a business ────────────────────────────────────────────────────

const business = (extra = {}) => ({
  name: "Примерна фирма", sortName: "primerna firma", searchKeys: ["*@*"], category: "CONSTRUCTION", professions: ["roofer"],
  city: "Варна", district: "", province: "Варна", serviceArea: "NATIONWIDE", phone: "+359888000000", phoneBasis: "SUPPLIED_BY_BUSINESS",
  website: "https://example.com", description: "Примерно описание, дадено от фирмата.", descriptionOrigin: "SUPPLIED_BY_BUSINESS",
  sourceUrl: "https://example.com", quality: "CONFIRMED_BY_OWNER", checkedOn: "2026-12-15", status: "APPROVED_TO_PUBLISH", verification: "OWNER_VERIFIED",
  claimStatus: "CLAIMED", ownerUid: ANNA, ownerVerifiedOn: "2026-12-15", suppressionHashes: [], lastAuditId: "import_1",
  reuse: "SUPPLIED_BY_OWNER", createdAt: earlier(), updatedAt: earlier(), ...extra,
});
const claim = (extra = {}) => ({
  providerId: "b1", providerName: "Примерна фирма", userId: ANNA, method: "WEBSITE_TOKEN", code: "UBG-ABCD2345", role: "Управител", note: "",
  status: "APPROVED", decisionNote: "", lastAuditId: "a0", createdAt: earlier(), updatedAt: earlier(), ...extra,
});
const GIVEN_UP = {
  claimStatus: "UNCLAIMED", ownerUid: "", ownerVerifiedOn: "", verification: "UNVERIFIED", quality: "NOT_REVIEWED", status: "RESTRICTED",
  searchKeys: [], phone: "", phoneBasis: "NONE", website: "", description: "", descriptionOrigin: "NEUTRAL_FACTS", serviceArea: "LOCAL",
};
let number = 0;

function giveUp(uid, { provider = {}, audit = {}, withAudit = true, withClaim = false } = {}) {
  const db = as(uid);
  const batch = db.batch();
  const id = `given_up_${++number}`;
  const changes = { ...GIVEN_UP, ...provider };
  batch.update(db.doc("directory_providers/b1"), { ...changes, lastAuditId: id, updatedAt: now() });
  if (withAudit) batch.set(db.doc(`directory_audit_logs/${id}`), {
    action: "OWNERSHIP_GIVEN_UP", providerId: "b1", requestId: "", actorUid: uid, actorRole: "OWNER", note: "",
    changedFields: Object.keys(changes), createdAt: now(), ...audit,
  });
  if (withClaim) batch.delete(db.doc(`directory_claim_requests/b1_${ANNA}`));
  return batch.commit();
}

test("the owner of a business gives it up with the same result as when a moderator takes it back", async () => {
  await seed("directory_providers/b1", business());
  await seed(`directory_claim_requests/b1_${ANNA}`, claim());
  const mine = as(ANNA).doc(`directory_claim_requests/b1_${ANNA}`);
  await assertFails(mine.delete());
  for (const uid of [BORIS, MODERATOR]) await assertFails(giveUp(uid));
  await assertFails(giveUp(ANNA, { withAudit: false }));
  await assertFails(giveUp(ANNA, { audit: { actorRole: "MODERATOR" } }));
  await assertFails(giveUp(ANNA, { audit: { action: "OWNERSHIP_REVOKED" } }));
  await assertFails(giveUp(ANNA, { provider: { status: "APPROVED_TO_PUBLISH", searchKeys: ["*@*"] } }));
  await assertFails(giveUp(ANNA, { provider: { phone: "+359888000000", phoneBasis: "SUPPLIED_BY_BUSINESS" } }));
  await assertFails(giveUp(ANNA, { provider: { description: "Примерно описание, дадено от фирмата.", descriptionOrigin: "SUPPLIED_BY_BUSINESS" } }));
  await assertFails(giveUp(ANNA, { provider: { ownerUid: BORIS } }));
  await assertFails(giveUp(ANNA, { provider: { name: "Друго име" } }));
  await assertSucceeds(giveUp(ANNA, { withClaim: true }));
  const left = await stored("directory_providers/b1");
  assert.deepEqual([left.ownerUid, left.phone, left.description, left.status, left.name], ["", "", "", "RESTRICTED", "Примерна фирма"]);
  assert.equal(await stored(`directory_claim_requests/b1_${ANNA}`), undefined);
});

test("an approved claim also goes later, once the person no longer manages the business", async () => {
  await seed("directory_providers/b1", business());
  await seed(`directory_claim_requests/b1_${ANNA}`, claim());
  await assertSucceeds(giveUp(ANNA));
  await assertFails(giveUp(ANNA));
  await assertFails(as(BORIS).doc(`directory_claim_requests/b1_${ANNA}`).delete());
  await assertSucceeds(as(ANNA).doc(`directory_claim_requests/b1_${ANNA}`).delete());
});

test("an approved claim goes too when the business no longer exists", async () => {
  await seed(`directory_claim_requests/b1_${ANNA}`, claim());
  await assertSucceeds(as(ANNA).doc(`directory_claim_requests/b1_${ANNA}`).delete());
});

// ── Reports ─────────────────────────────────────────────────────────────────

async function seedReportable() {
  await seed("services/l1", listing(BORIS));
  await seed(`publicProfiles/${BORIS}`, profile(BORIS, { displayName: "Борис Примерен" }));
  await seed(CHAT, chat());
  await seed(`${CHAT}/messages/m1`, message(BORIS, { text: "Обидно съобщение" }));
  await seed("services/l1/reviews/r1", listingReview(BORIS, { comment: "Обиден отзив" }));
  await seed(`profileReviews/anna_boris`, profileReview(ANNA, BORIS, { comment: "Обиден отзив за човек" }));
}
const TARGETS = {
  LISTING: { targetId: "l1", quote: "Примерна обява за ремонт" },
  USER: { targetId: BORIS, quote: "Борис Примерен" },
  MESSAGE: { targetId: "m1", parentId: "anna_boris", quote: "Обидно съобщение" },
  SERVICE_REVIEW: { targetId: "r1", parentId: "l1", quote: "Обиден отзив" },
  PROFILE_REVIEW: { targetId: "anna_boris", quote: "Обиден отзив за човек" },
};
const report = (uid, targetType, extra = {}) => ({
  reporterId: uid, targetType, parentId: "", targetOwnerId: BORIS, reason: "ABUSE", details: "", status: "PENDING", decisionNote: "", moderationId: "",
  createdAt: now(), updatedAt: now(), ...TARGETS[targetType], ...extra,
});
const reportId = (uid, targetType, targetId = TARGETS[targetType].targetId) => `${uid}_${targetType}_${targetId}`;
const send = (uid, targetType, extra = {}) => {
  const data = report(uid, targetType, extra);
  return as(uid).doc(`reports/${reportId(uid, targetType, data.targetId)}`).set(data);
};
const waiting = (uid, targetType, extra = {}) => seed(
  `reports/${reportId(uid, targetType)}`, report(uid, targetType, { createdAt: earlier(), updatedAt: earlier(), ...extra })
);

test("a listing, a person, a message and both kinds of reviews can be reported with a true quote", async () => {
  await seedReportable();
  for (const type of Object.keys(TARGETS)) {
    await assertFails(send(ANNA, type, { quote: "Измислен цитат" }));
    await assertFails(send(ANNA, type, { targetOwnerId: VERA }));
    await assertFails(send(ANNA, type, { targetId: "missing" }));
    await assertSucceeds(send(ANNA, type));
  }
});

test("a report names the right place, a known reason and nothing more", async () => {
  await seedReportable();
  await assertFails(send(ANNA, "LISTING", { reason: "NO_SUCH_REASON" }));
  await assertFails(send(ANNA, "LISTING", { reason: "OTHER" }));
  await assertFails(send(ANNA, "LISTING", { details: "а".repeat(1001) }));
  await assertFails(send(ANNA, "LISTING", { details: 5 }));
  await assertFails(send(ANNA, "LISTING", { details: ["Списък вместо текст"] }));
  await assertFails(send(ANNA, "LISTING", { updatedAt: earlier() }));
  await assertFails(send(ANNA, "LISTING", { status: "APPROVED" }));
  await assertFails(send(ANNA, "LISTING", { decisionNote: "Прието" }));
  await assertFails(send(ANNA, "LISTING", { moderationId: "x1" }));
  await assertFails(send(ANNA, "LISTING", { createdAt: earlier() }));
  await assertFails(send(ANNA, "LISTING", { extra: true }));
  await assertFails(send(ANNA, "LISTING", { parentId: "l1" }));
  await assertFails(send(ANNA, "USER", { parentId: "l1" }));
  await assertFails(send(ANNA, "PROFILE_REVIEW", { parentId: "l1" }));
  await assertFails(send(ANNA, "LISTING", { reporterId: VERA }));
  await assertFails(as(ANNA).doc("reports/another_id").set(report(ANNA, "LISTING")));
  // An unknown kind of item, also when everything else belongs to a real review.
  await assertFails(as(ANNA).doc(`reports/${ANNA}_SOMETHING_anna_boris`).set(report(ANNA, "PROFILE_REVIEW", { targetType: "SOMETHING" })));
  await assertFails(as(ANNA).doc(`reports/${reportId(VERA, "LISTING")}`).set(report(VERA, "LISTING")));
  await assertFails(as(null).doc(`reports/${reportId(ANNA, "LISTING")}`).set(report(ANNA, "LISTING")));
  await assertSucceeds(send(ANNA, "LISTING", { reason: "OTHER", details: "Пет думи за случая" }));
  // A listing called 5, and the number 5 instead of its name.
  await seed("services/5", listing(BORIS));
  await seed("services/5/reviews/r1", listingReview(BORIS, { comment: "Обиден отзив" }));
  await assertFails(send(ANNA, "SERVICE_REVIEW", { parentId: 5 }));
  await assertSucceeds(send(ANNA, "SERVICE_REVIEW", { parentId: "5" }));
});

test("nobody reports themselves, a message of another chat or a listing that is not public", async () => {
  await seedReportable();
  for (const type of Object.keys(TARGETS)) await assertFails(send(BORIS, type));
  await assertFails(send(VERA, "MESSAGE"));
  await seed("services/l1", listing(BORIS, { active: false, listingStatus: "PAUSED" }));
  await assertFails(send(ANNA, "LISTING"));
});

test("nothing can be published under an ID that cannot be opened, reported or removed", async () => {
  await seed("services/l1", listing(BORIS));
  await seed(CHAT, chat());
  const places = (id) => [
    () => as(BORIS).doc(`services/${id}`).set(listing(BORIS)),
    () => as(BORIS).doc(`${CHAT}/messages/${id}`).set(message(BORIS)),
    () => as(VERA).doc(`services/l1/reviews/${id}`).set(listingReview(VERA)),
  ];
  for (const id of ["x".repeat(101), "a#b", "a?b", "a%b", "a b", "a.b", "обява", "a\nb"]) {
    for (const step of places(id)) await assertFails(step()).catch(named(JSON.stringify(id)));
  }
  for (const id of ["x".repeat(100), "Ab3dEf6hIj9kLmN2pQrS"]) for (const step of places(id)) await assertSucceeds(step());
  // A listing from before this rule still belongs to its owner.
  await seed(`services/${"x".repeat(150)}`, listing(BORIS));
  await assertSucceeds(as(BORIS).doc(`services/${"x".repeat(150)}`).update({ title: "Друго заглавие", updatedAt: earlier(1) }));
});

test("one report waits per person and item, and a new one can follow the answer", async () => {
  await seedReportable();
  await waiting(ANNA, "LISTING");
  await assertFails(send(ANNA, "LISTING", { reason: "SPAM" }));
  await assertSucceeds(send(VERA, "LISTING"));
  await waiting(ANNA, "LISTING", { status: "REJECTED", decisionNote: "Няма нарушение", moderationId: "e1", decidedAt: earlier() });
  await assertFails(as(ANNA).doc(`reports/${reportId(ANNA, "LISTING")}`).update({ status: "PENDING" }));
  await assertSucceeds(send(ANNA, "LISTING", { reason: "SPAM" }));
});

test("people see and delete only their own reports, moderators see all", async () => {
  await seedReportable();
  await waiting(ANNA, "LISTING");
  const id = `reports/${reportId(ANNA, "LISTING")}`;
  for (const uid of [BORIS, VERA, null]) {
    await assertFails(as(uid).doc(id).get());
    await assertFails(as(uid).doc(id).delete());
  }
  // Guessing the ID must not tell whether somebody has sent a report.
  await assertFails(as(BORIS).doc(`reports/${reportId(VERA, "USER")}`).get());
  await assertFails(as(MODERATOR).doc(id).delete());
  await assertSucceeds(as(ANNA).collection("reports").where("reporterId", "==", ANNA).limit(50).get());
  await assertFails(as(ANNA).collection("reports").where("reporterId", "==", ANNA).get());
  await assertFails(as(ANNA).collection("reports").limit(50).get());
  await assertFails(as(ANNA).collection("reports").where("targetOwnerId", "==", ANNA).limit(50).get());
  await assertSucceeds(as(MODERATOR).collection("reports").where("status", "==", "PENDING").limit(50).get());
  await assertFails(as(MODERATOR).collection("reports").where("status", "==", "PENDING").limit(51).get());
  await assertSucceeds(as(ANNA).doc(id).delete());
});

// ── Decisions of the moderators ─────────────────────────────────────────────

const removalId = async (type, path) => `${type}_${TARGETS[type].targetId}_${(await stored(path)).createdAt.toMillis()}`;
const pathOf = (type, extra = {}) => ({
  SERVICE_REVIEW: `services/${extra.parentId || "l1"}/reviews/${TARGETS.SERVICE_REVIEW.targetId}`,
  PROFILE_REVIEW: `profileReviews/${TARGETS.PROFILE_REVIEW.targetId}`,
})[type];

/** One decision the way the app saves it: the change, the answer to the report and the log entry, all at once. */
async function decide(uid, action, type, options = {}) {
  const { answer = {}, entry = {}, listingChange = {}, withEntry = true, withAnswer = true, withChange = true, reporter = ANNA } = options;
  const db = as(uid);
  const batch = db.batch();
  const removed = action === "REVIEW_REMOVED";
  const id = options.id || (removed ? await removalId(type, pathOf(type)) : `entry${++number}`);
  const key = reportId(reporter, type);
  if (withAnswer) batch.update(db.doc(`reports/${key}`), {
    status: action === "REPORT_REJECTED" ? "REJECTED" : "APPROVED", decisionNote: "Отговор на модератора", moderationId: id,
    decidedAt: now(), updatedAt: now(), ...answer,
  });
  if (withChange && action === "LISTING_HIDDEN") batch.update(db.doc("services/l1"), {
    active: false, hiddenByModerator: true, hiddenReason: "Подвеждаща цена", moderationId: id, ...listingChange,
  });
  if (withChange && action === "LISTING_SHOWN") batch.update(db.doc("services/l1"), {
    active: true, hiddenByModerator: false, hiddenReason: "", moderationId: id, ...listingChange,
  });
  if (withChange && removed) batch.delete(db.doc(pathOf(type)));
  if (withEntry) batch.set(db.doc(`moderation_logs/${id}`), {
    action, targetType: type, targetId: TARGETS[type].targetId, parentId: TARGETS[type].parentId || "", targetOwnerId: BORIS,
    reportId: withAnswer ? key : "", actorUid: uid, note: "Бележка", createdAt: now(), ...entry,
  });
  return batch.commit();
}

test("a moderator refuses or closes a report, always with an answer and an entry in the log", async () => {
  await seedReportable();
  for (const type of Object.keys(TARGETS)) await waiting(ANNA, type);
  for (const uid of [ANNA, BORIS, VERA]) await assertFails(decide(uid, "REPORT_REJECTED", "LISTING"));
  await assertFails(decide(MODERATOR, "REPORT_REJECTED", "LISTING", { withEntry: false }));
  await assertFails(decide(MODERATOR, "REPORT_REJECTED", "LISTING", { answer: { decisionNote: "" } }));
  await assertFails(decide(MODERATOR, "REPORT_REJECTED", "LISTING", { answer: { decisionNote: "а".repeat(1001) } }));
  await assertFails(decide(MODERATOR, "REPORT_REJECTED", "LISTING", { answer: { decisionNote: ["не", "е", "текст"] } }));
  await assertFails(decide(MODERATOR, "REPORT_REJECTED", "LISTING", { answer: { updatedAt: earlier() } }));
  await assertFails(decide(MODERATOR, "REPORT_REJECTED", "LISTING", { entry: { note: "а".repeat(1001) } }));
  await assertFails(decide(MODERATOR, "REPORT_REJECTED", "LISTING", { entry: { note: ["не", "е", "текст"] } }));
  await assertFails(decide(MODERATOR, "REPORT_REJECTED", "LISTING", { answer: { status: "APPROVED" } }));
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { answer: { status: "REJECTED" } }));
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { answer: { status: "PENDING" } }));
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { answer: { quote: "Друг цитат" } }));
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { answer: { decidedAt: earlier() } }));
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { entry: { actorUid: SECOND_MODERATOR } }));
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { entry: { createdAt: earlier() } }));
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { entry: { targetId: "l2" } }));
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { entry: { targetOwnerId: VERA } }));
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { entry: { targetType: "USER" } }));
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { entry: { parentId: "l2" } }));
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { entry: { reportId: reportId(ANNA, "USER") } }));
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { entry: { reportId: "" } }));
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { entry: { extra: true } }));
  await assertFails(decide(MODERATOR, "SOMETHING_ELSE", "LISTING"));
  // An entry about a change that was not made.
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { withChange: false }));
  await assertFails(decide(MODERATOR, "REVIEW_REMOVED", "SERVICE_REVIEW", { withChange: false }));
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { withAnswer: false }));
  await assertSucceeds(decide(MODERATOR, "REPORT_REJECTED", "LISTING"));
  await assertFails(decide(SECOND_MODERATOR, "REPORT_CLOSED", "LISTING"));
  await assertSucceeds(decide(MODERATOR, "REPORT_CLOSED", "MESSAGE"));
  await assertSucceeds(decide(MODERATOR, "REPORT_CLOSED", "USER"));
});

test("one entry of the log belongs to one decision and cannot be used again", async () => {
  await seedReportable();
  await waiting(ANNA, "LISTING");
  await waiting(VERA, "LISTING");
  // Two reports about the same listing, one entry.
  const db = as(MODERATOR);
  const answer = () => ({ status: "APPROVED", decisionNote: "Отговор", moderationId: "shared", decidedAt: now(), updatedAt: now() });
  const entry = (extra = {}) => ({
    action: "REPORT_CLOSED", targetType: "LISTING", targetId: "l1", parentId: "", targetOwnerId: BORIS,
    reportId: reportId(ANNA, "LISTING"), actorUid: MODERATOR, note: "", createdAt: now(), ...extra,
  });
  const both = db.batch();
  for (const uid of [ANNA, VERA]) both.update(db.doc(`reports/${reportId(uid, "LISTING")}`), answer());
  both.set(db.doc("moderation_logs/shared"), entry());
  await assertFails(both.commit());

  // A listing cannot be shown with an entry that says something else.
  await seed("services/l1", hiddenListing(BORIS));
  const other = db.batch();
  other.update(db.doc(`reports/${reportId(ANNA, "LISTING")}`), answer());
  other.update(db.doc("services/l1"), { active: true, hiddenByModerator: false, hiddenReason: "", moderationId: "shared" });
  other.set(db.doc("moderation_logs/shared"), entry());
  await assertFails(other.commit());
  await assertSucceeds(decide(MODERATOR, "LISTING_SHOWN", "LISTING", { withAnswer: false }));

  // Hidden, shown and hidden again: the first entry does not cover the second time.
  await assertSucceeds(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { withAnswer: false, id: "first" }));
  await assertSucceeds(decide(MODERATOR, "LISTING_SHOWN", "LISTING", { withAnswer: false }));
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { withAnswer: false, withEntry: false, id: "first" }));
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { withAnswer: false, id: "first" }));

  // The same for a report that comes again after its answer.
  await assertSucceeds(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { id: "answered" }));
  await waiting(ANNA, "LISTING");
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { withEntry: false, id: "answered" }));
  await assertSucceeds(decide(MODERATOR, "REPORT_CLOSED", "LISTING"));
});

test("an entry cannot claim that it answered a report", async () => {
  await seedReportable();
  await waiting(ANNA, "LISTING");
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { withAnswer: false, entry: { reportId: reportId(ANNA, "LISTING") } }));
  await assertSucceeds(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { withAnswer: false }));
});

test("no moderator decides about themselves", async () => {
  await seedReportable();
  await waiting(ANNA, "LISTING");
  await seed(`directory_moderators/${BORIS}`, { addedOn: "2026-12-15" });
  for (const action of ["REPORT_REJECTED", "REPORT_CLOSED", "LISTING_HIDDEN"]) await assertFails(decide(BORIS, action, "LISTING"));
  await assertFails(decide(BORIS, "LISTING_HIDDEN", "LISTING", { withAnswer: false }));
  // The entry may not hide who it is about.
  await assertFails(decide(BORIS, "REPORT_CLOSED", "LISTING", { entry: { targetOwnerId: VERA } }));
  await seed("services/l1", hiddenListing(BORIS));
  await assertFails(decide(BORIS, "LISTING_SHOWN", "LISTING", { withAnswer: false }));
  await assertSucceeds(decide(MODERATOR, "LISTING_SHOWN", "LISTING", { withAnswer: false }));
});

test("a moderator hides a listing with a reason, and its owner can only read or delete it", async () => {
  await seedReportable();
  await waiting(ANNA, "LISTING");
  for (const uid of [ANNA, BORIS]) await assertFails(decide(uid, "LISTING_HIDDEN", "LISTING", { withAnswer: false }));
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { withEntry: false, withAnswer: false }));
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { listingChange: { hiddenReason: "" } }));
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { listingChange: { hiddenReason: "а".repeat(501) } }));
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { listingChange: { hiddenReason: ["не", "е", "текст"] } }));
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { listingChange: { hiddenByModerator: false } }));
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { entry: { targetType: "USER" }, withAnswer: false }));
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { entry: { parentId: "l2" }, withAnswer: false }));
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { listingChange: { active: true } }));
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { listingChange: { title: "Друго заглавие" } }));
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { listingChange: { ownerId: MODERATOR } }));
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { entry: { targetOwnerId: VERA }, withAnswer: false }));
  await assertSucceeds(decide(MODERATOR, "LISTING_HIDDEN", "LISTING"));
  assert.equal((await stored(`reports/${reportId(ANNA, "LISTING")}`)).status, "APPROVED");

  const owners = as(BORIS).doc("services/l1");
  await assertSucceeds(owners.get());
  await assertFails(owners.update({ title: "Друго заглавие", updatedAt: earlier(1) }));
  await assertFails(owners.update({ active: true, listingStatus: "ACTIVE", updatedAt: earlier(1) }));
  await assertFails(owners.update({ hiddenByModerator: false }));
  await assertFails(as(ANNA).doc("services/l1").get());
  await assertSucceeds(as(MODERATOR).doc("services/l1").get());
  await assertFails(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { withAnswer: false }));
  await assertSucceeds(owners.delete());
});

test("only moderators list hidden listings, and nobody else's paused ones", async () => {
  await seed("services/l1", hiddenListing(BORIS));
  await seed("services/l2", listing(BORIS, { active: false, listingStatus: "PAUSED" }));
  await assertSucceeds(as(MODERATOR).collection("services").where("hiddenByModerator", "==", true).limit(50).get());
  await assertFails(as(ANNA).collection("services").where("hiddenByModerator", "==", true).limit(50).get());
  await assertFails(as(MODERATOR).collection("services").where("active", "==", false).get());
  await assertFails(as(MODERATOR).doc("services/l2").get());
  await assertSucceeds(as(ANNA).collection("services").where("active", "==", true).get());
  await assertSucceeds(as(BORIS).collection("services").where("ownerId", "==", BORIS).get());
});

test("a listing that is shown again is as public as its owner had left it", async () => {
  await seed("services/l1", hiddenListing(BORIS, { listingStatus: "PAUSED" }));
  const shown = (options = {}) => decide(MODERATOR, "LISTING_SHOWN", "LISTING", { withAnswer: false, ...options });
  await assertFails(shown());
  await assertFails(shown({ listingChange: { active: false, hiddenByModerator: true } }));
  await assertFails(shown({ listingChange: { active: false, hiddenReason: "Остава" } }));
  await assertSucceeds(shown({ listingChange: { active: false } }));
  await assertSucceeds(as(BORIS).doc("services/l1").update({ active: true, listingStatus: "ACTIVE", updatedAt: earlier(1) }));
  await assertFails(shown());
  await seed("services/l1", hiddenListing(BORIS));
  await assertSucceeds(shown());
});

test("owners cannot publish a listing that carries the moderators' fields", async () => {
  for (const extra of [{ hiddenByModerator: false }, { hiddenReason: "" }, { moderationId: "x" }]) {
    await assertFails(as(BORIS).doc("services/l9").set(listing(BORIS, extra)));
  }
  await seed("services/l1", listing(BORIS));
  await assertFails(as(BORIS).doc("services/l1").update({ hiddenByModerator: false, updatedAt: earlier(1) }));
});

test("a moderator removes a review, with an entry that belongs to exactly this review", async () => {
  await seedReportable();
  for (const type of ["SERVICE_REVIEW", "PROFILE_REVIEW"]) {
    await waiting(ANNA, type);
    for (const uid of [ANNA, VERA]) await assertFails(decide(uid, "REVIEW_REMOVED", type, { withAnswer: false }));
    await assertFails(as(MODERATOR).doc(pathOf(type)).delete());
    await assertFails(decide(MODERATOR, "REVIEW_REMOVED", type, { id: "another_entry" }));
    await assertFails(decide(MODERATOR, "REVIEW_REMOVED", type, { entry: { action: "REPORT_CLOSED" } }));
    await assertFails(decide(MODERATOR, "REVIEW_REMOVED", type, { entry: { parentId: "l2" } }));
    await assertFails(decide(MODERATOR, "REVIEW_REMOVED", type, { entry: { targetOwnerId: VERA }, withAnswer: false }));
    await assertFails(decide(MODERATOR, "REVIEW_REMOVED", type, { entry: { createdAt: earlier() } }));
    await assertSucceeds(decide(MODERATOR, "REVIEW_REMOVED", type));
    assert.equal(await stored(pathOf(type)), undefined);
  }
});

test("a review written again after that needs a new entry", async () => {
  await seedReportable();
  const first = await removalId("PROFILE_REVIEW", pathOf("PROFILE_REVIEW"));
  await assertSucceeds(decide(MODERATOR, "REVIEW_REMOVED", "PROFILE_REVIEW", { withAnswer: false }));
  await seed(pathOf("PROFILE_REVIEW"), profileReview(ANNA, BORIS, { createdAt: earlier(5), updatedAt: earlier(5) }));
  await assertFails(as(MODERATOR).doc(pathOf("PROFILE_REVIEW")).delete());
  await assertFails(decide(MODERATOR, "REVIEW_REMOVED", "PROFILE_REVIEW", { withAnswer: false, id: first }));
  await assertSucceeds(decide(MODERATOR, "REVIEW_REMOVED", "PROFILE_REVIEW", { withAnswer: false }));
});

test("nobody makes a review that cannot be removed by giving it the time of a removed one", async () => {
  for (const type of ["SERVICE_REVIEW", "PROFILE_REVIEW"]) {
    await seedReportable();
    const again = await stored(pathOf(type));
    await assertSucceeds(decide(MODERATOR, "REVIEW_REMOVED", type, { withAnswer: false }));
    await seed(pathOf(type), again);
    for (const uid of [ANNA, VERA]) await assertFails(as(uid).doc(pathOf(type)).delete());
    await assertSucceeds(as(SECOND_MODERATOR).doc(pathOf(type)).delete());
  }
  // Also not with the same review under several listings: the first entry stands for all of them.
  await seedReportable();
  const review = await stored(pathOf("SERVICE_REVIEW"));
  await assertSucceeds(decide(MODERATOR, "REVIEW_REMOVED", "SERVICE_REVIEW", { withAnswer: false }));
  for (const [id, owner] of [["l2", VERA], ["l3", MODERATOR]]) {
    await seed(`services/${id}`, listing(owner));
    await seed(`services/${id}/reviews/r1`, review);
  }
  for (const uid of [ANNA, VERA]) await assertFails(as(uid).doc("services/l2/reviews/r1").delete());
  await assertSucceeds(as(MODERATOR).doc("services/l2/reviews/r1").delete());
  await assertFails(as(MODERATOR).doc("services/l3/reviews/r1").delete());
  await assertSucceeds(as(SECOND_MODERATOR).doc("services/l3/reviews/r1").delete());
});

test("no moderator takes the ID that the removal of their own review would need", async () => {
  await seedReportable();
  await waiting(ANNA, "LISTING");
  await seed(`profileReviews/anna_${MODERATOR}`, profileReview(ANNA, MODERATOR));
  const { createdAt } = await stored(`profileReviews/anna_${MODERATOR}`);
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { id: `PROFILE_REVIEW_anna_${MODERATOR}_${createdAt.toMillis()}` }));
  // The shortest possible one, and one with a line break.
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { id: "SERVICE_REVIEW_x_0" }));
  await assertFails(decide(MODERATOR, "REPORT_CLOSED", "LISTING", { id: "SERVICE_REVIEW_x\n_0" }));
  await assertSucceeds(decide(MODERATOR, "REPORT_CLOSED", "LISTING"));
});

test("the removal of a review has one entry, written by the moderator who removed it", async () => {
  await seedReportable();
  const db = as(MODERATOR);
  const entry = (extra = {}) => ({
    action: "REVIEW_REMOVED", targetType: "PROFILE_REVIEW", targetId: "anna_boris", parentId: "", targetOwnerId: BORIS,
    reportId: "", actorUid: MODERATOR, note: "", createdAt: now(), ...extra,
  });
  const id = await removalId("PROFILE_REVIEW", "profileReviews/anna_boris");
  const remove = (entries, uid = MODERATOR) => {
    const batch = as(uid).batch();
    batch.delete(as(uid).doc("profileReviews/anna_boris"));
    for (const [key, data] of Object.entries(entries)) batch.set(as(uid).doc(`moderation_logs/${key}`), data);
    return batch.commit();
  };
  await assertFails(remove({ [id]: entry({ actorUid: SECOND_MODERATOR }) }));
  await assertFails(remove({ [id]: entry(), second_entry: entry() }));
  await assertFails(remove({ [id]: entry(), [id.replace("PROFILE_REVIEW", "LISTING")]: entry({ targetType: "LISTING" }) }));
  // Somebody who is leaving may delete the review about them, but not in the name of the moderators.
  await annaIsLeaving();
  await assertFails(remove({ [id]: entry({ actorUid: ANNA }) }, ANNA));
  await seed(`directory_moderators/${ANNA}`, { addedOn: "2026-12-15" });
  await assertFails(remove({ [id]: entry({ actorUid: ANNA, action: "SOMETHING" }) }, ANNA));
  await assertSucceeds(remove({}, ANNA));
});

test("no moderator removes a review about themselves or under their own listing", async () => {
  await seed("services/l1", listing(MODERATOR));
  await seed("services/l1/reviews/r1", listingReview(BORIS));
  await seed("profileReviews/anna_boris", profileReview(MODERATOR, BORIS));
  await assertFails(decide(MODERATOR, "REVIEW_REMOVED", "SERVICE_REVIEW", { withAnswer: false }));
  await assertFails(decide(MODERATOR, "REVIEW_REMOVED", "PROFILE_REVIEW", { withAnswer: false }));
  await assertSucceeds(decide(SECOND_MODERATOR, "REVIEW_REMOVED", "SERVICE_REVIEW", { withAnswer: false }));
  await assertSucceeds(decide(SECOND_MODERATOR, "REVIEW_REMOVED", "PROFILE_REVIEW", { withAnswer: false }));
});

test("no moderator answers a report about a review about themselves or under their own listing", async () => {
  // It may be invented praise, so refusing the report would help the moderator.
  await seedReportable();
  await seed("services/l1", listing(MODERATOR));
  await waiting(ANNA, "SERVICE_REVIEW");
  for (const action of ["REPORT_REJECTED", "REPORT_CLOSED"]) await assertFails(decide(MODERATOR, action, "SERVICE_REVIEW"));
  await assertSucceeds(decide(SECOND_MODERATOR, "REPORT_REJECTED", "SERVICE_REVIEW"));

  await seed(`directory_moderators/${ANNA}`, { addedOn: "2026-12-15" });
  await waiting(VERA, "PROFILE_REVIEW");
  for (const action of ["REPORT_REJECTED", "REPORT_CLOSED"]) await assertFails(decide(ANNA, action, "PROFILE_REVIEW", { reporter: VERA }));
  await assertSucceeds(decide(MODERATOR, "REPORT_CLOSED", "PROFILE_REVIEW", { reporter: VERA }));

  // A listing that is gone belongs to nobody, and the report must not wait for ever.
  await waiting(VERA, "SERVICE_REVIEW");
  await testEnv.withSecurityRulesDisabled((context) => context.firestore().doc("services/l1").delete());
  await assertSucceeds(decide(MODERATOR, "REPORT_CLOSED", "SERVICE_REVIEW", { reporter: VERA }));
});

test("only moderators read the log, and nobody writes, changes or deletes an entry by hand", async () => {
  await seed("moderation_logs/e1", { action: "REPORT_CLOSED", actorUid: MODERATOR, createdAt: earlier() });
  await assertSucceeds(as(SECOND_MODERATOR).doc("moderation_logs/e1").get());
  await assertSucceeds(as(MODERATOR).collection("moderation_logs").limit(50).get());
  await assertFails(as(MODERATOR).collection("moderation_logs").limit(51).get());
  for (const uid of [ANNA, null]) {
    await assertFails(as(uid).doc("moderation_logs/e1").get());
    await assertFails(as(uid).collection("moderation_logs").limit(50).get());
  }
  await assertFails(as(MODERATOR).doc("moderation_logs/e1").update({ note: "x" }));
  await assertFails(as(MODERATOR).doc("moderation_logs/e1").delete());
});

test("moderators still cannot read chats, profiles or orders of other people", async () => {
  await seedReportable();
  await seed(`users/${BORIS}`, profile(BORIS));
  await seed("orders/o1", order(ANNA, BORIS));
  await waiting(ANNA, "MESSAGE");
  for (const path of [CHAT, `${CHAT}/messages/m1`, `users/${BORIS}`, "orders/o1"]) await assertFails(as(MODERATOR).doc(path).get());
});

// ── Blocking ────────────────────────────────────────────────────────────────

test("only the person sees and changes their own blocked list", async () => {
  const mine = as(ANNA).doc(`users/${ANNA}/blocked/${BORIS}`);
  await assertFails(mine.set({ createdAt: now(), name: "Борис" }));
  await assertFails(mine.set({ createdAt: earlier() }));
  await assertFails(as(ANNA).doc(`users/${ANNA}/blocked/${ANNA}`).set({ createdAt: now() }));
  await assertFails(as(BORIS).doc(`users/${ANNA}/blocked/${VERA}`).set({ createdAt: now() }));
  await assertSucceeds(mine.set({ createdAt: now() }));
  await assertSucceeds(mine.set({ createdAt: now() }));
  await assertSucceeds(as(ANNA).collection(`users/${ANNA}/blocked`).get());
  for (const uid of [BORIS, VERA, MODERATOR, null]) {
    await assertFails(as(uid).doc(`users/${ANNA}/blocked/${BORIS}`).get());
    await assertFails(as(uid).collection(`users/${ANNA}/blocked`).get());
    await assertFails(as(uid).doc(`users/${ANNA}/blocked/${BORIS}`).delete());
  }
  await assertSucceeds(mine.delete());
});

test("a blocked person cannot open a chat, write, order or cause notifications, and other people still can", async () => {
  await seed("services/l1", listing(ANNA));
  // Every attempt is a new message, because an update that changes nothing is always allowed.
  const write = () => ({ lastMessage: `Ново ${++number}`, lastSenderId: BORIS, readByUids: [BORIS], updatedAt: new Date() });
  const steps = [
    () => as(BORIS).doc(CHAT).update(write()),
    () => as(BORIS).doc(CHAT).update({ completionRequestedBy: BORIS, completionConfirmedBy: [BORIS], ...write() }),
    () => as(BORIS).doc(`${CHAT}/messages/new_${++number}`).set(message(BORIS)),
    () => as(BORIS).doc(`orders/new_${++number}`).set(order(BORIS, ANNA)),
    () => as(BORIS).doc(`users/${ANNA}/notifications/new_${++number}`).set(notification(ANNA, BORIS)),
  ];
  await assertSucceeds(as(BORIS).doc(CHAT).set(chat()));
  for (const step of steps) await assertSucceeds(step());
  await annaBlocksBoris();
  for (const step of steps) await assertFails(step());
  // Nobody writes into a chat of other people.
  await assertFails(as(VERA).doc(`${CHAT}/messages/by_vera`).set(message(VERA, { participantUids: [VERA, ANNA] })));
  // Nobody can get around it by naming a third person in the message.
  await assertFails(as(BORIS).doc(`${CHAT}/messages/trick`).set(message(BORIS, { participantUids: [BORIS, VERA] })));
  await testEnv.withSecurityRulesDisabled((context) => context.firestore().doc(CHAT).delete());
  await assertFails(as(BORIS).doc(CHAT).set(chat()));
  await assertSucceeds(as(VERA).doc("orders/by_vera").set(order(VERA, ANNA)));
  await assertSucceeds(as(VERA).doc(`users/${ANNA}/notifications/by_vera`).set(notification(ANNA, VERA)));
  await assertSucceeds(as(ANNA).doc(`users/${ANNA}/blocked/${BORIS}`).delete());
  await assertSucceeds(as(BORIS).doc(CHAT).set(chat()));
});

test("a block works in one direction and leaves started work alone", async () => {
  await seed("services/l1", listing(ANNA));
  await seed(CHAT, chat({ completionRequestedBy: ANNA, completionConfirmedBy: [ANNA, BORIS] }));
  await seed("orders/o1", order(BORIS, ANNA, { status: "DELIVERED" }));
  await annaBlocksBoris();
  // Boris reads, finishes his order and writes his review.
  await assertSucceeds(as(BORIS).doc(CHAT).update({ readByUids: [BORIS, ANNA] }));
  await assertSucceeds(as(BORIS).doc("orders/o1").update({ status: "COMPLETED", updatedAt: earlier(1) }));
  await assertSucceeds(as(BORIS).doc("services/l1/reviews/r1").set(listingReview(BORIS)));
  await assertSucceeds(as(BORIS).doc("profileReviews/anna_boris").set(profileReview(ANNA, BORIS)));
  // Anna has not been blocked by him.
  await assertSucceeds(as(ANNA).doc(CHAT).update({ lastMessage: "Ново", lastSenderId: ANNA, updatedAt: earlier(1) }));
  await assertSucceeds(as(ANNA).doc(`${CHAT}/messages/m1`).set(message(ANNA)));
});

test("somebody who is blocked can only mark the chat as read or rated, for the two people in it", async () => {
  await seed(CHAT, chat());
  await annaBlocksBoris();
  const theirs = as(BORIS).doc(CHAT);
  // Anything else would break the list of chats of the person who blocked him.
  for (const marks of [5, "anna", [5], [BORIS, VERA]]) {
    await assertFails(theirs.update({ readByUids: marks }));
    await assertFails(theirs.update({ completionRatedByUids: marks }));
  }
  await assertSucceeds(theirs.update({ readByUids: [ANNA, BORIS] }));
  await assertSucceeds(theirs.update({ readByUids: [BORIS], completionRatedByUids: [BORIS] }));
});

test("an order needs a listing that exists", async () => {
  await assertFails(as(BORIS).doc("orders/o1").set(order(BORIS, ANNA)));
  await seed("services/l1", listing(ANNA));
  await assertSucceeds(as(BORIS).doc("orders/o1").set(order(BORIS, ANNA)));
});

// ── Entries that would break the app for other people ───────────────────────
//
// Older versions of the app stop showing a whole list when one entry has a value of the wrong kind in it.

// One value of every kind that the database knows.
const KINDS = {
  text: "5", number: 5, fraction: 1.5, flag: true, nothing: null, time: new Date(0), list: ["5"], map: { x: "5" },
  bytes: firebase.firestore.Blob.fromUint8Array(new Uint8Array([53])), place: new firebase.firestore.GeoPoint(1, 2),
};
const kindOf = (value) =>
  typeof value === "string" ? "text" : typeof value === "number" ? "number" : typeof value === "boolean" ? "flag" :
  Array.isArray(value) ? "list" : value instanceof Date ? "time" : "map";

/** The entry with every field, and every value in a list or map, replaced by each kind that does not belong there. */
function wrongVersions(entry) {
  const versions = [];
  const others = (value) => Object.entries(KINDS).filter(([kind]) => kind !== kindOf(value));
  for (const [field, value] of Object.entries(entry)) {
    for (const [kind, wrong] of others(value)) versions.push([`${field} is a ${kind}`, { [field]: wrong }]);
    // The database itself refuses a list in a list.
    if (Array.isArray(value)) for (const [kind, wrong] of others("")) {
      if (kind !== "list") versions.push([`${field} has a ${kind} in it`, { [field]: [value[0] ?? "x", wrong] }]);
    }
    if (kindOf(value) === "map") for (const [kind, wrong] of others("")) {
      versions.push([`${field} has a ${kind} in it`, { [field]: { ...value, [Object.keys(value)[0]]: wrong } }]);
    }
  }
  return versions;
}

const letters = (count) => "ж".repeat(count);
const texts = (count, length) => Array.from({ length: count }, (_, i) => `${i} `.padEnd(length, "ж"));
const photos = (count) => Array.from({ length: count }, (_, i) => String(i).repeat(160_000));
const withSmallPhotos = (entry) => Object.fromEntries(
  Object.entries(entry).map(([field, value]) => [field, field.endsWith("Images") ? value.map((photo) => photo.slice(0, 10)) : value])
);

// Every kind of entry that other people's phones read: all fields that the app writes, as long as it allows,
// and what has to be there before.
const ENTRIES = {
  "a listing": {
    path: "services/new",
    entry: listing(BORIS, {
      ownerName: letters(60), ownerTitle: letters(100), ownerCity: letters(160), ownerCities: texts(20, 80), ownerPhone: "+359888123456",
      title: letters(120), listingType: "OFFER", subcategory: letters(120), subcategories: texts(25, 120), customCategory: letters(60),
      pricingType: "TOTAL", description: letters(2000), tags: texts(10, 120), galleryImages: photos(4),
      basicTitle: letters(60), basicDesc: letters(300), standardTitle: letters(60), standardDesc: letters(300),
      premiumTitle: letters(60), premiumDesc: letters(300),
    }),
  },
  "a public profile": {
    path: `publicProfiles/${BORIS}`,
    entry: profile(BORIS, {
      displayName: letters(60), city: letters(80), headline: letters(100), bio: letters(500), skills: texts(30, 100), hourlyRateBgn: 5000,
      phone: "+359888123456", role: "BOTH", interestedCategories: texts(16, 20), customServices: texts(30, 100),
      portfolioDescription: letters(800), portfolioImages: photos(4), onboardingCompleted: true, photoUrl: `https://example.com/${"a".repeat(480)}`,
    }),
  },
  "an order": {
    before: { "services/l1": listing(ANNA) },
    path: "orders/new",
    entry: order(BORIS, ANNA, {
      serviceTitle: letters(120), sellerName: letters(60), buyerName: letters(60), deliveryDays: 365, requirements: letters(1000),
    }),
  },
  "a chat": {
    path: CHAT,
    entry: chat({
      participantNames: { [ANNA]: letters(60), [BORIS]: letters(60) }, serviceTitle: letters(120), lastMessage: letters(1000),
      completionRequestedBy: BORIS, completionConfirmedBy: [BORIS], completionRatedByUids: [],
    }),
  },
  "a message": {
    before: { [CHAT]: chat() },
    path: `${CHAT}/messages/new`,
    entry: message(BORIS, { senderName: letters(60), text: letters(1000) }),
  },
  "a notification": {
    path: `users/${ANNA}/notifications/new`,
    entry: {
      ...notification(ANNA, BORIS), senderName: letters(60), title: letters(120), body: letters(400), targetId: "a".repeat(120),
      peerId: BORIS, peerName: letters(60), serviceId: "l1", serviceTitle: letters(120), userId: ANNA,
    },
  },
  "a review of a listing": {
    before: { "services/l1": listing(ANNA) },
    path: "services/l1/reviews/new",
    entry: listingReview(BORIS, { authorName: letters(60), comment: letters(600) }),
  },
  "a review of a person": {
    before: { [CHAT]: chat({ completionConfirmedBy: [ANNA, BORIS] }) },
    path: `profileReviews/${ANNA}_${BORIS}`,
    entry: profileReview(ANNA, BORIS, { authorName: letters(60), orderContext: letters(120), comment: letters(600) }),
  },
};

for (const [name, { before: needed = {}, path, entry }] of Object.entries(ENTRIES)) {
  test(`${name} is accepted as long as the app allows, and never with a value of the wrong kind`, async () => {
    for (const [other, data] of Object.entries(needed)) await seed(other, data);
    const mine = as(BORIS).doc(path);
    const small = withSmallPhotos(entry);
    const refused = (write) => Promise.all(wrongVersions(small).map(([what, wrong]) => assertFails(write(wrong)).catch(named(what))));

    await refused((wrong) => mine.set({ ...small, ...wrong }));
    await assertSucceeds(mine.set(entry));
    // The same for a change of a good one.
    await seed(path, small);
    await refused((wrong) => mine.update(wrong));
  });
}

test("texts that would slow down other phones are refused", async () => {
  await seed("services/l1", listing(ANNA));
  await seed(CHAT, chat());
  const endless = letters(20_001);
  for (const field of ["ownerTitle", "customCategory", "basicTitle", "basicDesc", "standardTitle", "standardDesc", "premiumTitle", "premiumDesc"]) {
    await assertFails(as(BORIS).doc("services/new").set(listing(BORIS, { [field]: endless })));
  }
  for (const field of ["ownerCities", "subcategories", "tags"]) await assertFails(as(BORIS).doc("services/new").set(listing(BORIS, { [field]: [endless] })));
  for (const field of ["headline", "bio", "phone", "portfolioDescription", "photoUrl"]) {
    await assertFails(as(BORIS).doc(`publicProfiles/${BORIS}`).set(profile(BORIS, { [field]: endless })));
  }
  for (const field of ["skills", "interestedCategories", "customServices"]) {
    await assertFails(as(BORIS).doc(`publicProfiles/${BORIS}`).set(profile(BORIS, { [field]: [endless] })));
  }
  for (const [field, limit] of [["serviceTitle", 120], ["sellerName", 60], ["buyerName", 60]]) {
    await assertFails(as(BORIS).doc("orders/new").set(order(BORIS, ANNA, { [field]: letters(limit + 1) })));
  }
  for (const changed of [{ serviceTitle: letters(121) }, { lastMessage: letters(1001) }, { lastMessage: "" }, { participantNames: { [ANNA]: endless, [BORIS]: "Борис" } }]) {
    await assertFails(as(BORIS).doc(CHAT).update({ ...changed, updatedAt: earlier(1) }));
  }
  await assertFails(as(BORIS).doc(`${CHAT}/messages/new`).set(message(BORIS, { senderName: letters(61) })));
  await assertFails(as(BORIS).doc("services/l1/reviews/new").set(listingReview(BORIS, { authorName: letters(61) })));
  for (const [field, limit] of [["peerName", 60], ["serviceTitle", 120], ["targetId", 481], ["peerId", 481], ["serviceId", 481], ["userId", 481]]) {
    await assertFails(as(BORIS).doc(`users/${ANNA}/notifications/new`).set({ ...notification(ANNA, BORIS), [field]: "a".repeat(limit + 1) }));
  }
});

test("each of the four pictures of a listing and of a profile is checked", async () => {
  for (const place of [0, 1, 2, 3]) {
    for (const wrong of [5, null, { a: "b" }]) {
      const pictures = ["1", "2", "3", "4"].map((picture, i) => (i === place ? wrong : picture));
      await assertFails(as(BORIS).doc("services/new").set(listing(BORIS, { galleryImages: pictures }))).catch(named(JSON.stringify(pictures)));
      await assertFails(as(BORIS).doc(`publicProfiles/${BORIS}`).set(profile(BORIS, { portfolioImages: pictures }))).catch(named(JSON.stringify(pictures)));
    }
  }
});

test("what people write in their lists comes through, whatever the signs", async () => {
  const words = ["", "Ремонт на покриви – до 50 м²", "C++ / C#", "a.b*c", "(x|y)", "[z]", "\\d+", "$5^", "{1}", "?", "<", "~", "<~>", "<~><~> Ремонт <~><~>", "<~next~", "~next~>", "next", "x", "👍🏽", ""];
  await assertSucceeds(as(BORIS).doc("services/new").set(listing(BORIS, { subcategories: words, tags: words.slice(0, 10), ownerCities: ["гр. Бяла\n(Варна)"] })));
  await assertSucceeds(as(BORIS).doc(`publicProfiles/${BORIS}`).set(profile(BORIS, { skills: words, customServices: words, bio: "Първи ред\nВтори ред" })));
  await assertSucceeds(as(BORIS).doc(CHAT).set(chat({ participantNames: { [ANNA]: "<~> Анна <~>", [BORIS]: "Борис 'Б.' \\ \"Ко\"" } })));
});

test("a listing that was broken before these rules can be repaired, hidden and deleted", async () => {
  const broken = { basicTitle: 5, tags: ["ремонт", 5], ownerTitle: null };
  for (const id of ["l1", "l2", "l3"]) await seed(`services/${id}`, listing(BORIS, broken));
  const { basicTitle, tags } = listing(BORIS);
  await assertSucceeds(decide(MODERATOR, "LISTING_HIDDEN", "LISTING", { withAnswer: false }));
  await assertSucceeds(as(BORIS).doc("services/l2").update({ basicTitle, tags, ownerTitle: "", updatedAt: earlier(1) }));
  for (const id of ["l1", "l3"]) await assertSucceeds(as(BORIS).doc(`services/${id}`).delete());
});

test("a chat belongs to the two people in its ID, so nobody can take the place of a chat between others", async () => {
  // Vera tries to be first in the chat of Anna and Boris.
  for (const participantUids of [[ANNA, VERA], [BORIS, VERA], [ANNA, BORIS]]) {
    await assertFails(as(VERA).doc(CHAT).set(chat({ participantUids })));
  }
  // Also the own chat has only one ID, with the two people in order.
  for (const id of ["boris_anna", "annaboris", "anna-boris", "anna_boris_", "x_anna_boris", "anna_boris2", "Anna_boris", "chat1"]) {
    await assertFails(as(BORIS).doc(`threads/${id}`).set(chat())).catch(named(id));
  }
  await assertFails(as(BORIS).doc("threads/boris_anna").set(chat({ participantUids: [BORIS, ANNA] })));
  await assertFails(as(BORIS).doc(CHAT).set(chat({ participantUids: [BORIS, ANNA] })));
  await assertFails(as(BORIS).doc("threads/boris_boris").set(chat({ participantUids: [BORIS, BORIS] })));
  await assertFails(as(BORIS).doc(CHAT).set(chat({ completionConfirmedBy: [BORIS, BORIS, BORIS] })));
  await assertSucceeds(as(BORIS).doc(CHAT).set(chat()));
  await assertFails(as(BORIS).doc(CHAT).update({ participantUids: [BORIS, VERA], updatedAt: earlier(1) }));
  await assertSucceeds(as(ANNA).doc("threads/anna_vera").set(chat({ participantUids: [ANNA, VERA] })));
});

test("a chat and its messages tell only about the two people in it", async () => {
  await seed(CHAT, chat());
  const mine = as(BORIS).doc(CHAT);
  for (const changed of [
    { participantNames: { [ANNA]: "Анна", [BORIS]: "Борис", [VERA]: "Вера" } }, { readByUids: [BORIS, VERA] }, { readByUids: [BORIS, BORIS, BORIS] },
    { completionRatedByUids: [VERA] }, { completionRatedByUids: [BORIS, BORIS, BORIS] },
  ]) await assertFails(mine.update({ ...changed, updatedAt: earlier(1) })).catch(named(JSON.stringify(changed)));
  for (const participantUids of [[BORIS, VERA], [BORIS, BORIS], [BORIS, 5]]) {
    await assertFails(mine.collection("messages").doc("new").set(message(BORIS, { participantUids })));
  }
  await assertSucceeds(mine.collection("messages").doc("new").set(message(BORIS, { participantUids: [BORIS, ANNA] })));
});

test("the IDs in an order and a notification can be opened by the app", async () => {
  await seed("services/l1", listing(ANNA));
  await seed("services/l1/reviews/r1", listingReview(VERA));
  // The app would look for a page with this address and stop.
  await assertFails(as(BORIS).doc("orders/new").set(order(BORIS, ANNA, { serviceId: "l1/reviews/r1" })));
  // Listings like these may be there from before. An order for one is refused, also when its ID only looks the same.
  for (const id of ["a#b", "5"]) await seed(`services/${id}`, listing(ANNA));
  for (const serviceId of ["a#b", 5]) await assertFails(as(BORIS).doc("orders/new").set(order(BORIS, ANNA, { serviceId }))).catch(named(serviceId));
  for (const seller of ["a b", 5]) await assertFails(as(BORIS).doc("orders/new").set(order(BORIS, seller))).catch(named(seller));
  await assertSucceeds(as(BORIS).doc("orders/new").set(order(BORIS, ANNA, { serviceId: "5" })));
  for (const field of ["targetId", "peerId", "serviceId", "userId"]) {
    for (const id of ["l1/reviews/r1", "a#b", "a b"]) {
      await assertFails(as(BORIS).doc(`users/${ANNA}/notifications/new`).set({ ...notification(ANNA, BORIS), [field]: id })).catch(named(`${field} ${id}`));
    }
  }
  await assertSucceeds(as(BORIS).doc(`users/${ANNA}/notifications/new`).set({ ...notification(ANNA, BORIS), targetId: "", peerId: BORIS, serviceId: "l1", userId: "" }));
});

// ── Accepted terms ──────────────────────────────────────────────────────────

test("the person accepts a version once, and it goes only with the account", async () => {
  const mine = as(ANNA).doc(`users/${ANNA}/consents/terms-2026-12`);
  await assertFails(mine.set({ acceptedAt: earlier() }));
  await assertFails(mine.set({ acceptedAt: now(), name: "Анна" }));
  await assertFails(as(ANNA).doc(`users/${ANNA}/consents/Нещо друго`).set({ acceptedAt: now() }));
  await assertFails(as(BORIS).doc(`users/${ANNA}/consents/terms-2026-12`).set({ acceptedAt: now() }));
  await assertSucceeds(mine.set({ acceptedAt: now() }));
  await assertFails(mine.set({ acceptedAt: now() }));
  await assertFails(mine.delete());
  await assertSucceeds(mine.get());
  for (const uid of [BORIS, MODERATOR, null]) await assertFails(as(uid).doc(`users/${ANNA}/consents/terms-2026-12`).get());
  await annaIsLeaving();
  await assertFails(as(BORIS).doc(`users/${ANNA}/consents/terms-2026-12`).delete());
  await assertSucceeds(mine.delete());
});
