import { type ComponentProps, useId } from "react";

type ImageInputProps = Omit<ComponentProps<"input">, "type" | "id"> & {
  label: string;
  error?: string;
};

export function ImageInput({ label, error, ...props }: ImageInputProps) {
  const id = useId();
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-sm font-medium">
        {label}
      </label>
      <input
        {...props}
        id={id}
        type="file"
        accept="image/jpeg,image/png"
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        className="w-full rounded-control border border-line-strong bg-surface p-2"
      />
      {error && (
        <p id={`${id}-error`} className="text-sm text-danger">
          {error}
        </p>
      )}
    </div>
  );
}
