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
      <select
        {...props}
        id={id}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? errorId : undefined}
        className="h-11 w-full rounded-control border border-line-strong bg-surface px-3 aria-invalid:border-danger"
      >
        {children}
      </select>
      {error && (
        <p id={errorId} className="text-sm text-danger">
          {error}
        </p>
      )}
    </div>
  );
}
