import { describe, expect, it } from "vitest";

import {
  preferencesSchema,
  updatePreferencesSchema,
} from "@/schemas/preferences";
import { DEFAULT_PREFERENCES } from "@/lib/preferences";

describe("preferencesSchema", () => {
  it("accepts a complete valid payload", () => {
    const result = preferencesSchema.safeParse(DEFAULT_PREFERENCES);
    expect(result.success).toBe(true);
  });

  it("rejects an out-of-range font size", () => {
    const result = preferencesSchema.safeParse({
      ...DEFAULT_PREFERENCES,
      editorFontSize: 99,
    });
    expect(result.success).toBe(false);
  });

  it("rejects unknown theme and accent values", () => {
    expect(
      preferencesSchema.safeParse({
        ...DEFAULT_PREFERENCES,
        theme: "neon",
      }).success,
    ).toBe(false);
    expect(
      preferencesSchema.safeParse({
        ...DEFAULT_PREFERENCES,
        accent: "lime",
      }).success,
    ).toBe(false);
  });
});

describe("updatePreferencesSchema", () => {
  it("accepts a partial payload and strips unknown fields", () => {
    const result = updatePreferencesSchema.safeParse({
      theme: "dark",
      accent: "rose",
      unexpected: true,
    });
    expect(result.success).toBe(true);
    if (result.success) {
      expect(result.data).toEqual({ theme: "dark", accent: "rose" });
    }
  });

  it("rejects an empty writing language", () => {
    expect(
      updatePreferencesSchema.safeParse({ writingLanguage: "" }).success,
    ).toBe(false);
  });
});
