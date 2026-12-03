import pkg from "../../../../package.json";

import { SettingsView } from "@/features/settings/settings-view";
import { formatBytes, isReleaseReady } from "@/server/android/release-metadata";
import { loadAndroidRelease } from "@/server/android/release";
import { env } from "@/lib/env";
import { getAuthUser } from "@/server/auth/session";
import { isFirebaseAdminConfigured } from "@/server/auth/firebase-admin";

export default async function SettingsPage() {
  const [user, release] = await Promise.all([
    getAuthUser(),
    loadAndroidRelease(),
  ]);

  return (
    <SettingsView
      user={
        user
          ? {
              displayName: user.displayName,
              email: user.email,
              uid: user.uid,
            }
          : null
      }
      authConfigured={isFirebaseAdminConfigured}
      appName={env.NEXT_PUBLIC_APP_NAME}
      version={pkg.version}
      androidRelease={
        release
          ? {
              version: release.version,
              versionCode: release.versionCode,
              sizeLabel: formatBytes(release.byteSize),
              sha256: release.sha256,
              ready: isReleaseReady(release),
            }
          : null
      }
    />
  );
}
