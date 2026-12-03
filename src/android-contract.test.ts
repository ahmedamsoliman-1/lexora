import { readFileSync } from "node:fs";
import path from "node:path";

import { describe, expect, it } from "vitest";

import { preferencesSchema } from "@/schemas/preferences";
import { createBlockSchema } from "@/schemas/block";
import { createProjectSchema } from "@/schemas/project";
import { createPromptSchema } from "@/schemas/prompt";

interface ContractEndpoint {
  method: string;
  path: string;
  auth: boolean;
}

interface Contract {
  version: number;
  auth: string;
  endpoints: ContractEndpoint[];
  fixtures: Record<string, unknown>;
}

const contract = JSON.parse(
  readFileSync(path.join(process.cwd(), "contracts/android-api.json"), "utf8"),
) as Contract;

function routeFileFor(apiPath: string): string {
  const relative = apiPath
    .replace(/^\/api\//, "")
    .replace(/:([a-zA-Z]+)/g, "[$1]");
  return path.join(process.cwd(), "src/app/api", relative, "route.ts");
}

describe("shared web/native contract", () => {
  it("declares the cookie auth contract", () => {
    expect(contract.version).toBe(1);
    expect(contract.auth).toBe("cookie:lexora-session");
  });

  it("maps every endpoint to an existing route handler with that verb", () => {
    for (const endpoint of contract.endpoints) {
      const file = routeFileFor(endpoint.path);
      const source = readFileSync(file, "utf8");
      const pattern = new RegExp(
        `export\\s+(async\\s+)?function\\s+${endpoint.method}\\b`,
      );
      expect(pattern.test(source), `${endpoint.method} ${endpoint.path} in ${file}`).toBe(
        true,
      );
    }
  });

  it("keeps the APK download anonymous and fixed-object", () => {
    const download = contract.endpoints.filter(
      (endpoint) => endpoint.path === "/api/android/latest.apk",
    );
    expect(download.map((endpoint) => endpoint.method).sort()).toEqual([
      "GET",
      "HEAD",
    ]);
    expect(download.every((endpoint) => endpoint.auth === false)).toBe(true);
  });

  it("validates the shared fixtures against the web schemas", () => {
    const fixtures = contract.fixtures;
    expect(createProjectSchema.safeParse(fixtures.project).success).toBe(true);
    expect(createPromptSchema.safeParse(fixtures.prompt).success).toBe(true);
    expect(createBlockSchema.safeParse(fixtures.block).success).toBe(true);
    expect(preferencesSchema.safeParse(fixtures.preferences).success).toBe(true);

    const session = fixtures.session as {
      authenticated: boolean;
      user?: { uid?: string };
    };
    expect(session.authenticated).toBe(true);
    expect(typeof session.user?.uid).toBe("string");

    const resolved = fixtures.resolvedPrompt as {
      content?: string;
      detectedVariables?: unknown[];
    };
    expect(typeof resolved.content).toBe("string");
    expect(Array.isArray(resolved.detectedVariables)).toBe(true);

    const writing = fixtures.writingCheck as { issues?: unknown[] };
    expect(Array.isArray(writing.issues)).toBe(true);
  });
});
