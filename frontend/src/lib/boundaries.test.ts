// @vitest-environment node
import { cruise, type ICruiseResult, type IForbiddenRuleType } from "dependency-cruiser";
import { expect, it } from "vitest";
import config from "../../.dependency-cruiser.mjs";

it("wrong imports are reported with the way to fix them", async () => {
  const { output } = await cruise(["src"], {
    baseDir: "src/test/boundaries",
    tsPreCompilationDeps: true,
    validate: true,
    ruleSet: { forbidden: config.forbidden as IForbiddenRuleType[] },
  });
  const { violations } = (output as ICruiseResult).summary;
  expect(violations.map(({ rule, from, to }) => `${rule.name}: ${from} -> ${to}`).sort()).toEqual([
    "features-are-separate: src/features/a/one.ts -> src/features/b/two.ts",
    "features-do-not-know-pages: src/features/a/one.ts -> src/app/page.ts",
    "lib-is-the-lowest-layer: src/lib/low.ts -> src/components/box.ts",
    "ui-without-data: src/components/box.ts -> src/features/a/one.ts",
  ]);
  expect(config.forbidden.filter(({ comment }) => !comment.includes("FIX: "))).toEqual([]);
});
