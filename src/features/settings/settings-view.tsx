"use client";

import { useState, type ReactNode } from "react";
import { useRouter } from "next/navigation";
import {
  Check,
  Database,
  Download,
  Info,
  Keyboard,
  LogOut,
  Monitor,
  Moon,
  Palette,
  PenLine,
  RotateCcw,
  ShieldCheck,
  Smartphone,
  Sparkles,
  Sun,
  Type,
  User,
} from "lucide-react";

import { cn } from "@/lib/utils";
import { useAuth } from "@/features/auth/auth-provider";
import { usePreferences } from "@/components/preferences/preferences-provider";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Switch } from "@/components/ui/switch";
import { useToast } from "@/components/ui/toast";
import { Spinner } from "@/components/ui/spinner";
import {
  ACCENT_OPTIONS,
  EDITOR_FONT_SIZE_MAX,
  EDITOR_FONT_SIZE_MIN,
  EDITOR_WIDTH_OPTIONS,
  LINE_HEIGHT_OPTIONS,
  THEME_OPTIONS,
  WRITING_LANGUAGES,
  type EditorWidth,
  type LineHeight,
  type Theme,
} from "@/lib/preferences";

interface SettingsViewProps {
  user: {
    displayName?: string | null;
    email?: string | null;
    uid?: string | null;
  } | null;
  authConfigured: boolean;
  appName: string;
  version: string;
  androidRelease: {
    version: string;
    versionCode: number;
    sizeLabel: string;
    sha256: string;
    ready: boolean;
  } | null;
}

const sections = [
  { id: "account", label: "Account", icon: User },
  { id: "appearance", label: "Appearance", icon: Palette },
  { id: "editor", label: "Editor", icon: Type },
  { id: "writing", label: "Writing", icon: PenLine },
  { id: "data", label: "Data", icon: Database },
  { id: "about", label: "About", icon: Info },
];

const themeIcons: Record<Theme, typeof Sun> = {
  light: Sun,
  dark: Moon,
  system: Monitor,
};

const syncLabels = {
  idle: "Saved on this device",
  syncing: "Syncing…",
  synced: "Synced to account",
  offline: "Saved on this device",
} as const;

export function SettingsView({
  user,
  authConfigured,
  appName,
  version,
  androidRelease,
}: SettingsViewProps) {
  const { preferences, setPreference, resetPreferences, syncStatus } =
    usePreferences();
  const { signOut } = useAuth();
  const { toast } = useToast();
  const router = useRouter();
  const [exporting, setExporting] = useState(false);
  const [resetOpen, setResetOpen] = useState(false);
  const [signingOut, setSigningOut] = useState(false);

  async function handleExport() {
    setExporting(true);
    try {
      const res = await fetch("/api/export");
      if (!res.ok) throw new Error("Export failed");
      const blob = await res.blob();
      const url = URL.createObjectURL(blob);
      const anchor = document.createElement("a");
      anchor.href = url;
      anchor.download = `lexora-export-${new Date()
        .toISOString()
        .slice(0, 10)}.json`;
      document.body.appendChild(anchor);
      anchor.click();
      anchor.remove();
      window.setTimeout(() => URL.revokeObjectURL(url), 1000);
      toast("Workspace exported", {
        description: "A JSON snapshot has been downloaded.",
        variant: "success",
      });
    } catch {
      toast("Could not export workspace", {
        description: "Make sure you are signed in and try again.",
        variant: "error",
      });
    } finally {
      setExporting(false);
    }
  }

  async function handleSignOut() {
    setSigningOut(true);
    try {
      await signOut();
      router.push("/login");
      router.refresh();
    } catch {
      toast("Could not sign out", {
        description: "Please try again.",
        variant: "error",
      });
    } finally {
      setSigningOut(false);
    }
  }

  function handleReset() {
    resetPreferences();
    setResetOpen(false);
    toast("Preferences reset", {
      description: "Theme, accent, and editor settings are back to defaults.",
      variant: "success",
    });
  }

  return (
    <div className="page-enter space-y-8">
      <header className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <p className="text-primary mb-2 inline-flex items-center gap-1.5 text-xs font-medium tracking-wide uppercase">
            <Sparkles className="h-3.5 w-3.5" />
            Personalize
          </p>
          <h1 className="text-3xl font-semibold tracking-tight">Settings</h1>
          <p className="text-muted-foreground mt-2 max-w-xl text-sm">
            Tune how {appName} looks and writes. Changes apply instantly and are
            saved to your account when you are signed in.
          </p>
        </div>
        <span
          className={cn(
            "border-border/70 bg-surface/70 inline-flex items-center gap-1.5 rounded-full border px-3 py-1.5 text-xs backdrop-blur",
            syncStatus === "synced" && "text-success",
            syncStatus === "syncing" && "text-primary",
            (syncStatus === "idle" || syncStatus === "offline") &&
              "text-muted-foreground",
          )}
          role="status"
        >
          <span
            className={cn(
              "h-1.5 w-1.5 rounded-full",
              syncStatus === "synced" && "bg-success",
              syncStatus === "syncing" && "bg-primary animate-pulse",
              (syncStatus === "idle" || syncStatus === "offline") &&
                "bg-muted-foreground",
            )}
          />
          {syncLabels[syncStatus]}
        </span>
      </header>

      <div className="grid gap-8 lg:grid-cols-[168px_minmax(0,1fr)]">
        <nav
          aria-label="Settings sections"
          className="top-8 hidden self-start lg:sticky lg:block"
        >
          <ul className="space-y-1">
            {sections.map(({ id, label, icon: Icon }) => (
              <li key={id}>
                <a
                  href={`#${id}`}
                  className="text-muted-foreground hover:bg-accent hover:text-accent-foreground flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm font-medium transition-colors"
                >
                  <Icon className="h-4 w-4" />
                  {label}
                </a>
              </li>
            ))}
          </ul>
        </nav>

        <div className="min-w-0 space-y-6">
          <SettingsSection
            id="account"
            icon={User}
            title="Account"
            description="Your identity and session."
          >
            <dl className="divide-border divide-y text-sm">
              <InfoRow label="Display name">
                {user?.displayName ?? "Not set"}
              </InfoRow>
              <InfoRow label="Email">{user?.email ?? "—"}</InfoRow>
              <InfoRow label="User ID">
                <code className="bg-muted/60 rounded px-1.5 py-0.5 font-mono text-xs">
                  {user?.uid ?? "—"}
                </code>
              </InfoRow>
              <InfoRow label="Auth status">
                {authConfigured ? (
                  <span className="text-success inline-flex items-center gap-1.5">
                    <ShieldCheck className="h-3.5 w-3.5" />
                    Configured
                  </span>
                ) : (
                  <span className="text-warning">Not configured</span>
                )}
              </InfoRow>
            </dl>
            <div className="mt-5">
              <Button
                variant="outline"
                size="sm"
                onClick={() => void handleSignOut()}
                disabled={signingOut}
              >
                {signingOut ? (
                  <Spinner label="Signing out" />
                ) : (
                  <LogOut className="h-4 w-4" />
                )}
                Sign out
              </Button>
            </div>
          </SettingsSection>

          <SettingsSection
            id="appearance"
            icon={Palette}
            title="Appearance"
            description="Theme, accent color, and motion."
          >
            <div className="space-y-6">
              <div>
                <SettingLabel
                  title="Theme"
                  description="Choose a light, dark, or system-matched interface."
                />
                <div className="mt-3 grid grid-cols-3 gap-2">
                  {THEME_OPTIONS.map(({ value, label, description }) => {
                    const Icon = themeIcons[value];
                    const selected = preferences.theme === value;
                    return (
                      <button
                        key={value}
                        type="button"
                        onClick={() => setPreference("theme", value)}
                        aria-pressed={selected}
                        className={cn(
                          "group border-border/70 bg-surface/60 relative overflow-hidden rounded-xl border p-2.5 text-left transition-all duration-200 sm:p-3",
                          "hover:border-primary/40 hover:shadow-[var(--shadow-md)]",
                          selected &&
                            "border-primary/60 ring-primary/30 ring-2",
                        )}
                      >
                        <ThemePreview theme={value} />
                        <span className="mt-2.5 flex items-center gap-2 text-xs font-medium sm:text-sm">
                          <Icon className="h-4 w-4" />
                          {label}
                          {selected ? (
                            <Check className="text-primary ml-auto h-4 w-4" />
                          ) : null}
                        </span>
                        <span className="text-muted-foreground mt-0.5 hidden text-xs sm:block">
                          {description}
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>

              <div>
                <SettingLabel
                  title="Accent"
                  description="Tints buttons, highlights, focus rings, and the ambient background."
                />
                <div className="mt-3 flex flex-wrap gap-2.5">
                  {ACCENT_OPTIONS.map(({ value, label, swatch }) => {
                    const selected = preferences.accent === value;
                    return (
                      <button
                        key={value}
                        type="button"
                        onClick={() => setPreference("accent", value)}
                        aria-pressed={selected}
                        aria-label={label}
                        title={label}
                        className={cn(
                          "focus-visible:ring-ring flex h-9 w-9 items-center justify-center rounded-full transition-all focus-visible:ring-2 focus-visible:ring-offset-2 focus-visible:outline-none",
                          selected && "ring-foreground/70 ring-2 ring-offset-2",
                        )}
                        style={{ backgroundColor: swatch }}
                      >
                        {selected ? (
                          <Check className="h-4 w-4 text-white drop-shadow" />
                        ) : null}
                      </button>
                    );
                  })}
                </div>
              </div>

              <SettingRow
                title="Reduce motion"
                description="Minimize animations and transitions across the app."
                htmlFor="reduce-motion"
              >
                <Switch
                  id="reduce-motion"
                  checked={preferences.reducedMotion}
                  onCheckedChange={(checked) =>
                    setPreference("reducedMotion", checked)
                  }
                  label="Reduce motion"
                />
              </SettingRow>
            </div>
          </SettingsSection>

          <SettingsSection
            id="editor"
            icon={Type}
            title="Editor"
            description="Typography and layout for the writing surface."
          >
            <div className="space-y-6">
              <div>
                <SettingLabel
                  title="Font size"
                  description="Applies to prompt and block editors."
                  value={`${preferences.editorFontSize}px`}
                />
                <div className="mt-3 flex items-center gap-3">
                  <Button
                    variant="outline"
                    size="icon"
                    className="h-8 w-8"
                    aria-label="Decrease font size"
                    onClick={() =>
                      setPreference(
                        "editorFontSize",
                        Math.max(
                          EDITOR_FONT_SIZE_MIN,
                          preferences.editorFontSize - 1,
                        ),
                      )
                    }
                    disabled={
                      preferences.editorFontSize <= EDITOR_FONT_SIZE_MIN
                    }
                  >
                    −
                  </Button>
                  <input
                    id="editor-font-size"
                    type="range"
                    aria-label="Editor font size"
                    min={EDITOR_FONT_SIZE_MIN}
                    max={EDITOR_FONT_SIZE_MAX}
                    step={1}
                    value={preferences.editorFontSize}
                    onChange={(event) =>
                      setPreference(
                        "editorFontSize",
                        Number(event.target.value),
                      )
                    }
                    className="bg-muted h-1.5 flex-1 cursor-pointer appearance-none rounded-full"
                    style={{ accentColor: "hsl(var(--primary))" }}
                  />
                  <Button
                    variant="outline"
                    size="icon"
                    className="h-8 w-8"
                    aria-label="Increase font size"
                    onClick={() =>
                      setPreference(
                        "editorFontSize",
                        Math.min(
                          EDITOR_FONT_SIZE_MAX,
                          preferences.editorFontSize + 1,
                        ),
                      )
                    }
                    disabled={
                      preferences.editorFontSize >= EDITOR_FONT_SIZE_MAX
                    }
                  >
                    +
                  </Button>
                </div>
              </div>

              <div>
                <SettingLabel
                  title="Editor width"
                  description="How wide the writing column grows on large screens."
                />
                <div className="bg-muted/50 mt-3 inline-flex flex-wrap gap-1 rounded-xl p-1">
                  {EDITOR_WIDTH_OPTIONS.map(({ value, label }) => (
                    <button
                      key={value}
                      type="button"
                      onClick={() =>
                        setPreference("editorWidth", value as EditorWidth)
                      }
                      aria-pressed={preferences.editorWidth === value}
                      className={cn(
                        "rounded-lg px-3 py-1.5 text-sm font-medium transition-all",
                        preferences.editorWidth === value
                          ? "bg-background text-foreground shadow-sm"
                          : "text-muted-foreground hover:text-foreground",
                      )}
                    >
                      {label}
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <SettingLabel
                  title="Line height"
                  description="Comfortable spacing for long-form writing."
                />
                <div className="bg-muted/50 mt-3 inline-flex flex-wrap gap-1 rounded-xl p-1">
                  {LINE_HEIGHT_OPTIONS.map(({ value, label }) => (
                    <button
                      key={value}
                      type="button"
                      onClick={() =>
                        setPreference("lineHeight", value as LineHeight)
                      }
                      aria-pressed={preferences.lineHeight === value}
                      className={cn(
                        "rounded-lg px-3 py-1.5 text-sm font-medium transition-all",
                        preferences.lineHeight === value
                          ? "bg-background text-foreground shadow-sm"
                          : "text-muted-foreground hover:text-foreground",
                      )}
                    >
                      {label}
                    </button>
                  ))}
                </div>
              </div>

              <SettingRow
                title="Spellcheck"
                description="Use the browser's native spellchecker in addition to writing assistance."
                htmlFor="spellcheck"
              >
                <Switch
                  id="spellcheck"
                  checked={preferences.spellcheck}
                  onCheckedChange={(checked) =>
                    setPreference("spellcheck", checked)
                  }
                  label="Spellcheck"
                />
              </SettingRow>

              <div>
                <p className="text-muted-foreground mb-2 text-xs font-medium tracking-wide uppercase">
                  Live preview
                </p>
                <div className="border-border/70 bg-background/60 rounded-xl border p-4 sm:p-6">
                  <p
                    className="text-foreground transition-all"
                    style={{
                      maxWidth: "min(100%, var(--editor-max-width))",
                      fontSize: "var(--editor-font-size)",
                      lineHeight: "var(--editor-line-height)",
                    }}
                  >
                    Write once. Improve it. Reuse everywhere. Lexora keeps every
                    prompt, paragraph, and instruction close at hand —
                    corrected, organized, and ready to copy.
                  </p>
                </div>
              </div>
            </div>
          </SettingsSection>

          <SettingsSection
            id="writing"
            icon={PenLine}
            title="Writing"
            description="Language and automatic checking."
          >
            <div className="space-y-6">
              <SettingRow
                title="Check while typing"
                description="Run spelling and grammar checks in the background as you write."
                htmlFor="auto-check"
              >
                <Switch
                  id="auto-check"
                  checked={preferences.autoCheckWriting}
                  onCheckedChange={(checked) =>
                    setPreference("autoCheckWriting", checked)
                  }
                  label="Check while typing"
                />
              </SettingRow>

              <SettingRow
                title="Writing language"
                description="Language used for spelling and grammar suggestions."
                htmlFor="writing-language"
              >
                <select
                  id="writing-language"
                  value={preferences.writingLanguage}
                  onChange={(event) =>
                    setPreference("writingLanguage", event.target.value)
                  }
                  className="border-input bg-background/70 focus-visible:border-ring focus-visible:ring-ring/20 h-9 min-w-40 rounded-lg border px-3 text-sm shadow-sm focus-visible:ring-4 focus-visible:outline-none"
                >
                  {WRITING_LANGUAGES.map(({ value, label }) => (
                    <option key={value} value={value}>
                      {label}
                    </option>
                  ))}
                </select>
              </SettingRow>

              <p className="text-muted-foreground bg-muted/40 rounded-lg px-3 py-2 text-xs">
                Writing assistance requires a configured provider. Without one,
                editing still works and the app reports assistance as
                unavailable.
              </p>
            </div>
          </SettingsSection>

          <SettingsSection
            id="data"
            icon={Database}
            title="Data"
            description="Own your words. Export or reset at any time."
          >
            <div className="space-y-5">
              <SettingRow
                title="Export workspace"
                description="Download every project, prompt, and block as JSON."
              >
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => void handleExport()}
                  disabled={exporting}
                >
                  {exporting ? (
                    <Spinner label="Exporting workspace" />
                  ) : (
                    <Download className="h-4 w-4" />
                  )}
                  {exporting ? "Exporting…" : "Export JSON"}
                </Button>
              </SettingRow>

              <SettingRow
                title="Reset preferences"
                description="Restore the default theme, accent, and editor settings on this device."
              >
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => setResetOpen(true)}
                >
                  <RotateCcw className="h-4 w-4" />
                  Reset
                </Button>
              </SettingRow>

              <p className="text-muted-foreground text-xs">
                Preferences are saved locally for instant startup and mirrored
                to your account so a new device picks them up automatically.
              </p>
            </div>
          </SettingsSection>

          <SettingsSection
            id="about"
            icon={Info}
            title="About"
            description={`${appName} ${version}`}
          >
            <div className="space-y-5">
              <div className="flex flex-wrap gap-2">
                {[
                  "Next.js 16",
                  "React 19",
                  "Tailwind CSS 4",
                  "Redis",
                  "Firebase",
                ].map((tech) => (
                  <span
                    key={tech}
                    className="border-border/70 bg-muted/40 text-muted-foreground rounded-full border px-2.5 py-1 text-xs"
                  >
                    {tech}
                  </span>
                ))}
              </div>

              <div>
                <h3 className="flex items-center gap-2 text-sm font-medium">
                  <Keyboard className="h-4 w-4" />
                  Keyboard shortcuts
                </h3>
                <dl className="mt-3 grid gap-2 text-sm sm:grid-cols-2">
                  <Shortcut keys={["⌘", "K"]} label="Quick switch" />
                  <Shortcut keys={["Esc"]} label="Close a dialog or palette" />
                  <Shortcut keys={["↵"]} label="Open the highlighted result" />
                  <Shortcut keys={["↑", "↓"]} label="Move through results" />
                </dl>
              </div>

              <div className="border-border/70 border-t pt-4">
                <h3 className="flex items-center gap-2 text-sm font-medium">
                  <Smartphone className="h-4 w-4" />
                  Android app
                </h3>
                {androidRelease ? (
                  <>
                    <p className="text-muted-foreground mt-2 text-xs">
                      Version {androidRelease.version} (build{" "}
                      {androidRelease.versionCode}) · {androidRelease.sizeLabel}
                    </p>
                    {androidRelease.ready ? (
                      <Button asChild size="sm" className="mt-3">
                        <a href="/api/android/latest.apk">
                          <Download className="h-4 w-4" />
                          Download APK
                        </a>
                      </Button>
                    ) : (
                      <p className="text-muted-foreground mt-2 text-xs">
                        Release verification pending. The download route returns
                        503 until the signed artifact is published.
                      </p>
                    )}
                    {androidRelease.ready ? (
                      <p className="text-muted-foreground mt-2 font-mono text-[10px] break-all">
                        SHA-256 {androidRelease.sha256.toLowerCase()}
                      </p>
                    ) : null}
                  </>
                ) : (
                  <p className="text-muted-foreground mt-2 text-xs">
                    Android release metadata is not configured.
                  </p>
                )}
              </div>

              <p className="text-muted-foreground border-border/70 border-t pt-4 text-xs">
                Built for focused writing: a calm editor, first-class writing
                assistance, reusable blocks, and a workspace that stays out of
                your way.
              </p>
            </div>
          </SettingsSection>
        </div>
      </div>

      <Dialog open={resetOpen} onOpenChange={setResetOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Reset preferences?</DialogTitle>
            <DialogDescription>
              Theme, accent, editor typography, and writing settings return to
              their defaults. Your prompts and blocks are not affected.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button variant="outline" onClick={() => setResetOpen(false)}>
              Cancel
            </Button>
            <Button onClick={handleReset}>Reset preferences</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}

function SettingsSection({
  id,
  icon: Icon,
  title,
  description,
  children,
}: {
  id: string;
  icon: typeof User;
  title: string;
  description: string;
  children: ReactNode;
}) {
  return (
    <section id={id} className="glass-panel scroll-mt-8 rounded-2xl p-5 sm:p-6">
      <div className="mb-5 flex items-start gap-3">
        <span className="bg-primary/10 text-primary flex h-9 w-9 shrink-0 items-center justify-center rounded-xl">
          <Icon className="h-4 w-4" />
        </span>
        <div>
          <h2 className="text-base font-semibold tracking-tight">{title}</h2>
          <p className="text-muted-foreground mt-0.5 text-xs">{description}</p>
        </div>
      </div>
      {children}
    </section>
  );
}

function SettingLabel({
  title,
  description,
  value,
}: {
  title: string;
  description: string;
  value?: string;
}) {
  return (
    <div className="flex items-start justify-between gap-3">
      <div>
        <p className="text-sm font-medium">{title}</p>
        <p className="text-muted-foreground mt-0.5 text-xs">{description}</p>
      </div>
      {value ? (
        <span className="bg-muted/60 text-muted-foreground rounded-md px-2 py-0.5 font-mono text-xs tabular-nums">
          {value}
        </span>
      ) : null}
    </div>
  );
}

function SettingRow({
  title,
  description,
  htmlFor,
  children,
}: {
  title: string;
  description: string;
  htmlFor?: string;
  children: ReactNode;
}) {
  return (
    <div className="flex items-center justify-between gap-4">
      <label htmlFor={htmlFor} className="min-w-0 cursor-default">
        <span className="block text-sm font-medium">{title}</span>
        <span className="text-muted-foreground mt-0.5 block text-xs">
          {description}
        </span>
      </label>
      {children}
    </div>
  );
}

function InfoRow({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="flex items-center justify-between gap-4 py-3 first:pt-0 last:pb-0">
      <dt className="text-muted-foreground">{label}</dt>
      <dd className="max-w-[60%] truncate text-right font-medium">
        {children}
      </dd>
    </div>
  );
}

function Shortcut({ keys, label }: { keys: string[]; label: string }) {
  return (
    <div className="flex items-center justify-between gap-3">
      <dt className="text-muted-foreground text-xs">{label}</dt>
      <dd className="flex gap-1">
        {keys.map((key) => (
          <kbd
            key={key}
            className="border-border/80 bg-muted/60 text-foreground rounded border px-1.5 py-0.5 font-mono text-[11px] shadow-sm"
          >
            {key}
          </kbd>
        ))}
      </dd>
    </div>
  );
}

/** Miniature window illustration for the theme cards. */
function ThemePreview({ theme }: { theme: Theme }) {
  if (theme === "system") {
    return (
      <div className="border-border/70 flex h-12 overflow-hidden rounded-lg border sm:h-16">
        <PreviewPane dark={false} className="rounded-none border-0 border-r" />
        <PreviewPane dark className="rounded-none border-0" />
      </div>
    );
  }

  return (
    <div className="border-border/70 h-12 overflow-hidden rounded-lg border sm:h-16">
      <PreviewPane dark={theme === "dark"} className="rounded-none border-0" />
    </div>
  );
}

function PreviewPane({
  dark,
  className,
}: {
  dark: boolean;
  className?: string;
}) {
  return (
    <div
      className={cn(
        "flex-1 overflow-hidden",
        dark ? "bg-[hsl(245_30%_8%)]" : "bg-[hsl(250_38%_97%)]",
        className,
      )}
    >
      <div
        className={cn(
          "flex h-3.5 items-center gap-1 border-b px-1.5 sm:h-4",
          dark
            ? "border-white/10 bg-white/5"
            : "border-black/5 bg-black/[0.03]",
        )}
      >
        <span className="bg-destructive/70 h-1 w-1 rounded-full" />
        <span className="bg-warning/70 h-1 w-1 rounded-full" />
        <span className="bg-success/70 h-1 w-1 rounded-full" />
      </div>
      <div className="space-y-1.5 p-2">
        <span className="bg-primary/80 block h-1.5 w-8 rounded-full" />
        <span
          className={cn(
            "block h-1 w-12 rounded-full",
            dark ? "bg-white/25" : "bg-black/15",
          )}
        />
        <span
          className={cn(
            "block h-1 w-10 rounded-full",
            dark ? "bg-white/15" : "bg-black/10",
          )}
        />
      </div>
    </div>
  );
}
