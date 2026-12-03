#!/usr/bin/env node
/**
 * Disposable-account BFF smoke test.
 *
 *   node --env-file=.env scripts/smoke/android-bff-smoke.mjs
 *
 * Creates two throwaway Firebase accounts against the configured project,
 * exercises every BFF route used by the native client (auth failures, CRUD,
 * owner boundaries, resolver errors, export), then deletes all created data,
 * both Firebase users, and every Redis key scoped to their UIDs. Cleanup runs
 * even when an assertion fails.
 *
 * It never prints tokens, cookies, or keys.
 */
import { randomBytes } from "node:crypto";

const BASE = (process.env.LEXORA_BASE_URL ?? "http://localhost:3000").replace(/\/$/, "");
const API_KEY = process.env.NEXT_PUBLIC_FIREBASE_API_KEY;
const UPSTASH_URL = process.env.UPSTASH_REDIS_REST_URL;
const UPSTASH_TOKEN = process.env.UPSTASH_REDIS_REST_TOKEN;

if (!API_KEY) {
  console.error("Missing NEXT_PUBLIC_FIREBASE_API_KEY.");
  process.exit(2);
}

const results = [];
let failures = 0;
const created = {
  users: [],
  cookies: [],
  projectIds: [],
  promptIds: [],
  blockIds: [],
};

function check(name, condition, detail = "") {
  if (condition) {
    results.push(`PASS ${name}`);
  } else {
    failures += 1;
    results.push(`FAIL ${name}${detail ? ` — ${detail}` : ""}`);
  }
}

async function request(method, path, { body, cookie } = {}) {
  const headers = { Accept: "application/json" };
  if (body !== undefined) headers["Content-Type"] = "application/json";
  if (cookie) headers.Cookie = cookie;
  const response = await fetch(`${BASE}${path}`, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
    redirect: "manual",
  });
  const text = await response.text();
  let json = null;
  try {
    json = text ? JSON.parse(text) : null;
  } catch {
    json = null;
  }
  return { status: response.status, json, text, headers: response.headers };
}

async function firebase(method, path, body) {
  const response = await fetch(
    `https://identitytoolkit.googleapis.com/v1/${path}?key=${API_KEY}`,
    {
      method,
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
    },
  );
  const json = await response.json().catch(() => ({}));
  return { status: response.status, json };
}

async function createAccount(label) {
  const email = `lexora.smoke.${Date.now()}.${randomBytes(4).toString("hex")}@gmail.com`;
  const password = `Smoke!${randomBytes(12).toString("base64url")}9`;
  const signUp = await firebase("POST", "accounts:signUp", {
    email,
    password,
    returnSecureToken: true,
  });
  if (signUp.status !== 200 || !signUp.json.idToken) {
    throw new Error(`signUp failed for ${label}: ${signUp.json?.error?.message}`);
  }
  created.users.push({ label, email, password, uid: signUp.json.localId });
  const session = await request("POST", "/api/auth/session", {
    body: { idToken: signUp.json.idToken },
  });
  const setCookie = session.headers.getSetCookie?.()[0] ?? session.headers.get("set-cookie");
  if (session.status !== 200 || !setCookie) {
    throw new Error(`session exchange failed for ${label}: ${session.status}`);
  }
  const cookie = setCookie.split(";")[0];
  created.cookies.push(cookie);
  return { email, password, uid: signUp.json.localId, cookie };
}

async function redis(command) {
  if (!UPSTASH_URL || !UPSTASH_TOKEN) return null;
  const response = await fetch(UPSTASH_URL, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${UPSTASH_TOKEN}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify(command),
  });
  const json = await response.json();
  if (json.error) throw new Error(String(json.error));
  return json.result;
}

async function scanKeys(pattern) {
  if (!UPSTASH_URL || !UPSTASH_TOKEN) return [];
  const keys = [];
  let cursor = "0";
  do {
    const result = await redis(["SCAN", cursor, "MATCH", pattern, "COUNT", "1000"]);
    cursor = String(result[0]);
    keys.push(...result[1]);
  } while (cursor !== "0");
  return keys;
}

async function purgeUserKeys(uid) {
  const keys = await scanKeys(`lexora:v1:*${uid}*`);
  if (keys.length > 0) {
    for (let index = 0; index < keys.length; index += 50) {
      await redis(["DEL", ...keys.slice(index, index + 50)]);
    }
  }
  return keys.length;
}

async function cleanup() {
  // Best-effort API cleanup with each account's cookie.
  for (const cookie of created.cookies) {
    for (const id of created.promptIds) await request("DELETE", `/api/prompts/${id}`, { cookie });
    for (const id of created.blockIds) await request("DELETE", `/api/blocks/${id}`, { cookie });
    for (const id of created.projectIds) await request("DELETE", `/api/projects/${id}`, { cookie });
    await request("DELETE", "/api/auth/session", { cookie });
  }

  if (created.users.length > 0) {
    const { cert, initializeApp, getApps } = await import("firebase-admin/app");
    const { getAuth } = await import("firebase-admin/auth");
    const projectId = process.env.FIREBASE_PROJECT_ID;
    const clientEmail = process.env.FIREBASE_CLIENT_EMAIL;
    const privateKey = process.env.FIREBASE_PRIVATE_KEY?.replace(/\\n/g, "\n");
    if (projectId && clientEmail && privateKey) {
      const app = getApps()[0] ?? initializeApp({ credential: cert({ projectId, clientEmail, privateKey }) });
      const auth = getAuth(app);
      for (const user of created.users) {
        await auth.deleteUser(user.uid).catch(() => {});
      }
    } else {
      results.push("WARN Firebase Admin not configured; users were not deleted.");
    }
  }

  for (const user of created.users) {
    const purged = await purgeUserKeys(user.uid);
    const remaining = await scanKeys(`lexora:v1:*${user.uid}*`);
    check(`cleanup: Redis keys removed for ${user.label}`, remaining.length === 0, `${remaining.length} remain (purged ${purged})`);
  }
}

async function main() {
  const accountA = await createAccount("A");
  const accountB = await createAccount("B");

  // Auth failures.
  check("auth: no cookie is rejected", (await request("GET", "/api/projects")).status === 401);
  check(
    "auth: forged cookie is rejected",
    (await request("GET", "/api/projects", { cookie: "lexora-session=forged" })).status === 401,
  );
  const badSession = await request("POST", "/api/auth/session", { body: { idToken: "nope" } });
  check("auth: invalid idToken is rejected", badSession.status === 401 || badSession.status === 400);

  // Preferences.
  const prefs = await request("GET", "/api/preferences", { cookie: accountA.cookie });
  check("preferences: GET 200", prefs.status === 200 && prefs.json?.preferences);
  const patchedPrefs = await request("PATCH", "/api/preferences", {
    cookie: accountA.cookie,
    body: { theme: "dark", accent: "cyan" },
  });
  check(
    "preferences: PATCH persists",
    patchedPrefs.status === 200 &&
      patchedPrefs.json?.preferences?.theme === "dark" &&
      patchedPrefs.json?.preferences?.accent === "cyan",
  );

  // Project CRUD.
  const project = await request("POST", "/api/projects", {
    cookie: accountA.cookie,
    body: { name: "Smoke Project", description: "Disposable" },
  });
  check("projects: create 201", project.status === 201 && project.json?.project?.id);
  const projectId = project.json?.project?.id;
  if (projectId) created.projectIds.push(projectId);

  const projectList = await request("GET", "/api/projects?archived=true&limit=100", { cookie: accountA.cookie });
  check(
    "projects: list contains created project",
    projectList.status === 200 && projectList.json?.projects?.some((p) => p.id === projectId),
  );

  // The BFF short-circuits `pinned` to the pin action, so fields are patched
  // separately — exactly how the native repository does it.
  const renamedProject = await request("PATCH", `/api/projects/${projectId}`, {
    cookie: accountA.cookie,
    body: { name: "Smoke Project Edited" },
  });
  check(
    "projects: PATCH name",
    renamedProject.status === 200 &&
      renamedProject.json?.project?.name === "Smoke Project Edited",
  );
  const pinnedProject = await request("PATCH", `/api/projects/${projectId}`, {
    cookie: accountA.cookie,
    body: { pinned: true },
  });
  check(
    "projects: PATCH pinned",
    pinnedProject.status === 200 && pinnedProject.json?.project?.pinned === true,
  );

  // Block CRUD.
  const block = await request("POST", "/api/blocks", {
    cookie: accountA.cookie,
    body: { name: "Smoke Block", content: "Reusable smoke text.", tags: ["Smoke"] },
  });
  check("blocks: create 201", block.status === 201 && block.json?.block?.id);
  const blockId = block.json?.block?.id;
  if (blockId) created.blockIds.push(blockId);
  check(
    "blocks: tags normalized",
    block.json?.block?.tags?.length === 1 && block.json.block.tags[0] === "smoke",
  );

  // Prompt CRUD + resolver.
  const prompt = await request("POST", "/api/prompts", {
    cookie: accountA.cookie,
    body: {
      projectId,
      title: "Smoke Prompt",
      content: `Hello {{topic}}\n{{block:${blockId}}}`,
      type: "prompt",
      tags: ["Smoke"],
    },
  });
  check("prompts: create 201", prompt.status === 201 && prompt.json?.prompt?.id);
  const promptId = prompt.json?.prompt?.id;
  if (promptId) created.promptIds.push(promptId);

  const resolved = await request("POST", `/api/prompts/${promptId}/resolve`, {
    cookie: accountA.cookie,
    body: { variables: { topic: "world" } },
  });
  check(
    "resolver: substitutes variable and block",
    resolved.status === 200 &&
      resolved.json?.content?.includes("Hello world") &&
      resolved.json?.content?.includes("Reusable smoke text."),
  );

  const missing = await request("POST", `/api/prompts/${promptId}/resolve`, {
    cookie: accountA.cookie,
    body: { variables: {} },
  });
  check(
    "resolver: reports missing variables",
    missing.status === 200 && missing.json?.missingVariables?.includes("topic"),
  );

  // Circular reference: a block that references itself.
  const circularBlock = await request("POST", "/api/blocks", {
    cookie: accountA.cookie,
    body: { name: "Circular Smoke Block", content: "placeholder" },
  });
  const circularId = circularBlock.json?.block?.id;
  if (circularId) {
    created.blockIds.push(circularId);
    await request("PATCH", `/api/blocks/${circularId}`, {
      cookie: accountA.cookie,
      body: { content: `{{block:${circularId}}}` },
    });
    const circularPrompt = await request("POST", "/api/prompts", {
      cookie: accountA.cookie,
      body: { projectId, title: "Circular Smoke Prompt", content: `{{block:${circularId}}}` },
    });
    const circularPromptId = circularPrompt.json?.prompt?.id;
    if (circularPromptId) created.promptIds.push(circularPromptId);
    const circular = await request("POST", `/api/prompts/${circularPromptId}/resolve`, {
      cookie: accountA.cookie,
      body: { variables: {} },
    });
    check("resolver: circular reference is rejected", circular.status === 422);
  }

  const favorite = await request("PATCH", `/api/prompts/${promptId}`, {
    cookie: accountA.cookie,
    body: { favorite: true },
  });
  check("prompts: favorite PATCH", favorite.status === 200 && favorite.json?.prompt?.favorite === true);

  const archived = await request("PATCH", `/api/prompts/${promptId}`, {
    cookie: accountA.cookie,
    body: { archived: true },
  });
  check("prompts: archive PATCH", archived.status === 200 && archived.json?.prompt?.archived === true);
  const active = await request("GET", "/api/prompts?limit=100", { cookie: accountA.cookie });
  check(
    "prompts: archived prompt hidden from default list",
    active.status === 200 && !active.json?.prompts?.some((p) => p.id === promptId),
  );

  // Owner boundaries.
  for (const [label, path] of [
    ["prompt", `/api/prompts/${promptId}`],
    ["project", `/api/projects/${projectId}`],
    ["block", `/api/blocks/${blockId}`],
  ]) {
    const response = await request("GET", path, { cookie: accountB.cookie });
    check(`owner boundary: B cannot read A's ${label}`, response.status === 404);
  }
  const crossPatch = await request("PATCH", `/api/prompts/${promptId}`, {
    cookie: accountB.cookie,
    body: { title: "stolen" },
  });
  check("owner boundary: B cannot patch A's prompt", crossPatch.status === 404);

  // Intentional validation / not-found errors.
  check(
    "errors: invalid project payload is 422",
    (await request("POST", "/api/projects", { cookie: accountA.cookie, body: {} })).status === 422,
  );
  check(
    "errors: prompt without projectId is 422",
    (await request("POST", "/api/prompts", { cookie: accountA.cookie, body: { title: "x" } })).status === 422,
  );
  check(
    "errors: unknown prompt is 404",
    (await request("GET", "/api/prompts/prm_doesnotexist", { cookie: accountA.cookie })).status === 404,
  );

  // Writing provider may be unavailable; either is a valid contract response.
  const writing = await request("POST", "/api/writing/check", {
    cookie: accountA.cookie,
    body: { text: "This are a smoke test.", language: "en-US" },
  });
  check(
    "writing: check returns 200 or a normalized 503",
    writing.status === 200 || writing.status === 503,
    `status ${writing.status}`,
  );
  if (writing.status === 503) {
    check("writing: 503 has a stable code", writing.json?.code === "WRITING_PROVIDER_UNAVAILABLE");
  }

  // Export.
  const exported = await request("GET", "/api/export", { cookie: accountA.cookie });
  check(
    "export: full workspace JSON",
    exported.status === 200 &&
      exported.json?.meta?.app === "Lexora" &&
      Array.isArray(exported.json?.projects) &&
      Array.isArray(exported.json?.prompts) &&
      Array.isArray(exported.json?.blocks),
  );

  // Delete via API and verify list removal.
  for (const id of created.promptIds) {
    await request("DELETE", `/api/prompts/${id}`, { cookie: accountA.cookie });
  }
  for (const id of created.blockIds) {
    await request("DELETE", `/api/blocks/${id}`, { cookie: accountA.cookie });
  }
  await request("DELETE", `/api/projects/${projectId}`, { cookie: accountA.cookie });
  check(
    "cleanup: deleted project is 404",
    (await request("GET", `/api/projects/${projectId}`, { cookie: accountA.cookie })).status === 404,
  );
  check(
    "cleanup: deleted prompt is 404",
    (await request("GET", `/api/prompts/${promptId}`, { cookie: accountA.cookie })).status === 404,
  );
  check(
    "cleanup: deleted block is 404",
    (await request("GET", `/api/blocks/${blockId}`, { cookie: accountA.cookie })).status === 404,
  );
}

try {
  await main();
} catch (error) {
  failures += 1;
  results.push(`FAIL uncaught — ${error instanceof Error ? error.message : String(error)}`);
} finally {
  try {
    await cleanup();
  } catch (error) {
    failures += 1;
    results.push(`FAIL cleanup — ${error instanceof Error ? error.message : String(error)}`);
  }
  // Verify Firebase users are gone.
  if (created.users.length > 0) {
    for (const user of created.users) {
      const attempt = await firebase("POST", "accounts:signInWithPassword", {
        email: user.email,
        password: user.password,
        returnSecureToken: true,
      });
      const code = attempt.json?.error?.message ?? "";
      check(
        `cleanup: Firebase user removed for ${user.label}`,
        ["EMAIL_NOT_FOUND", "INVALID_LOGIN_CREDENTIALS", "INVALID_PASSWORD"].includes(code),
        `status ${attempt.status} code ${code}`,
      );
    }
  }

  console.log(results.join("\n"));
  console.log(`\n${failures === 0 ? "SMOKE PASS" : `SMOKE FAIL (${failures})`}`);
  process.exit(failures === 0 ? 0 : 1);
}
