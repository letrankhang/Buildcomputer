import { useQueryClient } from "@tanstack/react-query";
import { useEffect } from "react";
import { http } from "@/lib/http";
import { chatKey } from "./chat-key";

export function useMarkRead(messageId: number | undefined) {
  const queryClient = useQueryClient();

  useEffect(() => {
    if (messageId !== undefined) {
      http.post("/chat/read", { messageId }).then(
        () => queryClient.invalidateQueries({ queryKey: chatKey }),
        () => undefined,
      );
    }
  }, [messageId, queryClient]);
}
