#!/usr/bin/env node
/**
 * Verify the anonymous Android download exactly as a user receives it.
 *
 *   node scripts/android/verify-download.mjs --base-url https://lexora.example
 *
 * Checks HEAD + GET, exact byte length, content headers, the published SHA-256,
 * that no redirect or signed URL leaks, and (when configured) that direct
 * storage access is denied.
 */
import { createHash } from "node:crypto";
import { readFile } from "node:fs/promises";
import path from "node:path";

const args = process.argv.slice(2);
const urlIndex = args.indexOf("--base-url");
const baseUrl =
  (urlIndex >= 0 ? args[urlIndex + 1] : undefined) ??
  process.env.LEXORA_BASE_URL ??
  "";

if (!baseUrl) {
  console.error("Usage: verify-download.mjs --base-url https://your.site");
  process.exit(2);
}

const metadata = JSON.parse(
  await readFile(path.resolve("release/android/latest.json"), "utf8"),
);
const downloadUrl = `${baseUrl.replace(/\/$/, "")}/api/android/latest.apk`;

function fail(message) {
  console.error(`FAIL: ${message}`);
  process.exit(1);
}

const head = await fetch(downloadUrl, { method: "HEAD", redirect: "manual" });
if (head.status === 503) {
  fail("download route returned 503 (release not verified/published)");
}
if (head.status !== 200) fail(`HEAD returned ${head.status}`);
if (head.headers.get("location")) fail("HEAD returned a redirect");
if (head.headers.get("content-type") !== "application/vnd.android.package-archive") {
  fail(`unexpected content-type: ${head.headers.get("content-type")}`);
}
if (Number(head.headers.get("content-length")) !== metadata.byteSize) {
  fail(
    `HEAD content-length ${head.headers.get("content-length")} != metadata ${metadata.byteSize}`,
  );
}
if (head.headers.get("x-content-sha256") !== metadata.sha256.toLowerCase()) {
  fail("HEAD X-Content-SHA256 does not match metadata");
}
if (
  `${head.headers.get("content-disposition") ?? ""}`.includes("storage.googleapis.com")
) {
  fail("download exposes a storage URL");
}

const get = await fetch(downloadUrl, { redirect: "manual" });
if (get.status !== 200) fail(`GET returned ${get.status}`);
if (get.headers.get("location")) fail("GET returned a redirect");
const bytes = new Uint8Array(await get.arrayBuffer());
if (bytes.length !== metadata.byteSize) {
  fail(`GET length ${bytes.length} != metadata ${metadata.byteSize}`);
}
const sha = createHash("sha256").update(bytes).digest("hex");
if (sha !== metadata.sha256.toLowerCase()) {
  fail(`GET SHA-256 ${sha} != metadata ${metadata.sha256}`);
}

const bucket =
  process.env.ANDROID_RELEASE_STORAGE_BUCKET?.trim() ||
  process.env.FIREBASE_STORAGE_BUCKET?.trim();
if (bucket) {
  const direct = await fetch(
    `https://storage.googleapis.com/${bucket}/${metadata.objectKey}`,
    { redirect: "manual" },
  );
  if (direct.status === 200) fail("direct storage access is public");
  console.log(`Direct storage access denied (${direct.status}).`);
} else {
  console.log("Skipped direct-storage check (FIREBASE_STORAGE_BUCKET unset).");
}

console.log(`OK: ${bytes.length} bytes, SHA-256 ${sha}`);
