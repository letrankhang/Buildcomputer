import Link from "next/link";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { formatNumber } from "@/lib/format";
import type { Filters } from "./catalog";
import { isFiltered, type ShopQuery, SORTS } from "./search-query";

type Group = { name: string; label: string; options: Filters["brands"]; chosen: string[] };

export function FilterForm({
  path,
  query,
  filters,
}: {
  path: string;
  query: ShopQuery;
  filters: Filters;
}) {
  const groups: Group[] = [
    { name: "brand", label: "Thương hiệu", options: filters.brands, chosen: query.brand },
    ...filters.specs.map(({ code, label, options }) => ({
      name: "spec",
      label,
      options: options.map((option) => ({ ...option, value: `${code}:${option.value}` })),
      chosen: query.spec,
    })),
  ];
  const money = (value: string) => (value ? formatNumber(Number(value)) : "");
  return (
    <details className="open-on-wide">
      <summary className="cursor-pointer rounded-control border border-line-strong bg-surface px-3.5 py-2.5 font-medium">
        Lọc và sắp xếp
      </summary>
      <form
        key={JSON.stringify(query)}
        action={path}
        method="get"
        className="mt-4 flex flex-col gap-6 lg:mt-0"
      >
        <Select label="Sắp xếp" name="sort" defaultValue={query.sort}>
          {Object.entries(SORTS).map(([value, name]) => (
            <option key={value} value={value}>
              {name}
            </option>
          ))}
        </Select>
        <fieldset className="grid grid-cols-2 gap-3">
          <legend className="mb-2 font-medium">Giá</legend>
          <Input
            label="Từ"
            name="minPrice"
            inputMode="numeric"
            defaultValue={money(query.minPrice)}
          />
          <Input
            label="Đến"
            name="maxPrice"
            inputMode="numeric"
            defaultValue={money(query.maxPrice)}
          />
        </fieldset>
        {groups
          .filter(({ options }) => options.length > 0)
          .map(({ name, label, options, chosen }) => (
            <fieldset key={label} className="flex max-h-72 flex-col gap-2 overflow-y-auto">
              <legend className="mb-2 font-medium">{label}</legend>
              {options.map(({ value, text, count }) => (
                <Checkbox
                  key={value}
                  label={`${text} (${count})`}
                  name={name}
                  value={value}
                  defaultChecked={chosen.includes(value)}
                />
              ))}
            </fieldset>
          ))}
        <Button type="submit">Xem kết quả</Button>
        {isFiltered(query) && (
          <Link href={path} className="text-center underline">
            Bỏ hết bộ lọc
          </Link>
        )}
      </form>
    </details>
  );
}
