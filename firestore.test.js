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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write chats, messages, or notes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/chats`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/notes`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/chats/chat_1`).set({
      userId: ALICE_UID,
      title: "Unauth chat",
      mode: "SEARCH",
      lastMessagePreview: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/notes/note_1`).set({
      userId: ALICE_UID,
      title: "Unauth note",
      content: "Body",
      subject: "TOAN",
      pinned: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, update, list, and delete chat sessions with valid Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const chatRef = aliceDb.doc(`users/${ALICE_UID}/chats/chat_1`);

  await assertSucceeds(
    chatRef.set({
      userId: ALICE_UID,
      title: "Giải phương trình bậc 2",
      mode: "SEARCH",
      lastMessagePreview: "x^2 - 5x + 6 = 0",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List matches Kotlin query: orderBy updatedAt desc
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/chats`)
      .orderBy("updatedAt", "desc")
      .get()
  );

  // Partial update: preview + title + mode
  await assertSucceeds(
    chatRef.update({
      title: "Ôn tập Toán 10",
      lastMessagePreview: "Nghiệm x = 2 hoặc x = 3",
      mode: "THINKING",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field (shadow update)
  await assertFails(
    chatRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    chatRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/chats/chat_future`).set({
      userId: ALICE_UID,
      title: "Future",
      mode: "SEARCH",
      lastMessagePreview: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject including @DocumentId `id` field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/chats/chat_with_id`).set({
      id: "chat_with_id",
      userId: ALICE_UID,
      title: "Bad",
      mode: "SEARCH",
      lastMessagePreview: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(chatRef.delete());
});

test("Owner can create and read chat messages; updates are rejected; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const msgRef = aliceDb.doc(`users/${ALICE_UID}/chats/chat_1/messages/msg_1`);
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      role: "model",
      text: "Định luật II Newton: F = m * a",
      modeTag: "SEARCH",
      citationTitles: ["Wikipedia Vật lý"],
      citationUrls: ["https://vi.wikipedia.org"],
      createdAt: now,
    })
  );

  // Optional fields omitted
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/chats/chat_1/messages/msg_2`).set({
      userId: ALICE_UID,
      role: "user",
      text: "Nêu định luật II Newton",
      modeTag: "USER",
      attachmentLabel: "Ảnh bài tập Lý",
      createdAt: now,
    })
  );

  // Ordered list query matching Kotlin repository
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/chats/chat_1/messages`)
      .orderBy("createdAt", "asc")
      .get()
  );

  // Messages are immutable
  await assertFails(msgRef.update({ text: "Tampered" }));

  // Bob cannot read or write Alice's messages
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/chats/chat_1/messages/msg_1`).get()
  );
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/chats/chat_1/messages`).get()
  );
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/chats/chat_1/messages/msg_3`).set({
      userId: BOB_UID,
      role: "user",
      text: "Spoof",
      modeTag: "USER",
      createdAt: now,
    })
  );
});

test("Owner can CRUD study notes; cross-user access and invalid enums are denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const noteRef = aliceDb.doc(`users/${ALICE_UID}/notes/note_1`);
  await assertSucceeds(
    noteRef.set({
      userId: ALICE_UID,
      title: "Công thức đạo hàm cơ bản",
      content: "(x^n)' = n * x^(n-1)",
      subject: "TOAN",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Toggle pin partial update
  await assertSucceeds(
    noteRef.update({
      pinned: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Edit note partial update
  await assertSucceeds(
    noteRef.update({
      title: "Đạo hàm giải tích 11",
      content: "(sin x)' = cos x",
      subject: "TOAN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid subject enum fails
  await assertFails(
    noteRef.update({
      subject: "INVALID_SUBJECT",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Bob cannot read or update Alice's note
  await assertFails(bobDb.doc(`users/${ALICE_UID}/notes/note_1`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/notes`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/notes/note_1`).update({ pinned: false })
  );

  // List notes query
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/notes`)
      .orderBy("updatedAt", "desc")
      .get()
  );

  await assertSucceeds(noteRef.delete());
});
