import Link from "next/link";
import {
  ArrowUpRight,
  FileText,
  FolderClosed,
  Layers,
  Sparkles,
  Star,
} from "lucide-react";

import { EmptyState } from "@/components/common/empty-state";
import { QuickActions } from "@/features/dashboard/quick-actions";
import { Button } from "@/components/ui/button";
import { getAuthUser } from "@/server/auth/session";
import { isFirebaseAdminConfigured } from "@/server/auth/firebase-admin";
import { listBlocks } from "@/server/repositories/block-repository";
import { listProjects } from "@/server/repositories/project-repository";
import { listPrompts } from "@/server/repositories/prompt-repository";

export default async function DashboardPage() {
  const user = await getAuthUser();
  const configured = isFirebaseAdminConfigured;

  const [projects, prompts, blocks] = user
    ? await Promise.all([
        listProjects(user.uid, { includeArchived: true, limit: 500 }).catch(
          () => [],
        ),
        listPrompts(user.uid, { limit: 1000 }).catch(() => []),
        listBlocks(user.uid, { limit: 1000 }).catch(() => []),
      ])
    : [[], [], []];

  const activeProjects = projects.filter((project) => !project.archived);
  const pinnedProjects = activeProjects.filter((project) => project.pinned);
  const favoriteCount =
    prompts.filter((prompt) => prompt.favorite).length +
    blocks.filter((block) => block.favorite).length;
  const recentPrompts = prompts.slice(0, 5);

  const hour = new Date().getHours();
  const greeting =
    hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening";
  const name = user?.displayName?.split(" ")[0] ?? "there";

  return (
    <div className="page-enter space-y-8">
      <header className="flex flex-col gap-5">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <p className="text-primary mb-2 inline-flex items-center gap-1.5 text-xs font-medium tracking-wide uppercase">
              <Sparkles className="h-3.5 w-3.5" />
              Your workspace
            </p>
            <h1 className="text-3xl font-semibold tracking-tight sm:text-4xl">
              {greeting},{" "}
              <span className="text-gradient-brand inline-block">{name}</span>.
            </h1>
            <p className="text-muted-foreground mt-2 max-w-xl text-sm">
              {configured
                ? "Pick up where you left off, or open the quick switcher to jump anywhere."
                : "Auth is not configured — set Firebase env vars to enable the full workspace."}
            </p>
          </div>
          <QuickActions />
        </div>
      </header>

      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <StatCard
          label="Prompts"
          value={prompts.length}
          href="/prompts"
          icon={FileText}
        />
        <StatCard
          label="Projects"
          value={activeProjects.length}
          href="/projects"
          icon={FolderClosed}
        />
        <StatCard
          label="Blocks"
          value={blocks.length}
          href="/blocks"
          icon={Layers}
        />
        <StatCard
          label="Favorites"
          value={favoriteCount}
          href="/favorites"
          icon={Star}
        />
      </div>

      <div className="grid gap-5 lg:grid-cols-[minmax(0,1.6fr)_minmax(0,1fr)]">
        <section className="glass-panel rounded-2xl p-5 sm:p-6">
          <div className="flex items-start justify-between gap-4">
            <div>
              <h2 className="text-sm font-semibold">Recent prompts</h2>
              <p className="text-muted-foreground mt-0.5 text-xs">
                Your latest writing, one click away.
              </p>
            </div>
            <Button asChild variant="ghost" size="sm">
              <Link href="/prompts">
                View all
                <ArrowUpRight className="h-3.5 w-3.5" />
              </Link>
            </Button>
          </div>

          <div className="mt-4">
            {recentPrompts.length > 0 ? (
              <div className="space-y-1">
                {recentPrompts.map((prompt) => (
                  <Link
                    key={prompt.id}
                    href={`/prompts/${prompt.id}`}
                    className="group border-border/60 bg-background/40 hover:border-primary/30 hover:bg-accent/50 flex items-center gap-3 rounded-xl border px-3 py-2.5 transition-all"
                  >
                    <span className="bg-primary/10 text-primary flex h-8 w-8 shrink-0 items-center justify-center rounded-lg">
                      <FileText className="h-4 w-4" />
                    </span>
                    <span className="min-w-0 flex-1">
                      <span className="block truncate text-sm font-medium">
                        {prompt.title}
                      </span>
                      <span className="text-muted-foreground block truncate text-[11px]">
                        {prompt.content
                          ? prompt.content.slice(0, 80)
                          : "Empty prompt"}
                      </span>
                    </span>
                    {prompt.favorite ? (
                      <Star className="text-warning h-3.5 w-3.5 shrink-0 fill-current" />
                    ) : null}
                  </Link>
                ))}
              </div>
            ) : (
              <EmptyState
                className="border-0 py-10"
                icon={FileText}
                title="No prompts yet"
                description="Create your first prompt and Lexora will keep it organized, corrected and ready to reuse."
                action={
                  <Button asChild size="sm">
                    <Link href="/prompts">
                      <FileText className="h-4 w-4" />
                      Open prompts
                    </Link>
                  </Button>
                }
              />
            )}
          </div>
        </section>

        <section className="glass-panel rounded-2xl p-5 sm:p-6">
          <div className="flex items-start justify-between gap-4">
            <div>
              <h2 className="text-sm font-semibold">Pinned projects</h2>
              <p className="text-muted-foreground mt-0.5 text-xs">
                Keep your current context close.
              </p>
            </div>
            <Button asChild variant="ghost" size="sm">
              <Link href="/projects">
                Manage
                <ArrowUpRight className="h-3.5 w-3.5" />
              </Link>
            </Button>
          </div>

          <div className="mt-4 space-y-1">
            {pinnedProjects.length > 0 ? (
              pinnedProjects.slice(0, 5).map((project) => (
                <Link
                  key={project.id}
                  href={`/projects/${project.id}`}
                  className="border-border/60 bg-background/40 hover:border-primary/30 hover:bg-accent/50 flex items-center gap-2.5 rounded-xl border px-3 py-2.5 transition-all"
                >
                  <span className="text-warning text-xs">★</span>
                  <span className="min-w-0 flex-1">
                    <span className="block truncate text-sm font-medium">
                      {project.name}
                    </span>
                    {project.description ? (
                      <span className="text-muted-foreground block truncate text-[11px]">
                        {project.description}
                      </span>
                    ) : null}
                  </span>
                </Link>
              ))
            ) : (
              <div className="border-border/60 text-muted-foreground rounded-xl border border-dashed px-4 py-8 text-center text-xs">
                Pin a project to keep it in view.
              </div>
            )}

            {activeProjects.length > 0 ? (
              <p className="text-muted-foreground pt-2 text-[11px]">
                {activeProjects.length} active project
                {activeProjects.length === 1 ? "" : "s"} ·{" "}
                {projects.length - activeProjects.length} archived
              </p>
            ) : null}
          </div>
        </section>
      </div>
    </div>
  );
}

function StatCard({
  label,
  value,
  href,
  icon: Icon,
}: {
  label: string;
  value: number;
  href: string;
  icon: typeof FileText;
}) {
  return (
    <Link
      href={href}
      className="glass-panel glow-hover group rounded-2xl p-4 sm:p-5"
    >
      <div className="flex items-center justify-between">
        <span className="text-muted-foreground text-xs font-medium tracking-wide uppercase">
          {label}
        </span>
        <span className="bg-primary/10 text-primary flex h-7 w-7 items-center justify-center rounded-lg transition-transform group-hover:scale-110">
          <Icon className="h-3.5 w-3.5" />
        </span>
      </div>
      <p className="mt-3 text-3xl font-semibold tracking-tight tabular-nums">
        {value}
      </p>
    </Link>
  );
}
