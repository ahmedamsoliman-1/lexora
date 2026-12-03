import { createHash } from "node:crypto";
import { mkdtemp, rm, writeFile } from "node:fs/promises";
import { tmpdir } from "node:os";
import path from "node:path";

import { describe, expect, it } from "vitest";

import {
  formatBytes,
  inspectArtifact,
  validateReleaseMetadata,
  verifyArtifact,
} from "./release-lib.mjs";

async function withArtifact(contents, run) {
  const dir = await mkdtemp(path.join(tmpdir(), "lexora-apk-"));
  const file = path.join(dir, "lexora.apk");
  try {
    await writeFile(file, contents);
    return await run(file);
  } finally {
    await rm(dir, { recursive: true, force: true });
  }
}

const body = Buffer.from("signed-apk-fixture-bytes");
const sha = createHash("sha256").update(body).digest("hex");

const metadata = {
  version: "1.0.0",
  versionCode: 1,
  fileName: "lexora-1.0.0.apk",
  objectKey: "android/lexora-1.0.0.apk",
  byteSize: body.length,
  sha256: sha,
  publishedAt: null,
};

describe("publish runner policy", () => {
  it("accepts only reviewed size and checksum", async () => {
    await withArtifact(body, async (file) => {
      const result = await verifyArtifact(file, metadata);
      expect(result.ok).toBe(true);
      expect(result.actual.sha256).toBe(sha);
    });
  });

  it("refuses mismatched bytes", async () => {
    await withArtifact(Buffer.from("different bytes"), async (file) => {
      const result = await verifyArtifact(file, metadata);
      expect(result.ok).toBe(false);
      expect(result.errors.join(" ")).toMatch(/size mismatch|sha256 mismatch/);
    });
  });

  it("refuses unpublished metadata", () => {
    const errors = validateReleaseMetadata({ ...metadata, byteSize: 0, sha256: "" });
    expect(errors.join(" ")).toMatch(/byteSize/);
    expect(errors.join(" ")).toMatch(/sha256/);
  });

  it("rejects traversal keys", () => {
    const errors = validateReleaseMetadata({ ...metadata, objectKey: "../x.apk" });
    expect(errors.join(" ")).toMatch(/traversal/);
  });

  it("inspects and formats", async () => {
    await withArtifact(body, async (file) => {
      const actual = await inspectArtifact(file);
      expect(actual.byteSize).toBe(body.length);
      expect(actual.sha256).toBe(sha);
    });
    expect(formatBytes(body.length)).toMatch(/B$/);
  });
});
