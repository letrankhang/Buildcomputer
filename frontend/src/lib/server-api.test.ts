import { DynamicServerError } from "next/dist/client/components/hooks-server-context";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { ApiError } from "./api-error";
import { serverFetch } from "./server-api";

const fetchMock = vi.fn<typeof fetch>();

beforeEach(() => {
  vi.stubGlobal("fetch", fetchMock);
  vi.stubEnv("API_INTERNAL_URL", "http://api:8080");
});
afterEach(() => {
  vi.unstubAllGlobals();
  vi.unstubAllEnvs();
  fetchMock.mockReset();
});

it("serverFetch passes revalidate and tags to fetch", async () => {
  fetchMock.mockResolvedValue(Response.json({ status: "UP" }));
  const body = await serverFetch<{ status: string }>("/status", {
    revalidate: 60,
    tags: ["status"],
  });
  expect(body).toEqual({ status: "UP" });
  expect(fetchMock).toHaveBeenCalledWith(
    "http://api:8080/api/v1/status",
    expect.objectContaining({ next: { revalidate: 60, tags: ["status"] } }),
  );
});

it("serverFetch throws ApiError on 404", async () => {
  fetchMock.mockResolvedValue(
    Response.json({ code: "NOT_FOUND", detail: "Không tìm thấy", errors: [] }, { status: 404 }),
  );
  const error = await serverFetch("/nope").catch((e: unknown) => e);
  expect(error).toBeInstanceOf(ApiError);
  expect(error).toMatchObject({ status: 404, code: "NOT_FOUND" });
});

it("serverFetch throws ApiError when the API is unreachable or answers HTML", async () => {
  fetchMock.mockRejectedValueOnce(new TypeError("fetch failed"));
  expect(await serverFetch("/status").catch((e: unknown) => e)).toMatchObject({
    code: "NETWORK_ERROR",
  });
  fetchMock.mockResolvedValueOnce(new Response("<h1>502</h1>", { status: 502 }));
  expect(await serverFetch("/status").catch((e: unknown) => e)).toMatchObject({
    code: "UNAVAILABLE",
  });
});

it("serverFetch lets Next.js switch the page to dynamic rendering", async () => {
  const signal = new DynamicServerError("revalidate: 0");
  fetchMock.mockRejectedValue(signal);
  expect(await serverFetch("/status").catch((e: unknown) => e)).toBe(signal);
});
