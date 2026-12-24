import { type ComponentProps, useId } from "react";
import { cn } from "@/lib/utils";

type InputProps = Omit<ComponentProps<"input">, "id"> & {
  label: string;
  error?: string;
};

export function Input({ label, error, className, ...props }: InputProps) {
  const id = useId();
  const errorId = `${id}-error`;
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-sm font-medium">
        {label}
      </label>
      <input
        {...props}
        id={id}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? errorId : undefined}
        className={cn(
          "h-11 w-full rounded-control border border-line-strong bg-surface px-3.5 placeholder:text-ink-muted disabled:bg-surface-muted aria-invalid:border-danger",
          className,
        )}
      />
      {error && (
        <p id={errorId} className="text-sm text-danger">
          {error}
        </p>
      )}
    </div>
  );
}
