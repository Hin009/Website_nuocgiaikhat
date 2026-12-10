import { useState } from 'react';
import { Breadcrumb, QueryState, EmptyState, Pagination } from '@/components/common/Shared';
import { ProductCard } from '@/components/customer/ProductCard';
import { Button } from '@/components/ui/button';
import CatalogBanner from '@/components/customer/catalog/CatalogBanner';
import CatalogFilters from '@/components/customer/catalog/CatalogFilters';
import CatalogToolbar from '@/components/customer/catalog/CatalogToolbar';
import useCatalog from '@/hooks/useCatalog';

export default function CatalogPage() {
  const [mobile, setMobile] = useState(false);
  const {
    products,
    categories,
    filtered,
    current,
    pages,
    brands,
    title,
    values,
    setFilter,
    reset,
  } = useCatalog();
  const { q, category, sort } = values;
  return (
    <div className="container catalog-page">
      <Breadcrumb items={[{ label: 'Sản phẩm' }]} />
      <CatalogBanner title={title} products={products.data || []} />
      <div className="catalog-categories" aria-label="Chọn nhanh danh mục">
        <button type="button" aria-pressed={!category} onClick={() => setFilter('category', '')}>
          Tất cả đồ uống
        </button>
        {(categories.data || []).map((item) => (
          <button
            type="button"
            key={item.id}
            aria-pressed={category === item.id}
            onClick={() => setFilter('category', item.id)}
          >
            {item.name}
          </button>
        ))}
      </div>
      <div className="catalog-layout">
        <CatalogFilters
          open={mobile}
          values={values}
          products={products.data || []}
          categories={categories.data || []}
          brands={brands}
          resultCount={filtered.length}
          onChange={setFilter}
          onReset={reset}
          onClose={() => setMobile(false)}
        />
        <section>
          <CatalogToolbar
            query={q}
            sort={sort}
            onChange={setFilter}
            onOpenFilters={() => setMobile(true)}
          />
          <div className="result-count">
            <strong>{filtered.length}</strong> sản phẩm {q && <span>cho “{q}”</span>}
          </div>
          <QueryState query={products} cards>
            {filtered.length ? (
              <>
                <div className="product-grid catalog-grid">
                  {filtered.slice((current - 1) * 9, current * 9).map((p) => (
                    <ProductCard key={p.id} product={p} />
                  ))}
                </div>
                <Pagination
                  page={current}
                  pages={pages}
                  onChange={(p) => {
                    setFilter('page', String(p));
                    window.scrollTo({ top: 180, behavior: 'smooth' });
                  }}
                />
              </>
            ) : (
              <EmptyState
                title="Chưa tìm được vị bạn muốn"
                description="Thử từ khóa khác hoặc điều chỉnh bộ lọc."
                action={<Button onClick={() => reset()}>Xem tất cả sản phẩm</Button>}
              />
            )}
          </QueryState>
          {categories.isError && (
            <p role="alert">
              Không tải được danh mục. <button onClick={() => categories.refetch()}>Thử lại</button>
            </p>
          )}
        </section>
      </div>
    </div>
  );
}
