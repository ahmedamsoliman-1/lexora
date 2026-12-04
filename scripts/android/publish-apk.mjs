#!/usr/bin/env node
/**
 * Publish the reviewed APK exactly as checksummed.
 *
 *   node scripts/android/publish-apk.mjs --dry-run
 *   node scripts/android/publish-apk.mjs --publish [--apk path/to.apk]
 *
 * --dry-run only verifies the local artifact against release/android/latest.json.
 * --publish verifies first, uploads the exact object, downloads it back and
 * compares size + SHA-256 byte-for-byte. It never rewrites metadata.
 */
import { readFile } from "node:fs/promises";
import path from "node:path";
import { createHash } from "node:crypto";

import { formatBytes, verifyArtifact } from "./release-lib.mjs";

const args = process.argv.slice(2);
const mode = args.includes("--publish")
  ? "publish"
  : args.includes("--dry-run")
    ? "dry-run"
    : null;

if (!mode) {
  console.error("Usage: publish-apk.mjs --dry-run | --publish [--apk path]");
  process.exit(2);
}

const apkIndex = args.indexOf("--apk");
const apkPath = path.resolve(
  apkIndex >= 0 && args[apkIndex + 1]
    ? args[apkIndex + 1]
    : "android/app/build/outputs/apk/release/app-release.apk",
);
const metadataPath = path.resolve("release/android/latest.json");

const metadata = JSON.parse(await readFile(metadataPath, "utf8"));
const verification = await verifyArtifact(apkPath, metadata);

if (!verification.ok) {
  console.error("Refusing to publish: artifact does not match reviewed metadata.");
  for (const error of verification.errors) console.error(` - ${error}`);
  process.exit(1);
}

console.log(`Artifact: ${apkPath}`);
console.log(`Size:     ${formatBytes(verification.actual.byteSize)}`);
console.log(`SHA-256:  ${verification.actual.sha256}`);
console.log(`Object:   ${metadata.objectKey}`);

if (mode === "dry-run") {
  console.log("Dry run OK. Nothing was uploaded.");
  process.exit(0);
}

// Release storage credentials. Each ANDROID_RELEASE_* variable falls back to
// its FIREBASE_* counterpart so a shared release bucket in another
// Firebase/GCS project can be used without touching auth credentials.
const bucketName =
  process.env.ANDROID_RELEASE_STORAGE_BUCKET?.trim() ||
  process.env.FIREBASE_STORAGE_BUCKET?.trim();
const projectId =
  process.env.ANDROID_RELEASE_PROJECT_ID?.trim() ||
  process.env.FIREBASE_PROJECT_ID?.trim();
const clientEmail =
  process.env.ANDROID_RELEASE_CLIENT_EMAIL?.trim() ||
  process.env.FIREBASE_CLIENT_EMAIL?.trim();
const privateKey = (
  process.env.ANDROID_RELEASE_PRIVATE_KEY || process.env.FIREBASE_PRIVATE_KEY
)?.replace(/\\n/g, "\n");

if (!bucketName || !projectId || !clientEmail || !privateKey) {
  console.error(
    "Publishing needs ANDROID_RELEASE_STORAGE_BUCKET (or FIREBASE_STORAGE_BUCKET), plus matching project, client email and private key.",
  );
  process.exit(1);
}

const { cert, initializeApp } = await import("firebase-admin/app");
const { getStorage } = await import("firebase-admin/storage");

const app = initializeApp({
  credential: cert({ projectId, clientEmail, privateKey }),
  storageBucket: bucketName,
});
const bucket = getStorage(app).bucket(bucketName);
const file = bucket.file(metadata.objectKey);

console.log("Uploading the reviewed bytes…");
await bucket.upload(apkPath, {
  destination: metadata.objectKey,
  resumable: false,
  metadata: {
    contentType: "application/vnd.android.package-archive",
    cacheControl: "public, max-age=3600",
  },
});

console.log("Reading the object back…");
const [downloaded] = await file.download();
const readBackSha = createHash("sha256").update(downloaded).digest("hex");

if (downloaded.length !== metadata.byteSize) {
  console.error(
    `Read-back size mismatch: expected ${metadata.byteSize}, got ${downloaded.length}`,
  );
  process.exit(1);
}
if (readBackSha.toLowerCase() !== metadata.sha256.toLowerCase()) {
  console.error(
    `Read-back SHA-256 mismatch: expected ${metadata.sha256}, got ${readBackSha}`,
  );
  process.exit(1);
}

console.log("Read-back verified byte-for-byte.");
console.log(`Published ${metadata.fileName} (${metadata.version}).`);
