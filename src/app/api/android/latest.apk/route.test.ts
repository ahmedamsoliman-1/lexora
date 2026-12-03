// @vitest-environment node
import { describe, expect, it } from "vitest";

import { GET, HEAD } from "@/app/api/android/latest.apk/route";

describe("anonymous Android download route", () => {
  it("returns 503 instead of an unchecked artifact", async () => {
    const response = await GET();
    expect(response.status).toBe(503);
    expect(response.headers.get("content-type") ?? "").toContain("application/json");
    expect(response.headers.get("location")).toBeNull();
    const body = (await response.json()) as { code?: string };
    expect(body.code).toBe("ANDROID_RELEASE_UNAVAILABLE");
  });

  it("returns an empty 503 for HEAD", async () => {
    const response = await HEAD();
    expect(response.status).toBe(503);
    expect(response.body).toBeNull();
    expect(response.headers.get("location")).toBeNull();
  });
});
