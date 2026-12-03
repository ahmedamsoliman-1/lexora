import { describe, expect, it } from "vitest";

import {
  buildReleaseHeaders,
  formatBytes,
  isReleaseReady,
  parseAndroidRelease,
  releaseUnavailableReason,
  type AndroidRelease,
} from "@/server/android/release-metadata";

const valid: AndroidRelease = {
  version: "1.0.0",
  versionCode: 1,
  fileName: "lexora-1.0.0.apk",
  objectKey: "android/lexora-1.0.0.apk",
  byteSize: 21_500_000,
  sha256: "a".repeat(64),
  publishedAt: null,
};

describe("android release metadata", () => {
  it("accepts a reviewed release", () => {
    expect(parseAndroidRelease(valid)).toEqual(valid);
    expect(isReleaseReady(valid)).toBe(true);
    expect(releaseUnavailableReason(valid)).toBeNull();
  });

  it("refuses to serve before size and checksum are reviewed", () => {
    expect(isReleaseReady({ ...valid, byteSize: 0 })).toBe(false);
    expect(isReleaseReady({ ...valid, sha256: "" })).toBe(false);
    expect(isReleaseReady({ ...valid, sha256: "not-a-hash" })).toBe(false);
    expect(releaseUnavailableReason({ ...valid, byteSize: 0 })).toMatch(
      /size/i,
    );
    expect(releaseUnavailableReason({ ...valid, sha256: "" })).toMatch(
      /SHA-256/i,
    );
    expect(releaseUnavailableReason(null)).toMatch(/missing/i);
  });

  it("rejects path traversal and non-apk file names", () => {
    expect(
      parseAndroidRelease({ ...valid, objectKey: "../secrets.apk" }),
    ).toBeNull();
    expect(parseAndroidRelease({ ...valid, objectKey: "/abs.apk" })).toBeNull();
    expect(
      parseAndroidRelease({ ...valid, fileName: "release.zip" }),
    ).toBeNull();
  });

  it("emits exact download headers", () => {
    const headers = buildReleaseHeaders(valid);
    expect(headers["Content-Type"]).toBe(
      "application/vnd.android.package-archive",
    );
    expect(headers["Content-Length"]).toBe(String(valid.byteSize));
    expect(headers["Content-Disposition"]).toBe(
      'attachment; filename="lexora-1.0.0.apk"',
    );
    expect(headers["X-Content-SHA256"]).toBe(valid.sha256);
    expect(headers["Cache-Control"]).toContain("no-transform");
    expect(headers).not.toHaveProperty("Location");
  });

  it("formats sizes for the public card", () => {
    expect(formatBytes(0)).toBe("0 B");
    expect(formatBytes(1024)).toBe("1.0 KB");
    expect(formatBytes(21_500_000)).toMatch(/MB$/);
  });
});
