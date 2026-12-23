import { type QueryKey, useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { refreshSession, useSession } from "./session";

const FIRST_WAIT = 1_000;
const LONGEST_WAIT = 30_000;
const LOGIN_NEEDED = 4401;

const LIVE_REFRESH = 60_000;
const CUT_OFF_REFRESH = 5_000;

export function useLiveChanges(queryKey: QueryKey, enabled = true): number {
  const queryClient = useQueryClient();
  const token = useSession((session) => session.accessToken);
  const [isLive, setLive] = useState(false);

  useEffect(() => {
    if (!enabled || !token) {
      return;
    }
    const accessToken = token;
    let socket: WebSocket;
    let timer: ReturnType<typeof setTimeout>;
    let wait = FIRST_WAIT;
    let stopped = false;

    function openAgain() {
      timer = setTimeout(open, wait);
      wait = Math.min(wait * 2, LONGEST_WAIT);
    }

    function open() {
      socket = new WebSocket(`${window.location.origin.replace(/^http/, "ws")}/api/v1/chat`);
      socket.onopen = () => socket.send(accessToken);
      socket.onmessage = () => {
        wait = FIRST_WAIT;
        setLive(true);
        void queryClient.invalidateQueries({ queryKey });
      };
      socket.onclose = ({ code }) => {
        setLive(false);
        if (stopped) {
          return;
        }
        if (code === LOGIN_NEEDED) {
          refreshSession().catch(openAgain);
        } else {
          openAgain();
        }
      };
    }

    open();
    return () => {
      stopped = true;
      clearTimeout(timer);
      socket.close();
    };
  }, [enabled, token, queryClient, queryKey]);

  // Why: some networks block these connections, so the page keeps asking by itself.
  return isLive ? LIVE_REFRESH : CUT_OFF_REFRESH;
}
