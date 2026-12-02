"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import {
  ArrowRight,
  Command,
  CornerDownLeft,
  FileText,
  FolderClosed,
  Home,
  Layers,
  Moon,
  Plus,
  Search,
  Settings,
  Star,
  Sun,
  type LucideIcon,
} from "lucide-react";

import { cn } from "@/lib/utils";
import { usePreferences } from "@/components/preferences/preferences-provider";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogTitle,
} from "@/components/ui/dialog";
import type { Project } from "@/types/domain";

export const COMMAND_OPEN_EVENT = "lexora-command-open";

/** Open the palette from anywhere without prop drilling. */
export function openCommandPalette(): void {
  if (typeof window !== "undefined") {
    window.dispatchEvent(new Event(COMMAND_OPEN_EVENT));
  }
}

interface PalettePrompt {
  id: string;
  title: string;
  type?: string;
}

interface CommandPaletteProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  projects: Project[];
  prompts: PalettePrompt[];
}

interface PaletteItem {
  id: string;
  group: string;
  label: string;
  description?: string;
  icon: LucideIcon;
  href?: string;
  run?: () => void;
  keywords?: string;
}

const navigation: PaletteItem[] = [
  { id: "nav-home", group: "Navigate", label: "Home", icon: Home, href: "/" },
  {
    id: "nav-projects",
    group: "Navigate",
    label: "Projects",
    icon: FolderClosed,
    href: "/projects",
  },
  {
    id: "nav-prompts",
    group: "Navigate",
    label: "All prompts",
    icon: FileText,
    href: "/prompts",
  },
  {
    id: "nav-blocks",
    group: "Navigate",
    label: "Blocks",
    icon: Layers,
    href: "/blocks",
  },
  {
    id: "nav-favorites",
    group: "Navigate",
    label: "Favorites",
    icon: Star,
    href: "/favorites",
  },
  {
    id: "nav-settings",
    group: "Navigate",
    label: "Settings",
    icon: Settings,
    href: "/settings",
  },
];

/**
 * ⌘K quick switcher — keyboard-first navigation across pages, projects,
 * prompts, and a few workspace actions.
 */
export function CommandPalette({
  open,
  onOpenChange,
  projects,
  prompts,
}: CommandPaletteProps) {
  const router = useRouter();
  const { preferences, resolvedTheme, cycleTheme } = usePreferences();
  const [query, setQuery] = useState("");
  const [activeIndex, setActiveIndex] = useState(0);
  const activeRef = useRef<HTMLButtonElement | null>(null);

  useEffect(() => {
    function onKeyDown(event: KeyboardEvent) {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k") {
        event.preventDefault();
        onOpenChange(true);
      }
    }
    function onOpen() {
      onOpenChange(true);
    }
    window.addEventListener("keydown", onKeyDown);
    window.addEventListener(COMMAND_OPEN_EVENT, onOpen);
    return () => {
      window.removeEventListener("keydown", onKeyDown);
      window.removeEventListener(COMMAND_OPEN_EVENT, onOpen);
    };
  }, [onOpenChange]);

  const items = useMemo<PaletteItem[]>(() => {
    const themeLabel =
      preferences.theme === "dark"
        ? "Switch to system theme"
        : preferences.theme === "light"
          ? "Switch to dark theme"
          : "Switch to light theme";

    const actions: PaletteItem[] = [
      {
        id: "action-new-prompt",
        group: "Actions",
        label: "New prompt",
        description: "Start writing something reusable",
        icon: Plus,
        href: "/prompts?new=1",
        keywords: "create add write",
      },
      {
        id: "action-new-project",
        group: "Actions",
        label: "New project",
        description: "Group prompts by context",
        icon: FolderClosed,
        href: "/projects?new=1",
        keywords: "create add",
      },
      {
        id: "action-new-block",
        group: "Actions",
        label: "New block",
        description: "Save reusable text for any prompt",
        icon: Layers,
        href: "/blocks?new=1",
        keywords: "create add reuse snippet",
      },
      {
        id: "action-theme",
        group: "Actions",
        label: themeLabel,
        description: "Cycle light, dark, and system",
        icon: resolvedTheme === "dark" ? Moon : Sun,
        run: cycleTheme,
        keywords: "appearance color dark light system",
      },
    ];

    const projectItems: PaletteItem[] = projects.map((project) => ({
      id: `project-${project.id}`,
      group: "Projects",
      label: project.name,
      description: project.archived ? "Archived project" : "Open project",
      icon: FolderClosed,
      href: `/projects/${project.id}`,
      keywords: project.description ?? "",
    }));

    const promptItems: PaletteItem[] = prompts.map((prompt) => ({
      id: `prompt-${prompt.id}`,
      group: "Prompts",
      label: prompt.title,
      description: prompt.type ? `${prompt.type} · open prompt` : "Open prompt",
      icon: FileText,
      href: `/prompts/${prompt.id}`,
    }));

    return [...actions, ...navigation, ...projectItems, ...promptItems];
  }, [projects, prompts, preferences.theme, resolvedTheme, cycleTheme]);

  const filtered = useMemo(() => {
    const term = query.trim().toLowerCase();
    if (!term) return items;
    return items.filter((item) =>
      `${item.label} ${item.description ?? ""} ${item.keywords ?? ""}`
        .toLowerCase()
        .includes(term),
    );
  }, [items, query]);

  // Keep the highlighted item valid while the result list shrinks.
  const boundedIndex =
    filtered.length === 0 ? -1 : Math.min(activeIndex, filtered.length - 1);

  // Reset the query and highlight when the palette opens, using the
  // "adjust state during render" pattern instead of setState in an effect.
  const [wasOpen, setWasOpen] = useState(open);
  if (open !== wasOpen) {
    setWasOpen(open);
    if (open) {
      setQuery("");
      setActiveIndex(0);
    }
  }

  const [previousQuery, setPreviousQuery] = useState(query);
  if (query !== previousQuery) {
    setPreviousQuery(query);
    setActiveIndex(0);
  }

  useEffect(() => {
    activeRef.current?.scrollIntoView({ block: "nearest" });
  }, [boundedIndex]);

  function select(item: PaletteItem | undefined) {
    if (!item) return;
    onOpenChange(false);
    if (item.run) {
      item.run();
      return;
    }
    if (item.href) {
      router.push(item.href);
    }
  }

  function handleKeyDown(event: React.KeyboardEvent<HTMLInputElement>) {
    if (event.key === "ArrowDown") {
      event.preventDefault();
      setActiveIndex((index) => Math.min(index + 1, filtered.length - 1));
    } else if (event.key === "ArrowUp") {
      event.preventDefault();
      setActiveIndex((index) => Math.max(index - 1, 0));
    } else if (event.key === "Enter") {
      event.preventDefault();
      select(filtered[boundedIndex]);
    }
  }

  const grouped = groupItems(filtered);

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent
        hideClose
        className="top-[18%] max-w-xl translate-y-0 gap-0 overflow-hidden p-0 sm:rounded-2xl"
      >
        <DialogTitle className="sr-only">Quick switch</DialogTitle>
        <DialogDescription className="sr-only">
          Search pages, projects, prompts, and actions.
        </DialogDescription>

        <div className="border-border/70 flex items-center gap-3 border-b px-4">
          <Search className="text-muted-foreground h-4 w-4 shrink-0" />
          <input
            autoFocus
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            onKeyDown={handleKeyDown}
            placeholder="Search pages, projects, prompts…"
            className="placeholder:text-muted-foreground/60 h-14 w-full bg-transparent text-base outline-none sm:text-sm"
            aria-label="Search workspace"
            role="combobox"
            aria-expanded="true"
            aria-controls="command-results"
            aria-activedescendant={
              boundedIndex >= 0 ? `command-item-${boundedIndex}` : undefined
            }
          />
          <kbd className="border-border/80 bg-muted/60 text-muted-foreground hidden rounded border px-1.5 py-0.5 font-mono text-[10px] sm:block">
            ESC
          </kbd>
        </div>

        <div
          id="command-results"
          role="listbox"
          className="max-h-[min(60vh,420px)] overflow-y-auto p-2"
        >
          {filtered.length === 0 ? (
            <div className="px-3 py-10 text-center">
              <Command className="text-muted-foreground/50 mx-auto h-6 w-6" />
              <p className="mt-2 text-sm font-medium">No results</p>
              <p className="text-muted-foreground mt-1 text-xs">
                Try a different word, or press Esc.
              </p>
            </div>
          ) : (
            grouped.map(([group, groupItems]) => (
              <div key={group} className="mb-1">
                <p className="text-muted-foreground px-3 py-1.5 text-[10px] font-medium tracking-wider uppercase">
                  {group}
                </p>
                {groupItems.map(({ item, index }) => {
                  const selected = index === boundedIndex;
                  const Icon = item.icon;
                  return (
                    <button
                      key={item.id}
                      id={`command-item-${index}`}
                      ref={selected ? activeRef : undefined}
                      type="button"
                      role="option"
                      aria-selected={selected}
                      onMouseEnter={() => setActiveIndex(index)}
                      onClick={() => select(item)}
                      className={cn(
                        "flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-left transition-colors",
                        selected
                          ? "bg-accent text-accent-foreground"
                          : "text-foreground hover:bg-accent/60",
                      )}
                    >
                      <span
                        className={cn(
                          "flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border",
                          selected
                            ? "border-primary/30 bg-primary/10 text-primary"
                            : "border-border/70 bg-muted/40 text-muted-foreground",
                        )}
                      >
                        <Icon className="h-4 w-4" />
                      </span>
                      <span className="min-w-0 flex-1">
                        <span className="block truncate text-sm font-medium">
                          {item.label}
                        </span>
                        {item.description ? (
                          <span className="text-muted-foreground block truncate text-xs">
                            {item.description}
                          </span>
                        ) : null}
                      </span>
                      <ArrowRight
                        className={cn(
                          "h-3.5 w-3.5 shrink-0",
                          selected ? "text-primary" : "opacity-0",
                        )}
                      />
                    </button>
                  );
                })}
              </div>
            ))
          )}
        </div>

        <div className="border-border/70 text-muted-foreground flex items-center gap-3 border-t px-4 py-2 text-[11px]">
          <span className="flex items-center gap-1">
            <kbd className="border-border/80 bg-muted/60 rounded border px-1 font-mono">
              ↑
            </kbd>
            <kbd className="border-border/80 bg-muted/60 rounded border px-1 font-mono">
              ↓
            </kbd>
            move
          </span>
          <span className="flex items-center gap-1">
            <CornerDownLeft className="h-3 w-3" />
            open
          </span>
          <span className="ml-auto flex items-center gap-1">
            <Command className="h-3 w-3" />K anywhere
          </span>
        </div>
      </DialogContent>
    </Dialog>
  );
}

function groupItems(
  items: PaletteItem[],
): Array<[string, Array<{ item: PaletteItem; index: number }>]> {
  const groups = new Map<string, Array<{ item: PaletteItem; index: number }>>();
  items.forEach((item, index) => {
    const entry = groups.get(item.group) ?? [];
    entry.push({ item, index });
    groups.set(item.group, entry);
  });
  return [...groups.entries()];
}
