import type { Product } from "./catalog";

export function productJsonLd(product: Product, absolute: (path: string) => string): object {
  const url = absolute(`/san-pham/${product.slug}`);
  return {
    "@context": "https://schema.org",
    "@type": "Product",
    name: product.name,
    description: product.description || undefined,
    image: product.imageUrls.map(absolute),
    brand: { "@type": "Brand", name: product.brandName },
    aggregateRating:
      product.rating.count > 0
        ? {
            "@type": "AggregateRating",
            ratingValue: product.rating.average,
            reviewCount: product.rating.count,
          }
        : undefined,
    offers: product.variants.map(({ sku, price, saleUntil, availability }) => ({
      "@type": "Offer",
      sku,
      url,
      price,
      priceCurrency: "VND",
      priceValidUntil: saleUntil?.slice(0, 10),
      availability: `https://schema.org/${availability === "IN_STOCK" ? "InStock" : "OutOfStock"}`,
    })),
  };
}
