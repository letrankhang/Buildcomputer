import axios from "axios";
import { create } from "zustand";
import { ApiError } from "./api-error";
import type { components } from "./api-types";
import { throwApiError } from "./axios-error";

type LoginRequest = components["schemas"]["LoginRequest"];
type SessionResponse = components["schemas"]["SessionResponse"];

type Session = {
  /** "loading" until the first refresh tells whether this browser has a session. */
  status: "loading" | "anonymous" | "authenticated";
  /** Kept in memory only: never write it to localStorage. */
  accessToken: string | null;
  userId: string | null;
};

export const useSession = create<Session>(() => ({
  status: "loading",
  accessToken: null,
  userId: null,
}));

const auth = axios.create({ baseURL: "/api/v1/auth", timeout: 15_000 });
auth.interceptors.response.use(undefined, throwApiError);

function start(accessToken: string) {
  useSession.setState({ status: "authenticated", accessToken, userId: subject(accessToken) });
}

function end() {
  useSession.setState({ status: "anonymous", accessToken: null, userId: null });
}

/** The user id inside a JWT. Not a security check: the API verifies the signature. */
function subject(jwt: string): string {
  const [, payload = ""] = jwt.split(".");
  const json = atob(payload.replace(/-/g, "+").replace(/_/g, "/"));
  return (JSON.parse(json) as { sub: string }).sub;
}

let otherTabs: BroadcastChannel | null = null;

/** Keeps this tab in step when the user logs in or out in another one. Returns how to stop. */
export function followOtherTabs(): () => void {
  const channel = new BroadcastChannel("session");
  channel.onmessage = ({ data }: MessageEvent<"login" | "logout">) => {
    if (data === "logout") {
      end();
    } else {
      void restoreSession();
    }
  };
  otherTabs = channel;
  return () => {
    channel.close();
    otherTabs = null;
  };
}

/**
 * Tabs share one refresh cookie, and the API ends a session whose token is used twice.
 * So only one tab at a time may touch the cookie.
 */
async function oneTabAtATime<T>(action: () => Promise<T>): Promise<Awaited<T>> {
  // Missing on plain HTTP addresses other than localhost.
  return navigator.locks ? await navigator.locks.request("session", action) : await action();
}

export function login(credentials: LoginRequest): Promise<void> {
  return oneTabAtATime(async () => {
    const { data } = await auth.post<SessionResponse>("/login", credentials);
    start(data.accessToken);
    otherTabs?.postMessage("login");
  });
}

export function logout(): Promise<void> {
  return oneTabAtATime(async () => {
    await auth.post("/logout");
    end();
    otherTabs?.postMessage("logout");
  });
}

let refreshing: Promise<string | null> | null = null;

/** Returns a new access token, or null when the user has to log in. Concurrent callers share one request. */
export function refreshSession(): Promise<string | null> {
  refreshing ??= oneTabAtATime(requestNewToken).finally(() => {
    refreshing = null;
  });
  return refreshing;
}

async function requestNewToken(): Promise<string | null> {
  try {
    const { data, status } = await auth.post<SessionResponse>("/refresh");
    if (status === 204) {
      end();
      return null;
    }
    start(data.accessToken);
    return data.accessToken;
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      end();
      return null;
    }
    throw error;
  }
}

/** Picks up the session this browser has, if any. */
export async function restoreSession(): Promise<void> {
  try {
    await refreshSession();
  } catch {
    // The API is unreachable. The cookie is still there, so a later request can restore the session.
    if (useSession.getState().status === "loading") {
      end();
    }
  }
}
