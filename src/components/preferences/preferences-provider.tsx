"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
  useSyncExternalStore,
  type ReactNode,
} from "react";

import { useAuth } from "@/features/auth/auth-provider";
import {
  DEFAULT_PREFERENCES,
  LEGACY_THEME_STORAGE_KEY,
  PREFERENCES_CHANGE_EVENT,
  PREFERENCES_STORAGE_KEY,
  applyPreferencesToDocument,
  normalizePreferences,
  prefersDarkMode,
  readStoredPreferences,
  resolveTheme,
  writeStoredPreferences,
  type Preferences,
  type ResolvedTheme,
  type Theme,
} from "@/lib/preferences";

type SyncStatus = "idle" | "syncing" | "synced" | "offline";

interface PreferencesContextValue {
  preferences: Preferences;
  resolvedTheme: ResolvedTheme;
  /** Best-effort server sync state, shown in Settings. */
  syncStatus: SyncStatus;
  updatePreferences: (patch: Partial<Preferences>) => void;
  setPreference: <K extends keyof Preferences>(
    key: K,
    value: Preferences[K],
  ) => void;
  resetPreferences: () => void;
  setTheme: (theme: Theme) => void;
  cycleTheme: () => void;
}

const PreferencesContext = createContext<PreferencesContextValue | null>(null);

/**
 * Module-level snapshot cache. `useSyncExternalStore` requires `getSnapshot`
 * to return the same reference until the underlying store changes; parsing
 * localStorage on every call would loop forever.
 */
let snapshotCache: { raw: string | null; value: Preferences } | null = null;

function getClientSnapshot(): Preferences {
  if (typeof window === "undefined") return DEFAULT_PREFERENCES;
  let raw: string | null = null;
  try {
    raw = window.localStorage.getItem(PREFERENCES_STORAGE_KEY);
  } catch {
    return readStoredPreferences();
  }
  if (snapshotCache && snapshotCache.raw === raw) {
    return snapshotCache.value;
  }
  const value = readStoredPreferences();
  snapshotCache = { raw, value };
  return value;
}

function getServerSnapshot(): Preferences {
  return DEFAULT_PREFERENCES;
}

function subscribeToPreferences(onStoreChange: () => void) {
  window.addEventListener(PREFERENCES_CHANGE_EVENT, onStoreChange);
  window.addEventListener("storage", onStoreChange);
  return () => {
    window.removeEventListener(PREFERENCES_CHANGE_EVENT, onStoreChange);
    window.removeEventListener("storage", onStoreChange);
  };
}

function subscribeToSystemTheme(onStoreChange: () => void) {
  const mediaQuery = window.matchMedia("(prefers-color-scheme: dark)");
  mediaQuery.addEventListener("change", onStoreChange);
  return () => mediaQuery.removeEventListener("change", onStoreChange);
}

function getSystemSnapshot(): boolean {
  return prefersDarkMode();
}

function getServerSystemSnapshot(): boolean {
  return false;
}

/**
 * Preferences provider — single source of truth for theme, accent, editor
 * typography, motion, and writing behaviour.
 *
 * - Reads localStorage through `useSyncExternalStore` (no setState in effects,
 *   no hydration mismatch).
 * - Mirrors changes to `<html>` as classes, data attributes, and CSS variables.
 * - Mirrors changes to `/api/preferences` on a debounce, best effort.
 */
export function PreferencesProvider({ children }: { children: ReactNode }) {
  const preferences = useSyncExternalStore(
    subscribeToPreferences,
    getClientSnapshot,
    getServerSnapshot,
  );
  const systemDark = useSyncExternalStore(
    subscribeToSystemTheme,
    getSystemSnapshot,
    getServerSystemSnapshot,
  );
  const [syncStatus, setSyncStatus] = useState<SyncStatus>("idle");
  const syncTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const { user, loading: authLoading } = useAuth();

  const resolvedTheme = resolveTheme(preferences.theme, systemDark);

  // Apply to the document whenever the effective values change. The inline
  // script covers the first paint; this keeps the DOM in sync afterwards.
  useEffect(() => {
    applyPreferencesToDocument(preferences);
  }, [preferences, systemDark]);

  // Seed preferences from the user profile on a fresh device (localStorage
  // empty). Runs after sign-in as well, because the provider lives under the
  // auth provider. Local values always win so offline edits are never
  // overwritten.
  useEffect(() => {
    if (authLoading || !user) return;

    try {
      if (
        window.localStorage.getItem(PREFERENCES_STORAGE_KEY) ||
        window.localStorage.getItem(LEGACY_THEME_STORAGE_KEY)
      ) {
        return;
      }
    } catch {
      return;
    }

    const controller = new AbortController();
    void fetch("/api/preferences", { signal: controller.signal })
      .then((res) => (res.ok ? res.json() : null))
      .then((data: { preferences?: unknown } | null) => {
        if (!data?.preferences) return;
        const next = normalizePreferences(data.preferences);
        writeStoredPreferences(next);
        snapshotCache = null;
        window.dispatchEvent(new Event(PREFERENCES_CHANGE_EVENT));
      })
      .catch(() => {
        // Offline or auth not configured — local defaults are fine.
      });

    return () => controller.abort();
  }, [user, authLoading]);

  const persistToServer = useCallback((next: Preferences) => {
    if (syncTimerRef.current) clearTimeout(syncTimerRef.current);
    syncTimerRef.current = setTimeout(() => {
      setSyncStatus("syncing");
      void fetch("/api/preferences", {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(next),
      })
        .then((res) => {
          setSyncStatus(res.ok ? "synced" : "offline");
        })
        .catch(() => setSyncStatus("offline"));
    }, 500);
  }, []);

  const updatePreferences = useCallback(
    (patch: Partial<Preferences>) => {
      const current = getClientSnapshot();
      const next = normalizePreferences({ ...current, ...patch });
      writeStoredPreferences(next);
      snapshotCache = null;
      window.dispatchEvent(new Event(PREFERENCES_CHANGE_EVENT));
      persistToServer(next);
    },
    [persistToServer],
  );

  const setPreference = useCallback(
    <K extends keyof Preferences>(key: K, value: Preferences[K]) => {
      updatePreferences({ [key]: value } as Partial<Preferences>);
    },
    [updatePreferences],
  );

  const resetPreferences = useCallback(() => {
    writeStoredPreferences(DEFAULT_PREFERENCES);
    snapshotCache = null;
    window.dispatchEvent(new Event(PREFERENCES_CHANGE_EVENT));
    persistToServer(DEFAULT_PREFERENCES);
  }, [persistToServer]);

  const setTheme = useCallback(
    (theme: Theme) => updatePreferences({ theme }),
    [updatePreferences],
  );

  const cycleTheme = useCallback(() => {
    const current = getClientSnapshot().theme;
    const next: Theme =
      current === "light" ? "dark" : current === "dark" ? "system" : "light";
    updatePreferences({ theme: next });
  }, [updatePreferences]);

  useEffect(() => {
    return () => {
      if (syncTimerRef.current) clearTimeout(syncTimerRef.current);
    };
  }, []);

  const value = useMemo<PreferencesContextValue>(
    () => ({
      preferences,
      resolvedTheme,
      syncStatus,
      updatePreferences,
      setPreference,
      resetPreferences,
      setTheme,
      cycleTheme,
    }),
    [
      preferences,
      resolvedTheme,
      syncStatus,
      updatePreferences,
      setPreference,
      resetPreferences,
      setTheme,
      cycleTheme,
    ],
  );

  return (
    <PreferencesContext.Provider value={value}>
      {children}
    </PreferencesContext.Provider>
  );
}

export function usePreferences(): PreferencesContextValue {
  const context = useContext(PreferencesContext);
  if (!context) {
    throw new Error(
      "usePreferences must be used within <PreferencesProvider>.",
    );
  }
  return context;
}

/** Backwards-compatible theme hook for existing components. */
export function useTheme(): {
  theme: Theme;
  resolvedTheme: ResolvedTheme;
  setTheme: (theme: Theme) => void;
  toggleTheme: () => void;
} {
  const { preferences, resolvedTheme, setTheme, cycleTheme } = usePreferences();
  return {
    theme: preferences.theme,
    resolvedTheme,
    setTheme,
    toggleTheme: cycleTheme,
  };
}
