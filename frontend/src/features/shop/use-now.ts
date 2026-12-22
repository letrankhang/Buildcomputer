import { useSyncExternalStore } from "react";

function everySecond(onChange: () => void) {
  const timer = setInterval(onChange, 1000);
  return () => clearInterval(timer);
}

const seconds = () => Math.floor(Date.now() / 1000);

// Why: the server cannot know the time in the browser, so there is none in its page.
export const useNow = () => useSyncExternalStore(everySecond, seconds, () => null);
