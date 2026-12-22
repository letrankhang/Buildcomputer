import { expect, it } from "vitest";
import { bannerSchema } from "./schema";

const banner = {
  title: "Tết",
  link: "/khuyen-mai",
  position: "1",
  active: true,
  startsAt: "",
  endsAt: "",
  image: undefined,
};

it("accepts a banner without times and reads times as Vietnam time", () => {
  expect(bannerSchema.parse(banner)).toMatchObject({ position: 1, startsAt: undefined });
  expect(bannerSchema.parse({ ...banner, startsAt: "2030-01-01T07:00" }).startsAt).toBe(
    "2030-01-01T00:00:00.000Z",
  );
});

it.each(["https://evil.example", "//evil.example", "/\\evil.example", "khuyen-mai"])(
  "refuses the link %s",
  (link) => {
    expect(bannerSchema.safeParse({ ...banner, link }).success).toBe(false);
  },
);

it("refuses an end before the start", () => {
  const times = { startsAt: "2030-01-02T00:00", endsAt: "2030-01-01T00:00" };
  expect(bannerSchema.safeParse({ ...banner, ...times }).success).toBe(false);
});
