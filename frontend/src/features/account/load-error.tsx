import { Button } from "@/components/ui/button";
import { errorMessage } from "@/features/auth/form-error";

export function LoadError({ error, retry }: { error: Error; retry: () => void }) {
  return (
    <div role="alert" className="mt-4 flex flex-wrap items-center gap-3">
      <p className="text-danger">{errorMessage(error)}</p>
      <Button variant="secondary" size="sm" onClick={retry}>
        Thử lại
      </Button>
    </div>
  );
}
