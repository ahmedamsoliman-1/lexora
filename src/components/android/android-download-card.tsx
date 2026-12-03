import { Download } from "lucide-react";

import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import {
  formatBytes,
  isReleaseReady,
} from "@/server/android/release-metadata";
import { loadAndroidRelease } from "@/server/android/release";

/**
 * Public download card for the login/register shell.
 *
 * The link is anonymous and fixed to `/api/android/latest.apk`. The route
 * itself refuses to serve until the release metadata is verified.
 */
export async function AndroidDownloadCard() {
  const release = await loadAndroidRelease();
  const ready = isReleaseReady(release);

  return (
    <Card className="mt-6">
      <CardHeader className="pb-3">
        <CardTitle className="flex items-center gap-2 text-base">
          <Download className="text-primary h-4 w-4" />
          Download for Android
        </CardTitle>
        <CardDescription>
          No account needed. Sideload the signed APK.
        </CardDescription>
      </CardHeader>
      <CardContent className="space-y-3">
        {release ? (
          <div className="text-muted-foreground flex items-center justify-between text-xs">
            <span>Version {release.version}</span>
            <span>{ready ? formatBytes(release.byteSize) : "Verification pending"}</span>
          </div>
        ) : null}

        {ready && release ? (
          <>
            <Button asChild className="w-full">
              <a href="/api/android/latest.apk">Download APK</a>
            </Button>
            <p className="text-muted-foreground font-mono text-[10px] break-all">
              SHA-256 {release.sha256.toLowerCase()}
            </p>
          </>
        ) : (
          <p className="text-muted-foreground text-xs">
            The Android build is being signed and verified. The download route
            returns 503 until the reviewed artifact is published.
          </p>
        )}
      </CardContent>
    </Card>
  );
}
