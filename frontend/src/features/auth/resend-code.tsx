"use client";

import { useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { errorMessage } from "./form-error";
import { FormAlert } from "./form-alert";

const WAIT_SECONDS = 60;

export function ResendCode({ onResend }: { onResend: () => Promise<void> }) {
  const [availableAt, setAvailableAt] = useState(() => Date.now() + WAIT_SECONDS * 1000);
  const [now, setNow] = useState(() => Date.now());
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string>();
  const secondsLeft = Math.max(0, Math.ceil((availableAt - now) / 1000));
  const waiting = secondsLeft > 0;

  useEffect(() => {
    if (!waiting) {
      return;
    }
    const timer = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(timer);
  }, [waiting]);

  async function resend() {
    setSending(true);
    setError(undefined);
    try {
      await onResend();
      setNow(Date.now());
      setAvailableAt(Date.now() + WAIT_SECONDS * 1000);
    } catch (cause) {
      setError(errorMessage(cause));
    } finally {
      setSending(false);
    }
  }

  return (
    <>
      <FormAlert message={error} />
      <Button type="button" variant="ghost" loading={sending} disabled={waiting} onClick={resend}>
        {waiting ? `Gửi lại mã sau ${secondsLeft} giây` : "Gửi lại mã"}
      </Button>
    </>
  );
}
