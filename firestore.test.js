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
const CAMPUS_ID = "northstar";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPrivateProfile(id = ALICE_UID) {
  return {
    id,
    name: "Maya Rivera",
    pseudonym: "Quiet Comet",
    initials: "MR",
    handle: "maya.r",
    year: "2nd year",
    major: "Computer Science",
    bio: "Building little things on campus.",
    lookingFor: "Study partners & build buddies",
    campus: "Northstar University",
    campusId: CAMPUS_ID,
    email: "maya@northstar.edu",
    avatarTone: "deep",
    interests: ["Dev / Tech", "Music", "Design"],
    activity: "Found 2 study buddies",
  };
}

function validWorkspace(uid = ALICE_UID, ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    campusId: CAMPUS_ID,
    finishedOnboarding: false,
    campusVerified: false,
    bannerDismissed: false,
    profile: validPrivateProfile(uid),
    votedPostIds: [],
    joinedHubIds: ["tech", "music"],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validCampusProfile(uid = ALICE_UID, ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    campusId: CAMPUS_ID,
    name: "Maya Rivera",
    pseudonym: "Quiet Comet",
    initials: "MR",
    handle: "maya.r",
    year: "2nd year",
    major: "Computer Science",
    bio: "Building little things on campus.",
    lookingFor: "Study partners & build buddies",
    avatarTone: "deep",
    interests: ["Dev / Tech", "Music", "Design"],
    activity: "Active on Vibe",
    campusVerified: true,
    seeded: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPost(uid = ALICE_UID, ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    campusId: CAMPUS_ID,
    authorId: uid,
    author: "Maya Rivera",
    initials: "MR",
    handle: "maya.r",
    avatarTone: "deep",
    time: "just now",
    body: "Anyone studying in the library tonight?",
    tag: "Study buddies",
    upvotes: 0,
    upvotedBy: [],
    comments: [],
    hubIds: ["tech"],
    anonymous: false,
    createdAtMillis: Date.now() - 1000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validHub(uid = ALICE_UID, ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    campusId: CAMPUS_ID,
    name: "AI Builders Club",
    category: "Tech",
    description: "Weekly campus LLM & mobile builds.",
    iconKey: "code",
    members: 1,
    active: 1,
    memberUids: [uid],
    pinnedEvent: "Demo Thursday",
    eventTime: "Thu, 7 PM",
    createdAtMillis: Date.now() - 1000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validConversation(uid = ALICE_UID, peerUid = BOB_UID, ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    campusId: CAMPUS_ID,
    memberUids: [uid, peerUid],
    initiatorId: uid,
    initiatorName: "Maya Rivera",
    participantId: peerUid,
    name: "Bob Chen",
    alias: "Solar Fox",
    initials: "BC",
    avatarTone: "violet",
    anonymous: true,
    accepted: false,
    unread: true,
    unreadByUids: [peerUid],
    context: "Connected through Discover",
    preview: "Message request · awaiting response",
    time: "now",
    messages: [],
    stageLevel: 1,
    myOptIn: false,
    otherOptIn: false,
    optInUids: [],
    seededPeer: false,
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
  await assertFails(unauthDb.collection("campuses").doc(CAMPUS_ID).collection("posts").where("campusId", "==", CAMPUS_ID).get());
  await assertFails(unauthDb.collection("campuses").doc(CAMPUS_ID).collection("hubs").where("campusId", "==", CAMPUS_ID).get());
  await assertFails(unauthDb.collection("conversations").where("memberUids", "array-contains", ALICE_UID).get());
});

test("Authenticated owner workspace PII stays strictly isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validWorkspace(ALICE_UID)));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      campusVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Shared campus profiles reject PII email field and enforce owner updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("campuses").doc(CAMPUS_ID).collection("profiles").doc(ALICE_UID).set(validCampusProfile(ALICE_UID))
  );

  // Reject ghost email field on public campus profile
  await assertFails(
    bobDb.collection("campuses").doc(CAMPUS_ID).collection("profiles").doc(BOB_UID).set({
      ...validCampusProfile(BOB_UID),
      email: "bob@northstar.edu",
    })
  );

  // Bob can list campus profiles in the partition, cannot update Alice's profile
  await assertSucceeds(bobDb.collection("campuses").doc(CAMPUS_ID).collection("profiles").get());
  await assertFails(
    bobDb.collection("campuses").doc(CAMPUS_ID).collection("profiles").doc(ALICE_UID).update({
      name: "Hacked",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Shared campus posts & custom hubs allow multi-user collaboration while protecting ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("campuses").doc(CAMPUS_ID).collection("posts").doc("post-1").set(validPost(ALICE_UID))
  );

  // Post with Telegram media metadata succeeds; invalid mediaType rejected
  await assertSucceeds(
    aliceDb.collection("campuses").doc(CAMPUS_ID).collection("posts").doc("post-tg").set({
      ...validPost(ALICE_UID),
      telegramFileId: "AgACAgUAAxkBAAIBQ2abc123",
      telegramMessageId: 42,
      mediaType: "image",
    })
  );
  await assertFails(
    aliceDb.collection("campuses").doc(CAMPUS_ID).collection("posts").doc("post-bad-tg").set({
      ...validPost(ALICE_UID),
      telegramFileId: "AgACAgUAAxkBAAIBQ2abc123",
      mediaType: "executable",
    })
  );

  // Bob can comment & upvote on Alice's post
  await assertSucceeds(
    bobDb.collection("campuses").doc(CAMPUS_ID).collection("posts").doc("post-1").update({
      upvotes: 1,
      upvotedBy: [BOB_UID],
      comments: [
        {
          id: "c-1",
          authorId: BOB_UID,
          author: "Bob Chen",
          initials: "BC",
          avatarTone: "violet",
          body: "Count me in!",
          time: "now",
          anonymous: false,
          replies: [],
        },
      ],
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Bob cannot edit Alice's post body or delete Alice's post
  await assertFails(
    bobDb.collection("campuses").doc(CAMPUS_ID).collection("posts").doc("post-1").update({
      body: "Tampered body",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(bobDb.collection("campuses").doc(CAMPUS_ID).collection("posts").doc("post-1").delete());

  // Custom Hub creation & member join
  await assertSucceeds(
    aliceDb.collection("campuses").doc(CAMPUS_ID).collection("hubs").doc("hub-custom").set(validHub(ALICE_UID))
  );
  await assertSucceeds(
    bobDb.collection("campuses").doc(CAMPUS_ID).collection("hubs").doc("hub-custom").update({
      members: 2,
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Two-party DMs isolate non-participants and enforce SafetyReport terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("chat-alice-bob").set(validConversation(ALICE_UID, BOB_UID))
  );

  // Bob (participant) can read & accept; Charlie (non-participant) cannot read or update
  await assertSucceeds(bobDb.collection("conversations").doc("chat-alice-bob").get());
  await assertSucceeds(
    bobDb.collection("conversations").doc("chat-alice-bob").update({
      accepted: true,
      unread: false,
      unreadByUids: [],
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(charlieDb.collection("conversations").doc("chat-alice-bob").get());
  await assertFails(
    charlieDb.collection("conversations").doc("chat-alice-bob").update({
      accepted: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Shared campus report & terminal lock
  await assertSucceeds(
    aliceDb.collection("campuses").doc(CAMPUS_ID).collection("reports").doc("rep-1").set({
      userId: ALICE_UID,
      campusId: CAMPUS_ID,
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
    bobDb.collection("campuses").doc(CAMPUS_ID).collection("reports").doc("rep-1").update({
      status: "actioned",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertFails(
    aliceDb.collection("campuses").doc(CAMPUS_ID).collection("reports").doc("rep-1").update({
      status: "dismissed",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
