import { ESLint } from "eslint";
import { expect, it } from "vitest";

const eslint = new ESLint();

async function problems(filePath: string, code: string) {
  const [result] = await eslint.lintText(code, { filePath });
  return result?.messages.map(({ ruleId, line, message }) => ({ ruleId, line, message })) ?? [];
}

it.each([
  ["project/why-comments", "src/a.ts", "// Adds one.\nexport const a = 1;\n"],
  ["project/why-comments", "src/a.ts", "/** Why: no blocks. */\nexport const a = 1;\n"],
  [
    "project/server-fetch",
    "src/app/a/page.tsx",
    'import { http } from "@/lib/http";\nexport default http;\n',
  ],
  ["no-restricted-imports", "src/a.ts", 'import axios from "axios";\nexport default axios;\n'],
  ["no-restricted-globals", "src/a.ts", 'localStorage.setItem("a", "b");\n'],
  ["no-restricted-properties", "src/a.ts", 'window.localStorage.setItem("a", "b");\n'],
  ["no-restricted-syntax", "src/a.tsx", "export const A = () => <form onSubmit={() => {}} />;\n"],
  ["no-restricted-syntax", "src/a.ts", "export const a = persist(() => ({}));\n"],
])("%s names the line and the fix", async (ruleId, file, code) => {
  const found = await problems(file, code);
  expect(found).toHaveLength(1);
  expect(found[0]).toMatchObject({ ruleId, line: 1 });
  expect(found[0]?.message).toContain("FIX: ");
});

it("accepts a one-line reason and an explicit form method", async () => {
  const code =
    '// Why: the API is slow.\nexport const A = () => <form method="post" onSubmit={() => {}} />;\n';
  expect(await problems("src/a.tsx", code)).toEqual([]);
});
