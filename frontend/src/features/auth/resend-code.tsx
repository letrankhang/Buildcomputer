"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { errorMessage } from "@/lib/form-error";
import { FormAlert } from "@/components/ui/form-alert";
import { useCountdown } from "./use-countdown";

const WAIT_SECONDS = 60;

export function ResendCode({ onResend }: { onResend: () => Promise<void> }) {
  const { secondsLeft, restart } = useCountdown(WAIT_SECONDS);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string>();
  const waiting = secondsLeft > 0;

  async function resend() {
    setSending(true);
    setError(undefined);
    try {
      await onResend();
      restart();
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
