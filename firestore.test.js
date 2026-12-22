import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'demo-mashyguu';
const DATABASE_ID = 'ai-studio-android-4f8b1d73-5a5b-4295-8d21-daf92dd18345';
const RULES = fs.readFileSync('firestore.rules', 'utf8');

function pastDate() {
  return new Date(Date.now() - 2000);
}

function validPrefs(userId, extra = {}) {
  return {
    userId,
    language: 'KY',
    themeMode: 'SYSTEM',
    soundEnabled: true,
    vibrationEnabled: true,
    readerFontSizeSp: 16,
    readerTheme: 'LIGHT',
    readerUseSerif: true,
    readerLineSpacing: 'COMFORT',
    lastReadChapterId: 'intro',
    disclaimerAccepted: false,
    createdAt: pastDate(),
    updatedAt: pastDate(),
    ...extra,
  };
}

let testEnv;

test.before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: RULES,
      host: '127.0.0.1',
      port: 8085,
      databaseId: DATABASE_ID,
    },
  });
});

test.after(async () => {
  if (testEnv) await testEnv.cleanup();
});

test.beforeEach(async () => {
  await testEnv.clearFirestore();
});

test('Unauthenticated users cannot read or write any collection', async () => {
  const anon = testEnv.unauthenticatedContext().firestore({ databaseId: DATABASE_ID });
  await assertFails(anon.doc('users/u1/profile/settings').get());
  await assertFails(anon.collection('sharedPdfs').get());
  await assertFails(anon.collection('sharedVideos').get());
  await assertFails(anon.collection('sharedCourses').get());
});

test('Owner can save onboarding profile fields (name, age, optional location) while cross-user and invalid age fail', async () => {
  const u1 = testEnv.authenticatedContext('u1', { email: 'user1@example.com', email_verified: true })
    .firestore({ databaseId: DATABASE_ID });
  const u2 = testEnv.authenticatedContext('u2', { email: 'user2@example.com', email_verified: true })
    .firestore({ databaseId: DATABASE_ID });

  const ref = u1.doc('users/u1/profile/settings');
  await assertSucceeds(ref.set(validPrefs('u1', {
    onboardingCompleted: true,
    displayName: 'Айбек',
    age: 24,
    country: 'Кыргызстан',
    region: 'Ош',
    city: 'Ош',
  })));
  await assertSucceeds(ref.update({
    displayName: 'Айбек Т.',
    age: 25,
    address: 'Курманжан Датка 10',
    updatedAt: pastDate(),
  }));
  await assertFails(ref.update({ age: 200, updatedAt: pastDate() }));
  await assertFails(u2.doc('users/u1/profile/settings').get());
});

test('Only verified admin can publish/delete sharedPdfs, sharedVideos, and sharedCourses; signed-in users can read', async () => {
  const admin = testEnv.authenticatedContext('admin_uid', {
    email: 'abdullaisaevv123@gmail.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const member = testEnv.authenticatedContext('member_uid', {
    email: 'other@example.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });

  const pdfPayload = {
    title: 'Кыргызча PDF',
    description: 'Толук сүрөттүү китеп',
    secureUrl: 'https://res.cloudinary.com/demo-cloud/raw/upload/v1/mashyguu_pdfs/book.pdf',
    publicId: 'mashyguu_pdfs/book',
    pageCount: 120,
    fileSizeBytes: 2048000,
    language: 'KY',
    isAdultContent: true,
    uploadedByUid: 'admin_uid',
    uploadedByName: 'Admin',
    createdAt: pastDate(),
  };

  // Non-admin cannot create
  await assertFails(member.doc('sharedPdfs/pdf_1').set({ ...pdfPayload, uploadedByUid: 'member_uid' }));
  // Bad URL rejected even for admin
  await assertFails(admin.doc('sharedPdfs/pdf_bad').set({ ...pdfPayload, secureUrl: 'https://evil.example/x.pdf' }));
  // Admin create succeeds
  await assertSucceeds(admin.doc('sharedPdfs/pdf_1').set(pdfPayload));
  // Member can read, cannot update or delete
  await assertSucceeds(member.doc('sharedPdfs/pdf_1').get());
  await assertFails(member.doc('sharedPdfs/pdf_1').update({ title: 'hack' }));
  await assertFails(member.doc('sharedPdfs/pdf_1').delete());
  // Admin delete succeeds
  await assertSucceeds(admin.doc('sharedPdfs/pdf_1').delete());

  // Videos
  const videoPayload = {
    title: 'Shorts сабак',
    description: 'Кыска видео',
    videoUrl: 'https://res.cloudinary.com/demo-cloud/raw/upload/v1/mashyguu_videos/v1.mp4',
    videoPublicId: 'mashyguu_videos/v1',
    fileSizeBytes: 4000000,
    durationSec: 45,
    language: 'RU',
    isAdultContent: false,
    uploadedByUid: 'admin_uid',
    uploadedByName: 'Admin',
    createdAt: pastDate(),
  };
  await assertFails(member.doc('sharedVideos/vid_1').set({ ...videoPayload, uploadedByUid: 'member_uid' }));
  await assertSucceeds(admin.doc('sharedVideos/vid_1').set(videoPayload));
  await assertSucceeds(member.collection('sharedVideos').get());
  await assertFails(member.doc('sharedVideos/vid_1').delete());
  await assertSucceeds(admin.doc('sharedVideos/vid_1').delete());

  // Courses
  const coursePayload = {
    title: 'Эртең мененки көнүгүү',
    summary: 'Кыска нускама',
    instructions: '1-кадам...\n2-кадам...',
    durationMinutes: 15,
    category: 'Жылытуу',
    imageUrl: 'https://res.cloudinary.com/demo-cloud/raw/upload/v1/mashyguu_images/c1.jpg',
    imagePublicId: 'mashyguu_images/c1',
    language: 'UZ',
    isAdultContent: false,
    uploadedByUid: 'admin_uid',
    uploadedByName: 'Admin',
    createdAt: pastDate(),
  };
  await assertFails(member.doc('sharedCourses/crs_1').set({ ...coursePayload, uploadedByUid: 'member_uid' }));
  await assertSucceeds(admin.doc('sharedCourses/crs_1').set(coursePayload));
  await assertSucceeds(member.collection('sharedCourses').get());
  await assertSucceeds(admin.doc('sharedCourses/crs_1').delete());
});

test('Owner can manage completedDays, measurements, bookmarks, and readingProgress', async () => {
  const u1 = testEnv.authenticatedContext('u1').firestore({ databaseId: DATABASE_ID });
  const u2 = testEnv.authenticatedContext('u2').firestore({ databaseId: DATABASE_ID });

  await assertSucceeds(u1.doc('users/u1/completedDays/w1_d0').set({
    userId: 'u1',
    weekNumber: 1,
    dayIndex: 0,
    completedAt: pastDate(),
  }));
  await assertSucceeds(u1.doc('users/u1/measurements/m1').set({
    userId: 'u1',
    lengthCm: 15.2,
    girthCm: 12.1,
    note: 'ok',
    createdAt: pastDate(),
  }));
  await assertSucceeds(u1.doc('users/u1/bookmarks/ch1').set({
    userId: 'u1',
    savedAt: pastDate(),
  }));
  await assertSucceeds(u1.doc('users/u1/readingProgress/ch1').set({
    userId: 'u1',
    lastBlockIndex: 5,
    totalBlocks: 20,
    updatedAt: pastDate(),
  }));
  await assertFails(u2.doc('users/u1/measurements/m1').delete());
});

test('Wallet top-up requests, payment settings, and atomic purchases are strictly enforced', async () => {
  const admin = testEnv.authenticatedContext('admin_uid', {
    email: 'abdullaisaevv123@gmail.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const buyer = testEnv.authenticatedContext('buyer_uid', {
    email: 'buyer@example.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const other = testEnv.authenticatedContext('other_uid', {
    email: 'other@example.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });

  // Only admin writes paymentSettings; signed-in users can read
  const payCfg = {
    mbankNumber: '+996700112233',
    mbankName: 'А. Исаев',
    obankNumber: '+996500112233',
    obankName: 'А. Исаев',
    note: 'Чекти тиркеңиз',
    updatedAt: pastDate(),
  };
  await assertFails(buyer.doc('appConfig/paymentSettings').set(payCfg));
  await assertSucceeds(admin.doc('appConfig/paymentSettings').set(payCfg));
  await assertSucceeds(buyer.doc('appConfig/paymentSettings').get());

  // Paid PDF created by admin
  await assertSucceeds(admin.doc('sharedPdfs/paid_pdf_1').set({
    title: 'Премиум китеп',
    previewText: 'Бул кызыктуу үзүндү...',
    priceKgs: 300,
    secureUrl: 'https://res.cloudinary.com/demo-cloud/raw/upload/v1/mashyguu_pdfs/p1.pdf',
    publicId: 'mashyguu_pdfs/p1',
    pageCount: 80,
    fileSizeBytes: 1500000,
    language: 'KY',
    isAdultContent: true,
    uploadedByUid: 'admin_uid',
    createdAt: pastDate(),
  }));

  // Buyer CANNOT initialize wallet with positive balance
  await assertFails(buyer.doc('users/buyer_uid/wallet/account').set({
    userId: 'buyer_uid',
    balanceKgs: 500,
    updatedAt: pastDate(),
  }));
  // Buyer CAN initialize wallet with 0 balance
  await assertSucceeds(buyer.doc('users/buyer_uid/wallet/account').set({
    userId: 'buyer_uid',
    balanceKgs: 0,
    updatedAt: pastDate(),
  }));
  // Buyer CANNOT self-increment balance
  await assertFails(buyer.doc('users/buyer_uid/wallet/account').update({
    balanceKgs: 1000,
    updatedAt: pastDate(),
  }));

  // Buyer submits PENDING top-up request via MBank
  await assertFails(buyer.doc('topUpRequests/req_bad').set({
    userId: 'buyer_uid',
    bank: 'MBANK',
    amountKgs: 500,
    status: 'APPROVED',
    createdAt: pastDate(),
  }));
  await assertSucceeds(buyer.doc('topUpRequests/req_1').set({
    userId: 'buyer_uid',
    userName: 'Айбек',
    bank: 'MBANK',
    amountKgs: 500,
    senderPhone: '+996700998877',
    status: 'PENDING',
    createdAt: pastDate(),
  }));
  // Other user cannot read or approve
  await assertFails(other.doc('topUpRequests/req_1').get());
  await assertFails(buyer.doc('topUpRequests/req_1').update({
    status: 'APPROVED',
    processedAt: pastDate(),
  }));

  // Admin approves top-up & credits wallet atomically
  const approveBatch = admin.batch();
  approveBatch.update(admin.doc('topUpRequests/req_1'), {
    status: 'APPROVED',
    processedAt: pastDate(),
  });
  approveBatch.update(admin.doc('users/buyer_uid/wallet/account'), {
    balanceKgs: 500,
    updatedAt: pastDate(),
  });
  await assertSucceeds(approveBatch.commit());

  // Forged cheap purchase MUST fail (price 100 != real 300)
  const cheatBatch = buyer.batch();
  cheatBatch.update(buyer.doc('users/buyer_uid/wallet/account'), {
    balanceKgs: 400,
    lastPurchaseId: 'pdf_paid_pdf_1',
    updatedAt: pastDate(),
  });
  cheatBatch.set(buyer.doc('users/buyer_uid/purchases/pdf_paid_pdf_1'), {
    userId: 'buyer_uid',
    itemType: 'PDF',
    itemId: 'paid_pdf_1',
    title: 'Премиум китеп',
    priceKgs: 100,
    purchasedAt: pastDate(),
  });
  await assertFails(cheatBatch.commit());

  // Valid atomic purchase for exact price (500 - 300 = 200) MUST succeed
  const buyBatch = buyer.batch();
  buyBatch.update(buyer.doc('users/buyer_uid/wallet/account'), {
    balanceKgs: 200,
    lastPurchaseId: 'pdf_paid_pdf_1',
    updatedAt: pastDate(),
  });
  buyBatch.set(buyer.doc('users/buyer_uid/purchases/pdf_paid_pdf_1'), {
    userId: 'buyer_uid',
    itemType: 'PDF',
    itemId: 'paid_pdf_1',
    title: 'Премиум китеп',
    priceKgs: 300,
    purchasedAt: pastDate(),
  });
  await assertSucceeds(buyBatch.commit());
});

