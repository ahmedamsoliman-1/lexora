"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { CircleAlert, RotateCcw } from "lucide-react";

import { Button } from "@/components/ui/button";

export default function WorkspaceError({
  error,
  reset,
}: {
  error: Error & { digest?: string };
  reset: () => void;
}) {
  const router = useRouter();

  useEffect(() => {
    console.error(error);
  }, [error]);

  return (
    <div className="flex min-h-[60vh] items-center justify-center">
      <div className="glass-panel max-w-md rounded-2xl p-8 text-center">
        <span className="bg-destructive/10 text-destructive mx-auto flex h-11 w-11 items-center justify-center rounded-xl">
          <CircleAlert className="h-5 w-5" />
        </span>
        <h1 className="mt-4 text-lg font-semibold tracking-tight">
          Something went wrong
        </h1>
        <p className="text-muted-foreground mt-2 text-sm">
          The workspace hit an unexpected error. Your work is autosaved — try
          again or return home.
        </p>
        <div className="mt-5 flex justify-center gap-2">
          <Button onClick={reset}>
            <RotateCcw className="h-4 w-4" />
            Try again
          </Button>
          <Button variant="outline" onClick={() => router.push("/")}>
            Go home
          </Button>
        </div>
        {error.digest ? (
          <p className="text-muted-foreground/70 mt-4 font-mono text-[10px]">
            {error.digest}
          </p>
        ) : null}
      </div>
    </div>
  );
}
