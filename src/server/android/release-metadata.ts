import { z } from "zod";

/**
 * Single source of truth for the direct-APK channel.
 *
 * The route must refuse to serve anything until a human has reviewed the
 * artifact and filled in a real byteSize + SHA-256.
 */
export const androidReleaseSchema = z.object({
  version: z.string().min(1).max(64),
  versionCode: z.number().int().positive(),
  fileName: z
    .string()
    .min(1)
    .max(128)
    .regex(/^[A-Za-z0-9._-]+\.apk$/, "fileName must be a plain .apk name"),
  objectKey: z
    .string()
    .min(1)
    .max(256)
    .refine(
      (value) =>
        !value.startsWith("/") &&
        !value.includes("..") &&
        !value.includes("\\") &&
        !value.includes("\0"),
      "objectKey must be a relative storage key without traversal",
    ),
  byteSize: z.number().int().nonnegative(),
  sha256: z.string().max(64),
  publishedAt: z.string().datetime().nullable().optional(),
});

export type AndroidRelease = z.infer<typeof androidReleaseSchema>;

export function parseAndroidRelease(value: unknown): AndroidRelease | null {
  const parsed = androidReleaseSchema.safeParse(value);
  return parsed.success ? parsed.data : null;
}

export function isReleaseReady(release: AndroidRelease | null): boolean {
  if (!release) return false;
  return (
    release.byteSize > 0 &&
    /^[a-f0-9]{64}$/i.test(release.sha256) &&
    release.objectKey.length > 0 &&
    release.fileName.endsWith(".apk")
  );
}

export function releaseUnavailableReason(
  release: AndroidRelease | null,
): string | null {
  if (!release) return "Release metadata is missing or invalid.";
  if (release.byteSize <= 0) return "The release artifact size has not been verified.";
  if (!/^[a-f0-9]{64}$/i.test(release.sha256)) {
    return "The release SHA-256 has not been verified.";
  }
  return null;
}

export function buildReleaseHeaders(
  release: AndroidRelease,
): Record<string, string> {
  return {
    "Content-Type": "application/vnd.android.package-archive",
    "Content-Length": String(release.byteSize),
    "Content-Disposition": `attachment; filename="${release.fileName}"`,
    "X-Content-SHA256": release.sha256.toLowerCase(),
    "X-Lexora-Version": release.version,
    "X-Lexora-Version-Code": String(release.versionCode),
    "Cache-Control": "public, max-age=3600, no-transform",
    "X-Content-Type-Options": "nosniff",
  };
}

export function formatBytes(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes <= 0) return "0 B";
  const units = ["B", "KB", "MB", "GB"];
  const index = Math.min(
    units.length - 1,
    Math.floor(Math.log(bytes) / Math.log(1024)),
  );
  const value = bytes / Math.pow(1024, index);
  return `${value.toFixed(index === 0 ? 0 : 1)} ${units[index]}`;
}
