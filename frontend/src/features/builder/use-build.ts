import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { usePathname, useSearchParams } from "next/navigation";
import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";
import { type BuildItem, buildQuery, itemText, readBuild, type Slot } from "./build-url";

type Schemas = components["schemas"];
export type BuildCheck = Schemas["BuildCheck"];
export type Finding = Schemas["RuleFinding"];
type Options = Schemas["PageResponsePartOption"];

const PRICE_AGE = 60_000;

export function useBuild() {
  const pathname = usePathname();
  const items = readBuild(new URLSearchParams(useSearchParams()));
  const query = buildQuery(items);
  const check = useQuery({
    queryKey: ["builder", "check", query],
    queryFn: async () => (await http.post<BuildCheck>("/builder/check", { items })).data,
    placeholderData: keepPreviousData,
    refetchInterval: PRICE_AGE,
  });
  // Why: the address holds the build, so it survives a login and a reload.
  function change(next: BuildItem[]) {
    const search = buildQuery(next);
    window.history.replaceState(null, "", search ? `${pathname}?${search}` : pathname);
  }
  return { items, check, change };
}

type Search = { slot: Slot; items: BuildItem[]; q: string; all: boolean; page: number };

export function useParts({ slot, items, q, all, page }: Search) {
  const params = new URLSearchParams({ slot, q, all: String(all), page: String(page) });
  items.forEach((item) => params.append("selected", itemText(item)));
  return useQuery({
    queryKey: ["builder", "parts", params.toString()],
    queryFn: async () => (await http.get<Options>("/builder/parts", { params })).data,
    placeholderData: keepPreviousData,
  });
}
