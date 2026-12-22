import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "@/components/ui/toaster";
import { errorMessage } from "@/lib/form-error";
import { useSession } from "@/lib/session";
import { getWishlist, setWished, wishlistKey } from "./wishlist-api";

export function useWishlist() {
  const { status, userId } = useSession();
  const queryClient = useQueryClient();
  const key = wishlistKey(userId);
  const list = useQuery({
    queryKey: key,
    queryFn: getWishlist,
    enabled: status === "authenticated",
  });
  const change = useMutation({
    mutationFn: ({ id, wished }: { id: number; wished: boolean }) => setWished(id, wished),
    onSuccess: (cards) => queryClient.setQueryData(key, cards),
    onError: (error) => toast.error(errorMessage(error)),
  });
  return { status, list, change };
}
