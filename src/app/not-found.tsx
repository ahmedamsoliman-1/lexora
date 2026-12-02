import Link from "next/link";

import { LexoraMark } from "@/components/brand/lexora-mark";
import { Button } from "@/components/ui/button";

export default function NotFound() {
  return (
    <div className="flex min-h-screen items-center justify-center px-6">
      <div className="glass-panel max-w-md rounded-2xl p-8 text-center">
        <div className="flex justify-center">
          <LexoraMark label />
        </div>
        <p className="text-primary mt-6 font-mono text-xs tracking-widest">
          404
        </p>
        <h1 className="mt-2 text-xl font-semibold tracking-tight">
          This page slipped away
        </h1>
        <p className="text-muted-foreground mt-2 text-sm">
          The page you are looking for does not exist, or you may not have
          access to it.
        </p>
        <div className="mt-6 flex justify-center gap-2">
          <Button asChild>
            <Link href="/">Back to workspace</Link>
          </Button>
          <Button asChild variant="outline">
            <Link href="/prompts">Browse prompts</Link>
          </Button>
        </div>
      </div>
    </div>
  );
}
