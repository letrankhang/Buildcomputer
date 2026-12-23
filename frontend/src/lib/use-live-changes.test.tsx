import { QueryClientProvider } from "@tanstack/react-query";
import { act, renderHook } from "@testing-library/react";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { createQueryClient } from "./query-client";
import { refreshSession, useSession } from "./session";
import { useLiveChanges } from "./use-live-changes";

vi.mock("./session", async (original) => ({
  ...(await original<typeof import("./session")>()),
  refreshSession: vi.fn(),
}));

class FakeSocket {
  static all: FakeSocket[] = [];
  onopen?: () => void;
  onmessage?: () => void;
  onclose?: (event: { code: number }) => void;
  send = vi.fn();
  close = vi.fn();
  constructor(readonly url: string) {
    FakeSocket.all.push(this);
  }
}

const KEY = ["chat"];

beforeEach(() => {
  vi.useFakeTimers();
  vi.stubGlobal("WebSocket", FakeSocket);
  FakeSocket.all = [];
  useSession.setState({ accessToken: "token" });
  vi.mocked(refreshSession).mockReset();
});

afterEach(() => {
  vi.useRealTimers();
  vi.unstubAllGlobals();
});

function listen() {
  const client = createQueryClient();
  const reload = vi.spyOn(client, "invalidateQueries");
  const hook = renderHook(() => useLiveChanges(KEY), {
    wrapper: ({ children }) => (
      <QueryClientProvider client={client}>{children}</QueryClientProvider>
    ),
  });
  return { ...hook, reload };
}

it("logs in with a message, never in the address", () => {
  listen();
  const [socket] = FakeSocket.all;
  act(() => socket?.onopen?.());
  expect(socket?.send).toHaveBeenCalledWith("token");
  expect(socket?.url).not.toContain("token");
});

it("connects again after a cut and then loads what was missed", () => {
  const { result, reload } = listen();
  act(() => FakeSocket.all[0]?.onmessage?.());
  const calm = result.current;
  act(() => FakeSocket.all[0]?.onclose?.({ code: 1006 }));
  expect(result.current).toBeLessThan(calm);
  act(() => vi.advanceTimersByTime(1_000));
  expect(FakeSocket.all).toHaveLength(2);
  reload.mockClear();
  act(() => FakeSocket.all[1]?.onmessage?.());
  expect(reload).toHaveBeenCalledWith({ queryKey: KEY });
});

it("asks for a new token when the old one ended", () => {
  vi.mocked(refreshSession).mockResolvedValue(undefined as never);
  listen();
  act(() => FakeSocket.all[0]?.onclose?.({ code: 4401 }));
  expect(refreshSession).toHaveBeenCalledOnce();
  act(() => vi.advanceTimersByTime(60_000));
  expect(FakeSocket.all).toHaveLength(1);
});

it("stays closed after leaving the page", () => {
  const { unmount } = listen();
  unmount();
  act(() => FakeSocket.all[0]?.onclose?.({ code: 1000 }));
  act(() => vi.advanceTimersByTime(60_000));
  expect(FakeSocket.all[0]?.close).toHaveBeenCalled();
  expect(FakeSocket.all).toHaveLength(1);
});
