import type { Metadata } from "next";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/empty-state";
import { connection } from "next/server";
import { AddCombo } from "@/features/cart/add-combo";
import { getPromotions } from "@/features/shop/catalog";
import { Combo, FlashSale } from "@/features/shop/promotions";
import { siteUrl } from "@/lib/site";

export async function generateMetadata(): Promise<Metadata> {
  await connection();
  return {
    title: "Khuyến mãi",
    description: "Flash Sale và combo linh kiện, laptop đang giảm giá.",
    alternates: { canonical: siteUrl("/khuyen-mai") },
  };
}

export default async function PromotionsPage() {
  await connection();
  const { flashSale, combos } = await getPromotions();
  return (
    <>
      <h1 className="display text-[2rem] sm:text-5xl">Khuyến mãi</h1>
      {flashSale.length + combos.length === 0 && (
        <EmptyState text="Hiện chưa có chương trình nào.">
          <Button asChild>
            <Link href="/">Xem sản phẩm mới</Link>
          </Button>
        </EmptyState>
      )}
      {flashSale.length > 0 && (
        <section className="mt-8">
          <h2 className="mb-4 text-2xl font-semibold">Flash Sale</h2>
          <FlashSale offers={flashSale} />
        </section>
      )}
      {combos.length > 0 && (
        <section className="mt-10">
          <h2 className="mb-4 text-2xl font-semibold">Combo</h2>
          <ul className="grid gap-4 md:grid-cols-2">
            {combos.map((combo) => (
              <Combo
                key={combo.id}
                combo={combo}
                action={<AddCombo name={combo.name} products={combo.products} />}
              />
            ))}
          </ul>
        </section>
      )}
    </>
  );
}
