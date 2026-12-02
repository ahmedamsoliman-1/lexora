"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import {
  FolderClosed,
  FileText,
  Layers,
  LogOut,
  Plus,
  Search,
  Settings,
  Star,
} from "lucide-react";
import { useState } from "react";

import { cn } from "@/lib/utils";
import { useAuth } from "@/features/auth/auth-provider";
import { Button } from "@/components/ui/button";
import { Sheet, SheetContent } from "@/components/ui/sheet";
import { LexoraMark } from "@/components/brand/lexora-mark";
import { ThemeToggle } from "@/components/theme/theme-toggle";
import { useToast } from "@/components/ui/toast";
import { Spinner } from "@/components/ui/spinner";
import type { AuthUser } from "@/types";
import type { Project } from "@/types/domain";
import { ProjectDialog } from "@/features/projects/project-dialog";

const navItems = [
  { href: "/", label: "Home", icon: FileText, exact: true },
  { href: "/projects", label: "Projects", icon: FolderClosed },
  { href: "/prompts", label: "All Prompts", icon: Layers },
  { href: "/blocks", label: "Blocks", icon: Layers },
  { href: "/favorites", label: "Favorites", icon: Star },
];

interface SidebarContentProps {
  user: AuthUser;
  projects: Project[];
  /** Called when a navigation link is clicked (used to close the mobile drawer). */
  onNavigate?: () => void;
  /** Open the ⌘K quick switcher. */
  onOpenPalette?: () => void;
}

/**
 * The inner content of the sidebar — navigation, projects list, settings, user.
 * Shared between the desktop fixed sidebar and the mobile sheet drawer.
 */
function SidebarContent({
  user,
  projects,
  onNavigate,
  onOpenPalette,
}: SidebarContentProps) {
  const pathname = usePathname();
  const { signOut } = useAuth();
  const { toast } = useToast();
  const [projectDialogOpen, setProjectDialogOpen] = useState(false);
  const [signingOut, setSigningOut] = useState(false);

  async function handleSignOut() {
    setSigningOut(true);
    try {
      await signOut();
      toast("Signed out", { variant: "success" });
    } catch {
      toast("Could not sign out", {
        description: "Please try again.",
        variant: "error",
      });
    } finally {
      setSigningOut(false);
    }
  }

  const initials = (user.displayName ?? user.email ?? "?")
    .split(/[\s@.]+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part.charAt(0).toUpperCase())
    .join("");

  const sortedProjects = [...projects].sort((a, b) => {
    if (a.pinned !== b.pinned) return a.pinned ? -1 : 1;
    return b.name.localeCompare(a.name);
  });

  return (
    <>
      <div className="flex h-16 shrink-0 items-center px-5 lg:h-20">
        <Link href="/" aria-label="Lexora home" onClick={onNavigate}>
          <LexoraMark label />
        </Link>
      </div>

      <div className="px-3 pb-2">
        <button
          type="button"
          onClick={() => {
            onNavigate?.();
            onOpenPalette?.();
          }}
          className="border-border/70 bg-muted/40 text-muted-foreground hover:border-primary/30 hover:bg-accent hover:text-accent-foreground flex w-full items-center gap-2.5 rounded-lg border px-3 py-2 text-sm transition-all duration-200"
        >
          <Search className="h-4 w-4" />
          <span className="flex-1 text-left">Search workspace</span>
          <kbd className="border-border/70 bg-background/70 rounded border px-1.5 py-0.5 font-mono text-[10px]">
            ⌘K
          </kbd>
        </button>
      </div>

      <nav className="flex-1 space-y-1 overflow-y-auto px-3 py-2">
        {navItems.map((item) => {
          const active = item.exact
            ? pathname === item.href
            : pathname.startsWith(item.href);
          const Icon = item.icon;
          return (
            <Link
              key={item.href}
              href={item.href}
              onClick={onNavigate}
              aria-current={active ? "page" : undefined}
              className={cn(
                "flex items-center gap-2.5 rounded-lg px-3 py-2.5 text-sm font-medium transition-all duration-200 lg:py-2",
                active
                  ? "bg-primary text-primary-foreground shadow-[0_8px_18px_-12px_hsl(var(--primary)/0.9)]"
                  : "text-muted-foreground hover:bg-accent hover:text-accent-foreground",
              )}
            >
              <Icon className="h-4 w-4" />
              {item.label}
            </Link>
          );
        })}

        <div className="text-muted-foreground px-3 pt-6 pb-1 text-xs font-medium tracking-wide uppercase">
          Projects
        </div>

        {sortedProjects.length === 0 ? (
          <p className="text-muted-foreground px-3 py-2 text-xs">
            No projects yet.
          </p>
        ) : (
          sortedProjects.map((project) => {
            const href = `/projects/${project.id}`;
            const active = pathname === href;
            return (
              <Link
                key={project.id}
                href={href}
                onClick={onNavigate}
                aria-current={active ? "page" : undefined}
                className={cn(
                  "flex items-center gap-2 rounded-lg px-3 py-2 text-sm transition-all duration-200 lg:py-1.5",
                  active
                    ? "bg-accent text-accent-foreground"
                    : "text-muted-foreground hover:bg-accent hover:text-foreground",
                )}
              >
                {project.pinned ? (
                  <span className="text-warning text-xs">★</span>
                ) : (
                  <span className="text-muted-foreground/50 text-xs">○</span>
                )}
                <span className="truncate">{project.name}</span>
                {project.archived ? (
                  <span className="text-muted-foreground ml-auto text-[10px] uppercase">
                    arch
                  </span>
                ) : null}
              </Link>
            );
          })
        )}

        <Button
          variant="ghost"
          size="sm"
          className="text-muted-foreground mt-1 w-full justify-start"
          onClick={() => setProjectDialogOpen(true)}
        >
          <Plus className="h-4 w-4" />
          New Project
        </Button>
      </nav>

      <div className="border-border border-t p-3">
        <div className="mb-2 flex items-center justify-between px-1">
          <span className="text-muted-foreground text-xs font-medium tracking-wide uppercase">
            Theme
          </span>
          <ThemeToggle />
        </div>

        <Link
          href="/settings"
          onClick={onNavigate}
          aria-current={pathname.startsWith("/settings") ? "page" : undefined}
          className={cn(
            "flex items-center gap-2.5 rounded-lg px-3 py-2.5 text-sm font-medium transition-all duration-200 lg:py-2",
            pathname.startsWith("/settings")
              ? "bg-primary text-primary-foreground shadow-[0_8px_18px_-12px_hsl(var(--primary)/0.9)]"
              : "text-muted-foreground hover:bg-accent hover:text-accent-foreground",
          )}
        >
          <Settings className="h-4 w-4" />
          Settings
        </Link>

        <div className="mt-2 flex items-center gap-2.5 rounded-md px-3 py-2">
          <div className="bg-primary text-primary-foreground flex h-8 w-8 shrink-0 items-center justify-center rounded-xl text-xs font-semibold shadow-[0_6px_14px_-8px_hsl(var(--primary)/0.9)]">
            {initials || "?"}
          </div>
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-medium">
              {user.displayName ?? "Account"}
            </p>
            <p className="text-muted-foreground truncate text-xs">
              {user.email}
            </p>
          </div>
          <button
            type="button"
            onClick={() => void handleSignOut()}
            disabled={signingOut}
            aria-label="Sign out"
            className="text-muted-foreground hover:bg-surface-hover hover:text-foreground rounded-md p-2 transition-colors"
          >
            {signingOut ? (
              <Spinner label="Signing out" />
            ) : (
              <LogOut className="h-4 w-4" />
            )}
          </button>
        </div>
      </div>

      <ProjectDialog
        open={projectDialogOpen}
        onOpenChange={setProjectDialogOpen}
      />
    </>
  );
}

interface SidebarProps {
  user: AuthUser;
  projects: Project[];
  onOpenPalette?: () => void;
}

/**
 * Desktop sidebar — fixed, always visible on lg+ screens.
 */
export function Sidebar({ user, projects, onOpenPalette }: SidebarProps) {
  return (
    <aside className="border-border/80 bg-surface/80 hidden w-64 shrink-0 flex-col border-r backdrop-blur-xl lg:flex">
      <SidebarContent
        user={user}
        projects={projects}
        onOpenPalette={onOpenPalette}
      />
    </aside>
  );
}

interface MobileSidebarProps {
  user: AuthUser;
  projects: Project[];
  open: boolean;
  onOpenChange: (open: boolean) => void;
  onOpenPalette?: () => void;
}

/**
 * Mobile sidebar — a slide-in drawer (Sheet) with overlay.
 * Hidden on lg+ screens where the desktop sidebar takes over.
 */
export function MobileSidebar({
  user,
  projects,
  open,
  onOpenChange,
  onOpenPalette,
}: MobileSidebarProps) {
  return (
    <Sheet open={open} onOpenChange={onOpenChange}>
      <SheetContent side="left" className="flex w-72 flex-col p-0" hideClose>
        <SidebarContent
          user={user}
          projects={projects}
          onNavigate={() => onOpenChange(false)}
          onOpenPalette={onOpenPalette}
        />
      </SheetContent>
    </Sheet>
  );
}
