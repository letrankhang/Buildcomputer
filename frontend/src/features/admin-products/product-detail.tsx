"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { ConfirmDelete } from "@/components/ui/confirm-delete";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { LoadError } from "@/components/ui/load-error";
import { toast } from "@/components/ui/toaster";
import { formatDateTime, formatMoney } from "@/lib/format";
import {
  deleteProduct,
  deleteVariant,
  getProduct,
  getSpecs,
  type Product,
  productKey,
  productsKey,
  type Spec,
  specsKey,
  type Variant,
} from "./api";
import { ProductForm } from "./product-form";
import { ProductImages } from "./product-images";
import { VariantForm } from "./variant-form";

export function ProductDetail({ id }: { id: number }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const product = useQuery({ queryKey: productKey(id), queryFn: () => getProduct(id) });
  if (product.error) {
    return <LoadError error={product.error} retry={() => void product.refetch()} />;
  }
  if (!product.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  const { name, version } = product.data;

  return (
    <>
      <Link href="/admin/san-pham" className="text-sm underline">
        Tất cả sản phẩm
      </Link>
      <div className="mt-2 flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold wrap-anywhere">{name}</h1>
        <ConfirmDelete
          name="sản phẩm"
          onDelete={async () => {
            await deleteProduct(id);
            queryClient.removeQueries({ queryKey: productKey(id) });
            void queryClient.invalidateQueries({ queryKey: productsKey });
            router.replace("/admin/san-pham");
          }}
        />
      </div>
      <VariantSection product={product.data} />
      <ProductImages product={product.data} />
      <section aria-labelledby="info" className="mt-10">
        <h2 id="info" className="text-xl font-semibold">
          Thông tin chung
        </h2>
        <ProductForm
          key={version}
          product={product.data}
          onSaved={(saved) => {
            queryClient.setQueryData(productKey(id), saved);
            void queryClient.invalidateQueries({ queryKey: productsKey });
          }}
        />
      </section>
    </>
  );
}

function VariantSection({ product }: { product: Product }) {
  const queryClient = useQueryClient();
  const specs = useQuery({
    queryKey: specsKey(product.categoryId),
    queryFn: () => getSpecs(product.categoryId),
  });

  async function refresh() {
    void queryClient.invalidateQueries({ queryKey: productsKey });
    await queryClient.invalidateQueries({ queryKey: productKey(product.id) });
  }

  return (
    <section aria-labelledby="variants" className="mt-8">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 id="variants" className="text-xl font-semibold">
          Biến thể và giá
        </h2>
        {specs.data && <VariantDialog product={product} specs={specs.data} onSaved={refresh} />}
      </div>
      {specs.error && <LoadError error={specs.error} retry={() => void specs.refetch()} />}
      {product.variants.length === 0 && (
        <p className="mt-4 text-ink-muted">
          Chưa có biến thể nào. Cần ít nhất một biến thể để bán sản phẩm này.
        </p>
      )}
      <ul className="mt-4 flex flex-col">
        {product.variants.map((variant) => (
          <li
            key={variant.id}
            className="flex flex-wrap items-start justify-between gap-2 border-b border-line py-3"
          >
            <VariantSummary variant={variant} />
            <span className="flex gap-2">
              {specs.data && (
                <VariantDialog
                  product={product}
                  specs={specs.data}
                  variant={variant}
                  onSaved={refresh}
                />
              )}
              <ConfirmDelete
                name={variant.sku}
                onDelete={async () => {
                  await deleteVariant(variant.id);
                  await refresh();
                }}
              />
            </span>
          </li>
        ))}
      </ul>
    </section>
  );
}

function VariantSummary({ variant }: { variant: Variant }) {
  const { sku, name, active, price, listPrice, salePrice, saleFrom, saleUntil } = variant;
  return (
    <div className="min-w-0 flex-1 basis-60">
      <p className="font-medium wrap-anywhere">
        {sku}
        {name && `, ${name}`}
        {!active && <span className="font-normal text-ink-muted"> (đang ẩn)</span>}
      </p>
      <p>
        <span>{formatMoney(price)}</span>
        {price < listPrice && (
          <del className="ml-2 text-sm text-ink-muted">{formatMoney(listPrice)}</del>
        )}
      </p>
      {salePrice && saleFrom && saleUntil && (
        <p className="text-sm text-ink-muted">
          Khuyến mãi {formatMoney(salePrice)}, từ {formatDateTime(saleFrom)} đến{" "}
          {formatDateTime(saleUntil)}
        </p>
      )}
    </div>
  );
}

type VariantDialogProps = {
  product: Product;
  specs: Spec[];
  variant?: Variant;
  onSaved: () => Promise<void>;
};

function VariantDialog({ product, specs, variant, onSaved }: VariantDialogProps) {
  const [open, setOpen] = useState(false);
  const last = product.variants.at(-1);
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        {variant ? (
          <Button variant="secondary" size="sm" aria-label={`Sửa ${variant.sku}`}>
            Sửa
          </Button>
        ) : (
          <Button>Thêm biến thể</Button>
        )}
      </DialogTrigger>
      <DialogContent
        title={variant ? `Sửa ${variant.sku}` : "Thêm biến thể"}
        description={
          !variant && last
            ? "Giá niêm yết và thông số được chép từ biến thể gần nhất, bạn chỉ sửa chỗ khác."
            : "Mỗi biến thể có mã SKU, giá và thông số riêng."
        }
      >
        <VariantForm
          productId={product.id}
          specs={specs}
          variant={variant}
          template={last}
          onSaved={() => {
            setOpen(false);
            toast.success("Đã lưu biến thể");
            void onSaved();
          }}
        />
      </DialogContent>
    </Dialog>
  );
}
