"use client";

import Link from "next/link";
import { Command, Plus, Sparkles } from "lucide-react";

import { Button } from "@/components/ui/button";
import { openCommandPalette } from "@/components/command/command-palette";

export function QuickActions() {
  return (
    <div className="flex flex-wrap items-center gap-2">
      <Button asChild>
        <Link href="/prompts?new=1">
          <Plus className="h-4 w-4" />
          New prompt
        </Link>
      </Button>
      <Button variant="outline" onClick={openCommandPalette}>
        <Command className="h-4 w-4" />
        Quick switch
        <kbd className="border-border/80 bg-muted/60 ml-1 rounded border px-1.5 py-0.5 font-mono text-[10px]">
          ⌘K
        </kbd>
      </Button>
      <span className="text-muted-foreground hidden items-center gap-1.5 text-xs sm:flex">
        <Sparkles className="text-primary h-3.5 w-3.5" />
        Everything stays autosaved
      </span>
    </div>
  );
}
