import pkg from "../../../../package.json";

import { SettingsView } from "@/features/settings/settings-view";
import { env } from "@/lib/env";
import { getAuthUser } from "@/server/auth/session";
import { isFirebaseAdminConfigured } from "@/server/auth/firebase-admin";

export default async function SettingsPage() {
  const user = await getAuthUser();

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
    />
  );
}
