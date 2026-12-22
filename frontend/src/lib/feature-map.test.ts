// @vitest-environment node
import { readdirSync, readFileSync } from "node:fs";
import { expect, it } from "vitest";

const FIX =
  "FIX: add the missing row to docs/feature-map.md, or the missing tag to the test. Do not remove tests.";
const specs = readdirSync("e2e").filter((file) => file.endsWith(".spec.ts"));
const source = (file: string) => readFileSync(`e2e/${file}`, "utf8");

it("docs/feature-map.md and the end-to-end tests list the same features", () => {
  const map = readFileSync("../docs/feature-map.md", "utf8");
  const listed = [...map.matchAll(/^\| `([a-z0-9-]+)`.*\| (.+?) \|$/gm)].flatMap(
    ([, tag, files = ""]) => [...files.matchAll(/`(.+?)`/g)].map(([, file]) => `${file} @${tag}`),
  );
  const tagged = specs.flatMap((file) =>
    [...new Set(source(file).match(/(?<=")@[a-z0-9-]+(?=")/g))].map((tag) => `${file} ${tag}`),
  );
  expect(tagged.sort(), FIX).toEqual(listed.sort());
});

it("every end-to-end test has a tag", () => {
  const untagged = specs.filter((file) => {
    const tests = source(file).match(/^\s*test\(\s*["`]/gm)?.length;
    return tests !== source(file).match(/\btag: /g)?.length;
  });
  expect(untagged, FIX).toEqual([]);
});
