import test from "node:test";
import assert from "node:assert/strict";
import { handleRequest } from "../src/index.js";

// Minimal in-memory D1 mock supporting the exact statements the worker issues.
function mockDb() {
  const rows = new Map();
  const k = (c, i) => `${c}\u0000${i}`;
  return {
    prepare(sql) {
      let args = [];
      const st = {
        bind(...a) { args = a; return st; },
        async run() {
          if (sql.startsWith("INSERT")) {
            const [c, id, data, ca, ua] = args;
            if (sql.includes("ON CONFLICT") && rows.has(k(c, id))) {
              Object.assign(rows.get(k(c, id)), { data, updated_at: ua });
            } else if (rows.has(k(c, id))) throw new Error("dup");
            else rows.set(k(c, id), { collection: c, id, data, created_at: ca, updated_at: ua });
          } else if (sql.startsWith("DELETE")) rows.delete(k(args[0], args[1]));
          return {};
        },
        async first() { return rows.get(k(args[0], args[1])) || null; },
        async all() {
          let r = [...rows.values()].filter((x) => x.collection === args[0]);
          if (sql.includes("updated_at < ?")) r = r.filter((x) => x.updated_at < args[1]);
          r.sort((a, b) => b.updated_at - a.updated_at);
          return { results: r.slice(0, args[args.length - 1]) };
        }
      };
      return st;
    }
  };
}

const owner = { uid: "OWNER", email: "o@x.com", emailVerified: true };
const env = () => ({
  DB: mockDb(), FIREBASE_PROJECT_ID: "p", OWNER_UID: "OWNER", OWNER_EMAIL: "o@x.com"
});
const opts = (p) => ({ verifyTokenImpl: async (t) => (t === "good" ? p : null) });
const req = (path, method = "GET", body, token = "good") =>
  new Request("https://x.dev" + path, {
    method,
    headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
    body: body ? JSON.stringify(body) : undefined
  });

test("health is public", async () => {
  const r = await handleRequest(new Request("https://x.dev/health"), env());
  assert.equal(r.status, 200);
});

test("rejects missing, invalid and non-owner tokens", async () => {
  const e = env();
  assert.equal((await handleRequest(new Request("https://x.dev/v1/data/a"), e)).status, 401);
  assert.equal((await handleRequest(req("/v1/data/a", "GET", null, "bad"), e, opts(owner))).status, 401);
  const other = { uid: "OTHER", email: "o@x.com", emailVerified: true };
  assert.equal((await handleRequest(req("/v1/data/a"), e, opts(other))).status, 403);
  const unverified = { ...owner, emailVerified: false };
  assert.equal((await handleRequest(req("/v1/data/a"), e, opts(unverified))).status, 403);
});

test("create, get, upsert, list, delete", async () => {
  const e = env(), o = opts(owner);
  const created = await (await handleRequest(req("/v1/data/notes", "POST", { t: "hi" }), e, o)).json();
  assert.ok(created.id);
  const got = await (await handleRequest(req(`/v1/data/notes/${created.id}`), e, o)).json();
  assert.deepEqual(got.data, { t: "hi" });
  const put = await (await handleRequest(req("/v1/data/notes/n1", "PUT", { t: "a" }), e, o)).json();
  assert.equal(put.id, "n1");
  await handleRequest(req("/v1/data/notes/n1", "PUT", { t: "b" }), e, o);
  assert.deepEqual((await (await handleRequest(req("/v1/data/notes/n1"), e, o)).json()).data, { t: "b" });
  const list = await (await handleRequest(req("/v1/data/notes"), e, o)).json();
  assert.equal(list.items.length, 2);
  await handleRequest(req("/v1/data/notes/n1", "DELETE"), e, o);
  assert.equal((await handleRequest(req("/v1/data/notes/n1"), e, o)).status, 404);
});

test("validates names, body shape and size", async () => {
  const e = env(), o = opts(owner);
  assert.equal((await handleRequest(req("/v1/data/bad%20name"), e, o)).status, 400);
  assert.equal((await handleRequest(req("/v1/data/a/b%2Fc"), e, o)).status, 400);
  const arr = new Request("https://x.dev/v1/data/a", {
    method: "POST", headers: { Authorization: "Bearer good" }, body: "[1]"
  });
  assert.equal((await handleRequest(arr, e, o)).status, 400);
  const big = new Request("https://x.dev/v1/data/a", {
    method: "POST", headers: { Authorization: "Bearer good" },
    body: JSON.stringify({ x: "y".repeat(300000) })
  });
  assert.equal((await handleRequest(big, e, o)).status, 413);
});

test("503 when DB not bound", async () => {
  const r = await handleRequest(req("/v1/data/a"), { FIREBASE_PROJECT_ID: "p", OWNER_UID: "OWNER" }, opts(owner));
  assert.equal(r.status, 503);
});
