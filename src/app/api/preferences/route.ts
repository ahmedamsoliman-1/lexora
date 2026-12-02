import type { NextRequest } from "next/server";

import { updatePreferencesSchema } from "@/schemas/preferences";
import { errorResponse, json } from "@/server/api";
import {
  getPreferences,
  savePreferences,
} from "@/server/services/preferences-service";

/**
 *   GET   /api/preferences   → the authenticated user's preferences
 *   PATCH /api/preferences   → merge a partial preferences payload
 */

export async function GET() {
  try {
    const preferences = await getPreferences();
    return json({ preferences });
  } catch (error) {
    return errorResponse(error);
  }
}

export async function PATCH(request: NextRequest) {
  try {
    const body = (await request.json()) as unknown;
    const parsed = updatePreferencesSchema.safeParse(body);
    if (!parsed.success) {
      return json(
        {
          code: "VALIDATION_ERROR" as const,
          message: "Invalid preferences.",
          details: parsed.error.flatten(),
        },
        { status: 422 },
      );
    }

    const preferences = await savePreferences(parsed.data);
    return json({ preferences });
  } catch (error) {
    return errorResponse(error);
  }
}
