import Link from "next/link";
import { type ReactNode, useId } from "react";
import type { components } from "@/lib/api-types";

export type Slot = components["schemas"]["BuildItem"]["slot"];
type Parts = Partial<Record<Slot, number>>;

const STEPS: Slot[] = ["CASE", "MAINBOARD", "PSU", "CPU", "RAM", "STORAGE", "COOLER", "GPU"];
const MAX_STICKS = 4;

const METALS = {
  silver: ["#f7f7f9", "#a9a9b0"],
  steel: ["#d2d2d7", "#7c7c82"],
  graphite: ["#6e6e73", "#3a3a3c"],
  board: ["#1f7a59", "#0f4a36"],
  gold: ["#f0c76d", "#b9842a"],
  frame: ["#dcdce1", "#8e8e94"],
  chamber: ["#2c2c2e", "#0f0f10"],
};

const CLOSE_UPS: Record<Slot, string> = {
  CPU: "138 94 118 118",
  MAINBOARD: "54 54 388 382",
  RAM: "278 66 148 176",
  GPU: "44 250 392 196",
  STORAGE: "120 200 142 118",
  COOLER: "456 74 144 152",
  PSU: "52 402 220 192",
  CASE: "0 0 640 620",
};

type MachineProps = {
  parts: Parts;
  links?: Record<Slot, string>;
  viewBox?: string;
  className?: string;
};

export function PartPicture({ slot, className }: { slot: Slot; className?: string }) {
  return (
    <Machine
      parts={{ [slot]: slot === "RAM" ? MAX_STICKS : 1 }}
      viewBox={CLOSE_UPS[slot]}
      className={className}
    />
  );
}

export function Machine({ parts, links, viewBox = "0 0 640 620", className }: MachineProps) {
  const id = useId();
  const metal = (name: keyof typeof METALS) => `url(#${id}${name})`;
  const part = (slot: Slot, drawing: ReactNode) => {
    if (!parts[slot]) {
      return null;
    }
    const group = (
      <g data-part={slot} style={{ "--step": STEPS.indexOf(slot) } as object}>
        {drawing}
      </g>
    );
    return links ? (
      <Link href={links[slot]} data-pick={slot} tabIndex={-1}>
        {group}
      </Link>
    ) : (
      group
    );
  };
  const sticks = Math.min(parts.RAM ?? 0, MAX_STICKS);
  const drives = Math.min(parts.STORAGE ?? 0, 2);
  const fan = (x: number, y: number, radius: number) => (
    <g key={`${x}-${y}`} transform={`translate(${x} ${y}) scale(${radius / 50})`}>
      <circle r="50" fill={metal("chamber")} stroke="#8e8e93" strokeWidth="1.5" />
      {Array.from({ length: 9 }, (_, blade) => (
        <path
          key={blade}
          d="M0-12C10-18 20-32 14-46 2-48-6-40-4-12z"
          fill={metal("graphite")}
          transform={`rotate(${blade * 40})`}
        />
      ))}
      <circle r="13" fill={metal("steel")} />
    </g>
  );
  return (
    <svg viewBox={viewBox} aria-hidden className={className}>
      <defs>
        {Object.entries(METALS).map(([name, [light, dark]]) => (
          <linearGradient key={name} id={`${id}${name}`} x1="0" y1="0" x2="0.35" y2="1">
            <stop offset="0" stopColor={light} />
            <stop offset="1" stopColor={dark} />
          </linearGradient>
        ))}
      </defs>
      {part(
        "CASE",
        <>
          <path d="M84 584h72v18a6 6 0 0 1-6 6H90a6 6 0 0 1-6-6z" fill={metal("graphite")} />
          <path d="M484 584h72v18a6 6 0 0 1-6 6h-60a6 6 0 0 1-6-6z" fill={metal("graphite")} />
          <rect x="14" y="14" width="612" height="574" rx="44" fill={metal("frame")} />
          <rect x="32" y="32" width="576" height="538" rx="28" fill={metal("chamber")} />
          <path d="M450 52v498" stroke="#ffffff" strokeOpacity="0.08" strokeWidth="2" />
        </>,
      )}
      {part(
        "MAINBOARD",
        <>
          <rect x="62" y="62" width="372" height="366" rx="16" fill={metal("board")} />
          <g fill="none" stroke="#e3b34f" strokeOpacity="0.55" strokeWidth="2">
            <path d="M262 100v150M120 226v46h150M136 226v30h150M330 232v44h70M346 232v28h54" />
            <path d="M152 412h60l14-14h96M152 420h66l14-14h90" />
          </g>
          <rect x="62" y="78" width="46" height="184" rx="8" fill={metal("steel")} />
          <path
            d="M76 94h18v26H76zM76 130h18v16H76zM76 156h18v16H76zM76 182h18v26H76zM76 218h18v26H76z"
            fill="#1d1d1f"
          />
          <rect x="136" y="92" width="122" height="122" rx="12" fill="#1d1d1f" />
          <path
            d="M310 86h12v140h-12zM334 86h12v140h-12zM358 86h12v140h-12zM382 86h12v140h-12z"
            fill="#1d1d1f"
          />
        </>,
      )}
      {part(
        "PSU",
        <>
          <path
            d="M250 486h54c30 0 40-20 40-50v-40M250 510h78c36 0 46-24 46-60v-54"
            fill="none"
            stroke="#636366"
            strokeWidth="9"
          />
          <rect x="62" y="446" width="200" height="104" rx="16" fill={metal("graphite")} />
          {fan(118, 498, 38)}
          <rect x="176" y="478" width="64" height="8" rx="4" fill="#ffffff" fillOpacity="0.7" />
          <rect x="176" y="496" width="40" height="8" rx="4" fill="#ffffff" fillOpacity="0.3" />
        </>,
      )}
      {part(
        "CPU",
        <>
          <rect x="150" y="106" width="94" height="94" rx="6" fill={metal("board")} />
          <path d="M153 112v82M241 112v82" stroke="#e3b34f" strokeWidth="4" strokeDasharray="5 3" />
          <rect x="162" y="118" width="70" height="70" rx="12" fill={metal("silver")} />
          <path
            d="M178 140h38M178 153h38M178 166h20"
            stroke="#6e6e73"
            strokeWidth="4"
            strokeLinecap="round"
          />
        </>,
      )}
      {part(
        "RAM",
        Array.from({ length: sticks }, (_, index) => (
          <g key={index} transform={`translate(${index * 24} 0)`}>
            <rect x="307" y="78" width="18" height="152" rx="5" fill={metal("silver")} />
            <path d="M322 84v140" stroke="#e3b34f" strokeWidth="4" strokeDasharray="5 2" />
          </g>
        )),
      )}
      {part(
        "STORAGE",
        Array.from({ length: drives }, (_, index) => (
          <g key={index} transform={`translate(${index * 134} 0)`}>
            <rect x="130" y="244" width="122" height="30" rx="6" fill={metal("steel")} />
            <rect x="140" y="250" width="40" height="18" rx="4" fill="#1d1d1f" />
            <rect x="188" y="250" width="40" height="18" rx="4" fill="#1d1d1f" />
          </g>
        )),
      )}
      {part(
        "COOLER",
        [150, 294, 438].map((y) => (
          <g key={y}>
            <rect x="466" y={y - 66} width="124" height="132" rx="24" fill={metal("graphite")} />
            {fan(528, y, 54)}
          </g>
        )),
      )}
      {part(
        "GPU",
        <>
          <path d="M112 392h120v13H112z" fill={metal("gold")} />
          <rect x="54" y="292" width="12" height="112" rx="4" fill={metal("steel")} />
          <rect x="68" y="298" width="358" height="98" rx="22" fill={metal("silver")} />
          {[134, 247, 360].map((x) => fan(x, 347, 38))}
        </>,
      )}
    </svg>
  );
}
