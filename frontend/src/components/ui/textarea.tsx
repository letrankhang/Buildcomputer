import { type ComponentProps, useId } from "react";

type TextareaProps = Omit<ComponentProps<"textarea">, "id"> & {
  label: string;
  error?: string;
};

export function Textarea({ label, error, ...props }: TextareaProps) {
  const id = useId();
  const errorId = `${id}-error`;
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-sm font-medium">
        {label}
      </label>
      <textarea
        rows={6}
        {...props}
        id={id}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? errorId : undefined}
        className="w-full rounded-control border border-line-strong bg-surface px-3.5 py-2.5 aria-invalid:border-danger"
      />
      {error && (
        <p id={errorId} className="text-sm text-danger">
          {error}
        </p>
      )}
    </div>
  );
}
