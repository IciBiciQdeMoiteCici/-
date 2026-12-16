// Only a job that BOTH people confirmed allows a review. One person alone must not be able to fake that.
// Run with the Firestore emulator, next to firestore.test.js and firestore.directory.test.js.
const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
require("firebase/compat/firestore");

const [host, port] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
let testEnv, alice, bob;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: process.env.GCP_PROJECT || "demo-no-project",
    firestore: { rules: fs.readFileSync("./firestore.rules", "utf8"), host, port: parseInt(port, 10) },
  });
  const [first, second] = ["alice", "bob"].map((uid) => testEnv.authenticatedContext(uid).firestore());
  alice = (path) => first.doc(path);
  bob = (path) => second.doc(path);
});
after(async () => { if (testEnv) await testEnv.cleanup(); });
beforeEach(async () => { await testEnv.clearFirestore(); });

// Invented people.
const earlier = () => new Date(Date.now() - 5000);
const CHAT = "threads/alice_bob";
const chat = (extra = {}) => ({
  participantUids: ["alice", "bob"], participantNames: { alice: "Алиса", bob: "Боби" }, serviceTitle: "Проба",
  lastMessage: "Здравейте", createdAt: earlier(), updatedAt: earlier(), ...extra,
});
const review = () => ({
  targetUserId: "bob", authorId: "alice", authorName: "Алиса", rating: 1, comment: "Примерен отзив", createdAt: earlier(), updatedAt: earlier(),
});

test("one person cannot confirm a finished job for both", async () => {
  await assertFails(alice(CHAT).set(chat({ completionConfirmedBy: ["alice", "bob"] })));
  await assertFails(alice(CHAT).set(chat({ completionConfirmedBy: ["bob"] })));
  await assertSucceeds(alice(CHAT).set(chat()));
  await assertFails(alice(CHAT).update({ completionConfirmedBy: ["alice", "bob"], updatedAt: earlier() }));
  await assertFails(alice(CHAT).update({ completionConfirmedBy: ["bob"], updatedAt: earlier() }));
  await assertFails(alice("profileReviews/bob_alice").set(review()));
});

test("a job that both people confirmed still allows a review, and a new job can follow", async () => {
  await assertSucceeds(alice(CHAT).set(chat()));
  await assertSucceeds(alice(CHAT).update({ completionRequestedBy: "alice", completionConfirmedBy: ["alice"], lastMessage: "Готово", lastSenderId: "alice", updatedAt: earlier() }));
  await assertFails(alice("profileReviews/bob_alice").set(review()));
  await assertSucceeds(alice(CHAT).update({ lastMessage: "Благодаря", lastSenderId: "alice", updatedAt: earlier() }));
  await assertSucceeds(bob(CHAT).update({ completionConfirmedBy: ["alice", "bob"], updatedAt: earlier() }));
  await assertSucceeds(alice("profileReviews/bob_alice").set(review()));
  await assertSucceeds(bob(CHAT).update({ completionRequestedBy: "bob", completionConfirmedBy: ["bob"], updatedAt: earlier() }));
});
