#!/usr/bin/env node
/**
 * Convert a Firestore REST-format JSON export into bounded D1 SQL batches.
 * Keeps document fields as JSON text; never converts Firestore integers to JS Number.
 *
 * Usage:
 *   node cloudflare/app-data/scripts/prepare-import.mjs firestore-backup.json ./d1-import
 */
import fs from "node:fs";
import path from "node:path";
import crypto from "node:crypto";

const [input, outputDir] = process.argv.slice(2);
if (!input || !outputDir) {
  console.error("Usage: node prepare-import.mjs <firestore-export.json> <output-dir>");
  process.exit(2);
}

const source = JSON.parse(fs.readFileSync(input, "utf8"));
const collections = source.collections ?? Object.fromEntries(Object.entries(source).filter(([, value]) => Array.isArray(value)));
const sourceDigest = crypto.createHash("sha256").update(fs.readFileSync(input)).digest("hex");
const batchId = "firestore-" + sourceDigest.slice(0, 20);
if (!collections || typeof collections !== "object" || Array.isArray(collections)) {
  throw new Error("Expected a Firestore REST export with a top-level collections object.");
}

const sqlString = value => "'" + String(value ?? "").replaceAll("'", "''") + "'";
const nullable = value => value == null || value === "" ? "NULL" : sqlString(value);
function decodeString(fields, names) {
  for (const name of names) {
    const field = fields?.[name];
    if (field && typeof field === "object") {
      if (typeof field.stringValue === "string") return field.stringValue;
      if (typeof field.referenceValue === "string") return field.referenceValue;
    }
  }
  return null;
}

function decodeTimestamp(fields, names) {
  for (const name of names) {
    const field = fields?.[name];
    const raw = field?.timestampValue;
    if (typeof raw === "string" && !Number.isNaN(Date.parse(raw))) {
      return new Date(raw).toISOString();
    }
    // Some exports store timestamps as ordinary ISO strings.
    if (typeof field?.stringValue === "string" && !Number.isNaN(Date.parse(field.stringValue))) {
      return new Date(field.stringValue).toISOString();
    }
  }
  return null;
}

function documentParts(collectionKey, doc) {
  const resource = doc?.name;
  const marker = "/documents/";
  const index = typeof resource === "string" ? resource.indexOf(marker) : -1;
  if (index < 0) {
    const id = doc?.id ?? doc?.documentId;
    if (typeof id !== "string" || !id) throw new Error("A document is missing its Firestore name/document ID.");
    return { collection: collectionKey, parentPath: "", id };
  }
  const segments = resource.slice(index + marker.length).split("/").filter(Boolean);
  if (segments.length < 2 || segments.length % 2 !== 0) {
    throw new Error("Invalid Firestore document resource path.");
  }
  const id = segments.at(-1);
  const collection = segments.at(-2);
  const parentPath = segments.slice(0, -2).join("/");
  return { collection, parentPath, id };
}

const all = [];
const seen = new Set();
const counts = {};
for (const [collectionKey, docs] of Object.entries(collections)) {
  if (!Array.isArray(docs)) throw new Error("Collection entry is not an array: " + collectionKey);
  counts[collectionKey] = docs.length;
  for (const doc of docs) {
    const { collection, parentPath, id } = documentParts(collectionKey, doc);
    const unique = [collection, parentPath, id].join("\u0000");
    if (seen.has(unique)) throw new Error("Duplicate document path detected; import stopped.");
    seen.add(unique);
    const fields = doc.fields ?? {};
    const body = JSON.stringify(doc);
    const owner = decodeString(fields, ["uid", "userId", "ownerUid", "senderId"]);
    if (!fields || typeof fields !== "object" || Array.isArray(fields)) {
      throw new Error("Document fields must be a Firestore fields object.");
    }
    const created = decodeTimestamp(fields, ["createdAt", "created_at"]);
    const updated = decodeTimestamp(fields, ["updatedAt", "updated_at"]);
    all.push(
      "INSERT INTO app_documents (collection, document_id, parent_path, owner_uid, created_at, updated_at, body_json, source_update_time, migration_batch_id) VALUES (" +
      [collection, id, parentPath, owner, created, updated, body, doc.updateTime ?? null, batchId].map((v, i) => i === 6 ? sqlString(v) : nullable(v)).join(", ") +
      ") ON CONFLICT(collection, parent_path, document_id) DO UPDATE SET owner_uid=excluded.owner_uid, created_at=excluded.created_at, updated_at=excluded.updated_at, body_json=excluded.body_json, source_update_time=excluded.source_update_time, migration_batch_id=excluded.migration_batch_id;"
    );
  }
}

fs.mkdirSync(outputDir, { recursive: true });
const digest = crypto.createHash("sha256").update(all.join("\n")).digest("hex");
const batchHeader =
  "INSERT INTO migration_batches (batch_id, source_project, status, document_count, notes) VALUES (" +
  [batchId, source.projectId ?? "unknown", "staged", all.length, "Prepared locally; validate before cutover."].map(nullable).join(", ") +
  ") ON CONFLICT(batch_id) DO NOTHING;\n";
const chunkSize = 100;
for (let i = 0; i < all.length; i += chunkSize) {
  const statements = all.slice(i, i + chunkSize);
  const file = path.join(outputDir, "batch-" + String(Math.floor(i / chunkSize) + 1).padStart(4, "0") + ".sql");
  fs.writeFileSync(file, (i === 0 ? batchHeader : "") + statements.join("\n") + "\n", { mode: 0o600 });
}
const report = {
  batchId,
  totalDocuments: all.length,
  collections: counts,
  sqlFiles: Math.ceil(all.length / chunkSize),
  chunkSize,
  sha256: digest,
  note: "Counts only; no document fields or personal values are written to this report."
};
fs.writeFileSync(path.join(outputDir, "preflight-summary.json"), JSON.stringify(report, null, 2) + "\n", { mode: 0o600 });
console.log(JSON.stringify(report, null, 2));
