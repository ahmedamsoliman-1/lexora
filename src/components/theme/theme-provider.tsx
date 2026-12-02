"use client";

/**
 * Backwards-compatible theme exports.
 *
 * The theme now lives inside the preferences store. New code should import
 * from `@/components/preferences/preferences-provider` directly.
 */
export {
  PreferencesProvider as ThemeProvider,
  usePreferences,
  useTheme,
} from "@/components/preferences/preferences-provider";

export type { ResolvedTheme, Theme } from "@/lib/preferences";
