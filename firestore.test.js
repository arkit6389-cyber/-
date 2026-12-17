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

function makeValidPayload(uid, createdAt, updatedAt) {
  return {
    userId: uid,
    name: "ผู้กล้าเอเธอร์",
    secretMode: false,
    raceId: "human",
    level: 1,
    xp: 0,
    nextXp: 100,
    gold: 150,
    sp: 3,
    hp: 70,
    mp: 30,
    pots: 5,
    pClass: "",
    sClass: "",
    qIdx: 0,
    qProg: 0,
    x: 1500.0,
    y: 1620.0,
    alloc: {
      patk: 0, matk: 0, critDmg: 0, critRate: 0, defIgnore: 0,
      acc: 0, defPatk: 0, defMatk: 0, dmgRed: 0, critRes: 0,
      eva: 0, hp: 0, mp: 0, absorbHp: 0, recRate: 0
    },
    base: {
      patk: 6, matk: 6, critDmg: 110, critRate: 0, defIgnore: 0,
      acc: 5, defPatk: 1, defMatk: 1, dmgRed: 0, critRes: 0,
      eva: 0, hp: 70, mp: 30, absorbHp: 0, recRate: 0
    },
    equippedWeaponId: "w_starter",
    bag: [
      {
        id: "w_starter",
        name: "มีดสั้นผู้เริ่มต้น",
        cat: "มีดสั้น",
        rar: "common",
        cores: [{ t: "patk", lbl: "PATK", min: 4, max: 7, v: 0 }],
        subs: [{ k: "acc", v: 3 }]
      }
    ],
    createdAt,
    updatedAt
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

test("Unauthenticated user: cannot read or write characters", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("characters").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("characters").doc("main_hero")
      .set(makeValidPayload(ALICE_UID, now, now))
  );
});

test("Authenticated owner: valid Kotlin-aligned create, list, get, and partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const colRef = aliceDb.collection("users").doc(ALICE_UID).collection("characters");

  await assertSucceeds(colRef.doc("main_hero").set(makeValidPayload(ALICE_UID, created, created)));
  await assertSucceeds(colRef.get());
  await assertSucceeds(colRef.doc("main_hero").get());

  await assertSucceeds(
    colRef.doc("main_hero").update({
      level: 5,
      gold: 840,
      pClass: "",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    colRef.doc("main_hero").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field on update
  await assertFails(
    colRef.doc("main_hero").update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId id key in create payload
  const badPayload = makeValidPayload(ALICE_UID, created, created);
  badPayload.id = "hero_2";
  await assertFails(colRef.doc("hero_2").set(badPayload));
});

test("Cross-user isolation: Bob cannot read, write, or list Alice's character", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const created = new Date(Date.now() - 10000);
    await context.firestore().collection("users").doc(ALICE_UID).collection("characters").doc("main_hero")
      .set(makeValidPayload(ALICE_UID, created, created));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("characters").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("characters").doc("main_hero").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("characters").doc("main_hero").update({
      gold: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Schema bounds: invalid future timestamp, oversized name, and oversized bag fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const colRef = aliceDb.collection("users").doc(ALICE_UID).collection("characters");

  const futureTs = makeValidPayload(ALICE_UID, new Date(Date.now() + 60000), created);
  await assertFails(colRef.doc("hero_bad_ts").set(futureTs));

  const longName = makeValidPayload(ALICE_UID, created, created);
  longName.name = "A".repeat(25);
  await assertFails(colRef.doc("hero_bad_name").set(longName));

  const bigBag = makeValidPayload(ALICE_UID, created, created);
  bigBag.bag = Array.from({ length: 25 }, (_, i) => ({ id: "w_" + i, name: "Sword" }));
  await assertFails(colRef.doc("hero_bad_bag").set(bigBag));
});
