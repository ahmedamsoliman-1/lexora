# Lexora

> A personal workspace for writing, improving, organizing, composing, versioning, and reusing prompts and text.

**Write once. Improve it. Reuse everywhere.**

Lexora is a personal workspace for managing prompts, reusable paragraphs,
instructions, templates, snippets, and other pieces of text. It is built around
a focused editor with first-class writing assistance, project-based
organization, reusable blocks, template variables, and a purple/cyan brand
identity.

## Features

### Implemented

- Mobile-first responsive design (sidebar drawer, bottom-sheet panels, touch targets)
- Focused, fast writing editor (TipTap) with inline writing assistance
- Firebase Authentication (email/password, Google with redirect fallback)
- Upstash Redis persistence with user-scoped repositories
- Projects with pin/archive/delete
- Prompts with autosave, tags, favorites, and archive
- Reusable blocks referenced from prompts via `{{block:id}}`
- Template variables via `{{variable_name}}` and a resolution engine
- Copy original or resolved prompts
- Inline spelling/grammar corrections with suggestion popup and issue panel
- Provider-independent writing assistance (LanguageTool-compatible)
- Purple/cyan brand identity with light/dark/system theme toggle
- Full preferences: theme, five accent palettes, editor font size, editor
  width, line height, reduced motion, spellcheck, writing language, and
  automatic checking
- Preferences saved locally for instant startup and mirrored to the user
  profile for cross-device continuity
- ⌘K command palette for pages, projects, recent prompts, and quick actions
- Real favorites for both prompts and blocks
- JSON workspace export (projects, prompts, and blocks)
- Refined glass surfaces, accent-aware ambient gradients, and reduced-motion
  support

### Planned (not yet implemented)

- Full-text global search across prompt and block content (the ⌘K palette
  currently switches between pages, projects, and prompt titles)
- Version history with snapshots and restore (Phase 9)
- Composer workspace (Phase 10)
- Personal dictionary UI
- Markdown export alongside JSON
- Prompt quality analysis

## Architecture

Lexora is a full-stack Next.js application using the App Router and a
Backend-for-Frontend (BFF) pattern.

```
Browser  →  Next.js BFF (Server Components / Route Handlers)  →  Services  →  Repositories  →  Upstash Redis
                                          ↓
                                   Firebase Admin (auth verification)
                                          ↓
                                   Writing Provider (LanguageTool)
```

Browser code never touches Upstash credentials, Firebase Admin credentials, or
writing-provider secrets. Every backend operation resolves the authenticated
Firebase UID from the verified ID token — client-supplied user IDs are never
trusted.

See [`docs/architecture.md`](./docs/architecture.md) for details and
[`docs/master-plan.md`](./docs/master-plan.md) for the full product plan.

## Tech Stack

- **Framework:** Next.js 16 (App Router) + React 19 + TypeScript 5
- **Styling:** Tailwind CSS v4 + shadcn/ui + Lucide icons
- **Auth:** Firebase Authentication (client SDK + Admin SDK)
- **Persistence:** Upstash Redis (REST, `automaticDeserialization: false`)
- **Writing assistance:** LanguageTool-compatible provider abstraction
- **Editor:** TipTap v3 (ProseMirror-based, with decoration plugin)
- **Validation:** Zod v4 (+ `@t3-oss/env-nextjs` for environment variables)
- **Testing:** Vitest + Testing Library + happy-dom
- **Dependency overrides:** `pnpm-workspace.yaml` (see
  [ADR 009](./docs/decisions/009-dependency-overrides.md))

## Prerequisites

- Node.js 20 (see `.nvmrc`)
- pnpm 9+
- A Firebase project with Authentication enabled
- An Upstash Redis database
- (Optional) A LanguageTool-compatible endpoint

## Local Development

1. **Install dependencies**

   ```bash
   nvm use
   pnpm install
   ```

2. **Configure environment variables**

   ```bash
   cp .env.example .env
   ```

   Fill in the values in `.env`. See `.env.example` for descriptions. Phase 0
   runs without any external services — all infrastructure variables are
   optional until later phases.

3. **Run the dev server**

   ```bash
   pnpm dev
   ```

   Open <http://localhost:3000>.

## Development Commands

| Command             | Description                              |
| ------------------- | ---------------------------------------- |
| `pnpm dev`          | Start the dev server                     |
| `pnpm build`        | Production build                         |
| `pnpm start`        | Start the production server              |
| `pnpm lint`         | Run ESLint                               |
| `pnpm lint:fix`     | Auto-fix ESLint issues                   |
| `pnpm format`       | Format the codebase with Prettier        |
| `pnpm format:check` | Check formatting without writing         |
| `pnpm typecheck`    | Run TypeScript type checks               |
| `pnpm test`         | Run the Vitest test suite once           |
| `pnpm test:watch`   | Run Vitest in watch mode                 |

## Firebase Setup

1. Create a project at <https://console.firebase.google.com>.
2. Enable **Authentication** and the sign-in providers you want (email/password
   and Google are the initial providers).
3. Under **Project settings → General → Your apps**, register a web app to get
   the client config values (`apiKey`, `authDomain`, `projectId`, `appId`).
4. Under **Project settings → Service accounts**, generate a new private key
   and use the `project_id`, `client_email`, and `private_key` for the server
   variables.
5. Fill the matching `NEXT_PUBLIC_FIREBASE_*` and `FIREBASE_*` variables in
   `.env`.

## Upstash Setup

1. Create a database at <https://console.upstash.com>.
2. Use the **REST URL** and **REST Token** from the database details page.
3. Fill `UPSTASH_REDIS_REST_URL` and `UPSTASH_REDIS_REST_TOKEN` in `.env`.

## Writing Provider Setup

The default provider is LanguageTool-compatible.

- `WRITING_PROVIDER=languagetool`
- `LANGUAGETOOL_BASE_URL` — base URL of the LanguageTool-compatible API
  (e.g. the public `https://api.languagetool.org/v2` endpoint or a self-hosted
  instance).
- `LANGUAGETOOL_API_KEY` — optional. Only set if your endpoint requires one.

For local development you can run the public LanguageTool API, a self-hosted
LanguageTool server, or simply leave the URL empty and writing assistance will
gracefully report as unavailable without blocking editing.

## Testing

Tests are written with [Vitest](https://vitest.dev) and
[@testing-library/react](https://testing-library.com). Run the suite with:

```bash
pnpm test
```

## Deployment

Lexora targets [Vercel](https://vercel.com).

1. Push the repository to GitHub/GitLab/Bitbucket.
2. Import the project in Vercel.
3. Configure the environment variables from `.env.example` in the Vercel
   project settings.
4. Deploy.

## Project Structure

```
src/
├── app/            # Next.js App Router (pages, layouts, route handlers)
├── components/     # Reusable React components (ui, layout, common, brand, preferences, command)
├── features/       # Feature modules (auth, projects, prompts, blocks, writing, settings, dashboard)
├── hooks/          # React hooks (autosave, writing check)
├── lib/            # Cross-cutting utilities (env, cn, tags, template-parser)
├── schemas/        # Zod schemas for API/runtime validation
├── server/         # Server-only code (auth, repositories, services, redis, writing)
└── types/          # Shared TypeScript types
```

See [`docs/architecture.md`](./docs/architecture.md),
[`docs/decisions/`](./docs/decisions/) (11 ADRs), and
[`docs/master-plan.md`](./docs/master-plan.md) for more.

## License

Private project.
