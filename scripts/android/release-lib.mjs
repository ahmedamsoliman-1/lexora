import { createHash } from "node:crypto";
import { createReadStream } from "node:fs";
import { stat } from "node:fs/promises";

export const SHA256_PATTERN = /^[a-f0-9]{64}$/i;

export function validateReleaseMetadata(metadata) {
  const errors = [];
  if (!metadata || typeof metadata !== "object") {
    return ["metadata is not an object"];
  }
  if (typeof metadata.version !== "string" || metadata.version.length === 0) {
    errors.push("version is required");
  }
  if (!Number.isInteger(metadata.versionCode) || metadata.versionCode <= 0) {
    errors.push("versionCode must be a positive integer");
  }
  if (
    typeof metadata.fileName !== "string" ||
    !/^[A-Za-z0-9._-]+\.apk$/.test(metadata.fileName)
  ) {
    errors.push("fileName must be a plain .apk name");
  }
  if (
    typeof metadata.objectKey !== "string" ||
    metadata.objectKey.length === 0 ||
    metadata.objectKey.startsWith("/") ||
    metadata.objectKey.includes("..") ||
    metadata.objectKey.includes("\\")
  ) {
    errors.push("objectKey must be a relative key without traversal");
  }
  if (!Number.isInteger(metadata.byteSize) || metadata.byteSize <= 0) {
    errors.push("byteSize must be a reviewed positive integer");
  }
  if (typeof metadata.sha256 !== "string" || !SHA256_PATTERN.test(metadata.sha256)) {
    errors.push("sha256 must be a reviewed 64-character hex digest");
  }
  return errors;
}

export async function hashFile(filePath) {
  return new Promise((resolve, reject) => {
    const hash = createHash("sha256");
    const stream = createReadStream(filePath);
    stream.on("error", reject);
    stream.on("data", (chunk) => hash.update(chunk));
    stream.on("end", () => resolve(hash.digest("hex")));
  });
}

export async function inspectArtifact(filePath) {
  const stats = await stat(filePath);
  const sha256 = await hashFile(filePath);
  return { byteSize: stats.size, sha256 };
}

export async function verifyArtifact(filePath, metadata) {
  const errors = validateReleaseMetadata(metadata);
  if (errors.length > 0) return { ok: false, errors };

  let actual;
  try {
    actual = await inspectArtifact(filePath);
  } catch {
    return { ok: false, errors: [`artifact not found: ${filePath}`] };
  }

  if (actual.byteSize !== metadata.byteSize) {
    errors.push(
      `size mismatch: metadata ${metadata.byteSize}, artifact ${actual.byteSize}`,
    );
  }
  if (actual.sha256.toLowerCase() !== metadata.sha256.toLowerCase()) {
    errors.push(
      `sha256 mismatch: metadata ${metadata.sha256}, artifact ${actual.sha256}`,
    );
  }
  return { ok: errors.length === 0, errors, actual };
}

export function formatBytes(bytes) {
  if (!Number.isFinite(bytes) || bytes <= 0) return "0 B";
  const units = ["B", "KB", "MB", "GB"];
  const index = Math.min(
    units.length - 1,
    Math.floor(Math.log(bytes) / Math.log(1024)),
  );
  return `${(bytes / 1024 ** index).toFixed(index === 0 ? 0 : 1)} ${units[index]}`;
}
