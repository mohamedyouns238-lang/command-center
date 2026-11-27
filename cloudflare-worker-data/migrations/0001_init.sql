-- Generic JSON document store on Cloudflare D1 (SQLite, free tier).
CREATE TABLE IF NOT EXISTS documents (
  collection TEXT NOT NULL,
  id         TEXT NOT NULL,
  data       TEXT NOT NULL,            -- JSON string
  created_at INTEGER NOT NULL,         -- epoch ms
  updated_at INTEGER NOT NULL,         -- epoch ms
  PRIMARY KEY (collection, id)
);
CREATE INDEX IF NOT EXISTS idx_documents_collection_updated
  ON documents (collection, updated_at DESC);
