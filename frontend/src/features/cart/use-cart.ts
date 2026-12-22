import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "@/components/ui/toaster";
import { errorMessage } from "@/lib/form-error";
import { useSession } from "@/lib/session";
import { type Cart, getCart, mergeGuestCart } from "./api";

const cartKey = (userId: string | null) => ["cart", userId];

let mergedFor: string | null = null;

async function loadCart(userId: string | null): Promise<Cart> {
  if (userId !== mergedFor) {
    if (userId !== null && (await mergeGuestCart()).reduced) {
      toast.info("Một số sản phẩm đã hết hoặc không đủ hàng nên không được thêm hết vào giỏ");
    }
    mergedFor = userId;
  }
  return getCart();
}

export function useCart() {
  const { status, userId } = useSession();
  return useQuery({
    queryKey: cartKey(userId),
    queryFn: () => loadCart(userId),
    enabled: status !== "loading",
  });
}

export function useCartChange<T>(change: (input: T) => Promise<Cart>, done?: string) {
  const queryClient = useQueryClient();
  const userId = useSession((session) => session.userId);
  return useMutation({
    mutationFn: change,
    onSuccess: async (cart) => {
      await queryClient.cancelQueries({ queryKey: cartKey(userId) });
      const before = queryClient.getQueryData<Cart>(cartKey(userId));
      queryClient.setQueryData(cartKey(userId), cart);
      if (done) {
        toast.success(done);
      } else if (before && cart.assemblies.length < before.assemblies.length) {
        toast.info("Bộ máy thiếu linh kiện nên dịch vụ lắp ráp đã được gỡ khỏi giỏ");
      }
    },
    onError: (error) => {
      toast.error(errorMessage(error));
      void queryClient.invalidateQueries({ queryKey: cartKey(userId) });
    },
  });
}
