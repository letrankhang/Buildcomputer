import { http as mock, HttpResponse } from "msw";
import { setupServer } from "msw/node";
import { afterAll, afterEach, beforeAll, beforeEach, expect, it, vi } from "vitest";
import { http } from "./http";
import {
  followOtherTabs,
  login,
  logout,
  refreshSession,
  restoreSession,
  useSession,
} from "./session";

/** Unsigned tokens in the shape the API sends. `name` keeps tokens of one user apart. */
const token = (name: string, sub = "1") => `h.${btoa(JSON.stringify({ sub, name }))}.s`;
const OLD = token("old");
const NEW = token("new");
const ANONYMOUS = { status: "anonymous", accessToken: null, userId: null } as const;
const signedIn = (accessToken: string, userId = "1") =>
  ({ status: "authenticated", accessToken, userId }) as const;

const server = setupServer();
beforeAll(() => server.listen({ onUnhandledFrame: "error" }));
beforeEach(() => useSession.setState({ status: "loading", accessToken: null, userId: null }));
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

const REFRESH = "*/api/v1/auth/refresh";
const PROBE = "*/api/v1/probe";

const unauthorized = () =>
  HttpResponse.json({ code: "UNAUTHENTICATED", detail: "Vui lòng đăng nhập" }, { status: 401 });

/** An API that accepts only `valid`. Returns how often a new token was requested. */
function api(
  valid: string,
  refresh: () => Response = () => HttpResponse.json({ accessToken: valid }),
) {
  const calls = { refresh: 0, probe: 0 };
  server.use(
    mock.post(REFRESH, () => {
      calls.refresh++;
      return refresh();
    }),
    mock.get(PROBE, ({ request }) => {
      calls.probe++;
      return request.headers.get("Authorization") === `Bearer ${valid}`
        ? HttpResponse.json({ ok: true })
        : unauthorized();
    }),
  );
  return calls;
}

it("refreshes once when several requests get 401 together", async () => {
  useSession.setState(signedIn(OLD));
  const calls = api(NEW);
  const responses = await Promise.all([http.get("/probe"), http.get("/probe"), http.get("/probe")]);
  expect(responses.map((r) => r.status)).toEqual([200, 200, 200]);
  expect(calls.refresh).toBe(1);
  expect(useSession.getState()).toEqual(signedIn(NEW));
});

it("gives up after one retry", async () => {
  useSession.setState(signedIn(OLD));
  const calls = api("never", () => HttpResponse.json({ accessToken: token("also-wrong") }));
  await expect(http.get("/probe")).rejects.toMatchObject({ status: 401 });
  expect(calls).toEqual({ refresh: 1, probe: 2 });
});

it.each([
  ["no session", () => new HttpResponse(null, { status: 204 })],
  ["an ended session", unauthorized],
])("becomes anonymous when the API reports %s", async (_, refresh) => {
  useSession.setState(signedIn(OLD));
  api(NEW, refresh);
  await expect(http.get("/probe")).rejects.toMatchObject({ status: 401, code: "UNAUTHENTICATED" });
  expect(useSession.getState()).toEqual(ANONYMOUS);
});

it("does not log out when the network fails", async () => {
  useSession.setState(signedIn(OLD));
  api(NEW, () => HttpResponse.error());
  await expect(refreshSession()).rejects.toMatchObject({ code: "NETWORK_ERROR" });
  expect(useSession.getState()).toEqual(signedIn(OLD));
});

it("restores the session on page load", async () => {
  api(NEW);
  await restoreSession();
  expect(useSession.getState().status).toBe("authenticated");
});

it("shows the site as anonymous when the API is down on page load", async () => {
  api(NEW, () => HttpResponse.error());
  await restoreSession();
  expect(useSession.getState().status).toBe("anonymous");
});

it("logs in and out without storing the token", async () => {
  server.use(
    mock.post("*/api/v1/auth/login", () => HttpResponse.json({ accessToken: NEW })),
    mock.post("*/api/v1/auth/logout", () => new HttpResponse(null, { status: 204 })),
  );
  await login({ email: "a@example.com", password: "mat-khau" });
  expect(useSession.getState()).toEqual(signedIn(NEW));
  expect(JSON.stringify({ ...localStorage, ...sessionStorage })).not.toContain(NEW);

  await logout();
  expect(useSession.getState()).toEqual(ANONYMOUS);
});

it("does not repeat a request as another user after an account switch", async () => {
  useSession.setState(signedIn(OLD));
  const other = token("other", "2");
  const calls = api(other);
  await expect(http.get("/probe")).rejects.toMatchObject({ status: 401 });
  expect(calls).toEqual({ refresh: 1, probe: 1 });
  expect(useSession.getState()).toEqual(signedIn(other, "2"));
});

it("follows a logout and a login made in another tab", async () => {
  useSession.setState(signedIn(OLD));
  const other = token("other", "2");
  api(other);
  const stop = followOtherTabs();
  const otherTab = new BroadcastChannel("session");
  try {
    otherTab.postMessage("logout");
    await vi.waitFor(() => expect(useSession.getState()).toEqual(ANONYMOUS));
    otherTab.postMessage("login");
    await vi.waitFor(() => expect(useSession.getState()).toEqual(signedIn(other, "2")));
  } finally {
    otherTab.close();
    stop();
  }
});
