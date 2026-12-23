import type { Metadata } from "next";
import { RequireLogin } from "@/features/auth/require-login";
import { Wishlist } from "@/features/shop/wishlist";

export const metadata: Metadata = { title: "Sản phẩm yêu thích", robots: { index: false } };

export default function WishlistPage() {
  return (
    <>
      <h1 className="display text-[2rem] sm:text-5xl">Sản phẩm yêu thích</h1>
      <div className="mt-6">
        <RequireLogin>
          <Wishlist />
        </RequireLogin>
      </div>
    </>
  );
}
