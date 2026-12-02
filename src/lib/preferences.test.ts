import { beforeEach, describe, expect, it } from "vitest";

import {
  DEFAULT_PREFERENCES,
  EDITOR_FONT_SIZE_MAX,
  EDITOR_FONT_SIZE_MIN,
  LEGACY_THEME_STORAGE_KEY,
  PREFERENCES_STORAGE_KEY,
  applyPreferencesToDocument,
  editorCssVariables,
  getPreferencesInitScript,
  normalizePreferences,
  readStoredPreferences,
  resolveTheme,
  writeStoredPreferences,
} from "@/lib/preferences";

describe("normalizePreferences", () => {
  it("returns defaults for non-object input", () => {
    expect(normalizePreferences(null)).toEqual(DEFAULT_PREFERENCES);
    expect(normalizePreferences("nope")).toEqual(DEFAULT_PREFERENCES);
    expect(normalizePreferences(undefined)).toEqual(DEFAULT_PREFERENCES);
  });

  it("keeps valid values and fills the rest", () => {
    const result = normalizePreferences({
      theme: "dark",
      accent: "cyan",
      editorFontSize: 19,
      editorWidth: "wide",
      lineHeight: "relaxed",
      reducedMotion: true,
      autoCheckWriting: false,
      writingLanguage: "de-DE",
      spellcheck: false,
    });

    expect(result).toEqual({
      theme: "dark",
      accent: "cyan",
      editorFontSize: 19,
      editorWidth: "wide",
      lineHeight: "relaxed",
      reducedMotion: true,
      autoCheckWriting: false,
      writingLanguage: "de-DE",
      spellcheck: false,
    });
  });

  it("drops unknown values and clamps font size", () => {
    expect(
      normalizePreferences({
        theme: "neon",
        accent: "lime",
        editorWidth: "huge",
      }),
    ).toMatchObject({
      theme: "system",
      accent: "violet",
      editorWidth: "comfortable",
    });

    expect(normalizePreferences({ editorFontSize: 99 }).editorFontSize).toBe(
      EDITOR_FONT_SIZE_MAX,
    );
    expect(normalizePreferences({ editorFontSize: 1 }).editorFontSize).toBe(
      EDITOR_FONT_SIZE_MIN,
    );
    expect(
      normalizePreferences({ editorFontSize: "18.4" }).editorFontSize,
    ).toBe(18);
    expect(
      normalizePreferences({ editorFontSize: Number.NaN }).editorFontSize,
    ).toBe(DEFAULT_PREFERENCES.editorFontSize);
  });
});

describe("editorCssVariables", () => {
  it("maps width and line height to CSS values", () => {
    const vars = editorCssVariables({
      ...DEFAULT_PREFERENCES,
      editorFontSize: 18,
      editorWidth: "full",
      lineHeight: "compact",
    });

    expect(vars).toEqual({
      "--editor-font-size": "18px",
      "--editor-line-height": "1.5",
      "--editor-max-width": "100%",
    });
  });
});

describe("resolveTheme", () => {
  it("resolves system against the media preference", () => {
    expect(resolveTheme("system", true)).toBe("dark");
    expect(resolveTheme("system", false)).toBe("light");
    expect(resolveTheme("light", true)).toBe("light");
    expect(resolveTheme("dark", false)).toBe("dark");
  });
});

describe("storage", () => {
  beforeEach(() => {
    window.localStorage.clear();
    document.documentElement.className = "";
    document.documentElement.removeAttribute("data-accent");
    document.documentElement.removeAttribute("data-motion");
    document.documentElement.removeAttribute("style");
  });

  it("round-trips preferences and mirrors the legacy theme key", () => {
    const prefs = {
      ...DEFAULT_PREFERENCES,
      theme: "dark" as const,
      accent: "rose" as const,
    };
    writeStoredPreferences(prefs);

    expect(
      JSON.parse(window.localStorage.getItem(PREFERENCES_STORAGE_KEY) ?? "{}"),
    ).toMatchObject({ theme: "dark", accent: "rose" });
    expect(window.localStorage.getItem(LEGACY_THEME_STORAGE_KEY)).toBe("dark");
    expect(readStoredPreferences()).toEqual(prefs);
  });

  it("migrates the legacy theme key when no preferences exist", () => {
    window.localStorage.setItem(LEGACY_THEME_STORAGE_KEY, "dark");
    expect(readStoredPreferences().theme).toBe("dark");
  });

  it("ignores malformed JSON", () => {
    window.localStorage.setItem(PREFERENCES_STORAGE_KEY, "{not-json");
    expect(readStoredPreferences()).toEqual(DEFAULT_PREFERENCES);
  });

  it("applies theme, accent, motion, and editor variables to the document", () => {
    applyPreferencesToDocument({
      ...DEFAULT_PREFERENCES,
      theme: "light",
      accent: "emerald",
      editorFontSize: 20,
      editorWidth: "wide",
      lineHeight: "relaxed",
      reducedMotion: true,
    });

    const root = document.documentElement;
    expect(root.classList.contains("dark")).toBe(false);
    expect(root.style.colorScheme).toBe("light");
    expect(root.dataset.accent).toBe("emerald");
    expect(root.dataset.motion).toBe("reduced");
    expect(root.style.getPropertyValue("--editor-font-size")).toBe("20px");
    expect(root.style.getPropertyValue("--editor-line-height")).toBe("1.9");
    expect(root.style.getPropertyValue("--editor-max-width")).toBe("64rem");
  });
});

describe("getPreferencesInitScript", () => {
  it("reads the current storage keys", () => {
    const script = getPreferencesInitScript();
    expect(script).toContain(PREFERENCES_STORAGE_KEY);
    expect(script).toContain(LEGACY_THEME_STORAGE_KEY);
    expect(script).toContain("editor-font-size");
    expect(script).toContain("dataset.accent");
  });
});
