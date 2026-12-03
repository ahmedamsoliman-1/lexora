import { readFile } from "node:fs/promises";
import path from "node:path";

import { getStorage } from "firebase-admin/storage";
import type { Bucket, File } from "@google-cloud/storage";

import { adminApp, isFirebaseAdminConfigured } from "@/server/auth/firebase-admin";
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

export function getAndroidReleaseBucket(): Bucket | null {
  const bucketName = process.env.FIREBASE_STORAGE_BUCKET?.trim();
  if (!bucketName || !isFirebaseAdminConfigured || !adminApp) return null;
  try {
    return getStorage(adminApp).bucket(bucketName);
  } catch {
    return null;
  }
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
        "Android release storage is not configured. Set FIREBASE_STORAGE_BUCKET.",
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
