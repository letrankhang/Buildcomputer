import type { ImageLoaderProps } from "next/image";

const SIZES = [
  { upTo: 400, name: "s" },
  { upTo: 800, name: "m" },
];

export default function imageLoader({ src, width }: ImageLoaderProps): string {
  const size = SIZES.find(({ upTo }) => width <= upTo);
  return size && src.startsWith("/api/v1/images/")
    ? src.replace(/-l\.jpg$/, `-${size.name}.jpg`)
    : src;
}
