import Image from "next/image";
import Link from "next/link";
import type { Banner } from "./catalog";

export function Banners({ banners }: { banners: Banner[] }) {
  if (banners.length === 0) {
    return null;
  }
  return (
    <ul
      aria-label="Chương trình nổi bật"
      className="mb-8 flex snap-x snap-mandatory gap-4 overflow-x-auto"
    >
      {banners.map(({ id, title, link, imageUrl }, index) => (
        <li key={id} className="w-full shrink-0 snap-start">
          <Link href={link}>
            <Image
              src={imageUrl}
              alt={title}
              width={1600}
              height={600}
              priority={index === 0}
              className="aspect-[8/3] w-full rounded-panel object-cover"
            />
          </Link>
        </li>
      ))}
    </ul>
  );
}
