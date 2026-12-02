/**
 * User preference model, normalization, persistence helpers, and DOM
 * application.
 *
 * Preferences are stored locally (instant, offline-friendly) and mirrored to
 * the user profile through `/api/preferences` on a best-effort basis. The
 * inline bootstrap script in the root layout reads the same localStorage key
 * so the first paint already matches the saved preferences.
 *
 * @see docs/decisions/011-user-preferences.md
 */

export const PREFERENCES_STORAGE_KEY = "lexora-preferences";
export const LEGACY_THEME_STORAGE_KEY = "lexora-theme";
export const PREFERENCES_CHANGE_EVENT = "lexora-preferences-change";

export const THEMES = ["system", "light", "dark"] as const;
export type Theme = (typeof THEMES)[number];

export const RESOLVED_THEMES = ["light", "dark"] as const;
export type ResolvedTheme = (typeof RESOLVED_THEMES)[number];

export const ACCENTS = ["violet", "cyan", "emerald", "amber", "rose"] as const;
export type Accent = (typeof ACCENTS)[number];

export const EDITOR_WIDTHS = ["comfortable", "wide", "full"] as const;
export type EditorWidth = (typeof EDITOR_WIDTHS)[number];

export const LINE_HEIGHTS = ["compact", "normal", "relaxed"] as const;
export type LineHeight = (typeof LINE_HEIGHTS)[number];

export interface Preferences {
  theme: Theme;
  accent: Accent;
  editorFontSize: number;
  editorWidth: EditorWidth;
  lineHeight: LineHeight;
  reducedMotion: boolean;
  autoCheckWriting: boolean;
  writingLanguage: string;
  spellcheck: boolean;
}

export const EDITOR_FONT_SIZE_MIN = 14;
export const EDITOR_FONT_SIZE_MAX = 24;

export const DEFAULT_PREFERENCES: Preferences = {
  theme: "system",
  accent: "violet",
  editorFontSize: 16,
  editorWidth: "comfortable",
  lineHeight: "normal",
  reducedMotion: false,
  autoCheckWriting: true,
  writingLanguage: "en-US",
  spellcheck: true,
};

export const THEME_OPTIONS: ReadonlyArray<{
  value: Theme;
  label: string;
  description: string;
}> = [
  { value: "system", label: "System", description: "Follow your device" },
  { value: "light", label: "Light", description: "Bright and airy" },
  { value: "dark", label: "Dark", description: "Easy on the eyes" },
];

export const ACCENT_OPTIONS: ReadonlyArray<{
  value: Accent;
  label: string;
  swatch: string;
}> = [
  { value: "violet", label: "Violet", swatch: "#7c5cff" },
  { value: "cyan", label: "Cyan", swatch: "#0e8fa8" },
  { value: "emerald", label: "Emerald", swatch: "#12a06b" },
  { value: "amber", label: "Amber", swatch: "#e08a08" },
  { value: "rose", label: "Rose", swatch: "#e0446f" },
];

export const EDITOR_WIDTH_OPTIONS: ReadonlyArray<{
  value: EditorWidth;
  label: string;
  description: string;
}> = [
  { value: "comfortable", label: "Comfortable", description: "Focused column" },
  { value: "wide", label: "Wide", description: "More room" },
  { value: "full", label: "Full", description: "Use all space" },
];

export const LINE_HEIGHT_OPTIONS: ReadonlyArray<{
  value: LineHeight;
  label: string;
}> = [
  { value: "compact", label: "Compact" },
  { value: "normal", label: "Normal" },
  { value: "relaxed", label: "Relaxed" },
];

export const WRITING_LANGUAGES: ReadonlyArray<{
  value: string;
  label: string;
}> = [
  { value: "en-US", label: "English (US)" },
  { value: "en-GB", label: "English (UK)" },
  { value: "de-DE", label: "German" },
  { value: "es-ES", label: "Spanish" },
  { value: "fr-FR", label: "French" },
  { value: "it-IT", label: "Italian" },
  { value: "nl-NL", label: "Dutch" },
  { value: "pl-PL", label: "Polish" },
  { value: "pt-BR", label: "Portuguese (Brazil)" },
];

const LINE_HEIGHT_VALUES: Record<LineHeight, string> = {
  compact: "1.5",
  normal: "1.7",
  relaxed: "1.9",
};

const EDITOR_WIDTH_VALUES: Record<EditorWidth, string> = {
  comfortable: "48rem",
  wide: "64rem",
  full: "100%",
};

export interface EditorCssVariables {
  "--editor-font-size": string;
  "--editor-line-height": string;
  "--editor-max-width": string;
}

export function editorCssVariables(prefs: Preferences): EditorCssVariables {
  return {
    "--editor-font-size": `${prefs.editorFontSize}px`,
    "--editor-line-height": LINE_HEIGHT_VALUES[prefs.lineHeight],
    "--editor-max-width": EDITOR_WIDTH_VALUES[prefs.editorWidth],
  };
}

function isOneOf<T extends string>(
  values: readonly T[],
  value: unknown,
): value is T {
  return (
    typeof value === "string" && (values as readonly string[]).includes(value)
  );
}

function clampFontSize(value: unknown, fallback: number): number {
  const numeric =
    typeof value === "number"
      ? value
      : typeof value === "string" && value.trim() !== ""
        ? Number(value)
        : Number.NaN;
  if (!Number.isFinite(numeric)) return fallback;
  return Math.min(
    EDITOR_FONT_SIZE_MAX,
    Math.max(EDITOR_FONT_SIZE_MIN, Math.round(numeric)),
  );
}

/**
 * Coerce an arbitrary value (localStorage JSON, API payload, stale data) into
 * a complete, valid `Preferences` object. Unknown or invalid fields fall back
 * to their defaults so a partial record never breaks the UI.
 */
export function normalizePreferences(value: unknown): Preferences {
  if (typeof value !== "object" || value === null) {
    return { ...DEFAULT_PREFERENCES };
  }
  const raw = value as Record<string, unknown>;

  return {
    theme: isOneOf(THEMES, raw.theme) ? raw.theme : DEFAULT_PREFERENCES.theme,
    accent: isOneOf(ACCENTS, raw.accent)
      ? raw.accent
      : DEFAULT_PREFERENCES.accent,
    editorFontSize: clampFontSize(
      raw.editorFontSize,
      DEFAULT_PREFERENCES.editorFontSize,
    ),
    editorWidth: isOneOf(EDITOR_WIDTHS, raw.editorWidth)
      ? raw.editorWidth
      : DEFAULT_PREFERENCES.editorWidth,
    lineHeight: isOneOf(LINE_HEIGHTS, raw.lineHeight)
      ? raw.lineHeight
      : DEFAULT_PREFERENCES.lineHeight,
    reducedMotion:
      typeof raw.reducedMotion === "boolean"
        ? raw.reducedMotion
        : DEFAULT_PREFERENCES.reducedMotion,
    autoCheckWriting:
      typeof raw.autoCheckWriting === "boolean"
        ? raw.autoCheckWriting
        : DEFAULT_PREFERENCES.autoCheckWriting,
    writingLanguage:
      typeof raw.writingLanguage === "string" &&
      raw.writingLanguage.trim().length > 0
        ? raw.writingLanguage
        : DEFAULT_PREFERENCES.writingLanguage,
    spellcheck:
      typeof raw.spellcheck === "boolean"
        ? raw.spellcheck
        : DEFAULT_PREFERENCES.spellcheck,
  };
}

export function resolveTheme(
  theme: Theme,
  prefersDark: boolean,
): ResolvedTheme {
  if (theme === "system") return prefersDark ? "dark" : "light";
  return theme;
}

export function prefersDarkMode(): boolean {
  if (typeof window === "undefined" || !window.matchMedia) return false;
  return window.matchMedia("(prefers-color-scheme: dark)").matches;
}

/** Read preferences from localStorage, falling back to the legacy theme key. */
export function readStoredPreferences(): Preferences {
  if (typeof window === "undefined") return { ...DEFAULT_PREFERENCES };

  try {
    const raw = window.localStorage.getItem(PREFERENCES_STORAGE_KEY);
    if (raw) {
      return normalizePreferences(JSON.parse(raw) as unknown);
    }

    const legacyTheme = window.localStorage.getItem(LEGACY_THEME_STORAGE_KEY);
    if (legacyTheme) {
      return normalizePreferences({ theme: legacyTheme });
    }
  } catch {
    // localStorage can be unavailable (private browsing, quota, malformed JSON).
  }

  return { ...DEFAULT_PREFERENCES };
}

export function writeStoredPreferences(prefs: Preferences): void {
  if (typeof window === "undefined") return;
  try {
    window.localStorage.setItem(PREFERENCES_STORAGE_KEY, JSON.stringify(prefs));
    // Keep the legacy key in sync for older tabs and the auth shell.
    window.localStorage.setItem(LEGACY_THEME_STORAGE_KEY, prefs.theme);
  } catch {
    // Ignore storage failures — preferences remain in memory for this session.
  }
}

/**
 * Apply preferences to <html>. This is a pure DOM side effect: it never
 * triggers React state updates.
 */
export function applyPreferencesToDocument(prefs: Preferences): void {
  if (typeof document === "undefined") return;

  const root = document.documentElement;
  const resolved = resolveTheme(prefs.theme, prefersDarkMode());

  root.classList.toggle("dark", resolved === "dark");
  root.style.colorScheme = resolved;
  root.dataset.accent = prefs.accent;
  root.dataset.motion = prefs.reducedMotion ? "reduced" : "full";

  const vars = editorCssVariables(prefs);
  for (const [name, value] of Object.entries(vars)) {
    root.style.setProperty(name, value);
  }
}

/** Inline script for <head> that prevents a flash of the wrong preferences. */
export function getPreferencesInitScript(): string {
  return `(function(){try{
  var d=document.documentElement;
  var p=null;
  try{var raw=localStorage.getItem('${PREFERENCES_STORAGE_KEY}');if(raw){p=JSON.parse(raw);}}catch(e){}
  var t=(p&&p.theme)||localStorage.getItem('${LEGACY_THEME_STORAGE_KEY}')||'system';
  var sys=window.matchMedia('(prefers-color-scheme: dark)').matches;
  var dark=t==='dark'||(t==='system'&&sys);
  if(dark){d.classList.add('dark');d.style.colorScheme='dark';}else{d.classList.remove('dark');d.style.colorScheme='light';}
  if(p){
    d.dataset.accent=p.accent||'violet';
    d.dataset.motion=p.reducedMotion?'reduced':'full';
    var sizes={compact:'1.5',normal:'1.7',relaxed:'1.9'};
    var widths={comfortable:'48rem',wide:'64rem',full:'100%'};
    var fs=Number(p.editorFontSize);
    if(!isFinite(fs)||fs<${EDITOR_FONT_SIZE_MIN}||fs>${EDITOR_FONT_SIZE_MAX})fs=${DEFAULT_PREFERENCES.editorFontSize};
    d.style.setProperty('--editor-font-size',fs+'px');
    d.style.setProperty('--editor-line-height',sizes[p.lineHeight]||'1.7');
    d.style.setProperty('--editor-max-width',widths[p.editorWidth]||'48rem');
  }
}catch(e){}})();`;
}
