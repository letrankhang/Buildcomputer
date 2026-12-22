import { revalidateTag } from "next/cache";
import { afterEach, expect, it, vi } from "vitest";
import { POST } from "./route";

vi.mock("next/cache", () => ({ revalidateTag: vi.fn() }));

afterEach(() => {
  vi.unstubAllEnvs();
  vi.mocked(revalidateTag).mockReset();
});

const call = (secret: string) =>
  POST(
    new Request("http://web/internal/revalidate", {
      method: "POST",
      headers: { "X-Internal-Secret": secret },
    }),
  );

it("drops the shop pages for the API only", async () => {
  vi.stubEnv("REVALIDATE_SECRET", "right");
  expect((await call("wrong")).status).toBe(404);
  expect(revalidateTag).not.toHaveBeenCalled();
  expect((await call("right")).status).toBe(204);
  expect(revalidateTag).toHaveBeenCalledWith("shop", { expire: 0 });
});

it("without a configured secret nobody may call it", async () => {
  vi.stubEnv("REVALIDATE_SECRET", "");
  expect((await call("")).status).toBe(404);
});
