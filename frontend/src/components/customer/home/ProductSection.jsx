import { SectionHeading, QueryState, EmptyState } from '@/components/common/Shared';
import { ProductCard } from '../ProductCard';

export default function ProductSection({
  query,
  eyebrow,
  title,
  description,
  offset = 0,
  limit = 4,
}) {
  const items = (query.data || []).slice(offset, offset + limit);
  // A short catalog needs only one product section, without repeating products.
  if (offset && !query.isPending && !query.isError && !items.length) return null;
  return (
    <section className="home-product-section">
      <SectionHeading eyebrow={eyebrow} title={title} description={description} to="/products" />
      <QueryState query={query} cards>
        {items.length ? (
          <div className="product-grid">
            {items.map((product) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>
        ) : (
          <EmptyState
            title="Trạm đang chuẩn bị những vị ngon"
            description="Sản phẩm sẽ xuất hiện tại đây khi cửa hàng cập nhật."
          />
        )}
      </QueryState>
    </section>
  );
}
