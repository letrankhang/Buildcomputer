import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "@/components/ui/toaster";
import type { components } from "@/lib/api-types";
import { errorMessage } from "@/lib/form-error";
import { http } from "@/lib/http";
import type { BuildItem } from "./build-url";

type Schemas = components["schemas"];
export type SavedBuild = Schemas["SavedBuild"];

export const savedKey = ["builds"];
export const templatesKey = ["admin", "build-templates"];

export async function saveBuild(name: string, items: BuildItem[], id?: number) {
  const body = { name, items };
  return id
    ? (await http.put<SavedBuild>(`/builds/${id}`, body)).data
    : (await http.post<SavedBuild>("/builds", body)).data;
}

export function useBuildChange<T>(change: (input: T) => Promise<unknown>, done: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: change,
    onSuccess: () => {
      toast.success(done);
      void queryClient.invalidateQueries({ queryKey: savedKey });
    },
    onError: (error) => toast.error(errorMessage(error)),
  });
}
