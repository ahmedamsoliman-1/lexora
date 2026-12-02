import { errorResponse, json } from "@/server/api";
import { requireAuthUser } from "@/server/auth/session";
import { listBlocks } from "@/server/repositories/block-repository";
import { listProjects } from "@/server/repositories/project-repository";
import { listPrompts } from "@/server/repositories/prompt-repository";

/**
 * GET /api/export → a complete JSON snapshot of the user's workspace.
 *
 * Excludes credentials and internal identifiers; includes projects, prompts,
 * and reusable blocks so the user is never locked in.
 */
export async function GET() {
  try {
    const user = await requireAuthUser();
    const [projects, prompts, blocks] = await Promise.all([
      listProjects(user.uid, { includeArchived: true, limit: 1000 }),
      listPrompts(user.uid, { limit: 1000, archived: true }),
      listBlocks(user.uid, { limit: 1000 }),
    ]);

    const date = new Date().toISOString().slice(0, 10);
    return json(
      {
        meta: {
          app: "Lexora",
          version: 1,
          exportedAt: new Date().toISOString(),
        },
        projects,
        prompts,
        blocks,
      },
      {
        headers: {
          "Content-Disposition": `attachment; filename="lexora-export-${date}.json"`,
          "Cache-Control": "no-store",
        },
      },
    );
  } catch (error) {
    return errorResponse(error);
  }
}
