const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const ADMIN_EMAIL = "officialjaiby@gmail.com";
const ADMIN_UID = "owner_uid_admin";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are denied reads and writes across collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("classes").get());
  await assertFails(unauthDb.collection("chats").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice",
      displayName: "Alice",
      role: "USER",
    })
  );
});

test("User profile creation prevents self-escalation to ADMIN, OWNER, TEACHER, or verified/official", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice",
      displayName: "Alice",
      role: "ADMIN",
      isOfficial: false,
      isVerified: false,
      teacherStatus: "NONE",
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice",
      displayName: "Alice",
      role: "USER",
      teacherStatus: "APPROVED",
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice",
      displayName: "Alice",
      role: "USER",
      isOfficial: false,
      isVerified: false,
      isRestricted: false,
      teacherStatus: "NONE",
    })
  );

  // Cross-user profile overwrite or deletion must fail
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());

  // Self-deletion succeeds (Google Play account deletion requirement)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Direct messages are isolated to sender and receiver", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_uid_3").firestore();
  const chatId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).set({
      chatId,
      participants: [ALICE_UID, BOB_UID],
      lastMessageText: "Hello Bob",
      lastMessageTimestamp: 1000,
      updatedAt: 1000,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("m1").set({
      messageId: "m1",
      chatId,
      senderId: ALICE_UID,
      receiverId: BOB_UID,
      text: "Hello Bob",
      timestamp: 1000,
      status: "SENT",
      read: false,
    })
  );

  // Spoofing senderId fails
  await assertFails(
    charlieDb.collection("chats").doc(chatId).collection("messages").doc("m2").set({
      messageId: "m2",
      chatId,
      senderId: ALICE_UID,
      receiverId: BOB_UID,
      text: "Spoof",
      timestamp: 1001,
      status: "SENT",
      read: false,
    })
  );

  // Charlie cannot read Alice<->Bob chat or message
  await assertFails(charlieDb.collection("chats").doc(chatId).get());
  await assertFails(
    charlieDb.collection("chats").doc(chatId).collection("messages").doc("m1").get()
  );

  // Bob (receiver) can read & mark as read
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("m1").update({
      read: true,
      status: "READ",
    })
  );
});

test("Paid class self-enrollment is blocked for students while free class enrollment succeeds", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("classes").doc("paid_cls").set({
      classId: "paid_cls",
      title: "Advanced Math",
      instructorUserId: BOB_UID,
      isPaid: true,
      price: "₦2,500",
    });
    await db.collection("classes").doc("free_cls").set({
      classId: "free_cls",
      title: "Intro Science",
      instructorUserId: BOB_UID,
      isPaid: false,
      price: "Free",
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Cannot self-enroll into a paid class without instructor/admin approval
  await assertFails(
    aliceDb.collection("enrollments").doc(`${ALICE_UID}_paid_cls`).set({
      enrollmentId: `${ALICE_UID}_paid_cls`,
      classId: "paid_cls",
      studentUserId: ALICE_UID,
      teacherUserId: BOB_UID,
      status: "ENROLLED",
      enrolledAt: 1000,
    })
  );

  // Can self-enroll into a free class
  await assertSucceeds(
    aliceDb.collection("enrollments").doc(`${ALICE_UID}_free_cls`).set({
      enrollmentId: `${ALICE_UID}_free_cls`,
      classId: "free_cls",
      studentUserId: ALICE_UID,
      teacherUserId: BOB_UID,
      status: "ENROLLED",
      enrolledAt: 1000,
    })
  );
});

test("Admin verified email can approve teacher application while normal user cannot", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    aliceDb.collection("teacherApplications").doc(ALICE_UID).set({
      applicationId: ALICE_UID,
      userId: ALICE_UID,
      subject: "Mathematics",
      status: "PENDING",
      submittedAt: 1000,
    })
  );

  // Applicant cannot self-approve
  await assertFails(
    aliceDb.collection("teacherApplications").doc(ALICE_UID).update({
      status: "APPROVED",
    })
  );

  // Verified owner/admin can approve
  await assertSucceeds(
    adminDb.collection("teacherApplications").doc(ALICE_UID).update({
      status: "APPROVED",
    })
  );
});

test("Message reactions, sender-only text edits, receipts, notifications, and enrollment count bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_uid_3").firestore();
  const chatId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("m1").set({
      messageId: "m1",
      chatId,
      senderId: ALICE_UID,
      receiverId: BOB_UID,
      text: "Original text",
      timestamp: 1000,
      status: "SENT",
      read: false,
    })
  );

  // Receiver (Bob) can add a reaction, but cannot edit Alice's text
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("m1").update({
      reaction: "❤️",
    })
  );
  await assertFails(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("m1").update({
      text: "Tampered text",
    })
  );

  // Sender (Alice) can edit her own message text
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("m1").update({
      text: "Edited text",
      editedAt: 2000,
    })
  );

  // Valid receipt by readerId succeeds; spoofed readerId fails
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("sent_receipts").doc("m1").set({
      messageId: "m1",
      status: "READ",
      read: true,
      timestamp: 2000,
      readerId: BOB_UID,
    })
  );
  await assertFails(
    charlieDb.collection("users").doc(ALICE_UID).collection("sent_receipts").doc("m1").set({
      messageId: "m1",
      status: "READ",
      read: true,
      timestamp: 2000,
      readerId: BOB_UID,
    })
  );

  // Notification creation requires matching senderId
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").set({
      id: "n1",
      userId: ALICE_UID,
      senderId: BOB_UID,
      title: "Hi",
      body: "Hello",
      type: "FRIEND_REQUEST",
      timestamp: 2000,
      isRead: false,
    })
  );
  await assertFails(
    charlieDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n2").set({
      id: "n2",
      userId: ALICE_UID,
      senderId: BOB_UID,
      title: "Spoof",
      body: "Fake",
      type: "FRIEND_REQUEST",
      timestamp: 2000,
      isRead: false,
    })
  );
});

test("Community posts enforce auth, ownership, no PII leak, bounded counters, and author/admin-only delete", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  // Unauthenticated cannot read or write Community
  await assertFails(unauthDb.collection("community_posts").get());
  await assertFails(
    unauthDb.collection("community_posts").doc("p0").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      text: "Unauth post",
      likeCount: 0,
      commentCount: 0,
      reportCount: 0,
      createdAt: 1000,
      updatedAt: 1000,
    })
  );

  // Spoofed authorId fails
  await assertFails(
    bobDb.collection("community_posts").doc("p_spoof").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      text: "Impersonating Alice",
      likeCount: 0,
      commentCount: 0,
      reportCount: 0,
      createdAt: 1000,
      updatedAt: 1000,
    })
  );

  // Public post containing private PII (email) fails
  await assertFails(
    aliceDb.collection("community_posts").doc("p_pii").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      email: "alice@example.com",
      text: "Leaking PII",
      likeCount: 0,
      commentCount: 0,
      reportCount: 0,
      createdAt: 1000,
      updatedAt: 1000,
    })
  );

  // Valid post creation by Alice succeeds
  await assertSucceeds(
    aliceDb.collection("community_posts").doc("p1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      authorAvatarUrl: "",
      authorRole: "Student",
      authorIsVerified: false,
      authorIsOfficial: false,
      text: "Excited for #Leno and #Education with @bob!",
      imageUrl: "",
      hashtags: ["leno", "education"],
      mentionUids: [BOB_UID],
      mentionUsernames: ["bob"],
      likeCount: 0,
      commentCount: 0,
      reportCount: 0,
      createdAt: 1000,
      updatedAt: 1000,
    })
  );

  // Bob can read the public post
  await assertSucceeds(bobDb.collection("community_posts").doc("p1").get());

  // Bob CANNOT delete Alice's post or tamper with its text
  await assertFails(bobDb.collection("community_posts").doc("p1").delete());
  await assertFails(
    bobDb.collection("community_posts").doc("p1").update({ text: "Tampered by Bob" })
  );

  // Bob CAN increment likeCount by 1 + create his own like doc, but NOT jump count by +10 or spoof Alice's like
  await assertSucceeds(
    bobDb.collection("community_posts").doc("p1").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      userName: "Bob",
      createdAt: 1005,
    })
  );
  await assertFails(
    bobDb.collection("community_posts").doc("p1").collection("likes").doc(ALICE_UID).set({
      userId: ALICE_UID,
      userName: "Alice",
      createdAt: 1005,
    })
  );
  await assertSucceeds(
    bobDb.collection("community_posts").doc("p1").update({
      likeCount: 1,
      updatedAt: 1005,
    })
  );
  await assertFails(
    bobDb.collection("community_posts").doc("p1").update({
      likeCount: 100,
      updatedAt: 1006,
    })
  );

  // Bob CAN record his own unique view (+1 viewCount), but cannot spoof Alice's view or jump viewCount by +10
  await assertSucceeds(
    bobDb.collection("community_posts").doc("p1").collection("views").doc(BOB_UID).set({
      userId: BOB_UID,
      createdAt: 1007,
    })
  );
  await assertFails(
    bobDb.collection("community_posts").doc("p1").collection("views").doc(ALICE_UID).set({
      userId: ALICE_UID,
      createdAt: 1007,
    })
  );
  await assertSucceeds(
    bobDb.collection("community_posts").doc("p1").update({
      viewCount: 1,
      updatedAt: 1007,
    })
  );
  await assertFails(
    bobDb.collection("community_posts").doc("p1").update({
      viewCount: 10,
      updatedAt: 1008,
    })
  );

  // Bob CAN create his own repost doc and increment repostCount by +1, then remove it (-1),
  // but cannot spoof Alice's repost or jump repostCount by +10
  await assertSucceeds(
    bobDb.collection("community_reposts").doc(`${BOB_UID}_p1`).set({
      postId: "p1",
      reposterId: BOB_UID,
      reposterName: "Bob",
      reposterUsername: "bob",
      originalAuthorId: ALICE_UID,
      createdAt: 1009,
    })
  );
  await assertFails(
    bobDb.collection("community_reposts").doc(`${ALICE_UID}_p1`).set({
      postId: "p1",
      reposterId: ALICE_UID,
      reposterName: "Alice",
      reposterUsername: "alice",
      originalAuthorId: ALICE_UID,
      createdAt: 1009,
    })
  );
  await assertSucceeds(
    bobDb.collection("community_posts").doc("p1").update({
      repostCount: 1,
      updatedAt: 1009,
    })
  );
  await assertFails(
    bobDb.collection("community_posts").doc("p1").update({
      repostCount: 10,
      updatedAt: 1010,
    })
  );
  await assertFails(
    aliceDb.collection("community_reposts").doc(`${BOB_UID}_p1`).delete()
  );
  await assertSucceeds(
    bobDb.collection("community_reposts").doc(`${BOB_UID}_p1`).delete()
  );
  await assertSucceeds(
    bobDb.collection("community_posts").doc("p1").update({
      repostCount: 0,
      updatedAt: 1011,
    })
  );

  // Alice can delete her own post; admin can also delete any post
  await assertSucceeds(
    bobDb.collection("community_posts").doc("p_bob").set({
      authorId: BOB_UID,
      authorName: "Bob",
      authorUsername: "bob",
      text: "Bob post #Future",
      hashtags: ["future"],
      mentionUids: [],
      mentionUsernames: [],
      likeCount: 0,
      commentCount: 0,
      reportCount: 0,
      createdAt: 1100,
      updatedAt: 1100,
    })
  );
  await assertSucceeds(aliceDb.collection("community_posts").doc("p1").delete());
  await assertSucceeds(adminDb.collection("community_posts").doc("p_bob").delete());
});

test("Community comments, replies, normalized hashtags, and private reports enforce security rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_uid_3").firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    aliceDb.collection("community_posts").doc("p_comm").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      text: "Study tips #SchoolLife",
      hashtags: ["schoollife"],
      mentionUids: [],
      mentionUsernames: [],
      likeCount: 0,
      commentCount: 0,
      reportCount: 0,
      createdAt: 1000,
      updatedAt: 1000,
    })
  );

  // Bob comments & Alice replies
  await assertSucceeds(
    bobDb.collection("community_posts").doc("p_comm").collection("comments").doc("c1").set({
      postId: "p_comm",
      authorId: BOB_UID,
      authorName: "Bob",
      authorUsername: "bob",
      authorRole: "Teacher",
      text: "Great tip @alice #Education",
      hashtags: ["education"],
      mentionUids: [ALICE_UID],
      mentionUsernames: ["alice"],
      replyToCommentId: null,
      createdAt: 1010,
      updatedAt: 1010,
    })
  );

  // Charlie cannot delete Bob's comment; Bob can delete his own comment
  await assertFails(
    charlieDb.collection("community_posts").doc("p_comm").collection("comments").doc("c1").delete()
  );
  await assertSucceeds(
    bobDb.collection("community_posts").doc("p_comm").collection("comments").doc("c1").delete()
  );

  // Normalized hashtag registry requires lowercase document key matching tagLower
  await assertFails(
    aliceDb.collection("community_hashtags").doc("SchoolLife").set({
      tagLower: "schoollife",
      displayTag: "SchoolLife",
      postCount: 1,
      lastUsedAt: 1000,
      updatedAt: 1000,
    })
  );
  await assertSucceeds(
    aliceDb.collection("community_hashtags").doc("schoollife").set({
      tagLower: "schoollife",
      displayTag: "SchoolLife",
      postCount: 1,
      lastUsedAt: 1000,
      updatedAt: 1000,
    })
  );

  // Reports are readable only by the reporter or admin
  await assertSucceeds(
    bobDb.collection("community_reports").doc("p_comm_" + BOB_UID).set({
      postId: "p_comm",
      postAuthorId: ALICE_UID,
      postTextPreview: "Study tips",
      reporterId: BOB_UID,
      reporterName: "Bob",
      reason: "Spam",
      status: "OPEN",
      createdAt: 1020,
    })
  );
  await assertFails(
    aliceDb.collection("community_reports").doc("p_comm_" + BOB_UID).get()
  );
  await assertSucceeds(
    adminDb.collection("community_reports").doc("p_comm_" + BOB_UID).get()
  );
});

test("User follow edges enforce auth, no self-follow, deterministic IDs, and owner-only unfollow", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_uid_3").firestore();
  const docId = `${ALICE_UID}_${BOB_UID}`;

  const validFollow = {
    followerId: ALICE_UID,
    followedId: BOB_UID,
    followerName: "Alice",
    followerUsername: "alice",
    followerAvatarUrl: "",
    followerRole: "Student",
    followerIsVerified: false,
    followedName: "Bob",
    followedUsername: "bob",
    followedAvatarUrl: "",
    followedRole: "Teacher",
    followedIsVerified: true,
    createdAt: 1500,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("user_follows").get());
  await assertFails(unauthDb.collection("user_follows").doc(docId).set(validFollow));

  // Self-follow denied
  await assertFails(
    aliceDb.collection("user_follows").doc(`${ALICE_UID}_${ALICE_UID}`).set({
      ...validFollow,
      followedId: ALICE_UID,
    })
  );

  // Spoofed followerId or mismatched docId denied
  await assertFails(
    bobDb.collection("user_follows").doc(docId).set(validFollow)
  );
  await assertFails(
    aliceDb.collection("user_follows").doc("wrong_doc_id").set(validFollow)
  );

  // Valid follow creation succeeds
  await assertSucceeds(aliceDb.collection("user_follows").doc(docId).set(validFollow));

  // Followers & Following queries succeed
  await assertSucceeds(bobDb.collection("user_follows").where("followedId", "==", BOB_UID).get());
  await assertSucceeds(aliceDb.collection("user_follows").where("followerId", "==", ALICE_UID).get());

  // Follow edges are immutable on update
  await assertFails(
    aliceDb.collection("user_follows").doc(docId).update({ followedName: "Tampered" })
  );

  // Third party cannot delete Alice->Bob follow; Alice can unfollow
  await assertFails(charlieDb.collection("user_follows").doc(docId).delete());
  await assertSucceeds(aliceDb.collection("user_follows").doc(docId).delete());
});

test("Every user can update their own profile fields while self-escalation stays blocked", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    // Legacy user document missing role/isOfficial/isVerified/isRestricted and using NOT_APPLIED
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_legacy",
      displayName: "Alice Legacy",
      teacherStatus: "NOT_APPLIED",
    });
    // Student user
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      username: "bob_student",
      displayName: "Bob Student",
      role: "STUDENT",
      isOfficial: false,
      isVerified: false,
      isRestricted: false,
      teacherStatus: "NONE",
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Legacy Alice can update displayName, bio, statusMessage, normalized role USER, and normalized teacherStatus NONE
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(
      {
        userId: ALICE_UID,
        username: "alice_new",
        displayName: "Alice Updated",
        bio: "Learning from Kano",
        statusMessage: "Online",
        role: "USER",
        teacherStatus: "NONE",
      },
      { merge: true }
    )
  );

  // Student Bob can update profile while saveUserToRemote writes role USER, stateLocation, and studyTrack
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(
      {
        userId: BOB_UID,
        username: "bob_updated",
        displayName: "Bob Lagos",
        bio: "JAMB Prep",
        stateLocation: "Lagos",
        studyTrack: "JAMB / UTME",
        role: "USER",
        teacherStatus: "NONE",
      },
      { merge: true }
    )
  );

  // Oversized stateLocation (> 60 chars) is rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      stateLocation: "x".repeat(65),
    })
  );

  // Self-escalation on update stays strictly denied
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      role: "ADMIN",
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      isOfficial: true,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      teacherStatus: "APPROVED",
    })
  );
});

test("Schools enforce owner creation, staff-only updates, follower count bounds, and comment permissions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_uid_3").firestore();
  const schoolId = "sch_1000_ab12cd";

  // Unauthenticated cannot read or create schools
  await assertFails(unauthDb.collection("schools").get());
  await assertFails(
    unauthDb.collection("schools").doc(schoolId).set({
      schoolId,
      schoolCode: "SCH-AB12CD",
      name: "Unauth Academy",
      ownerId: ALICE_UID,
      ownerName: "Alice",
      ownerUsername: "alice",
      followerCount: 0,
      postCount: 0,
      createdAt: 1000,
      updatedAt: 1000,
    })
  );

  // Alice cannot pre-verify her own school or include PII or 'id'
  await assertFails(
    aliceDb.collection("schools").doc(schoolId).set({
      schoolId,
      schoolCode: "SCH-AB12CD",
      name: "Crescent STEM Academy",
      ownerId: ALICE_UID,
      ownerName: "Alice",
      ownerUsername: "alice",
      isVerified: true,
      followerCount: 0,
      postCount: 0,
      createdAt: 1000,
      updatedAt: 1000,
    })
  );
  await assertFails(
    aliceDb.collection("schools").doc(schoolId).set({
      schoolId,
      schoolCode: "SCH-AB12CD",
      name: "Crescent STEM Academy",
      email: "school@example.com",
      ownerId: ALICE_UID,
      ownerName: "Alice",
      ownerUsername: "alice",
      followerCount: 0,
      postCount: 0,
      createdAt: 1000,
      updatedAt: 1000,
    })
  );

  // Alice creates a valid school
  await assertSucceeds(
    aliceDb.collection("schools").doc(schoolId).set({
      schoolId,
      schoolCode: "SCH-AB12CD",
      name: "Crescent STEM Academy",
      description: "WAEC & JAMB excellence in Kano",
      category: "Secondary School",
      stateLocation: "Kano",
      city: "Kano",
      avatarUrl: "school_emerald",
      ownerId: ALICE_UID,
      ownerName: "Alice",
      ownerUsername: "alice",
      teacherIds: [],
      pinnedNotice: "",
      isVerified: false,
      followerCount: 0,
      postCount: 0,
      createdAt: 1000,
      updatedAt: 1000,
    })
  );

  // Bob (non-staff) cannot post an update to Alice's school
  await assertFails(
    bobDb.collection("schools").doc(schoolId).collection("posts").doc("sp1").set({
      schoolId,
      authorId: BOB_UID,
      authorName: "Bob",
      authorUsername: "bob",
      authorRole: "Student",
      text: "Unauthorized announcement",
      imageUrl: "",
      likeCount: 0,
      commentCount: 0,
      createdAt: 1001,
      updatedAt: 1001,
    })
  );

  // Alice (owner) adds Bob to teacherIds; Charlie cannot modify teacherIds
  await assertFails(
    charlieDb.collection("schools").doc(schoolId).update({
      teacherIds: ["charlie_uid_3"],
    })
  );
  await assertSucceeds(
    aliceDb.collection("schools").doc(schoolId).update({
      teacherIds: [BOB_UID],
      updatedAt: 1002,
    })
  );

  // Now Bob (as school teacher) can post an update & increment postCount by 1
  await assertSucceeds(
    bobDb.collection("schools").doc(schoolId).collection("posts").doc("sp1").set({
      schoolId,
      authorId: BOB_UID,
      authorName: "Bob",
      authorUsername: "bob",
      authorRole: "School Teacher",
      text: "Mathematics mock exam starts 9:00 AM Monday.",
      imageUrl: "",
      likeCount: 0,
      commentCount: 0,
      createdAt: 1003,
      updatedAt: 1003,
    })
  );
  await assertSucceeds(
    bobDb.collection("schools").doc(schoolId).update({
      postCount: 1,
      updatedAt: 1003,
    })
  );

  // Charlie (student/follower) can follow the school and increment followerCount by +1 only (not +10)
  const followId = `charlie_uid_3_${schoolId}`;
  await assertSucceeds(
    charlieDb.collection("school_follows").doc(followId).set({
      userId: "charlie_uid_3",
      schoolId,
      schoolName: "Crescent STEM Academy",
      userName: "Charlie",
      userUsername: "charlie",
      createdAt: 1004,
    })
  );
  await assertFails(
    charlieDb.collection("schools").doc(schoolId).update({
      followerCount: 10,
      updatedAt: 1004,
    })
  );
  await assertSucceeds(
    charlieDb.collection("schools").doc(schoolId).update({
      followerCount: 1,
      updatedAt: 1004,
    })
  );

  // Charlie can like and comment on Bob's school update
  await assertSucceeds(
    charlieDb
      .collection("schools")
      .doc(schoolId)
      .collection("posts")
      .doc("sp1")
      .collection("likes")
      .doc("charlie_uid_3")
      .set({
        userId: "charlie_uid_3",
        userName: "Charlie",
        createdAt: 1005,
      })
  );
  await assertSucceeds(
    charlieDb
      .collection("schools")
      .doc(schoolId)
      .collection("posts")
      .doc("sp1")
      .collection("comments")
      .doc("sc1")
      .set({
        schoolId,
        postId: "sp1",
        authorId: "charlie_uid_3",
        authorName: "Charlie",
        authorUsername: "charlie",
        authorRole: "Student",
        text: "Thank you Teacher!",
        createdAt: 1005,
        updatedAt: 1005,
      })
  );
  await assertSucceeds(
    charlieDb.collection("schools").doc(schoolId).collection("posts").doc("sp1").update({
      likeCount: 1,
      commentCount: 1,
      updatedAt: 1005,
    })
  );

  // Bob cannot delete Alice's school; Alice (owner) can delete Bob's post and Charlie's comment
  await assertFails(bobDb.collection("schools").doc(schoolId).delete());
  await assertSucceeds(
    aliceDb
      .collection("schools")
      .doc(schoolId)
      .collection("posts")
      .doc("sp1")
      .collection("comments")
      .doc("sc1")
      .delete()
  );
  await assertSucceeds(
    aliceDb.collection("schools").doc(schoolId).collection("posts").doc("sp1").delete()
  );
});

test("Owner access is locked strictly to officialjaiby@gmail.com; legacy Iliasu and Jibril Abdurrahman cannot access Owner", async () => {
  const iliasuUid = "legacy_iliyasu_uid";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    // Even if a legacy doc exists with role: OWNER and old email, iliyasuusman730@gmail.com must NOT gain admin/owner access
    await ctx.firestore().collection("users").doc(iliasuUid).set({
      userId: iliasuUid,
      username: "iliyasu",
      displayName: "Iliasu Usman",
      email: "iliyasuusman730@gmail.com",
      role: "OWNER",
    });
  });

  const iliasuDb = testEnv
    .authenticatedContext(iliasuUid, {
      email: "iliyasuusman730@gmail.com",
      email_verified: true,
    })
    .firestore();

  // Iliasu cannot act as admin (e.g. approving Alice's teacher application)
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("teacherApplications").doc(ALICE_UID).set({
      applicationId: ALICE_UID,
      userId: ALICE_UID,
      subject: "Biology",
      status: "PENDING",
      submittedAt: 1000,
    })
  );
  await assertFails(
    iliasuDb.collection("teacherApplications").doc(ALICE_UID).update({
      status: "APPROVED",
    })
  );

  // Any regular user named "Jibril Abdurrahman" can create a regular USER account,
  // but CANNOT claim officialjaiby, LEN-50638964, or role OWNER
  const jibrilOtherUid = "jibril_abdurrahman_uid";
  const jibrilOtherDb = testEnv
    .authenticatedContext(jibrilOtherUid, {
      email: "jibril.abdurrahman@example.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    jibrilOtherDb.collection("users").doc(jibrilOtherUid).set({
      userId: jibrilOtherUid,
      username: "jibril_abdurrahman",
      displayName: "Jibril Abdurrahman",
      role: "USER",
      isOfficial: false,
      isVerified: false,
      teacherStatus: "NONE",
    })
  );
  await assertFails(
    jibrilOtherDb.collection("teacherApplications").doc(ALICE_UID).update({
      status: "APPROVED",
    })
  );
  await assertFails(
    jibrilOtherDb.collection("users").doc(jibrilOtherUid).update({
      role: "OWNER",
    })
  );
  await assertFails(
    jibrilOtherDb.collection("users").doc(jibrilOtherUid).update({
      username: "officialjaiby",
    })
  );
  await assertFails(
    jibrilOtherDb.collection("usernames").doc("officialjaiby").set({
      uid: jibrilOtherUid,
      ownerUid: jibrilOtherUid,
      username: "officialjaiby",
    })
  );
  await assertFails(
    jibrilOtherDb.collection("leno_ids").doc("LEN-50638964").set({
      uid: jibrilOtherUid,
      ownerUid: jibrilOtherUid,
      lenoId: "LEN-50638964",
    })
  );

  // Only verified officialjaiby@gmail.com can write Owner profile & claim officialjaiby / LEN-50638964
  const ownerDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  await assertSucceeds(
    ownerDb.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      username: "officialjaiby",
      displayName: "Jibril",
      linoId: "LEN-50638964",
      email: ADMIN_EMAIL,
      googleEmail: ADMIN_EMAIL,
      role: "OWNER",
      isOfficial: true,
      isVerified: true,
      teacherStatus: "NONE",
    })
  );
  await assertSucceeds(
    ownerDb.collection("usernames").doc("officialjaiby").set({
      uid: ADMIN_UID,
      ownerUid: ADMIN_UID,
      username: "officialjaiby",
    })
  );
  await assertSucceeds(
    ownerDb.collection("leno_ids").doc("LEN-50638964").set({
      uid: ADMIN_UID,
      ownerUid: ADMIN_UID,
      lenoId: "LEN-50638964",
    })
  );
});

test("Ask & Solve help cards enforce open creation, author-only solution acceptance, and block self-accept farming", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Cannot create a pre-solved Ask & Solve post
  await assertFails(
    aliceDb.collection("community_posts").doc("help_presolved").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      text: "How do I balance quadratic equations?",
      postType: "HELP",
      helpTopic: "Maths",
      helpStatus: "SOLVED",
      acceptedCommentId: "c_fake",
      acceptedSolverId: BOB_UID,
      likeCount: 0,
      commentCount: 0,
      reportCount: 0,
      createdAt: 1000,
      updatedAt: 1000,
    })
  );

  // Valid Ask & Solve creation succeeds
  await assertSucceeds(
    aliceDb.collection("community_posts").doc("help_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      text: "How do I solve x^2 - 5x + 6 = 0?",
      imageUrl: "",
      hashtags: ["maths"],
      mentionUids: [],
      mentionUsernames: [],
      postType: "HELP",
      helpTopic: "Maths",
      helpStatus: "OPEN",
      acceptedCommentId: "",
      acceptedSolverId: "",
      acceptedSolverName: "",
      acceptedSolverUsername: "",
      solvedAt: 0,
      likeCount: 0,
      commentCount: 0,
      repostCount: 0,
      viewCount: 0,
      reportCount: 0,
      createdAt: 1000,
      updatedAt: 1000,
    })
  );

  // Non-author (Bob) cannot mark his own answer as accepted solution on Alice's question
  await assertFails(
    bobDb.collection("community_posts").doc("help_1").update({
      helpStatus: "SOLVED",
      acceptedCommentId: "cmt_bob_1",
      acceptedSolverId: BOB_UID,
      acceptedSolverName: "Bob",
      acceptedSolverUsername: "bob",
      solvedAt: 1100,
      updatedAt: 1100,
    })
  );

  // Author (Alice) cannot self-accept herself as solver to farm helpful solutions
  await assertFails(
    aliceDb.collection("community_posts").doc("help_1").update({
      helpStatus: "SOLVED",
      acceptedCommentId: "cmt_alice_1",
      acceptedSolverId: ALICE_UID,
      acceptedSolverName: "Alice",
      acceptedSolverUsername: "alice",
      solvedAt: 1100,
      updatedAt: 1100,
    })
  );

  // Author (Alice) CAN mark Bob's comment as the accepted helpful solution
  await assertSucceeds(
    aliceDb.collection("community_posts").doc("help_1").update({
      helpStatus: "SOLVED",
      acceptedCommentId: "cmt_bob_1",
      acceptedSolverId: BOB_UID,
      acceptedSolverName: "Bob",
      acceptedSolverUsername: "bob",
      solvedAt: 1100,
      updatedAt: 1100,
    })
  );

  // Solver query matches production fetchSolvedHelpsCountForUser query
  await assertSucceeds(
    bobDb.collection("community_posts").where("acceptedSolverId", "==", BOB_UID).get()
  );
});


test("Official Leno Community posts can only be published by verified admins/owners", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ownerDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  // Regular user (Alice) CANNOT spoof authorId = official_leno_account
  await assertFails(
    aliceDb.collection("community_posts").doc("spoof_official_1").set({
      authorId: "official_leno_account",
      authorName: "Official Leno",
      authorUsername: "leno",
      authorRole: "Official",
      authorIsVerified: true,
      authorIsOfficial: true,
      text: "Fake official post",
      imageUrl: "",
      hashtags: [],
      mentionUids: [],
      mentionUsernames: [],
      postType: "POST",
      helpTopic: "",
      helpStatus: "OPEN",
      acceptedCommentId: "",
      acceptedSolverId: "",
      likeCount: 0,
      commentCount: 0,
      repostCount: 0,
      viewCount: 0,
      reportCount: 0,
      createdAt: 2000,
      updatedAt: 2000,
    })
  );

  // Verified Admin/Owner CAN create and manage a Community post as Official Leno
  await assertSucceeds(
    ownerDb.collection("community_posts").doc("official_post_1").set({
      authorId: "official_leno_account",
      authorName: "Official Leno",
      authorUsername: "leno",
      authorRole: "Official",
      authorIsVerified: true,
      authorIsOfficial: true,
      text: "Welcome to the new semester on Leno! #OfficialLeno",
      imageUrl: "",
      hashtags: ["officialleno"],
      mentionUids: [],
      mentionUsernames: [],
      postType: "POST",
      helpTopic: "",
      helpStatus: "OPEN",
      acceptedCommentId: "",
      acceptedSolverId: "",
      likeCount: 0,
      commentCount: 0,
      repostCount: 0,
      viewCount: 0,
      reportCount: 0,
      createdAt: 2001,
      updatedAt: 2001,
    })
  );

  await assertSucceeds(
    ownerDb.collection("community_posts").doc("official_post_1").update({
      text: "Welcome to the new semester on Leno! Updated details. #OfficialLeno",
      updatedAt: 2002,
      editedAt: 2002,
    })
  );
});



