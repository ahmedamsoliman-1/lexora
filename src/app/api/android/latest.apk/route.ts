import { Readable } from "node:stream";

import { buildReleaseHeaders } from "@/server/android/release-metadata";
import { resolveAndroidRelease } from "@/server/android/release";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

/**
 * Anonymous, fixed-object APK download.
 *
 * - No object-key input, no storage listing, no signed-URL redirect.
 * - 503 until release metadata contains a reviewed byteSize + SHA-256 and the
 *   artifact exists in the configured private bucket.
 * - Streams (not buffers) so Vercel's 4.5 MB response cap does not apply.
 */
async function unavailable(reason: string, body: boolean): Promise<Response> {
  return new Response(
    body
      ? JSON.stringify({
          code: "ANDROID_RELEASE_UNAVAILABLE",
          message: reason,
        })
      : null,
    {
      status: 503,
      headers: {
        "Content-Type": "application/json",
        "Cache-Control": "no-store",
      },
    },
  );
}

export async function HEAD(): Promise<Response> {
  const resolved = await resolveAndroidRelease();
  if (!resolved.ok) return unavailable(resolved.reason, false);
  return new Response(null, {
    status: 200,
    headers: buildReleaseHeaders(resolved.value.release),
  });
}

export async function GET(): Promise<Response> {
  const resolved = await resolveAndroidRelease();
  if (!resolved.ok) return unavailable(resolved.reason, true);

  const { release, file } = resolved.value;
  try {
    const stream = file.createReadStream();
    const body = Readable.toWeb(stream) as unknown as ReadableStream;
    return new Response(body, {
      status: 200,
      headers: buildReleaseHeaders(release),
    });
  } catch {
    return unavailable("Could not open the verified Android artifact.", true);
  }
}
