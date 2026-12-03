const { test, before, after, beforeEach } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'gen-lang-client-0489165605';
let testEnv;

function buildValidTransferPayload(userId, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId,
    transferId: 1251078188,
    fileName: 'lumen_manifest_spec.txt',
    mimeType: 'text/plain',
    sizeBytes: 2048,
    sha256: 'e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855',
    channel: 'OPTICAL QR',
    direction: 'SENT',
    chunkSize: 512,
    totalChunks: 4,
    generationSize: 32,
    packetsProcessed: 5,
    overheadPercent: 8.5,
    throughputBytesPerSec: 61440.0,
    encrypted: false,
    verifiedSha256: true,
    durationMs: 420,
    payloadPreviewText: 'Omnishare Air-Gapped Optical & Acoustic Transfer Frame',
    payloadHexSnippet: '0000: 4C 4C 02 01',
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: '127.0.0.1',
      port: 8085,
      rules: fs.readFileSync('firestore.rules', 'utf8'),
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

test('authenticated owner can create, get, list, update, and delete their own transfer record', async () => {
  const aliceDb = testEnv.authenticatedContext('alice_uid').firestore();
  const ref = aliceDb.doc('users/alice_uid/transfers/tx_1001');
  const payload = buildValidTransferPayload('alice_uid');

  await assertSucceeds(ref.set(payload));
  await assertSucceeds(ref.get());

  const listQuery = aliceDb
    .collection('users/alice_uid/transfers')
    .orderBy('createdAt', 'desc');
  await assertSucceeds(listQuery.get());

  await assertSucceeds(
    ref.update({
      fileName: 'updated_manifest_spec.txt',
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(ref.delete());
});

test('unauthenticated client cannot read or write transfer records', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ref = unauthDb.doc('users/alice_uid/transfers/tx_1001');

  await assertFails(ref.get());
  await assertFails(ref.set(buildValidTransferPayload('alice_uid')));
});

test('non-owner cannot read, create, update, or delete another user transfer record', async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb
      .doc('users/alice_uid/transfers/tx_1001')
      .set(buildValidTransferPayload('alice_uid'));
  });

  const bobDb = testEnv.authenticatedContext('bob_uid').firestore();
  const aliceRefFromBob = bobDb.doc('users/alice_uid/transfers/tx_1001');

  await assertFails(aliceRefFromBob.get());
  await assertFails(
    bobDb
      .doc('users/alice_uid/transfers/tx_1002')
      .set(buildValidTransferPayload('alice_uid'))
  );
  await assertFails(
    aliceRefFromBob.update({
      fileName: 'tampered.txt',
    })
  );
  await assertFails(aliceRefFromBob.delete());
});

test('schema validation rejects unexpected fields, invalid direction, or mutated immutable fields', async () => {
  const aliceDb = testEnv.authenticatedContext('alice_uid').firestore();
  const ref = aliceDb.doc('users/alice_uid/transfers/tx_invalid');

  // Extra unexpected field rejected by hasOnly
  await assertFails(
    ref.set(buildValidTransferPayload('alice_uid', { unexpectedKey: 'hack' }))
  );

  // Invalid direction enum rejected
  await assertFails(
    ref.set(buildValidTransferPayload('alice_uid', { direction: 'UNKNOWN_DIR' }))
  );

  // Valid creation followed by illegal createdAt mutation
  const validRef = aliceDb.doc('users/alice_uid/transfers/tx_valid');
  await assertSucceeds(validRef.set(buildValidTransferPayload('alice_uid')));
  await assertFails(
    validRef.update({
      createdAt: new Date(Date.now() - 100),
    })
  );
});
