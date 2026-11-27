import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { OFFICIAL_ENTITIES, OFFICIAL_PERSONAL_CHANNELS } from "../app.js";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const rootDir = path.resolve(__dirname, "..");

test("Cloudflare Pages portal contains all 12 official entities with exact verbatim Facebook URLs and excludes retired initiative", () => {
  assert.equal(OFFICIAL_ENTITIES.length, 12);
  assert.ok(OFFICIAL_ENTITIES.every((e) => !e.arName.includes("قاوم")));

  const expected = {
    entity_anfaakum: "https://www.facebook.com/share/1F5YLRSGi3/",
    entity_anti_corruption: "https://www.facebook.com/share/1A6FCxoJ9E/",
    entity_future_leaders_2030: "https://www.facebook.com/share/1EvtTNJhVh/",
    entity_enn_network: "https://www.facebook.com/share/1FF8XmuywA/",
    entity_egypt_without_cancer: "https://www.facebook.com/share/19raZWFkCb/",
    entity_egyptian_leaders_party: "https://www.facebook.com/share/1Pi2QF6DiB/",
    entity_anti_harassment: "https://www.facebook.com/share/19mbMgFbLa/",
    entity_together_for_change: "https://www.facebook.com/share/1G3ZexU8Hb/",
    entity_lessa_eldonia_bkhair: "https://www.facebook.com/share/1HnNqtp8WF/",
    entity_radio_rnn: "https://www.facebook.com/share/1F3uLiC9eb/",
    entity_media_union: "https://www.facebook.com/share/1CFsUGgNnn/",
    entity_tawazon: "https://www.facebook.com/share/14uu4Gy3UJ7/"
  };

  for (const entity of OFFICIAL_ENTITIES) {
    assert.equal(entity.facebookUrl, expected[entity.id], `Mismatch for ${entity.id}`);
  }
  const enn = OFFICIAL_ENTITIES.find((e) => e.id === "entity_enn_network");
  assert.equal(enn.websiteUrl, "https://egyptnownews.com/");
});

test("Cloudflare Pages portal preserves all 6 verified personal channels and zero secrets/msh links/innerHTML", () => {
  assert.equal(OFFICIAL_PERSONAL_CHANNELS.length, 6);

  const files = ["index.html", "styles.css", "app.js", "_headers"];
  for (const file of files) {
    const content = fs.readFileSync(path.join(rootDir, file), "utf8");
    assert.doesNotMatch(content, /msh:\/\//i, `${file} must not expose internal msh:// links`);
    assert.doesNotMatch(content, /B2_APPLICATION_KEY|B2_KEY_ID|PRIVATE KEY|AIza/i, `${file} must not leak secrets`);
    assert.doesNotMatch(content, /innerHTML|outerHTML|document\.write/i, `${file} must avoid unsafe HTML injection`);
  }

  const headers = fs.readFileSync(path.join(rootDir, "_headers"), "utf8");
  assert.match(headers, /Content-Security-Policy:/);
  assert.match(headers, /X-Content-Type-Options:\s*nosniff/);
});
