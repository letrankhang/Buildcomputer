import { useId } from "react";
import { cn } from "@/lib/utils";

type NumberTableProps = {
  title: string;
  note?: string;
  empty: string;
  heads: [string, string, string];
  rows: [string, string, string][];
};

export function NumberTable({ title, note, empty, heads, rows }: NumberTableProps) {
  const id = useId();
  return (
    <section aria-labelledby={id} className="mt-10 max-w-4xl">
      <h2 id={id} className="text-xl font-semibold">
        {title}
      </h2>
      {note && <p className="mt-1 text-sm text-ink-muted">{note}</p>}
      {rows.length === 0 ? (
        <p className="mt-3">{empty}</p>
      ) : (
        <table className="mt-3 w-full text-left text-sm sm:text-base">
          <thead className="border-b border-line-strong text-sm">
            <tr>
              {heads.map((head, index) => (
                <th key={head} scope="col" className={cn("py-2", index > 0 && "pl-3 text-right")}>
                  {head}
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="tabular-nums">
            {rows.map((row) => (
              <tr key={row[0]} className="border-b border-line">
                {row.map((cell, index) => (
                  <td
                    key={heads[index]}
                    className={cn("py-2", index > 0 ? "pl-3 text-right" : "wrap-anywhere")}
                  >
                    {cell}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
