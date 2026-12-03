import { describe, expect, it } from "vitest";

import { errorResponse } from "@/server/api";
import { AppError } from "@/server/errors";

describe("BFF error mapping", () => {
  it("maps malformed or expired Firebase ID tokens to 401", async () => {
    for (const code of [
      "auth/invalid-id-token",
      "auth/argument-error",
      "auth/id-token-expired",
      "auth/session-cookie-revoked",
    ]) {
      for (const shape of [{ errorInfo: { code } }, { code }]) {
        const response = errorResponse(shape);
        expect(response.status, code).toBe(401);
        const body = (await response.json()) as { code?: string };
        expect(body.code).toBe("UNAUTHORIZED");
      }
    }
  });

  it("keeps normalized app errors intact", async () => {
    const response = errorResponse(new AppError("NOT_FOUND", "Prompt not found."));
    expect(response.status).toBe(404);
    const body = (await response.json()) as { code?: string; message?: string };
    expect(body.code).toBe("NOT_FOUND");
    expect(body.message).toBe("Prompt not found.");
  });

  it("collapses unknown failures to a generic 500", async () => {
    const response = errorResponse(new Error("provider internals"));
    expect(response.status).toBe(500);
    const body = (await response.json()) as { code?: string; message?: string };
    expect(body.code).toBe("INTERNAL_ERROR");
    expect(body.message).not.toContain("provider internals");
  });
});
