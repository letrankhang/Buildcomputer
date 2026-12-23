import Link from "next/link";
import { cn } from "@/lib/utils";
import type { Comparison } from "./catalog";
import { comparePath } from "./compare-list";
import { AVAILABILITY } from "./labels";
import { Price } from "./price";

export function CompareTable({ products, rows }: Comparison) {
  return (
    <div
      role="region"
      aria-label="Bảng so sánh"
      tabIndex={0}
      className="relative mt-6 overflow-x-auto"
    >
      <table className="w-full min-w-xl table-fixed border-collapse text-left">
        <caption className="sr-only">So sánh {products.map(({ name }) => name).join(", ")}</caption>
        <thead>
          <tr className="align-top">
            <th scope="col" className="w-32 p-3">
              Sản phẩm
            </th>
            {products.map(({ id, name, slug }) => (
              <th key={id} scope="col" className="p-3 wrap-anywhere">
                <Link href={`/san-pham/${slug}`} className="underline">
                  {name}
                </Link>
                {products.length > 1 && (
                  <Link
                    href={comparePath(
                      products.map((each) => each.id).filter((each) => each !== id),
                    )}
                    aria-label={`Bỏ khỏi bảng: ${name}`}
                    className="mt-1 block w-fit py-1 text-sm font-normal text-ink-muted underline"
                  >
                    Bỏ khỏi bảng
                  </Link>
                )}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          <tr className="border-t border-line align-top">
            <th scope="row" className="p-3 font-medium">
              Giá
            </th>
            {products.map((product) => (
              <td key={product.id} className="p-3">
                <Price
                  price={product.price}
                  listPrice={product.listPrice}
                  from={product.severalVariants}
                />
                <p className="text-sm text-ink-muted">{AVAILABILITY[product.availability]}</p>
              </td>
            ))}
          </tr>
          {rows.map(({ label, values, differs }) => (
            <tr
              key={label}
              className={cn("border-t border-line align-top", differs && "bg-surface-muted")}
            >
              <th scope="row" className="p-3 font-medium wrap-anywhere">
                {label}
                {differs && <span className="block text-sm text-ink-muted">Khác nhau</span>}
              </th>
              {products.map(({ id }, index) => (
                <td key={id} className={cn("p-3 wrap-anywhere", differs && "font-medium")}>
                  {values[index] || "Chưa có"}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
