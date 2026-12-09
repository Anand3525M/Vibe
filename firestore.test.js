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
const ADMIN_UID = "admin_001";
const CAMPUS_ID = "iitd";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPrivateProfile(id = ALICE_UID) {
  return {
    id,
    name: "Aarav Sharma",
    pseudonym: "Quiet Comet",
    initials: "AS",
    handle: "aarav.s",
    year: "2nd year",
    major: "Computer Science",
    bio: "Building little things on campus.",
    lookingFor: "Study partners & build buddies",
    campus: "IIT Delhi",
    campusId: CAMPUS_ID,
    cityCluster: "Delhi NCR",
    intent: "Study & Startups",
    email: "aarav@iitd.ac.in",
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
    cityClusterVerified: true,
    cityCluster: "Delhi NCR",
    showSensitiveMedia: false,
    age18Confirmed: false,
    discreetNotifications: true,
    notificationsEnabled: true,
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
    cityCluster: "Delhi NCR",
    name: "Aarav Sharma",
    pseudonym: "Quiet Comet",
    initials: "AS",
    handle: "aarav.s",
    year: "2nd year",
    major: "Computer Science",
    bio: "Building little things on campus.",
    lookingFor: "Study partners & build buddies",
    intent: "Study & Startups",
    avatarTone: "deep",
    interests: ["Dev / Tech", "Music", "Design"],
    activity: "Active on Vibe",
    campusVerified: true,
    cityClusterVerified: true,
    seeded: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPost(uid = ALICE_UID, ts = new Date(Date.now() - 1000), anonymous = false) {
  return {
    userId: anonymous ? "anonymous" : uid,
    campusId: CAMPUS_ID,
    cityCluster: "Delhi NCR",
    authorId: anonymous ? "anon" : uid,
    author: anonymous ? "Anonymous student" : "Aarav Sharma",
    initials: anonymous ? "?" : "AS",
    handle: anonymous ? "anonymous" : "aarav.s",
    avatarTone: "deep",
    time: "just now",
    body: "Anyone studying in the library tonight?",
    tag: "Study buddies",
    upvotes: 0,
    upvotedBy: [],
    comments: [],
    commentCount: 0,
    hubIds: ["tech"],
    anonymous,
    sensitivityLevel: "none",
    blurReason: "",
    hiddenByModeration: false,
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
    memberUids: peerUid ? [uid, peerUid] : [uid],
    initiatorId: uid,
    initiatorName: "Aarav Sharma",
    participantId: peerUid || "anon",
    name: peerUid ? "Bob Chen" : "Anonymous student",
    alias: "Solar Fox",
    initials: "SF",
    avatarTone: "violet",
    anonymous: true,
    accepted: false,
    unread: true,
    unreadByUids: peerUid ? [peerUid] : [],
    context: "Connected through Discover",
    preview: "Message request · awaiting response",
    time: "now",
    messages: [],
    messagesCount: 0,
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
  await assertFails(unauthDb.collection("customCampuses").get());
  await assertFails(unauthDb.collection("conversations").where("memberUids", "array-contains", ALICE_UID).get());
});

test("Authenticated owner workspace PII & sensitivity prefs stay strictly isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validWorkspace(ALICE_UID)));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      campusVerified: true,
      showSensitiveMedia: true,
      age18Confirmed: true,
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

test("Shared campus profiles reject PII email, block seeded spam flooding, and enforce owner updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("campuses").doc(CAMPUS_ID).collection("profiles").doc(ALICE_UID).set(validCampusProfile(ALICE_UID))
  );

  // Reject arbitrary seeded profile creation spam
  await assertFails(
    bobDb.collection("campuses").doc(CAMPUS_ID).collection("profiles").doc("fake_seeded_profile").set({
      ...validCampusProfile(BOB_UID),
      seeded: true,
    })
  );

  // Reject ghost email field on public campus profile
  await assertFails(
    bobDb.collection("campuses").doc(CAMPUS_ID).collection("profiles").doc(BOB_UID).set({
      ...validCampusProfile(BOB_UID),
      email: "bob@iitd.ac.in",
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

test("Zero-knowledge anonymous posts & anonRequests route DMs securely without UID leaks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = new Date(Date.now() - 1000);

  // Creating anonymous post with a real UID directly in public doc MUST fail
  await assertFails(
    aliceDb.collection("campuses").doc(CAMPUS_ID).collection("posts").doc("anon-bad").set({
      ...validPost(ALICE_UID, ts, true),
      userId: ALICE_UID,
    })
  );

  // Batched write: privatePosts/{postId} + zero-knowledge public anonymous post
  const batch = aliceDb.batch();
  batch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("privatePosts").doc("anon-post-1"),
    {
      userId: ALICE_UID,
      campusId: CAMPUS_ID,
      postId: "anon-post-1",
      targetType: "post",
      createdAt: ts,
      updatedAt: ts,
    }
  );
  batch.set(
    aliceDb.collection("campuses").doc(CAMPUS_ID).collection("posts").doc("anon-post-1"),
    validPost(ALICE_UID, ts, true)
  );
  await assertSucceeds(batch.commit());

  // Bob initiates DM to anonymous post author
  await assertSucceeds(
    bobDb.collection("conversations").doc("chat-anon-1").set({
      ...validConversation(BOB_UID, null, ts),
      anonPostId: "anon-post-1",
      anonCampusId: CAMPUS_ID,
    })
  );
  await assertSucceeds(
    bobDb.collection("campuses").doc(CAMPUS_ID).collection("posts").doc("anon-post-1").collection("anonRequests").doc("chat-anon-1").set({
      conversationId: "chat-anon-1",
      postId: "anon-post-1",
      senderUid: BOB_UID,
      senderAlias: "Solar Fox",
      context: "Replying to your anonymous confession",
      status: "pending",
      createdAtMillis: Date.now() - 500,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Charlie cannot read Alice's anonRequests
  await assertFails(
    charlieDb.collection("campuses").doc(CAMPUS_ID).collection("posts").doc("anon-post-1").collection("anonRequests").get()
  );

  // Alice reads her anonRequests and joins the conversation
  await assertSucceeds(
    aliceDb.collection("campuses").doc(CAMPUS_ID).collection("posts").doc("anon-post-1").collection("anonRequests").get()
  );
  await assertSucceeds(
    aliceDb.collection("campuses").doc(CAMPUS_ID).collection("posts").doc("anon-post-1").collection("anonRequests").doc("chat-anon-1").update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc("chat-anon-1").update({
      memberUids: [BOB_UID, ALICE_UID],
      accepted: true,
      unread: false,
      unreadByUids: [],
      preview: "Accepted anonymous hello",
      updatedOrder: Date.now(),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Charlie (non-owner of privatePost) CANNOT join Bob's conversation
  await assertFails(
    charlieDb.collection("conversations").doc("chat-anon-1").update({
      memberUids: [BOB_UID, ALICE_UID, CHARLIE_UID],
      accepted: true,
      updatedAt: new Date(Date.now() - 50),
    })
  );
});

test("Subcollection comments, contextNotes, and customCampuses enforce ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("campuses").doc(CAMPUS_ID).collection("posts").doc("post-1").set(validPost(ALICE_UID, ts, false))
  );

  // Bob writes subcollection comment & context note
  await assertSucceeds(
    bobDb.collection("campuses").doc(CAMPUS_ID).collection("posts").doc("post-1").collection("comments").doc("c-1").set({
      id: "c-1",
      postId: "post-1",
      campusId: CAMPUS_ID,
      userId: BOB_UID,
      authorId: BOB_UID,
      author: "Bob Chen",
      initials: "BC",
      avatarTone: "violet",
      body: "Count me in at Central Library!",
      time: "just now",
      anonymous: false,
      createdAtMillis: Date.now() - 400,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("campuses").doc(CAMPUS_ID).collection("posts").doc("post-1").collection("contextNotes").doc("note-1").set({
      id: "note-1",
      postId: "post-1",
      campusId: CAMPUS_ID,
      userId: BOB_UID,
      authorLabel: "Verified peer",
      body: "Central library closes at 11 PM during midterms.",
      helpfulUids: [],
      createdAtMillis: Date.now() - 300,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("customCampuses").doc("gec-raipur").set({
      userId: ALICE_UID,
      id: "gec-raipur",
      name: "Government Engineering College Raipur",
      shortName: "GEC Raipur",
      location: "Raipur, CG",
      cityCluster: "Raipur",
      domain: "gecraipur.ac.in",
      createdAt: ts,
      updatedAt: ts,
    })
  );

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

test("Two-party DM subcollection messages & admin-only SafetyReport resolution", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { admin: true }).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("chat-alice-bob").set(validConversation(ALICE_UID, BOB_UID, ts))
  );

  // Bob accepts & sends subcollection message; Charlie cannot read/write messages
  await assertSucceeds(
    bobDb.collection("conversations").doc("chat-alice-bob").update({
      accepted: true,
      unread: false,
      unreadByUids: [],
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc("chat-alice-bob").collection("messages").doc("msg-1").set({
      id: "msg-1",
      senderId: BOB_UID,
      senderName: "Bob Chen",
      body: "Hey, heading to SAC now!",
      time: "now",
      createdAtMillis: Date.now() - 150,
      createdAt: ts,
    })
  );
  await assertFails(
    charlieDb.collection("conversations").doc("chat-alice-bob").collection("messages").get()
  );

  // Shared campus report: non-admin Bob CANNOT resolve or dismiss!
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

  await assertFails(
    bobDb.collection("campuses").doc(CAMPUS_ID).collection("reports").doc("rep-1").update({
      status: "dismissed",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Verified admin resolves once, then terminal status lock prevents flip-flop
  await assertSucceeds(
    adminDb.collection("campuses").doc(CAMPUS_ID).collection("reports").doc("rep-1").update({
      status: "actioned",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    adminDb.collection("campuses").doc(CAMPUS_ID).collection("reports").doc("rep-1").update({
      status: "dismissed",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
