import {
  DEFAULT_PREFERENCES,
  normalizePreferences,
  type Preferences,
} from "@/lib/preferences";
import {
  bootstrapUser,
  getUserProfile,
  updatePreferences as updatePreferencesRecord,
} from "@/server/repositories/user-repository";
import { requireAuthUser } from "@/server/auth/session";
import type { UpdatePreferencesInput } from "@/schemas/preferences";

/**
 * Resolve the authenticated user's preferences. Falls back to the client
 * defaults when the profile has not been bootstrapped yet.
 */
export async function getPreferences(): Promise<Preferences> {
  const user = await requireAuthUser();
  const profile = await getUserProfile(user.uid).catch(() => null);
  return normalizePreferences(profile?.preferences ?? DEFAULT_PREFERENCES);
}

/**
 * Merge a partial preferences payload into the user's profile.
 * Profiles are bootstrapped on demand so a first-save always succeeds.
 */
export async function savePreferences(
  input: UpdatePreferencesInput,
): Promise<Preferences> {
  const user = await requireAuthUser();
  let profile = await getUserProfile(user.uid).catch(() => null);

  if (!profile) {
    profile = await bootstrapUser(user);
  }

  const next = normalizePreferences({ ...profile.preferences, ...input });
  await updatePreferencesRecord(user.uid, next);
  return next;
}
