import { ChevronDown } from "lucide-react";
import { type ComponentProps, useId } from "react";

type SelectProps = Omit<ComponentProps<"select">, "id"> & {
  label: string;
  error?: string;
};

export function Select({ label, error, children, ...props }: SelectProps) {
  const id = useId();
  const errorId = `${id}-error`;
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-sm font-medium">
        {label}
      </label>
      <div className="relative">
        <select
          {...props}
          id={id}
          aria-invalid={error ? true : undefined}
          aria-describedby={error ? errorId : undefined}
          className="h-11 w-full appearance-none rounded-control border border-line-strong bg-surface pr-10 pl-3.5 aria-invalid:border-danger"
        >
          {children}
        </select>
        <ChevronDown
          aria-hidden
          className="pointer-events-none absolute top-1/2 right-3.5 size-4 -translate-y-1/2"
        />
      </div>
      {error && (
        <p id={errorId} className="text-sm text-danger">
          {error}
        </p>
      )}
    </div>
  );
}
