import { useId } from "react";

export function Laptop({ className }: { className?: string }) {
  const id = useId();
  return (
    <svg viewBox="0 0 1000 580" aria-hidden className={className}>
      <defs>
        <linearGradient id={`${id}body`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#d2d2d7" />
          <stop offset="1" stopColor="#7c7c82" />
        </linearGradient>
        <linearGradient id={`${id}sky`} x1="0" y1="0" x2="0.6" y2="1">
          <stop offset="0" stopColor="#08281e" />
          <stop offset="1" stopColor="#0a6b47" />
        </linearGradient>
        <linearGradient id={`${id}wave`} x1="0" y1="0" x2="1" y2="0.6">
          <stop offset="0" stopColor="#f0c76d" />
          <stop offset="1" stopColor="#0a6b47" stopOpacity="0.2" />
        </linearGradient>
        <clipPath id={`${id}screen`}>
          <rect x="138" y="24" width="724" height="462" rx="12" />
        </clipPath>
      </defs>
      <rect x="120" y="6" width="760" height="510" rx="28" fill="#1d1d1f" stroke="#6e6e73" />
      <g clipPath={`url(#${id}screen)`}>
        <rect x="138" y="24" width="724" height="462" fill={`url(#${id}sky)`} />
        <path d="M138 420C330 200 520 470 862 130v360H138z" fill={`url(#${id}wave)`} />
        <path
          d="M138 486C380 330 600 520 862 300v190H138z"
          fill={`url(#${id}wave)`}
          fillOpacity="0.7"
        />
      </g>
      <path d="M20 516h960v16c0 22-22 36-50 36H70c-28 0-50-14-50-36z" fill={`url(#${id}body)`} />
      <path d="M420 516h160v6c0 8-8 12-16 12H436c-8 0-16-4-16-12z" fill="#6e6e73" />
    </svg>
  );
}
