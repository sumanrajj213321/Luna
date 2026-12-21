#!/usr/bin/env node
/**
 * Regression tests for prepare-import.mjs.
 * Run: node --test cloudflare/app-data/scripts/prepare-import.test.mjs
 */
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { spawnSync } from "node:child_process";
import { fileURLToPath } from "node:url";

const script = fileURLToPath(new URL("./prepare-import.mjs", import.meta.url));

function runExport(collections) {
  const root = fs.mkdtempSync(path.join(os.tmpdir(), "yuna-d1-test-"));
  const input = path.join(root, "export.json");
  const output = path.join(root, "out");
  fs.writeFileSync(input, JSON.stringify({ projectId: "test-project", collections }));
  const result = spawnSync(process.execPath, [script, input, output], { encoding: "utf8" });
  return { root, output, result };
}

test("preserves large Firestore integers and decodes timestampValue", () => {
  const large = "900719925474099312345";
  const { root, output, result } = runExport({
    users: [{
      name: "projects/test/databases/(default)/documents/users/u1",
      fields: {
        coinBalance: { integerValue: large },
        createdAt: { timestampValue: "2026-12-20T10:20:30.000Z" }
      },
      updateTime: "2026-12-20T10:20:31.000Z"
    }]
  });
  assert.equal(result.status, 0, result.stderr);
  const sql = fs.readFileSync(path.join(output, "batch-0001.sql"), "utf8");
  assert.ok(sql.includes("2026-12-20T10:20:30.000Z"));
  assert.ok(sql.includes(large));
  const summary = JSON.parse(fs.readFileSync(path.join(output, "preflight-summary.json"), "utf8"));
  assert.equal(summary.totalDocuments, 1);
  assert.equal(summary.collections.users, 1);
  fs.rmSync(root, { recursive: true, force: true });
});

test("accepts same document ID under different parent paths", () => {
  const { root, output, result } = runExport({
    messages: [
      { name: "projects/test/databases/(default)/documents/conversations/c1/messages/m1", fields: {} },
      { name: "projects/test/databases/(default)/documents/conversations/c2/messages/m1", fields: {} }
    ]
  });
  assert.equal(result.status, 0, result.stderr);
  const sql = fs.readFileSync(path.join(output, "batch-0001.sql"), "utf8");
  assert.equal((sql.match(/INSERT INTO app_documents/g) ?? []).length, 2);
  fs.rmSync(root, { recursive: true, force: true });
});

test("rejects duplicate full document paths", () => {
  const doc = { name: "projects/test/databases/(default)/documents/users/u1", fields: {} };
  const { root, result } = runExport({ users: [doc, doc] });
  assert.notEqual(result.status, 0);
  assert.match(result.stderr, /Duplicate document path detected/);
  fs.rmSync(root, { recursive: true, force: true });
});

test("uses a deterministic batch ID for identical exports", () => {
  const fixture = {
    users: [{ name: "projects/test/databases/(default)/documents/users/u1", fields: { displayName: { stringValue: "Test" } } }]
  };
  const first = runExport(fixture);
  const second = runExport(fixture);
  assert.equal(first.result.status, 0, first.result.stderr);
  assert.equal(second.result.status, 0, second.result.stderr);
  const a = JSON.parse(fs.readFileSync(path.join(first.output, "preflight-summary.json"), "utf8"));
  const b = JSON.parse(fs.readFileSync(path.join(second.output, "preflight-summary.json"), "utf8"));
  assert.equal(a.batchId, b.batchId);
  assert.equal(a.sha256, b.sha256);
  fs.rmSync(first.root, { recursive: true, force: true });
  fs.rmSync(second.root, { recursive: true, force: true });
});

test("accepts exports with collection arrays at the top level", () => {
  const root = fs.mkdtempSync(path.join(os.tmpdir(), "yuna-d1-direct-"));
  const input = path.join(root, "export.json");
  const output = path.join(root, "out");
  fs.writeFileSync(input, JSON.stringify({
    users: [{ name: "projects/test/databases/(default)/documents/users/u1", fields: {} }],
    rooms: [{ name: "projects/test/databases/(default)/documents/rooms/r1", fields: {} }]
  }));
  const result = spawnSync(process.execPath, [script, input, output], { encoding: "utf8" });
  assert.equal(result.status, 0, result.stderr);
  const summary = JSON.parse(fs.readFileSync(path.join(output, "preflight-summary.json"), "utf8"));
  assert.equal(summary.totalDocuments, 2);
  assert.equal(summary.collections.users, 1);
  assert.equal(summary.collections.rooms, 1);
  fs.rmSync(root, { recursive: true, force: true });
});
