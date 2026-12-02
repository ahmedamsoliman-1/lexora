import Link from "next/link";
import { FileText, Layers, Star } from "lucide-react";

import { EmptyState } from "@/components/common/empty-state";
import { Button } from "@/components/ui/button";
import { getAuthUser } from "@/server/auth/session";
import { listBlocks } from "@/server/repositories/block-repository";
import { listPrompts } from "@/server/repositories/prompt-repository";

export default async function FavoritesPage() {
  const user = await getAuthUser();

  const [prompts, blocks] = user
    ? await Promise.all([
        listPrompts(user.uid, { favorite: true, limit: 200 }).catch(() => []),
        listBlocks(user.uid, { favorite: true, limit: 200 }).catch(() => []),
      ])
    : [[], []];

  const total = prompts.length + blocks.length;

  return (
    <div className="page-enter space-y-6">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-warning mb-2 inline-flex items-center gap-1.5 text-xs font-medium tracking-wide uppercase">
            <Star className="h-3.5 w-3.5 fill-current" />
            Quick access
          </p>
          <h1 className="text-3xl font-semibold tracking-tight">Favorites</h1>
          <p className="text-muted-foreground mt-2 text-sm">
            {total > 0
              ? `${total} favorite${total === 1 ? "" : "s"} across prompts and blocks.`
              : "Star prompts and blocks to pin them here for fast access."}
          </p>
        </div>
      </header>

      {total === 0 ? (
        <EmptyState
          icon={Star}
          title="No favorites yet"
          description="Open a prompt or block and click the star to keep it close."
          action={
            <Button asChild variant="outline" size="sm">
              <Link href="/prompts">Browse prompts</Link>
            </Button>
          }
        />
      ) : (
        <div className="grid gap-6 lg:grid-cols-2">
          <section className="glass-panel rounded-2xl p-5">
            <div className="mb-4 flex items-center gap-2">
              <span className="bg-primary/10 text-primary flex h-8 w-8 items-center justify-center rounded-lg">
                <FileText className="h-4 w-4" />
              </span>
              <div>
                <h2 className="text-sm font-semibold">Prompts</h2>
                <p className="text-muted-foreground text-[11px]">
                  {prompts.length} starred
                </p>
              </div>
            </div>
            {prompts.length > 0 ? (
              <div className="space-y-1">
                {prompts.map((prompt) => (
                  <Link
                    key={prompt.id}
                    href={`/prompts/${prompt.id}`}
                    className="group border-border/60 bg-background/40 hover:border-primary/30 hover:bg-accent/50 flex items-start gap-3 rounded-xl border px-3 py-2.5 transition-all"
                  >
                    <FileText className="text-muted-foreground mt-0.5 h-4 w-4 shrink-0" />
                    <span className="min-w-0 flex-1">
                      <span className="flex items-center gap-2">
                        <span className="truncate text-sm font-medium">
                          {prompt.title}
                        </span>
                        <Star className="text-warning h-3 w-3 shrink-0 fill-current" />
                      </span>
                      {prompt.content ? (
                        <span className="text-muted-foreground mt-0.5 line-clamp-1 block text-[11px]">
                          {prompt.content}
                        </span>
                      ) : null}
                    </span>
                  </Link>
                ))}
              </div>
            ) : (
              <p className="text-muted-foreground border-border/60 rounded-xl border border-dashed px-4 py-8 text-center text-xs">
                No favorite prompts yet.
              </p>
            )}
          </section>

          <section className="glass-panel rounded-2xl p-5">
            <div className="mb-4 flex items-center gap-2">
              <span className="bg-primary/10 text-primary flex h-8 w-8 items-center justify-center rounded-lg">
                <Layers className="h-4 w-4" />
              </span>
              <div>
                <h2 className="text-sm font-semibold">Blocks</h2>
                <p className="text-muted-foreground text-[11px]">
                  {blocks.length} starred
                </p>
              </div>
            </div>
            {blocks.length > 0 ? (
              <div className="space-y-1">
                {blocks.map((block) => (
                  <Link
                    key={block.id}
                    href={`/blocks/${block.id}`}
                    className="group border-border/60 bg-background/40 hover:border-primary/30 hover:bg-accent/50 flex items-start gap-3 rounded-xl border px-3 py-2.5 transition-all"
                  >
                    <Layers className="text-muted-foreground mt-0.5 h-4 w-4 shrink-0" />
                    <span className="min-w-0 flex-1">
                      <span className="flex items-center gap-2">
                        <span className="truncate text-sm font-medium">
                          {block.name}
                        </span>
                      </span>
                      {block.content ? (
                        <span className="text-muted-foreground mt-0.5 line-clamp-1 block text-[11px]">
                          {block.content}
                        </span>
                      ) : null}
                    </span>
                  </Link>
                ))}
              </div>
            ) : (
              <p className="text-muted-foreground border-border/60 rounded-xl border border-dashed px-4 py-8 text-center text-xs">
                No favorite blocks yet.
              </p>
            )}
          </section>
        </div>
      )}
    </div>
  );
}
