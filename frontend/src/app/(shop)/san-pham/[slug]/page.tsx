import type { Metadata } from "next";
import { notFound, permanentRedirect } from "next/navigation";
import { AddToCart } from "@/features/cart/add-to-cart";
import { ReviewList } from "@/features/review/review-list";
import { Breadcrumbs } from "@/features/shop/breadcrumbs";
import { getProduct } from "@/features/shop/catalog";
import { CompareButton } from "@/features/shop/compare-button";
import { JsonLd } from "@/features/shop/json-ld";
import { productJsonLd } from "@/features/shop/product-json-ld";
import { Gallery, VariantChoice } from "@/features/shop/product-view";
import { WishButton } from "@/features/shop/wish-button";
import { siteUrl } from "@/lib/site";

type PageProps = { params: Promise<{ slug: string }> };

async function findProduct({ params }: PageProps) {
  const { slug } = await params;
  if (!/^[a-z0-9-]{1,220}$/.test(slug)) {
    notFound();
  }
  const product = await getProduct(slug);
  if (product.slug !== slug) {
    permanentRedirect(`/san-pham/${product.slug}`);
  }
  return product;
}

export async function generateMetadata(props: PageProps): Promise<Metadata> {
  const { name, slug, brandName, description, imageUrls } = await findProduct(props);
  const summary =
    description.replace(/\s+/g, " ").trim().slice(0, 155) ||
    `${name} của ${brandName}: giá, thông số, bảo hành và tình trạng hàng.`;
  const url = siteUrl(`/san-pham/${slug}`);
  return {
    title: name,
    description: summary,
    alternates: { canonical: url },
    openGraph: {
      title: name,
      description: summary,
      url,
      locale: "vi_VN",
      images: imageUrls.slice(0, 1).map((image) => siteUrl(image)),
    },
  };
}

export default async function ProductPage(props: PageProps) {
  const product = await findProduct(props);
  const { name, slug, brandName, description, warrantyMonths, warrantyPolicy } = product;
  return (
    <>
      <JsonLd data={productJsonLd(product, siteUrl)} />
      <Breadcrumbs
        items={[
          { name: "Trang chủ", path: "/" },
          ...product.categories.map((category) => ({
            name: category.name,
            path: `/${category.slug}`,
          })),
          { name, path: `/san-pham/${slug}` },
        ]}
      />
      <div className="mt-6 grid gap-8 lg:grid-cols-2">
        <Gallery name={name} imageUrls={product.imageUrls} />
        <div className="min-w-0">
          <p className="text-ink-muted">{brandName}</p>
          <h1 className="mt-1 text-3xl font-semibold text-balance wrap-anywhere">{name}</h1>
          <VariantChoice
            variants={product.variants}
            action={
              <>
                <AddToCart />
                <div className="mt-3 flex flex-wrap gap-3">
                  <WishButton productId={product.id} path={`/san-pham/${slug}`} />
                  <CompareButton product={{ id: product.id, group: product.compareGroup, name }} />
                </div>
              </>
            }
          />
        </div>
      </div>
      <div className="mt-10 grid gap-8 lg:grid-cols-2">
        {description && (
          <section>
            <h2 className="text-xl font-semibold">Mô tả</h2>
            <p className="mt-3 whitespace-pre-line wrap-anywhere">{description}</p>
          </section>
        )}
        <section>
          <h2 className="text-xl font-semibold">Bảo hành</h2>
          <p className="mt-3">
            {warrantyMonths > 0 ? `Bảo hành ${warrantyMonths} tháng` : "Không có bảo hành"}
          </p>
          {warrantyPolicy && (
            <p className="mt-2 whitespace-pre-line wrap-anywhere">{warrantyPolicy}</p>
          )}
        </section>
      </div>
      <ReviewList slug={slug} rating={product.rating} />
    </>
  );
}
