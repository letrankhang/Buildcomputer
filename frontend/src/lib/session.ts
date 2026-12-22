import axios from "axios";
import { create } from "zustand";
import { ApiError } from "./api-error";
import type { components } from "./api-types";
import { throwApiError } from "./axios-error";

type LoginRequest = components["schemas"]["LoginRequest"];
type ConfirmRegistrationRequest = components["schemas"]["ConfirmRegistrationRequest"];
type SessionResponse = components["schemas"]["SessionResponse"];

type Session = {
  status: "loading" | "anonymous" | "authenticated";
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
  useSession.setState({ status: "authenticated", accessToken, userId: claims(accessToken).sub });
}

function end() {
  useSession.setState({ status: "anonymous", accessToken: null, userId: null });
}

// Why: this is no security check; the API verifies the signature.
function claims(jwt: string): { sub: string; permissions?: string[] } {
  const [, payload = ""] = jwt.split(".");
  return JSON.parse(atob(payload.replace(/-/g, "+").replace(/_/g, "/")));
}

export function usePermissions(): string[] {
  const token = useSession((session) => session.accessToken);
  return token ? (claims(token).permissions ?? []) : [];
}

let otherTabs: BroadcastChannel | null = null;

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

// Why: tabs share one cookie, and the API ends a session whose token is used twice.
async function oneTabAtATime<T>(action: () => Promise<T>): Promise<Awaited<T>> {
  // Why: locks are missing on plain HTTP addresses other than localhost.
  return navigator.locks ? await navigator.locks.request("session", action) : await action();
}

export function login(credentials: LoginRequest): Promise<void> {
  return openSession("/login", credentials);
}

export function confirmRegistration(body: ConfirmRegistrationRequest): Promise<void> {
  return openSession("/register/confirm", body);
}

function openSession(path: string, body: unknown): Promise<void> {
  return oneTabAtATime(async () => {
    const { data } = await auth.post<SessionResponse>(path, body);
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

export async function restoreSession(): Promise<void> {
  try {
    await refreshSession();
  } catch {
    // Why: the API is unreachable but the cookie remains, so a later request can restore the session.
    if (useSession.getState().status === "loading") {
      end();
    }
  }
}
