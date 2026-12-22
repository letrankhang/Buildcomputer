"use client";

import { Button } from "@/components/ui/button";
import { toast } from "@/components/ui/toaster";
import { type Compared, toggleCompared, useCompareList } from "./compare-list";

export function CompareButton({ product }: { product: Compared }) {
  const chosen = useCompareList(({ products }) => products.some(({ id }) => id === product.id));
  return (
    <Button
      variant="secondary"
      aria-pressed={chosen}
      onClick={() => {
        const problem = toggleCompared(product);
        if (problem) {
          toast.error(problem);
        }
      }}
    >
      {chosen ? "Bỏ so sánh" : "Thêm vào so sánh"}
    </Button>
  );
}
