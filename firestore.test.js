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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(id = ALICE_UID) {
  return {
    id,
    name: "Maya Rivera",
    pseudonym: "Quiet Comet",
    initials: "MR",
    handle: "maya.r",
    year: "2nd year",
    major: "Computer Science",
    bio: "Building little things on campus.",
    campus: "Northstar University",
    email: "maya@northstar.edu",
    avatarTone: "deep",
    interests: ["Dev / Tech", "Music", "Design"],
    activity: "Found 2 study buddies",
  };
}

function validWorkspace(uid = ALICE_UID, ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    finishedOnboarding: false,
    campusVerified: false,
    bannerDismissed: false,
    profile: validProfile(uid),
    votedPostIds: [],
    joinedHubIds: ["tech", "music"],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPost(uid = ALICE_UID, ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    authorId: uid,
    author: "Maya Rivera",
    initials: "MR",
    handle: "maya.r",
    avatarTone: "deep",
    time: "just now",
    body: "Anyone studying in the library tonight?",
    tag: "Study buddies",
    upvotes: 0,
    comments: [],
    hubIds: ["tech"],
    anonymous: false,
    createdAtMillis: Date.now() - 1000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validConversation(uid = ALICE_UID, ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    participantId: "amara",
    name: "Amara Lewis",
    alias: "Matcha Circuit",
    initials: "AL",
    avatarTone: "violet",
    anonymous: true,
    accepted: false,
    unread: false,
    context: "Connected through Discover",
    preview: "Say hi — start with why you connected.",
    time: "now",
    messages: [],
    stageLevel: 1,
    myOptIn: false,
    otherOptIn: false,
    updatedOrder: Date.now() - 1000,
    createdAt: ts,
    updatedAt: ts,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any Vibe collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validWorkspace()));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("vibes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("reports").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("blocks").get());
});

test("Authenticated owner workspace create, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validWorkspace(ALICE_UID)));

  // Partial update on allowed mutable keys
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      campusVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bannerDismissed: true,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user PII read/write denied, list denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ bannerDismissed: true }));
});

test("Posts create, comment partial update, and @DocumentId `id` rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post-1").set(validPost())
  );

  // Partial comment update preserves createdAt & userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post-1").update({
      comments: [
        {
          id: "c-1",
          authorId: ALICE_UID,
          author: "Maya Rivera",
          initials: "MR",
          avatarTone: "deep",
          body: "Count me in!",
          time: "now",
          anonymous: false,
          replies: [],
        },
      ],
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject unexpected @DocumentId `id` key in body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post-2").set({
      id: "post-2",
      ...validPost(),
    })
  );

  // List own subcollection (including empty collection) succeeds; cross-user fails
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("posts").get());
});

test("Conversations progressive reveal updates and SafetyReport terminal status lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("chat-1").set(validConversation())
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("chat-1").update({
      accepted: true,
      myOptIn: true,
      stageLevel: 2,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject invalid stageLevel out of bounds (1..3)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("chat-1").update({
      stageLevel: 4,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Report creation + terminal state locking after 'actioned'
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep-1").set({
      userId: ALICE_UID,
      targetType: "post",
      targetId: "post-1",
      targetName: "Campus Ghost",
      preview: "Sample",
      reason: "Spam or misleading",
      reporterId: ALICE_UID,
      status: "pending",
      createdAtMillis: Date.now() - 1000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep-1").update({
      status: "actioned",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal state cannot transition back after actioned
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep-1").update({
      status: "dismissed",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
