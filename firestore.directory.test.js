// Security rules of the business directory (collections directory_*).
// Run with the Firestore emulator, next to firestore.test.js:
//   firebase emulators:exec --only firestore "node --test --test-concurrency=1 firestore.test.js firestore.directory.test.js"
const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const firebase = require("firebase/compat/app").default;
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert");
const fs = require("node:fs");
require("firebase/compat/firestore");

const PROVIDERS = "directory_providers";
const CLAIMS = "directory_claim_requests";
const REQUESTS = "directory_moderation";
const AUDIT = "directory_audit_logs";
const BATCHES = "directory_import_batches";
const MODERATORS = "directory_moderators";

const VISITOR = "visitor_1";
const OWNER = "owner_1";
const MODERATOR = "moderator_1";
const SECOND_MODERATOR = "moderator_2";

const [host, port] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const now = () => firebase.firestore.FieldValue.serverTimestamp();
const day = (offset = 0) => new Date(Date.now() + offset * 86400000).toISOString().slice(0, 10);

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: process.env.GCP_PROJECT || "demo-no-project",
    firestore: { rules: fs.readFileSync("./firestore.rules", "utf8"), host, port: parseInt(port, 10) },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  await testEnv.clearFirestore();
  await seed(MODERATORS, MODERATOR, { addedOn: day() });
  await seed(MODERATORS, SECOND_MODERATOR, { addedOn: day() });
});

const as = (uid) => (uid ? testEnv.authenticatedContext(uid) : testEnv.unauthenticatedContext()).firestore();

async function seed(collection, id, data) {
  await testEnv.withSecurityRulesDisabled((context) => context.firestore().collection(collection).doc(id).set(data));
}

async function stored(collection, id) {
  let data;
  await testEnv.withSecurityRulesDisabled(async (context) => {
    data = (await context.firestore().collection(collection).doc(id).get()).data();
  });
  return data;
}

// An invented business, stored the way the import tool writes it.
const KEYS = ["p:electrician@c:Варна", "p:electrician@*", "k:PLUMBING_ELECTRIC@c:Варна", "*@c:Варна", "*@*", "n:pri"];
const business = (overrides = {}) => ({
  schemaVersion: 1, name: "Примерна фирма", sortName: "primerna firma", searchKeys: KEYS,
  category: "PLUMBING_ELECTRIC", professions: ["electrician"], city: "Варна", district: "", province: "Варна", serviceArea: "LOCAL",
  phone: "+35952000000", phoneBasis: "LICENSED_PROVIDER", website: "https://example.com",
  description: "", descriptionOrigin: "NEUTRAL_FACTS",
  sourceId: "overture-places", sourceName: "Overture Maps – Places", sourceUrl: "https://overturemaps.org", sourceRecordId: "r1",
  licenceRef: "CDLA-Permissive-2.0", reuse: "ALLOWED_BY_LICENCE_WITH_ATTRIBUTION", quality: "SERVICE_STATED_ON_WEBSITE",
  collectedOn: "2026-12-14", checkedOn: "2026-12-15", status: "APPROVED_TO_PUBLISH", verification: "SOURCE_CHECKED",
  claimStatus: "UNCLAIMED", ownerUid: "", ownerVerifiedOn: "", suppressionHashes: [], lastAuditId: "import_1",
  importBatchId: "batch_1", createdAt: new Date("2026-12-15"), updatedAt: new Date("2026-12-15"),
  ...overrides,
});
const owned = (overrides = {}) => business({
  claimStatus: "CLAIMED", ownerUid: OWNER, ownerVerifiedOn: "2026-11-01", verification: "OWNER_VERIFIED", quality: "CONFIRMED_BY_OWNER",
  phone: "+359888000000", phoneBasis: "SUPPLIED_BY_BUSINESS", description: "Ремонт и изграждане на електрически инсталации.",
  descriptionOrigin: "SUPPLIED_BY_BUSINESS", searchKeys: [...KEYS, "+p:electrician@c:Варна"], ...overrides,
});
const hidden = (overrides = {}) => business({ status: "RESTRICTED", searchKeys: [], ...overrides });

const claim = (uid, overrides = {}) => ({
  providerId: "b1", providerName: "Примерна фирма", userId: uid, method: "WEBSITE_TOKEN", code: "UBG-ABCD2345", role: "Управител", note: "",
  status: "PENDING", decisionNote: "", lastAuditId: "", createdAt: now(), updatedAt: now(), ...overrides,
});
const question = (uid, type, overrides = {}) => ({
  providerId: "b1", providerName: "Примерна фирма", userId: uid, type, field: "", proposedValue: "", reason: "", details: "",
  status: "PENDING", decisionNote: "", lastAuditId: "", createdAt: now(), updatedAt: now(), ...overrides,
});
const correction = (uid, overrides = {}) => question(uid, "CORRECTION", { field: "NAME", proposedValue: "Вярно име", ...overrides });
const dated = (data) => ({ ...data, createdAt: new Date("2026-12-15"), updatedAt: new Date("2026-12-15") });

let auditNumber = 0;

/** One change the way the app saves it: everything at once, pointing to one new log entry. */
function change(uid, action, options) {
  const { provider, claims = {}, requests = {}, requestId = "", audit = {}, id = "b1", withAudit = true } = options;
  const auditId = options.auditId || `audit_${++auditNumber}`;
  const db = as(uid);
  const batch = db.batch();
  if (provider) batch.update(db.collection(PROVIDERS).doc(id), { updatedAt: now(), ...provider, lastAuditId: auditId });
  const decide = (collection, decisions) => Object.entries(decisions).forEach(([key, decision]) => batch.update(
    db.collection(collection).doc(key),
    { decisionNote: "", decidedAt: now(), updatedAt: now(), ...decision, lastAuditId: auditId }
  ));
  decide(CLAIMS, claims);
  decide(REQUESTS, requests);
  if (withAudit) {
    const entry = {
      action, providerId: id, requestId, actorUid: uid, actorRole: action === "OWNER_EDITED" ? "OWNER" : "MODERATOR", note: "",
      changedFields: Object.keys(provider || {}).sort(), createdAt: now(), ...audit,
    };
    // A field set to undefined is left out.
    batch.set(db.collection(AUDIT).doc(auditId), Object.fromEntries(Object.entries(entry).filter(([, value]) => value !== undefined)));
  }
  return batch.commit();
}

const HIDE = { status: "RESTRICTED", searchKeys: [] };
const GRANT = () => ({
  claimStatus: "CLAIMED", ownerUid: OWNER, ownerVerifiedOn: day(), verification: "OWNER_VERIFIED", quality: "CONFIRMED_BY_OWNER",
  checkedOn: day(), searchKeys: [...KEYS, "+p:electrician@c:Варна"],
});
const REVOKE = {
  claimStatus: "UNCLAIMED", ownerUid: "", ownerVerifiedOn: "", verification: "UNVERIFIED", quality: "NOT_REVIEWED", status: "RESTRICTED",
  searchKeys: [], phone: "", phoneBasis: "NONE", website: "", description: "", descriptionOrigin: "NEUTRAL_FACTS", serviceArea: "LOCAL",
};
const ERASE = () => ({
  ...REVOKE, status: "REJECTED", name: "", sortName: "", category: "", professions: [], city: "", district: "", province: "",
  checkedOn: day(), suppressionHashes: ["0123456789abcdef0123456789abcdef"],
});
const EDIT = (overrides = {}) => ({
  phone: "+35952000001", phoneBasis: "SUPPLIED_BY_BUSINESS", website: "https://example.com/uslugi",
  description: "Ново описание, написано от самата фирма, с достатъчна дължина.", descriptionOrigin: "SUPPLIED_BY_BUSINESS",
  serviceArea: "NATIONWIDE", checkedOn: day(), ...overrides,
});

// ── Reading ─────────────────────────────────────────────────────────────────

test("signed-out people read nothing from the directory", async () => {
  await seed(PROVIDERS, "b1", business());
  const db = as(null);
  await assertFails(db.collection(PROVIDERS).doc("b1").get());
  await assertFails(db.collection(PROVIDERS).where("status", "==", "APPROVED_TO_PUBLISH").limit(10).get());
  for (const name of [CLAIMS, REQUESTS, AUDIT, BATCHES, MODERATORS]) await assertFails(db.collection(name).limit(10).get());
});

test("people read published businesses, never pending, hidden or erased ones", async () => {
  await seed(PROVIDERS, "b1", business());
  await seed(PROVIDERS, "pending", hidden({ status: "PENDING_REVIEW" }));
  await seed(PROVIDERS, "hidden", hidden());
  await seed(PROVIDERS, "erased", hidden({ status: "REJECTED", name: "" }));
  const visitor = as(VISITOR).collection(PROVIDERS);
  await assertSucceeds(visitor.doc("b1").get());
  for (const id of ["pending", "hidden", "erased"]) {
    await assertFails(visitor.doc(id).get());
    await assertSucceeds(as(MODERATOR).collection(PROVIDERS).doc(id).get());
  }
  assert.equal((await visitor.doc("missing").get()).exists, false);
});

test("lists hold published businesses only and at most 50 of them", async () => {
  await seed(PROVIDERS, "b1", business());
  await seed(PROVIDERS, "hidden", hidden());
  const visitor = as(VISITOR).collection(PROVIDERS);
  const published = visitor.where("status", "==", "APPROVED_TO_PUBLISH");
  assert.equal((await assertSucceeds(published.limit(50).get())).size, 1);
  await assertFails(published.limit(51).get());
  await assertFails(published.get());
  await assertFails(visitor.limit(10).get());
  await assertFails(visitor.where("status", "==", "RESTRICTED").limit(10).get());
  await assertFails(visitor.where("status", "in", ["RESTRICTED", "APPROVED_TO_PUBLISH"]).limit(10).get());
  const queue = as(MODERATOR).collection(PROVIDERS).where("status", "in", ["RESTRICTED", "PENDING_REVIEW"]);
  assert.equal((await assertSucceeds(queue.limit(50).get())).size, 1);
  await assertFails(queue.limit(51).get());
});

test("the app's searches are allowed", async () => {
  await seed(PROVIDERS, "b1", business());
  await seed(PROVIDERS, "b2", business({ name: "Друга фирма", sortName: "druga firma" }));
  const published = as(VISITOR).collection(PROVIDERS).where("status", "==", "APPROVED_TO_PUBLISH");
  const ordered = (query) => query.orderBy("sortName").orderBy(firebase.firestore.FieldPath.documentId());
  const one = await assertSucceeds(ordered(published.where("searchKeys", "array-contains", KEYS[0])).limit(21).get());
  assert.deepEqual(one.docs.map((d) => d.id), ["b2", "b1"]);
  const next = await assertSucceeds(
    ordered(published.where("searchKeys", "array-contains-any", [KEYS[0], "n:dru"])).startAfter("druga firma", "b2").limit(21).get()
  );
  assert.deepEqual(next.docs.map((d) => d.id), ["b1"]);
  await assertSucceeds(published.where("serviceArea", "in", ["REMOTE", "NATIONWIDE"]).limit(49).get());
});

// ── Nobody writes around the workflows ──────────────────────────────────────

test("no account of the app creates or deletes a business, a batch or a moderator", async () => {
  await seed(PROVIDERS, "b1", owned());
  for (const uid of [VISITOR, OWNER, MODERATOR]) {
    const db = as(uid);
    await assertFails(db.collection(PROVIDERS).doc("new").set(business()));
    await assertFails(db.collection(PROVIDERS).doc("b1").delete());
    await assertFails(db.collection(BATCHES).doc("batch_2").set({ records: 1 }));
    await assertFails(db.collection(MODERATORS).doc(uid).set({ addedOn: day() }));
    await assertFails(db.collection(MODERATORS).doc(MODERATOR).delete());
  }
});

test("people learn only whether they are moderators themselves", async () => {
  await assertSucceeds(as(MODERATOR).collection(MODERATORS).doc(MODERATOR).get());
  assert.equal((await assertSucceeds(as(VISITOR).collection(MODERATORS).doc(VISITOR).get())).exists, false);
  await assertFails(as(VISITOR).collection(MODERATORS).doc(MODERATOR).get());
  await assertFails(as(MODERATOR).collection(MODERATORS).limit(10).get());
});

// ── Claims ──────────────────────────────────────────────────────────────────

test("a person claims an unclaimed, published business in their own name", async () => {
  await seed(PROVIDERS, "b1", business());
  await assertSucceeds(as(OWNER).collection(CLAIMS).doc(`b1_${OWNER}`).set(claim(OWNER)));
});

test("a claim cannot be forged, decided in advance or stuffed with other data", async () => {
  await seed(PROVIDERS, "b1", business());
  const mine = as(OWNER).collection(CLAIMS).doc(`b1_${OWNER}`);
  const { role, ...withoutRole } = claim(OWNER);
  const bad = [
    claim(VISITOR), claim(OWNER, { status: "APPROVED" }), claim(OWNER, { decisionNote: "Одобрена" }), claim(OWNER, { lastAuditId: "import_1" }),
    claim(OWNER, { providerName: "Друго име" }), claim(OWNER, { providerId: "b2" }), claim(OWNER, { method: "TRUST_ME" }),
    claim(OWNER, { code: "1234" }), claim(OWNER, { role: "" }), claim(OWNER, { role: "x".repeat(81) }), claim(OWNER, { note: "x".repeat(501) }),
    claim(OWNER, { createdAt: new Date("2026-01-01") }), claim(OWNER, { updatedAt: new Date("2026-01-01") }),
    claim(OWNER, { extra: true }), withoutRole,
  ];
  for (const data of bad) await assertFails(mine.set(data));
  await assertFails(as(OWNER).collection(CLAIMS).doc("any-id").set(claim(OWNER)));
  await assertFails(as(OWNER).collection(CLAIMS).doc(`b1_${VISITOR}`).set(claim(OWNER)));
});

test("hidden, missing and already claimed businesses cannot be claimed", async () => {
  await seed(PROVIDERS, "b1", hidden());
  const mine = as(VISITOR).collection(CLAIMS).doc(`b1_${VISITOR}`);
  await assertFails(mine.set(claim(VISITOR)));
  await seed(PROVIDERS, "b1", owned());
  await assertFails(mine.set(claim(VISITOR)));
  await assertFails(as(VISITOR).collection(CLAIMS).doc(`b9_${VISITOR}`).set(claim(VISITOR, { providerId: "b9" })));
});

test("claims and their codes are seen by their author and the moderators only", async () => {
  const id = `b1_${OWNER}`;
  await seed(PROVIDERS, "b1", business());
  await seed(CLAIMS, id, dated(claim(OWNER)));
  await assertSucceeds(as(OWNER).collection(CLAIMS).doc(id).get());
  await assertSucceeds(as(MODERATOR).collection(CLAIMS).doc(id).get());
  await assertFails(as(VISITOR).collection(CLAIMS).doc(id).get());
  await assertSucceeds(as(OWNER).collection(CLAIMS).where("userId", "==", OWNER).limit(50).get());
  await assertFails(as(VISITOR).collection(CLAIMS).where("userId", "==", OWNER).limit(50).get());
  await assertFails(as(VISITOR).collection(CLAIMS).where("status", "==", "PENDING").limit(50).get());
  await assertSucceeds(as(MODERATOR).collection(CLAIMS).where("status", "==", "PENDING").limit(50).get());
  await assertFails(as(OWNER).collection(CLAIMS).where("userId", "==", OWNER).get());
});

test("a waiting claim cannot be rewritten; a refused one can be sent again or deleted", async () => {
  const id = `b1_${OWNER}`;
  await seed(PROVIDERS, "b1", business());
  const mine = as(OWNER).collection(CLAIMS).doc(id);
  await seed(CLAIMS, id, dated(claim(OWNER)));
  await assertFails(mine.set(claim(OWNER, { code: "UBG-ZZZZ9999" })));
  await assertFails(as(VISITOR).collection(CLAIMS).doc(id).delete());
  await seed(CLAIMS, id, dated(claim(OWNER, { status: "REJECTED", decisionNote: "Няма код", lastAuditId: "a" })));
  await assertFails(mine.set(claim(OWNER, { status: "APPROVED" })));
  await assertFails(mine.set(claim(OWNER, { code: "1234" })));
  await assertFails(mine.update({ status: "PENDING" }));
  await assertSucceeds(mine.set(claim(OWNER)));
  await assertSucceeds(mine.delete());
  await seed(PROVIDERS, "b1", owned());
  await seed(CLAIMS, id, dated(claim(OWNER, { status: "APPROVED", lastAuditId: "a" })));
  await assertFails(mine.delete());
  await assertFails(mine.set(claim(OWNER)));
});

test("a moderator approves a claim, and only then does the person manage the business", async () => {
  const id = `b1_${OWNER}`;
  await seed(PROVIDERS, "b1", business());
  await seed(CLAIMS, id, dated(claim(OWNER)));
  const approve = { [id]: { status: "APPROVED" } };
  await assertFails(change(OWNER, "OWNER_EDITED", { provider: EDIT() }));
  await assertFails(change(OWNER, "CLAIM_APPROVED", { provider: GRANT(), claims: approve, requestId: id }));
  await assertFails(change(VISITOR, "CLAIM_APPROVED", { provider: GRANT(), claims: approve, requestId: id }));
  // Half an approval is refused, whichever half it is.
  await assertFails(change(MODERATOR, "CLAIM_APPROVED", { claims: approve, requestId: id }));
  await assertFails(change(MODERATOR, "CLAIM_APPROVED", { provider: GRANT(), requestId: id }));
  await assertFails(change(MODERATOR, "CLAIM_APPROVED", { provider: GRANT(), claims: approve, requestId: id, withAudit: false }));
  await assertSucceeds(change(MODERATOR, "CLAIM_APPROVED", { provider: GRANT(), claims: approve, requestId: id }));
  assert.equal((await stored(PROVIDERS, "b1")).ownerUid, OWNER);
  await assertSucceeds(change(OWNER, "OWNER_EDITED", { provider: EDIT() }));
});

test("a business goes to the person who claimed it, with today's date and nothing else changed", async () => {
  const id = `b1_${OWNER}`;
  await seed(PROVIDERS, "b1", business());
  await seed(CLAIMS, id, dated(claim(OWNER)));
  const attempt = (overrides) => change(MODERATOR, "CLAIM_APPROVED", {
    provider: { ...GRANT(), ...overrides }, claims: { [id]: { status: "APPROVED" } }, requestId: id,
  });
  for (const bad of [
    { ownerUid: VISITOR }, { ownerUid: "" }, { name: "Друго име" }, { reuse: "SUPPLIED_BY_OWNER" },
    { ownerVerifiedOn: "2026-01-01" }, { checkedOn: "2026-01-01" }, { ownerVerifiedOn: "2026-01-01", checkedOn: "2026-01-01" },
    { ownerVerifiedOn: day(30), checkedOn: day(30) }, { ownerVerifiedOn: day() + "x", checkedOn: day() + "x" },
    { phone: "+359888000000", phoneBasis: "SUPPLIED_BY_BUSINESS" }, { verification: "SOURCE_CHECKED" }, { claimStatus: "UNCLAIMED" },
    { quality: "SERVICE_STATED_ON_WEBSITE" }, { searchKeys: [] }, { updatedAt: new Date("2026-01-01") },
  ]) await assertFails(attempt(bad));
  await assertSucceeds(attempt({}));
});

test("a hidden or already claimed business is not handed over", async () => {
  const id = `b1_${VISITOR}`;
  await seed(CLAIMS, id, dated(claim(VISITOR)));
  const attempt = () => change(MODERATOR, "CLAIM_APPROVED", {
    provider: { ...GRANT(), ownerUid: VISITOR }, claims: { [id]: { status: "APPROVED" } }, requestId: id,
  });
  for (const stored of [
    hidden(), hidden({ status: "PENDING_REVIEW" }), owned(), business({ claimStatus: "CLAIMED" }), business({ ownerUid: OWNER }),
  ]) {
    await seed(PROVIDERS, "b1", stored);
    await assertFails(attempt());
  }
  // The same while the business stays hidden and without search keys.
  await seed(PROVIDERS, "b1", hidden());
  await assertFails(change(MODERATOR, "CLAIM_APPROVED", {
    provider: { ...GRANT(), ownerUid: VISITOR, searchKeys: [] }, claims: { [id]: { status: "APPROVED" } }, requestId: id,
  }));
  await seed(PROVIDERS, "b1", business());
  await assertSucceeds(attempt());
});

test("nobody decides on their own claim, not even a moderator", async () => {
  const id = `b1_${MODERATOR}`;
  await seed(PROVIDERS, "b1", business());
  await seed(CLAIMS, id, dated(claim(MODERATOR)));
  const grant = { provider: { ...GRANT(), ownerUid: MODERATOR }, claims: { [id]: { status: "APPROVED" } }, requestId: id };
  await assertFails(change(MODERATOR, "CLAIM_APPROVED", grant));
  await assertFails(change(MODERATOR, "CLAIM_REJECTED", { claims: { [id]: { status: "REJECTED", decisionNote: "Не" } }, requestId: id }));
  await assertSucceeds(change(SECOND_MODERATOR, "CLAIM_APPROVED", grant));
});

test("a refusal needs a reason and a claim is decided once", async () => {
  const id = `b1_${OWNER}`;
  await seed(PROVIDERS, "b1", business());
  await seed(CLAIMS, id, dated(claim(OWNER)));
  const refuse = (decisionNote, more = {}) => change(MODERATOR, "CLAIM_REJECTED", {
    claims: { [id]: { status: "REJECTED", decisionNote, ...more } }, requestId: id,
  });
  for (const note of ["", "x".repeat(1001), ["Не"]]) await assertFails(refuse(note));
  for (const more of [{ code: "UBG-AAAA2222" }, { decidedAt: new Date("2026-01-01") }, { updatedAt: new Date("2026-01-01") }]) {
    await assertFails(refuse("Не", more));
  }
  await assertSucceeds(refuse("Кодът не е на сайта"));
  await assertFails(refuse("Още веднъж"));
});

// ── The verified owner ──────────────────────────────────────────────────────

test("the owner edits contacts, text and area, and nothing that decides trust or place in the lists", async () => {
  await seed(PROVIDERS, "b1", owned());
  await assertSucceeds(change(OWNER, "OWNER_EDITED", { provider: EDIT() }));
  await assertSucceeds(change(OWNER, "OWNER_EDITED", {
    provider: EDIT({ phone: "", phoneBasis: "NONE", website: "", description: "", descriptionOrigin: "NEUTRAL_FACTS", serviceArea: "LOCAL" }),
  }));
  for (const bad of [
    { name: "Ново име" }, { city: "София" }, { professions: ["plumber"] }, { searchKeys: [...KEYS, "p:plumber@*"] }, { status: "RESTRICTED", searchKeys: [] },
    { verification: "SOURCE_CHECKED" }, { ownerVerifiedOn: "2020-01-01" }, { ownerUid: VISITOR }, { quality: "SERVICE_STATED_ON_WEBSITE" },
    { sourceName: "Друг източник" }, { licenceRef: "none" }, { extra: "поле" },
    { phone: "0888 000 000" }, { phone: "+359900000000000" }, { phoneBasis: "LICENSED_PROVIDER" }, { phone: "+35952000002", phoneBasis: "NONE" },
    { website: "javascript:alert(1)" }, { website: "https://example.com/" + "a".repeat(300) }, { website: 5 },
    { description: "x".repeat(1501) }, { description: "кратко" }, { description: Array(25).fill("дума") }, { descriptionOrigin: "LICENSED_FROM_SOURCE" },
    { phone: "", phoneBasis: "SUPPLIED_BY_BUSINESS" }, { description: "", descriptionOrigin: "SUPPLIED_BY_BUSINESS" },
    { serviceArea: "GALAXY" }, { checkedOn: "2099-01-01" }, { checkedOn: "2026-01-01" }, { checkedOn: "днес" }, { checkedOn: day() + "x" }, { checkedOn: 20261215 },
    { updatedAt: new Date("2026-01-01") },
  ]) await assertFails(change(OWNER, "OWNER_EDITED", { provider: EDIT(bad) }));
});

test("being named as the owner is not enough: the claim must be confirmed", async () => {
  for (const stored of [owned({ claimStatus: "UNCLAIMED" }), owned({ verification: "SOURCE_CHECKED" })]) {
    await seed(PROVIDERS, "b1", stored);
    await assertFails(change(OWNER, "OWNER_EDITED", { provider: EDIT() }));
  }
});

test("only the owner edits, only while the business is published, and always with a log entry", async () => {
  await seed(PROVIDERS, "b1", owned());
  await assertFails(change(VISITOR, "OWNER_EDITED", { provider: EDIT() }));
  await assertFails(change(MODERATOR, "OWNER_EDITED", { provider: EDIT() }));
  await assertFails(change(OWNER, "OWNER_EDITED", { provider: EDIT(), withAudit: false }));
  await assertFails(as(OWNER).collection(PROVIDERS).doc("b1").update({ website: "https://example.com/2" }));
  await assertFails(change(OWNER, "OWNER_EDITED", { provider: EDIT(), audit: { changedFields: ["website"] } }));
  await assertFails(change(OWNER, "OWNER_EDITED", { provider: EDIT(), audit: { actorUid: VISITOR } }));
  await assertFails(change(OWNER, "OWNER_EDITED", { provider: EDIT(), audit: { createdAt: new Date() } }));
  await seed(PROVIDERS, "b1", owned({ status: "RESTRICTED", searchKeys: [] }));
  await assertSucceeds(as(OWNER).collection(PROVIDERS).doc("b1").get());
  await assertFails(change(OWNER, "OWNER_EDITED", { provider: EDIT() }));
});

test("an owner cannot use a moderator's actions", async () => {
  await seed(PROVIDERS, "b1", owned());
  await assertFails(change(OWNER, "RESTRICTED", { provider: HIDE }));
  await assertFails(change(OWNER, "REMOVED", { provider: ERASE() }));
  await assertFails(change(OWNER, "CORRECTION_APPLIED", { provider: { name: "Ново име", sortName: "novo ime", checkedOn: day() } }));
});

// ── Corrections, objections, removals and reports ───────────────────────────

test("anyone signed in can ask for a correction, object, ask for removal or report", async () => {
  await seed(PROVIDERS, "b1", owned());
  const send = (data) => as(VISITOR).collection(REQUESTS).doc(`b1_${VISITOR}_${data.type}`).set(data);
  await assertSucceeds(send(correction(VISITOR)));
  await assertSucceeds(send(question(VISITOR, "OBJECTION", { reason: "PERSONAL_DATA" })));
  await assertSucceeds(send(question(VISITOR, "REMOVAL", { reason: "BUSINESS_CLOSED" })));
  await assertSucceeds(send(question(VISITOR, "REPORT", { reason: "FRAUD", details: "Искат предварително плащане." })));
  assert.equal((await stored(PROVIDERS, "b1")).status, "APPROVED_TO_PUBLISH");
});

test("a request is complete, in one's own name and about a published business", async () => {
  await seed(PROVIDERS, "b1", business());
  const send = (data, id = `b1_${VISITOR}_${data.type}`) => as(VISITOR).collection(REQUESTS).doc(id).set(data);
  for (const bad of [
    correction(OWNER), correction(VISITOR, { proposedValue: "", details: "" }), correction(VISITOR, { field: "OWNER" }),
    correction(VISITOR, { reason: "FRAUD" }), correction(VISITOR, { proposedValue: "x".repeat(301) }), correction(VISITOR, { details: "x".repeat(1001) }),
    correction(VISITOR, { status: "APPROVED" }), correction(VISITOR, { providerName: "Друго име" }), correction(VISITOR, { extra: 1 }),
    question(VISITOR, "REMOVAL"), question(VISITOR, "REMOVAL", { reason: "FRAUD" }), question(VISITOR, "REPORT", { reason: "FRAUD" }),
    question(VISITOR, "REMOVAL", { reason: "OWNER_REQUEST", proposedValue: "Друго" }), question(VISITOR, "ORDER", { reason: "FRAUD" }),
  ]) await assertFails(send(bad));
  await assertFails(send(correction(VISITOR), "any-id"));
  await seed(PROVIDERS, "b1", hidden());
  await assertFails(send(correction(VISITOR)));
});

test("requests are private, can be withdrawn, and can be sent again after a decision", async () => {
  const id = `b1_${VISITOR}_CORRECTION`;
  await seed(PROVIDERS, "b1", business());
  await seed(REQUESTS, id, dated(correction(VISITOR)));
  await assertSucceeds(as(VISITOR).collection(REQUESTS).where("userId", "==", VISITOR).limit(50).get());
  await assertFails(as(OWNER).collection(REQUESTS).doc(id).get());
  await assertFails(as(OWNER).collection(REQUESTS).where("providerId", "==", "b1").limit(50).get());
  await assertSucceeds(as(MODERATOR).collection(REQUESTS).where("status", "==", "PENDING").limit(50).get());
  await assertFails(as(VISITOR).collection(REQUESTS).where("userId", "==", VISITOR).get());
  await assertFails(as(VISITOR).collection(REQUESTS).doc(id).set(correction(VISITOR)));
  await seed(REQUESTS, id, dated(correction(VISITOR, { status: "REJECTED", decisionNote: "Не", lastAuditId: "a" })));
  await assertFails(as(VISITOR).collection(REQUESTS).doc(id).set(correction(VISITOR, { status: "APPROVED" })));
  await assertFails(as(VISITOR).collection(REQUESTS).doc(id).update({ status: "PENDING" }));
  await assertSucceeds(as(VISITOR).collection(REQUESTS).doc(id).set(correction(VISITOR)));
  await assertFails(as(OWNER).collection(REQUESTS).doc(id).delete());
  await assertSucceeds(as(VISITOR).collection(REQUESTS).doc(id).delete());
});

test("a moderator applies a correction together with the decision and the log entry", async () => {
  const id = `b1_${VISITOR}_CORRECTION`;
  await seed(PROVIDERS, "b1", business());
  await seed(REQUESTS, id, dated(correction(VISITOR)));
  const done = { requests: { [id]: { status: "APPROVED" } }, requestId: id };
  const fix = { name: "Вярно име", sortName: "vyarno ime", searchKeys: [...KEYS, "n:vya"], checkedOn: day() };
  await assertFails(change(VISITOR, "CORRECTION_APPLIED", { provider: fix, ...done }));
  await assertFails(change(MODERATOR, "CORRECTION_APPLIED", { provider: fix }));
  await assertFails(change(MODERATOR, "CORRECTION_APPLIED", { provider: fix, requestId: id }));
  for (const bad of [
    { name: "" }, { name: "x".repeat(121) }, { name: ["а", "б"] }, { sortName: "" }, { sortName: "x".repeat(121) }, { sortName: ["а"] }, { category: "WIZARDS" },
    { professions: [] }, { professions: ["a", "b", "c", "d", "e", "f"] }, { professions: "abc" }, { city: "" }, { city: "x".repeat(81) }, { city: ["а", "б"] },
    { district: "x".repeat(121) }, { district: [] }, { province: "x".repeat(41) }, { province: [] },
    { searchKeys: [] }, { searchKeys: "n:vya" }, { searchKeys: Array.from({ length: 61 }, (_, i) => `n:${i}`) }, { website: "ftp://example.com" }, { checkedOn: "2020-01-01" },
    { phone: "", phoneBasis: "LICENSED_PROVIDER" }, { description: "Текст без автор", descriptionOrigin: "NEUTRAL_FACTS" },
    { phone: "+35952000009" }, { phoneBasis: "SUPPLIED_BY_BUSINESS" },
    { description: "Чужд текст за фирмата, дълъг колкото трябва.", descriptionOrigin: "SUPPLIED_BY_BUSINESS" },
    { verification: "OWNER_VERIFIED" }, { ownerUid: VISITOR }, { sourceId: "other" }, { createdAt: new Date() },
  ]) await assertFails(change(MODERATOR, "CORRECTION_APPLIED", { provider: { ...fix, ...bad }, ...done }));
  await assertSucceeds(change(MODERATOR, "CORRECTION_APPLIED", { provider: fix, ...done }));
  assert.equal((await stored(PROVIDERS, "b1")).name, "Вярно име");
});

test("a correction can take down a phone number or a text", async () => {
  const id = `b1_${VISITOR}_CORRECTION`;
  const done = { requests: { [id]: { status: "APPROVED" } }, requestId: id };
  await seed(PROVIDERS, "b1", owned());
  await seed(REQUESTS, id, dated(correction(VISITOR, { field: "PHONE", proposedValue: "", details: "Номерът е на друг човек" })));
  await assertSucceeds(change(MODERATOR, "CORRECTION_APPLIED", { provider: { phone: "", phoneBasis: "NONE", checkedOn: day() }, ...done }));
  await seed(REQUESTS, id, dated(correction(VISITOR, { field: "DESCRIPTION", proposedValue: "", details: "Текстът е подвеждащ" })));
  await assertSucceeds(change(MODERATOR, "CORRECTION_APPLIED", {
    provider: { description: "", descriptionOrigin: "NEUTRAL_FACTS", checkedOn: day() }, ...done,
  }));
});

test("a correction that changes nothing can still be closed", async () => {
  const id = `b1_${VISITOR}_CORRECTION`;
  await seed(PROVIDERS, "b1", business());
  await seed(REQUESTS, id, dated(correction(VISITOR)));
  await assertSucceeds(change(MODERATOR, "CORRECTION_APPLIED", { requests: { [id]: { status: "APPROVED" } }, requestId: id }));
});

test("requests are closed or refused by a moderator who does not own the business", async () => {
  const id = `b1_${VISITOR}_REPORT`;
  await seed(PROVIDERS, "b1", owned({ ownerUid: MODERATOR }));
  await seed(REQUESTS, id, dated(question(VISITOR, "REPORT", { reason: "FRAUD", details: "Искат предварително плащане." })));
  const refuse = (uid, note) => change(uid, "REQUEST_REJECTED", { requests: { [id]: { status: "REJECTED", decisionNote: note } }, requestId: id });
  const close = (uid, action, more = {}) => change(uid, action, { requests: { [id]: { status: "APPROVED", ...more } }, requestId: id });
  await assertFails(refuse(MODERATOR, "Не е вярно"));
  await assertFails(close(MODERATOR, "REQUEST_CLOSED"));
  await assertFails(refuse(VISITOR, "Не е вярно"));
  await assertFails(refuse(SECOND_MODERATOR, ""));
  await assertFails(close(SECOND_MODERATOR, "REQUEST_REJECTED"));
  await assertFails(close(SECOND_MODERATOR, "CORRECTION_APPLIED"));
  await assertFails(close(SECOND_MODERATOR, "REQUEST_CLOSED", { details: "друго" }));
  await assertSucceeds(close(SECOND_MODERATOR, "REQUEST_CLOSED"));
  await assertFails(refuse(SECOND_MODERATOR, "Късно"));
});

// ── Moderation ──────────────────────────────────────────────────────────────

test("a moderator hides and publishes; nobody else does", async () => {
  const PUBLISH = () => ({ status: "APPROVED_TO_PUBLISH", searchKeys: KEYS, checkedOn: day() });
  await seed(PROVIDERS, "b1", business());
  await assertFails(change(VISITOR, "RESTRICTED", { provider: HIDE }));
  for (const bad of [{ searchKeys: KEYS }, { name: "Друго" }, { status: "PENDING_REVIEW" }, { status: "REJECTED" }]) {
    await assertFails(change(MODERATOR, "RESTRICTED", { provider: { ...HIDE, ...bad } }));
  }
  await assertSucceeds(change(MODERATOR, "RESTRICTED", { provider: HIDE }));
  await assertFails(as(VISITOR).collection(PROVIDERS).doc("b1").get());
  await assertFails(change(VISITOR, "APPROVED", { provider: PUBLISH() }));
  for (const bad of [
    { verification: "OWNER_VERIFIED" }, { name: "Друго" }, { ownerUid: VISITOR }, { phone: "+35952000009" }, { searchKeys: [] },
    { checkedOn: "2020-01-01" }, { status: "RESTRICTED", searchKeys: [] }, { status: "PENDING_REVIEW", searchKeys: [] },
  ]) await assertFails(change(MODERATOR, "APPROVED", { provider: { ...PUBLISH(), ...bad } }));
  await assertSucceeds(change(MODERATOR, "APPROVED", { provider: PUBLISH() }));
  await assertFails(change(MODERATOR, "APPROVED", { provider: PUBLISH() }));
  await seed(PROVIDERS, "b1", hidden({ status: "PENDING_REVIEW" }));
  await assertFails(change(MODERATOR, "RESTRICTED", { provider: HIDE }));
  await seed(PROVIDERS, "b1", hidden({ status: "PENDING_REVIEW", verification: "UNVERIFIED", reuse: "NOT_CONFIRMED" }));
  await assertFails(change(MODERATOR, "APPROVED", { provider: { ...PUBLISH(), verification: "SOURCE_CHECKED" } }));
  await seed(PROVIDERS, "b1", hidden({ status: "PENDING_REVIEW", verification: "UNVERIFIED" }));
  await assertFails(change(MODERATOR, "APPROVED", { provider: PUBLISH() }));
  await assertSucceeds(change(MODERATOR, "APPROVED", { provider: { ...PUBLISH(), verification: "SOURCE_CHECKED" } }));
});

test("taking a business back clears what the owner supplied and ends their claim", async () => {
  await seed(PROVIDERS, "b1", owned());
  await seed(CLAIMS, `b1_${OWNER}`, dated(claim(OWNER, { status: "APPROVED", lastAuditId: "a" })));
  const end = { [`b1_${OWNER}`]: { status: "REJECTED", decisionNote: "Вече не управлявате този запис." } };
  for (const bad of [
    { phone: "+359888000000", phoneBasis: "SUPPLIED_BY_BUSINESS" }, { phone: "+35952000009", phoneBasis: "LICENSED_PROVIDER" },
    { ownerUid: OWNER }, { ownerUid: VISITOR }, { claimStatus: "CLAIMED" }, { ownerVerifiedOn: day() }, { verification: "SOURCE_CHECKED" },
    { quality: "CONFIRMED_BY_OWNER" }, { status: "APPROVED_TO_PUBLISH", searchKeys: KEYS }, { searchKeys: KEYS }, { status: "PENDING_REVIEW" },
    { description: "Старият текст", descriptionOrigin: "SUPPLIED_BY_BUSINESS" }, { website: "https://example.com" }, { serviceArea: "REMOTE" }, { name: "Друго" },
  ]) await assertFails(change(MODERATOR, "OWNERSHIP_REVOKED", { provider: { ...REVOKE, ...bad }, claims: end }));
  await assertFails(change(MODERATOR, "OWNERSHIP_REVOKED", { claims: end }));
  await assertFails(change(VISITOR, "OWNERSHIP_REVOKED", { provider: REVOKE, claims: end }));
  await assertSucceeds(change(MODERATOR, "OWNERSHIP_REVOKED", { provider: REVOKE, claims: end }));
  assert.equal((await stored(CLAIMS, `b1_${OWNER}`)).status, "REJECTED");
  await assertFails(change(OWNER, "OWNER_EDITED", { provider: EDIT() }));
  await assertSucceeds(as(OWNER).collection(CLAIMS).doc(`b1_${OWNER}`).delete());
  // Nothing to take back from a business nobody claimed.
  await seed(PROVIDERS, "b1", business());
  await assertFails(change(MODERATOR, "OWNERSHIP_REVOKED", { provider: REVOKE }));
});

test("a number from the licensed source stays when the owner leaves", async () => {
  await seed(PROVIDERS, "b1", owned({ phone: "+35952000000", phoneBasis: "LICENSED_PROVIDER" }));
  const { phone, phoneBasis, ...rest } = REVOKE;
  await assertSucceeds(change(MODERATOR, "OWNERSHIP_REVOKED", { provider: rest }));
  assert.equal((await stored(PROVIDERS, "b1")).phone, "+35952000000");
});

test("erasing on request leaves nothing of the business and cannot be undone", async () => {
  const id = `b1_${OWNER}_REMOVAL`;
  await seed(PROVIDERS, "b1", owned());
  await seed(CLAIMS, `b1_${OWNER}`, dated(claim(OWNER, { status: "APPROVED", lastAuditId: "a" })));
  await seed(REQUESTS, id, dated(question(OWNER, "REMOVAL", { reason: "OWNER_REQUEST" })));
  const all = {
    requests: { [id]: { status: "APPROVED" } }, requestId: id,
    claims: { [`b1_${OWNER}`]: { status: "REJECTED", decisionNote: "Вече не управлявате този запис." } },
  };
  for (const left of [
    { name: "Примерна фирма" }, { city: "Варна" }, { website: "https://example.com" }, { phone: "+35952000000", phoneBasis: "LICENSED_PROVIDER" },
    { ownerUid: OWNER }, { claimStatus: "CLAIMED" }, { ownerVerifiedOn: day() }, { verification: "SOURCE_CHECKED" }, { quality: "CONFIRMED_BY_OWNER" },
    { suppressionHashes: [] }, { suppressionHashes: "0123" }, { suppressionHashes: Array(9).fill("0123") }, { status: "RESTRICTED" }, { searchKeys: KEYS },
    { description: "Старият текст", descriptionOrigin: "SUPPLIED_BY_BUSINESS" }, { professions: ["electrician"] }, { serviceArea: "REMOTE" },
    { sourceUrl: 5 }, { sourceUrl: "x".repeat(400) }, { checkedOn: "2020-01-01" }, { sourceId: "other" }, { sourceRecordId: "other" }, { importBatchId: "other" }, { createdAt: new Date() },
  ]) await assertFails(change(MODERATOR, "REMOVED", { provider: { ...ERASE(), ...left }, ...all }));
  await assertSucceeds(change(MODERATOR, "REMOVED", { provider: ERASE(), ...all }));
  const left = await stored(PROVIDERS, "b1");
  assert.equal([left.name, left.city, left.website, left.phone, left.description, left.ownerUid].join(""), "");
  assert.equal(left.sourceRecordId, "r1");
  for (const uid of [MODERATOR, SECOND_MODERATOR]) {
    await assertFails(change(uid, "APPROVED", {
      provider: { status: "APPROVED_TO_PUBLISH", searchKeys: KEYS, verification: "SOURCE_CHECKED", checkedOn: day() },
    }));
    await assertFails(change(uid, "CORRECTION_APPLIED", { provider: { name: "Примерна фирма", sortName: "primerna firma", checkedOn: day() } }));
  }
});

test("nobody moderates their own business", async () => {
  await seed(PROVIDERS, "b1", owned({ ownerUid: MODERATOR }));
  await assertFails(change(MODERATOR, "RESTRICTED", { provider: HIDE }));
  await assertFails(change(MODERATOR, "REMOVED", { provider: ERASE() }));
  await assertFails(change(MODERATOR, "OWNERSHIP_REVOKED", { provider: REVOKE }));
  await assertSucceeds(change(MODERATOR, "OWNER_EDITED", { provider: EDIT() }));
  await assertSucceeds(change(SECOND_MODERATOR, "RESTRICTED", { provider: HIDE }));
});

// ── The log ─────────────────────────────────────────────────────────────────

test("a log entry cannot be made without its change, by somebody else or twice", async () => {
  await seed(PROVIDERS, "b1", business());
  const entry = (overrides = {}) => ({
    action: "RESTRICTED", providerId: "b1", requestId: "", actorUid: MODERATOR, actorRole: "MODERATOR", note: "",
    changedFields: ["searchKeys", "status"], createdAt: now(), ...overrides,
  });
  await assertFails(as(MODERATOR).collection(AUDIT).doc("alone").set(entry()));
  await assertFails(as(VISITOR).collection(AUDIT).doc("alone").set(entry({ actorUid: VISITOR })));
  for (const audit of [
    { action: "IMPORTED", actorRole: "IMPORT" }, { action: "APPROVED" }, { actorUid: SECOND_MODERATOR }, { providerId: "b2" },
    { changedFields: ["status"] }, { extra: true }, { note: undefined, extra: true }, { note: undefined }, { actorRole: "OWNER" },
    { note: 5 }, { note: ["текст"] }, { note: "x".repeat(501) }, { requestId: 5 }, { requestId: ["b1"] }, { requestId: "x".repeat(401) },
    { changedFields: [...Object.keys(HIDE), "друго"] }, { changedFields: [...Object.keys(HIDE), ...Array(40).fill("status")] },
  ]) await assertFails(change(MODERATOR, "RESTRICTED", { provider: HIDE, audit }));
  await assertSucceeds(change(MODERATOR, "RESTRICTED", { provider: HIDE, auditId: "used" }));
  // Hiding it again with the old entry instead of a new one.
  await seed(PROVIDERS, "b1", business({ lastAuditId: "something-else" }));
  await assertFails(change(MODERATOR, "RESTRICTED", { provider: HIDE, auditId: "used", withAudit: false }));
  await seed(PROVIDERS, "b1", owned());
  await assertFails(change(OWNER, "OWNER_EDITED", { provider: EDIT(), audit: { actorRole: "MODERATOR" } }));
});

test("a decision needs its own new log entry about the same business", async () => {
  const claimId = `b1_${OWNER}`;
  const requestId = `b1_${VISITOR}_CORRECTION`;
  const claims = { [claimId]: { status: "REJECTED", decisionNote: "Не" } };
  const requests = { [requestId]: { status: "REJECTED", decisionNote: "Не" } };
  await seed(PROVIDERS, "b1", business());
  await seed(CLAIMS, claimId, dated(claim(OWNER)));
  await seed(REQUESTS, requestId, dated(correction(VISITOR)));
  // An old entry that says exactly this, as after an earlier refusal.
  const old = (action, about) => ({
    action, providerId: "b1", requestId: about, actorUid: MODERATOR, actorRole: "MODERATOR", note: "", changedFields: [], createdAt: new Date("2026-12-14"),
  });
  await seed(AUDIT, "old_claim", old("CLAIM_REJECTED", claimId));
  await seed(AUDIT, "old_request", old("REQUEST_REJECTED", requestId));
  for (const [action, decision, about, oldId] of [
    ["CLAIM_REJECTED", { claims }, claimId, "old_claim"], ["REQUEST_REJECTED", { requests }, requestId, "old_request"],
  ]) {
    await assertFails(change(MODERATOR, action, { ...decision, requestId: about, withAudit: false }));
    await assertFails(change(MODERATOR, action, { ...decision, requestId: about, auditId: oldId, withAudit: false }));
    await assertFails(change(MODERATOR, action, { ...decision, requestId: "other" }));
    for (const audit of [{ providerId: "b2" }, { changedFields: "name" }, { changedFields: Array(41).fill("name") }, { note: 5 }]) {
      await assertFails(change(MODERATOR, action, { ...decision, requestId: about, audit }));
    }
    await assertFails(change(VISITOR, action, { ...decision, requestId: about }));
    await assertSucceeds(change(MODERATOR, action, { ...decision, requestId: about }));
  }
});

test("only moderators read the log and the import batches, and nobody edits or deletes them", async () => {
  await seed(AUDIT, "a1", { action: "RESTRICTED", providerId: "b1", actorUid: MODERATOR });
  await seed(BATCHES, "batch_1", { records: 357 });
  for (const [name, id] of [[AUDIT, "a1"], [BATCHES, "batch_1"]]) {
    await assertSucceeds(as(MODERATOR).collection(name).doc(id).get());
    await assertSucceeds(as(MODERATOR).collection(name).limit(50).get());
    await assertFails(as(MODERATOR).collection(name).get());
    for (const uid of [VISITOR, OWNER]) {
      await assertFails(as(uid).collection(name).doc(id).get());
      await assertFails(as(uid).collection(name).limit(10).get());
    }
    for (const uid of [VISITOR, MODERATOR]) {
      await assertFails(as(uid).collection(name).doc(id).update({ note: "друго" }));
      await assertFails(as(uid).collection(name).doc(id).delete());
    }
  }
});
