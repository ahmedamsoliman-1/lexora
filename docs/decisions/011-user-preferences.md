# ADR 011 — User Preferences & Personalization

**Status:** Accepted
**Date:** Post-Phase 11

## Context

Phase 11 (Polish) and the Settings section of the master plan (§66) call for a
real preferences system. The settings page previously had a placeholder that
said theme, editor width, and font size preferences would arrive later. Theme
already existed as a standalone localStorage toggle, but there was no way to
change accent color, editor typography, motion, writing language, or automatic
checking — and nothing was synced to the user profile.

## Decision

Introduce a single preference model and store that owns all personalization.

### Model (`src/lib/preferences.ts`)

```ts
interface Preferences {
  theme: "system" | "light" | "dark";
  accent: "violet" | "cyan" | "emerald" | "amber" | "rose";
  editorFontSize: number; // 14–24
  editorWidth: "comfortable" | "wide" | "full";
  lineHeight: "compact" | "normal" | "relaxed";
  reducedMotion: boolean;
  autoCheckWriting: boolean;
  writingLanguage: string;
  spellcheck: boolean;
}
```

The module also owns:

- `normalizePreferences()` — defensive coercion for localStorage, API payloads,
  and stale records.
- `readStoredPreferences()` / `writeStoredPreferences()` — localStorage access
  with a migration from the legacy `lexora-theme` key.
- `applyPreferencesToDocument()` — writes `.dark`, `data-accent`,
  `data-motion`, and the editor CSS variables (`--editor-font-size`,
  `--editor-line-height`, `--editor-max-width`) onto `<html>`.
- `getPreferencesInitScript()` — an inline script for `<head>` that applies
  preferences before first paint (no flash of the wrong theme).

### Provider (`src/components/preferences/preferences-provider.tsx`)

- Uses `useSyncExternalStore` with a module-level snapshot cache, so
  localStorage reads are stable and hydration-safe.
- Persists locally on every change for instant feedback and offline use.
- Mirrors changes to `PATCH /api/preferences` on a 500 ms debounce.
- On a fresh device (no local preferences), seeds from
  `GET /api/preferences`; local values always win so offline edits are never
  overwritten.
- Exposes `usePreferences()` and a backwards-compatible `useTheme()`.

### Server

- `GET/PATCH /api/preferences` validate with Zod
  (`src/schemas/preferences.ts`), resolve the Firebase UID, and delegate to
  `src/server/services/preferences-service.ts` and the user repository.
- `UserPreferences` in the domain layer is now an alias of the shared
  `Preferences` type, so client and server cannot drift.
- `/api/export` returns a JSON snapshot of projects, prompts, and blocks for
  data ownership.

### UI

- `src/features/settings/settings-view.tsx` implements Account, Appearance,
  Editor, Writing, Data, and About, with a live typography preview and
  keyboard-shortcut reference.
- The prompt and block editors read font size, line height, editor width,
  spellcheck, writing language, and automatic checking from preferences.
- Accent palettes live in `globals.css` as `[data-accent="…"]` overrides of the
  semantic tokens, including dark-mode variants.

### Command palette

`src/components/command/command-palette.tsx` adds a ⌘K quick switcher for
navigation, projects, recent prompts, and actions (new prompt, new project,
cycle theme). It is mounted in the workspace shell and can be opened from the
sidebar, mobile top bar, dashboard, or keyboard.

## Rationale

- One model prevents the settings page, editors, and server profile from
  disagreeing.
- localStorage-first keeps startup instant and the app usable offline; server
  sync is best effort and never blocks typing.
- CSS variables mean live preference changes never remount TipTap.
- Accent palettes reuse the existing semantic token system, so components stay
  token-driven and no hard-coded brand colors leak into feature code.

## Consequences

- New preferences must be added to the model, the Zod schema, and (when they
  affect layout) the bootstrap script and `applyPreferencesToDocument`.
- The legacy `lexora-theme` key is still written for compatibility and read as
  a migration path.
- The settings page is now a client view; the route remains a server component
  for the authenticated user and app metadata.
- Export is JSON only for now; Markdown export remains planned.
