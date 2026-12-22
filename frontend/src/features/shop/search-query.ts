export const SORTS = {
  NEWEST: "Mới nhất",
  CHEAPEST: "Giá thấp đến cao",
  DEAREST: "Giá cao đến thấp",
} as const;

type Sort = keyof typeof SORTS;
export type SearchParams = Record<string, string | string[] | undefined>;

export type ShopQuery = {
  q: string;
  brand: string[];
  spec: string[];
  minPrice: string;
  maxPrice: string;
  sort: Sort;
  page: number;
};

const LAST_PAGE = 1000;

function many(value: string | string[] | undefined): string[] {
  return [value ?? []].flat().filter(Boolean).slice(0, 50);
}

const first = (value: string | string[] | undefined) => many(value)[0] ?? "";

function price(value: string | string[] | undefined): string {
  const digits = first(value).replace(/[.\s]/g, "");
  return /^\d{1,12}$/.test(digits) ? digits : "";
}

const isSort = (value: string): value is Sort => Object.hasOwn(SORTS, value);

export function readQuery(params: SearchParams): ShopQuery {
  const sort = first(params.sort);
  const page = Number.parseInt(first(params.page), 10);
  return {
    q: first(params.q)
      .replace(/\p{Cc}/gu, " ")
      .trim()
      .slice(0, 100),
    brand: many(params.brand).filter((slug) => slug.length <= 120),
    spec: many(params.spec).filter((choice) => choice.length <= 120),
    minPrice: price(params.minPrice),
    maxPrice: price(params.maxPrice),
    sort: isSort(sort) ? sort : "NEWEST",
    page: page >= 1 ? Math.min(page, LAST_PAGE) : 1,
  };
}

export function isFiltered({ q, brand, spec, minPrice, maxPrice }: ShopQuery): boolean {
  return [q, minPrice, maxPrice].some(Boolean) || brand.length + spec.length > 0;
}

function toParams({ page, sort, ...query }: ShopQuery): URLSearchParams {
  const params = new URLSearchParams();
  for (const [name, value] of Object.entries(query)) {
    for (const each of [value].flat()) {
      if (each) params.append(name, each);
    }
  }
  if (sort !== "NEWEST") params.set("sort", sort);
  if (page > 1) params.set("page", String(page));
  return params;
}

export function pageLink(path: string, query: ShopQuery, page: number): string {
  const params = toParams({ ...query, page }).toString();
  return params ? `${path}?${params}` : path;
}

export function apiQuery(query: ShopQuery, category: string): string {
  const params = toParams(query);
  params.set("category", category);
  params.set("page", String(query.page - 1));
  return params.toString();
}
