export default function WorkspaceLoading() {
  return (
    <div className="space-y-8" role="status" aria-label="Loading page">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="space-y-3">
          <div className="bg-muted/70 h-3 w-24 animate-pulse rounded-full" />
          <div className="bg-muted h-9 w-64 animate-pulse rounded-lg" />
          <div className="bg-muted/70 h-4 w-80 max-w-full animate-pulse rounded-md" />
        </div>
        <div className="flex gap-2">
          <div className="bg-muted h-10 w-28 animate-pulse rounded-lg" />
          <div className="bg-muted/70 h-10 w-32 animate-pulse rounded-lg" />
        </div>
      </div>

      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        {[0, 1, 2, 3].map((item) => (
          <div
            key={item}
            className="border-border/60 bg-surface/60 h-28 animate-pulse rounded-2xl border"
          />
        ))}
      </div>

      <div className="grid gap-5 lg:grid-cols-[minmax(0,1.6fr)_minmax(0,1fr)]">
        <div className="border-border/60 bg-surface/60 h-80 animate-pulse rounded-2xl border" />
        <div className="border-border/60 bg-surface/60 h-80 animate-pulse rounded-2xl border" />
      </div>
      <span className="sr-only">Loading page…</span>
    </div>
  );
}
