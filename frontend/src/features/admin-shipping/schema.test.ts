import { expect, it } from "vitest";
import { ALL_PROVINCES, ratesSchema } from "./schema";

const fees = (changed: object) => ({
  fees: { ...Object.fromEntries(ALL_PROVINCES.map((province) => [province, ""])), ...changed },
});

it("an empty box means the province is not served, zero means free", () => {
  expect(ratesSchema.parse(fees({ HA_NOI: "30.000", HUE: "0" }))).toEqual([
    { province: "HA_NOI", fee: 30000 },
    { province: "HUE", fee: 0 },
  ]);
});

it.each(["abc", "-1", "200.000.000"])("%s is no fee", (text) => {
  const result = ratesSchema.safeParse(fees({ HUE: text }));
  expect(result.error?.issues[0]?.path).toEqual(["fees", "HUE"]);
});
