import { readFile } from "node:fs/promises";
import path from "node:path";

import { cert, getApps, initializeApp } from "firebase-admin/app";
import { getStorage } from "firebase-admin/storage";
import type { Bucket, File } from "@google-cloud/storage";

import { adminApp, isFirebaseAdminConfigured } from "@/server/auth/firebase-admin";
import { env } from "@/lib/env";
import {
  isReleaseReady,
  parseAndroidRelease,
  type AndroidRelease,
} from "@/server/android/release-metadata";

export const RELEASE_METADATA_PATH = path.join(
  process.cwd(),
  "release/android/latest.json",
);

export async function loadAndroidRelease(): Promise<AndroidRelease | null> {
  try {
    const raw = await readFile(RELEASE_METADATA_PATH, "utf8");
    return parseAndroidRelease(JSON.parse(raw) as unknown);
  } catch {
    return null;
  }
}

/**
 * Named Admin app for release storage.
 *
 * The release bucket may live in a different Firebase/GCS project than auth
 * (e.g. a shared release bucket). When `ANDROID_RELEASE_*` variables are set
 * they point at that project; each one falls back to its `FIREBASE_*`
 * counterpart, so an auth-project bucket keeps working with no extra config.
 */
const RELEASE_APP_NAME = "lexora-android-release";

let cachedReleaseBucket: Bucket | null | undefined;

export function getAndroidReleaseBucket(): Bucket | null {
  if (cachedReleaseBucket !== undefined) return cachedReleaseBucket;
  cachedReleaseBucket = null;

  const bucketName =
    env.ANDROID_RELEASE_STORAGE_BUCKET?.trim() ||
    env.FIREBASE_STORAGE_BUCKET?.trim();
  if (!bucketName) return cachedReleaseBucket;

  const projectId =
    env.ANDROID_RELEASE_PROJECT_ID?.trim() || env.FIREBASE_PROJECT_ID;
  const clientEmail =
    env.ANDROID_RELEASE_CLIENT_EMAIL?.trim() || env.FIREBASE_CLIENT_EMAIL;
  const privateKey = env.ANDROID_RELEASE_PRIVATE_KEY || env.FIREBASE_PRIVATE_KEY;

  try {
    // No dedicated release credentials (or identical to the auth app):
    // serve through the existing auth Admin app.
    const usesAuthApp =
      !env.ANDROID_RELEASE_PROJECT_ID &&
      !env.ANDROID_RELEASE_CLIENT_EMAIL &&
      !env.ANDROID_RELEASE_PRIVATE_KEY;
    if (usesAuthApp) {
      if (!isFirebaseAdminConfigured || !adminApp) return cachedReleaseBucket;
      cachedReleaseBucket = getStorage(adminApp).bucket(bucketName);
      return cachedReleaseBucket;
    }

    if (projectId && clientEmail && privateKey) {
      const existing = getApps().find((app) => app.name === RELEASE_APP_NAME);
      const releaseApp =
        existing ??
        initializeApp(
          {
            credential: cert({
              projectId,
              clientEmail,
              // The private key is stored with literal "\n" sequences in .env
              // files; convert them to real newlines before passing to Admin.
              privateKey: privateKey.replace(/\\n/g, "\n"),
            }),
          },
          RELEASE_APP_NAME,
        );
      cachedReleaseBucket = getStorage(releaseApp).bucket(bucketName);
    }
  } catch {
    cachedReleaseBucket = null;
  }
  return cachedReleaseBucket;
}

export interface ResolvedRelease {
  release: AndroidRelease;
  file: File;
}

/**
 * Resolve the fixed release object. The object key comes only from reviewed
 * metadata — never from a query parameter, header, or request body.
 */
export async function resolveAndroidRelease(): Promise<
  | { ok: true; value: ResolvedRelease }
  | { ok: false; reason: string }
> {
  const release = await loadAndroidRelease();
  if (!isReleaseReady(release) || !release) {
    return { ok: false, reason: "The Android release is not verified yet." };
  }
  const bucket = getAndroidReleaseBucket();
  if (!bucket) {
    return {
      ok: false,
      reason:
        "Android release storage is not configured. Set ANDROID_RELEASE_STORAGE_BUCKET or FIREBASE_STORAGE_BUCKET.",
    };
  }
  const file = bucket.file(release.objectKey);
  try {
    const [exists] = await file.exists();
    if (!exists) {
      return { ok: false, reason: "The verified Android artifact is not in storage." };
    }
  } catch {
    return { ok: false, reason: "Android release storage is unreachable." };
  }
  return { ok: true, value: { release, file } };
}
