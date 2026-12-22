import { QueryClient } from "@tanstack/react-query";
import { delay, http as mock, HttpResponse } from "msw";
import { setupServer } from "msw/node";
import { afterAll, afterEach, beforeAll, expect, it, vi } from "vitest";
import { ApiError } from "./api-error";
import { http } from "./http";
import { createQueryClient } from "./query-client";

const server = setupServer();
beforeAll(() => server.listen({ onUnhandledFrame: "error" }));
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

const URL = "*/api/v1/probe";

async function failure(request: Promise<unknown>): Promise<ApiError> {
  const error = await request.then(
    () => undefined,
    (e: unknown) => e,
  );
  expect(error).toBeInstanceOf(ApiError);
  return error as ApiError;
}

it("maps problem+json to ApiError", async () => {
  server.use(
    mock.get(URL, () =>
      HttpResponse.json(
        {
          title: "Không đủ hàng",
          status: 409,
          code: "STOCK_NOT_ENOUGH",
          detail: "SSD 1TB chỉ còn 1 sản phẩm",
          errors: [{ field: "items[0].quantity", message: "Tối đa 1" }],
          requestId: "abc12345",
        },
        { status: 409, headers: { "Content-Type": "application/problem+json" } },
      ),
    ),
  );
  const error = await failure(http.get("/probe"));
  expect(error).toMatchObject({
    status: 409,
    code: "STOCK_NOT_ENOUGH",
    message: "SSD 1TB chỉ còn 1 sản phẩm",
    errors: [{ field: "items[0].quantity", message: "Tối đa 1" }],
    requestId: "abc12345",
  });
});

it("maps an HTML 502 to a friendly ApiError", async () => {
  server.use(mock.get(URL, () => HttpResponse.html("<h1>502 Bad Gateway</h1>", { status: 502 })));
  expect(await failure(http.get("/probe"))).toMatchObject({
    status: 502,
    code: "UNAVAILABLE",
    message: "Hệ thống đang bận, vui lòng thử lại sau",
    errors: [],
  });
});

it("maps network failure and timeout to ApiError", async () => {
  const expected = {
    status: 0,
    code: "NETWORK_ERROR",
    message: "Không kết nối được, vui lòng kiểm tra mạng",
  };
  server.use(mock.get(URL, () => HttpResponse.error()));
  expect(await failure(http.get("/probe"))).toMatchObject(expected);

  server.use(
    mock.get(URL, async () => {
      await delay(500);
      return HttpResponse.json({});
    }),
  );
  expect(await failure(http.get("/probe", { timeout: 20 }))).toMatchObject(expected);
});

it.each([
  [404, 1],
  [503, 3],
  [0, 3],
])("retries status %i in react-query: %i calls", async (status, calls) => {
  const client: QueryClient = createQueryClient();
  const queryFn = vi.fn().mockRejectedValue(new ApiError({ status, code: "X", message: "x" }));
  await expect(
    client.fetchQuery({ queryKey: ["probe"], queryFn, retryDelay: 0 }),
  ).rejects.toThrow();
  expect(queryFn).toHaveBeenCalledTimes(calls);
});
