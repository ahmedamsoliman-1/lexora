# Lexora → Native Android — Phase 1 Discovery

**Status:** Discovery complete. Phase 2 code generation is blocked on the five
confirmations in §12.
**Repo:** `lexora` @ `be5244a` (main)
**Web baseline:** `pnpm lint` clean · `pnpm typecheck` clean · `pnpm build`
succeeds · `pnpm test` 130/130 passing.

This document is the source-of-truth inventory the native app must mirror. It
records what exists, how it behaves, and where the template requirements do not
match the platform.

---

## 1. What Lexora is

A personal writing workspace: prompts, reusable blocks, projects, tags,
favorites, template variables (`{{name}}`), block references
(`{{block:blk_…}}`), inline spelling/grammar assistance, JSON export, and
preferences. Next.js 16 App Router + React 19, BFF on the server, Firebase Auth,
Upstash Redis, LanguageTool-compatible writing provider.

The browser never holds Redis or Firebase Admin credentials. Every data call
resolves a Firebase UID from a verified httpOnly session cookie; client-supplied
user IDs are never trusted.

---

## 2. User-facing screen inventory

| Screen | Route | Capabilities |
| --- | --- | --- |
| Sign in | `/login` | Email + password, Google, inline error, link to register. No password-reset flow exists. |
| Register | `/register` | Optional display name, email, password (min 8), Google. |
| Auth shell | `(auth)/layout` | Centered card, brand mark, theme toggle; signed-in visitors redirect to `/`. |
| Home / dashboard | `/` | Time-based greeting + first name, 4 stat cards (prompts, active projects, blocks, favorites), 5 recent prompts, up to 5 pinned projects, empty states, quick actions. |
| Prompts | `/prompts` | List of non-archived prompts (title, favorite, archived marker, 200-char excerpt, type, first 3 tags), create dialog (title + project; disabled with no projects). |
| Prompt editor | `/prompts/[id]` | Inline title, tag add/remove, plain-text editor, 800 ms autosave, save status, 800 ms writing check, word count, type label, favorite, archive/restore, delete confirm, copy, “Use” resolver, writing issue panel (desktop aside / mobile bottom sheet), inline suggestion popup. |
| Projects | `/projects` | Card grid (name, pin, description, archived), create dialog. |
| Project detail | `/projects/[id]` | Header (name, pin, description, archived), edit dialog, pin/unpin, archive/restore, delete confirm, prompts in project. |
| Blocks | `/blocks` | List (name, favorite, excerpt, up to 3 tags), create dialog (name, content required, tags). |
| Block editor | `/blocks/[id]` | Inline name, tags, copy `{{block:<id>}}` reference, content editor, 800 ms autosave, word count. **No favorite/archive/delete UI.** |
| Favorites | `/favorites` | Starred prompts and blocks in two sections, counts, empty state. |
| Settings | `/settings` | Account info + sign out; theme (system/light/dark); 5 accents; reduced motion; editor font size 14–24, width, line height, spellcheck, live preview; auto-check writing, 9 writing languages; export JSON; reset preferences; about/version/shortcuts. |
| Command palette | global ⌘K | Navigate (6 pages), actions (new prompt/project/block, cycle theme), projects, 30 most recent prompts; client-side substring filter; arrow/enter navigation. |
| Workspace shell | `(workspace)/layout` | Desktop sidebar, mobile top bar + drawer, max-width content, project list, user footer + sign out. |
| Not found / error / loading | global | Branded 404, workspace error boundary with retry, loading skeleton. |

There are **no** dashboards backed by aggregation endpoints (counts are computed
from list responses), **no** notifications, **no** uploads, **no** attachments,
and **no** media preview of any kind.

---

## 3. API inventory (existing BFF — source of truth)

All routes are same-origin, JSON, and authenticated by the `lexora-session`
cookie. There is no bearer-token mode.

### Auth

| Method | Route | Body | Response |
| --- | --- | --- | --- |
| GET | `/api/auth/session` | — | `{ authenticated, user? }` |
| POST | `/api/auth/session` | `{ idToken }` | `{ authenticated, user }` + `Set-Cookie` |
| DELETE | `/api/auth/session` | — | `{ authenticated: false }` + cookie cleared |

### Projects

| Method | Route | Notes |
| --- | --- | --- |
| GET | `/api/projects?archived=true\|false&limit&cursor` | `{ projects }`; default excludes archived |
| POST | `/api/projects` | `{ name 1–100, description ≤2000, icon ≤50, color #RRGGBB }` → 201 `{ project }` |
| GET | `/api/projects/:id` | `{ project }` |
| PATCH | `/api/projects/:id` | `{ name, description, icon, color, pinned, archived }` |
| DELETE | `/api/projects/:id` | `{ deleted: true }` |

### Prompts

| Method | Route | Notes |
| --- | --- | --- |
| GET | `/api/prompts?projectId&tag&type&favorite&archived&query&limit&cursor` | `{ prompts }`; **`query` is parsed but ignored** |
| POST | `/api/prompts` | `{ projectId, title 1–200, description ≤2000, content ≤200k, type, tags[] }` → 201 |
| GET | `/api/prompts/:id` | `{ prompt }`; also touches “recent” |
| PATCH | `/api/prompts/:id` | `{ title, description, content, type, tags, favorite, pinned, archived, projectId }` |
| DELETE | `/api/prompts/:id` | `{ deleted: true }` |
| POST | `/api/prompts/:id/resolve` | `{ variables? }` → `{ content, detectedVariables, missingBlockIds, missingVariables }` |

### Blocks

| Method | Route | Notes |
| --- | --- | --- |
| GET | `/api/blocks?tag&favorite&limit&cursor` | `{ blocks }` |
| POST | `/api/blocks` | `{ name 1–100, description ≤2000, content ≤200k, tags[] }` |
| GET | `/api/blocks/:id` | `{ block }` |
| PATCH | `/api/blocks/:id` | `{ name, description, content, tags, favorite }` |
| DELETE | `/api/blocks/:id` | `{ deleted: true }` (no web UI calls it) |

### Preferences, writing, export

| Method | Route | Notes |
| --- | --- | --- |
| GET/PATCH | `/api/preferences` | Full or partial preferences object |
| POST | `/api/writing/check` | `{ text 1–50000, language? }` → `{ language, issues[] }`; 429 above 30 checks/min, 503 provider down |
| GET/POST/DELETE | `/api/writing/dictionary` | `{ words }`; add `{ word }`, delete `?word=` |
| GET | `/api/export` | JSON attachment: `meta`, all projects, prompts (incl. archived), blocks |

### Error contract

`{ code, message, details? }`. Codes: `UNAUTHORIZED`, `FORBIDDEN`,
`NOT_FOUND`, `VALIDATION_ERROR`, `CONFLICT`, `RATE_LIMITED`,
`INTERNAL_ERROR`, `AUTH_NOT_CONFIGURED`, `AUTH_INVALID_CREDENTIALS`,
`AUTH_EMAIL_ALREADY_IN_USE`, `AUTH_TOO_MANY_REQUESTS`,
`WRITING_PROVIDER_UNAVAILABLE`, `WRITING_PROVIDER_RATE_LIMITED`,
`PROMPT_BLOCK_NOT_FOUND`, `PROMPT_VARIABLE_MISSING`,
`PROMPT_CIRCULAR_REFERENCE`. Statuses 401/403/404/409/422/429/500/503.
Provider internals are never leaked.

### Pagination and ordering

- `cursor` is an **exclusive millisecond timestamp**, not an offset; responses
  carry **no** `nextCursor`.
- Default `limit` 50 (max used by the web: 1000 for export/dashboard counts).
- Indexes are scored at **creation** time (`userProjects`, `userPrompts`,
  `userBlocks`); editing does not re-score them. Lists are creation-descending.
  “Recent prompts” on the dashboard is therefore creation order, not edit order.
- Type/archived filters are applied **after** the page is read, so a page can
  come back shorter than `limit`.
- Sidebar project order is client-side: pinned first, then name.

---

## 4. Auth model and native implications

```
Browser/Android
  Firebase email+password or Google
        ↓ ID token
POST /api/auth/session  { idToken }
        ↓ Firebase Admin verifyIdToken → createSessionCookie
Set-Cookie: lexora-session=<opaque>; HttpOnly; SameSite=Lax; Path=/; Secure (prod); Max-Age=14d
        ↓ every BFF request
verifySessionCookie(..., checkRevoked=true) → uid
```

- **Session lifetime:** 14 days. The cookie is the session; there is no
  server-side session table.
- **No trusted-device feature exists.** The native equivalent is: persisted
  cookie jar + Firebase refresh token → re-mint the session after cold start
  or expiry.
- **No MFA UI exists in the web app.** Firebase Identity Toolkit can still
  require TOTP if the project is configured for it. The native client will
  implement the challenge defensively: `MFA_REQUIRED` → keep
  `mfaPendingCredential` alive → `accounts:mfa:finalizeSignIn`; a wrong code
  returns inline, keeps the challenge, and never resets to the sign-in form;
  an unavailable MFA status fails closed with Retry.
- **Google sign-in** on Android needs a public **web OAuth client ID**
  (Credential Manager + `signInWithIdp`) or a registered Android app
  (`google-services.json`). Neither is in the repo.
- **Sign-out** = `DELETE /api/auth/session`, clear cookie jar, clear refresh
  token, clear cached user data.
- **Offline cold start** = session check fails → retryable error screen; no
  silent signed-out drop.

**Native storage:** preferences → DataStore. Session cookie + Firebase refresh
token are bearer credentials → Android Keystore-backed encrypted storage (not
plain DataStore, not logs).

---

## 5. Design system (from `src/app/globals.css`)

Tokens are HSL triplets. Light is the default; `.dark` overrides.

| Token | Light | Dark |
| --- | --- | --- |
| background | `250 38% 97%` | `245 30% 6%` |
| foreground | `240 25% 12%` | `240 30% 96%` |
| surface | `0 0% 100%` | `245 28% 10%` |
| surface-hover | `250 38% 97%` | `245 25% 14%` |
| card / popover | `0 0% 100%` | `245 26% 9%` |
| primary | `250 84% 60%` | `255 95% 75%` |
| primary-foreground | `0 0% 100%` | `245 40% 10%` |
| secondary | `250 38% 95%` | `245 25% 16%` |
| muted | `250 30% 94%` | `245 22% 15%` |
| muted-foreground | `245 15% 43%` | `240 15% 62%` |
| accent | `250 80% 96%` | `250 35% 18%` |
| accent-foreground | `250 60% 40%` | `255 80% 85%` |
| destructive / danger | `0 72% 51%` | `0 62% 52%` |
| success | `152 60% 40%` | `152 55% 45%` |
| warning | `35 92% 50%` | `35 90% 55%` |
| border | `250 25% 88%` | `245 20% 18%` |
| input | `250 25% 86%` | `245 20% 22%` |
| ring | `250 84% 60%` | `255 95% 75%` |

Accent palettes (primary / accent / ring; light then dark):

| Accent | Light | Dark |
| --- | --- | --- |
| violet (default) | `250 84 60` / `250 80 96` / `250 84 60` | `255 95 75` / `250 35 18` / `255 95 75` |
| cyan | `192 88 31` / `190 75 95` / `192 88 38` | `188 90 60` / `192 35 18` / `188 90 60` |
| emerald | `158 74 30` / `155 60 95` / `158 74 36` | `154 65 55` / `158 30 17` / `154 65 55` |
| amber | `32 90 40` / `38 90 95` / `32 90 46` | `40 92 62` / `36 30 17` / `40 92 62` |
| rose | `344 78 44` / `344 80 96` / `344 78 50` | `344 90 70` / `344 30 18` / `344 90 70` |

- **Radius:** base `0.75rem` (12 dp); sm 8, md 10, lg 12, xl 16.
- **Typography:** Inter (sans), JetBrains Mono (mono). Page titles 24–36 sp,
  body 14 sp, meta 12 sp, micro 10–11 sp.
- **Elevation:** soft violet-tinted shadows; `glass-panel` = surface at 70%
  opacity, 1 px border at 70%, 20 dp blur.
- **Background:** two fixed radial “aurora” gradients (`--aurora-1/2`, re-tinted
  per accent) over `background`.
- **Brand:** rounded-square mark, purple→cyan gradient
  `#8b5cf6 → #22d3ee`, stylized “L” + secondary stroke; 40×40 viewBox, rx 12.
- **Theme modes:** system/light/dark; reduced-motion preference must override
  animations even when the OS has motion enabled.
- **Editor typography:** font size, line height (1.5/1.7/1.9), max width
  (48rem/64rem/full) are user preferences and must apply live.

---

## 6. Data model

`Project { id prj_, userId, name, description?, icon?, color?, pinned,
archived, createdAt, updatedAt }`

`Prompt { id prm_, userId, projectId, title, description?, content, type,
tags[], favorite, pinned, archived, createdAt, updatedAt }`
Types: `prompt`, `system-prompt`, `agent-prompt`, `template`, `paragraph`,
`snippet`, `instruction`, `note`.

`Block { id blk_, userId, name, description?, content, tags[], favorite,
createdAt, updatedAt }`

Timestamps are UTC ISO-8601. IDs are prefixed ULIDs. Tags are lowercased,
trimmed, `#`-stripped, deduped, sorted. Content is plain text (TipTap is
configured with every rich-text node disabled).

Template grammar: variables `{{ name }}` (`[a-zA-Z_][a-zA-Z0-9_-]*`) and block
references `{{block:<id>}}`; block refs resolve recursively with circular-
reference detection; unresolved refs stay in the output and are reported.

---

## 7. Media and file handling — none

`grep` over `src/` and `docs/` finds **no** uploads, attachments, multipart,
object storage, PDFs, or images beyond the brand SVG. The only binary the
product produces is the JSON export (`GET /api/export`).

Consequences:

- Phase 2’s in-app image/PDF viewer, magic-byte detection, download-integrity
  checks, size caps, and signed-URL redaction have **no product surface** to
  serve. Building them would be dead code that cannot be QA’d against real
  data.
- Recommendation: mark media viewer **N/A** for v1 and revisit if attachments
  become a product feature. (See §12, decision 5.)

---

## 8. Contract quirks and risks the native client must handle

1. **No server-side text search.** `GET /api/prompts?query=` is accepted and
   then dropped; the repository has no query option. The web palette filters
   the 30 most recent prompts client-side. Native parity = client-side filter
   over the loaded page; do not invent a search contract.
2. **Dangling `projectId` after project deletion.** `DELETE /api/projects/:id`
   removes only the project record and index. Its prompts keep the old
   `projectId` and become unreachable from any project page. Native must render
   such prompts gracefully (e.g. “No project”) and must not crash on a missing
   project.
3. **Prompt creation does not validate `projectId`.** The native client should
   restrict selection to known projects.
4. **Shared favorites index.** `userFavorites` holds prompt *and* block IDs;
   type is resolved by key misses. Works, but native should not assume a
   homogeneous list.
5. **Shared tag index** (`tagPrompts`) likewise holds both entity types.
6. **Pagination cursor is a timestamp** and pages may be short after filtering.
   Native needs a “load more” that passes the last item’s `createdAt` ms and
   stops when a page returns fewer than requested or empty.
7. **Editing does not re-score list indexes**, so lists are creation-ordered.
   Do not label them “recently edited”.
8. **Archive semantics:** prompts default to non-archived; `archived=true`
   returns archived only (the service passes the flag through). Projects use
   `archived=true` to *include* archived. The two resources behave differently
   — native repositories must not share a query builder blindly.
9. **Block editor has no favorite/delete UI**, though the API supports both.
   Parity means not adding controls the web does not have (favorite can still
   be toggled from the list if we choose; currently the list only displays it).
10. **Writing check** is best-effort: 429 and 503 are normal states, never
    blocking saves. The dictionary endpoints exist but have no web UI.
11. **No password reset, email verification, or account deletion** flows exist
    in the web app; native must not invent them.
12. **Preferences sync is best-effort** and last-write-wins per full object;
    local values win on a fresh device only when local storage is empty.

---

## 9. Phase 3 distribution constraints

The template assumes a private object bucket plus an admin-credential download
route. Lexora has **no object storage**: persistence is Upstash Redis (REST),
which is unsuitable for 15–30 MB APKs. Firebase Admin is configured but no
storage bucket variable exists.

Deployment target is Vercel (README). Vercel Functions cap response bodies at
**4.5 MB except for streamed responses**, so a Route Handler must return a
`ReadableStream` from private storage rather than buffer the APK. A real APK
still needs a private bucket.

Options to confirm:

1. **Firebase Storage** (recommended): already on the platform; add
   `FIREBASE_STORAGE_BUCKET`, enable Storage, grant the Admin service account
   access; stream through a fixed-object route.
2. **Vercel Blob**: needs `BLOB_READ_WRITE_TOKEN`; the object is public by
   default, which conflicts with “private bucket”.
3. **External S3/R2/GCS**: needs credentials and a new provider dependency.
4. **No backend streaming**: publish the APK on a separate stable URL and have
   the site link to it. This violates the “no redirect / through backend”
   requirement and should only be chosen explicitly.

Also required for Phase 3: the real production origin (the current
`lexora.vercel.app` is a different build — its `/api/*` returns 404), and
approval before any deploy.

---

## 10. Phase 4 readiness on this machine

Available: JDK 17 (Android Studio JBR) and 21, Android SDK platform 36,
build-tools 35/36/37, `adb`, emulator, AVD `Pixel_3a_API_36`, network access to
Google Maven, Gradle 8.14.2, Xcode tooling.

Gaps:

- `java` is not on PATH and the default `node` is an x86_64 binary; builds must
  pin `JAVA_HOME` (Android Studio JBR) and Node 20
  (`~/.nvm/versions/node/v20.20.0`).
- No API 35 system image; API 36 is installed. A cutout device profile must be
  created (Pixel 3a has no cutout) — e.g. Pixel 7 Pro AVD on the API 36 image.
- No production base URL, no disposable test account, no storage bucket.
- No Android app registration in Firebase (needed for Google sign-in unless a
  web OAuth client ID is supplied).

---

## 11. Proposed native mapping (single module, feature packages)

```
app/src/main/java/<pkg>/
  LexoraApp.kt, MainActivity.kt
  core/{network,auth,datastore,designsystem,ui,util}
  feature/{auth,home,prompts,projects,blocks,favorites,settings,palette,writing}
```

- Compose + Material 3, single activity, `enableEdgeToEdge()`, safeDrawing
  insets on content and full-screen auth/loading states; NavigationBar owns its
  own insets.
- Hilt; Retrofit + OkHttp + kotlinx-serialization; OkHttp `CookieJar` backed by
  encrypted storage; Firebase Identity Toolkit REST for email/password and TOTP.
- Repository per resource; UDF ViewModels with `UiState` (loading / content /
  empty / retryable error); no logic in composables.
- DataStore for preferences (mirrored to `/api/preferences`, debounced), Keystore
  for tokens.
- Client-side palette search over loaded lists; “load more” pagination.

---

## 12. Blocking decisions

| # | Decision | Proposed default |
| --- | --- | --- |
| 1 | `PROJECT_NAME` / `APP_NAME` | **Lexora** for both |
| 2 | `PACKAGE_ID` (permanent once published) | **`com.lexora.app`** (alternative: `com.aamsdn.lexora`) |
| 3 | `PRODUCTION_BASE_URL` | **Not found in repo** — `lexora.vercel.app` is a different build; supply the real origin |
| 4 | Google sign-in | Supply the public **web OAuth client ID**, or accept email/password-only v1 |
| 5 | MFA | Implement TOTP defensively regardless; confirm whether the Firebase project has MFA enabled and whether a disposable TOTP-enrolled account can be used for QA |
| 6 | APK storage | **Firebase Storage** (needs bucket name + Storage enabled) |
| 7 | Media viewer | **N/A** — no attachments exist; confirm |

Nothing will be merged to a release branch, deployed, or published until
explicit approval.
