import { Search, SlidersHorizontal } from 'lucide-react';

export default function CatalogToolbar({ query, sort, onChange, onOpenFilters }) {
  const q = query;
  return (
    <div className="catalog-toolbar">
      <form className="catalog-search" onSubmit={(e) => e.preventDefault()}>
        <Search size={18} />
        <input
          aria-label="Tìm kiếm sản phẩm"
          value={q}
          onChange={(e) => onChange('q', e.target.value)}
          placeholder="Tìm đồ uống yêu thích…"
        />
      </form>
      <button className="btn btn-outline mobile-only" onClick={onOpenFilters}>
        <SlidersHorizontal size={16} />
        Lọc
      </button>
      <select
        aria-label="Sắp xếp sản phẩm"
        value={sort}
        onChange={(e) => onChange('sort', e.target.value)}
      >
        <option value="popular">Gợi ý cho bạn</option>
        <option value="expiry">Mới Nhất</option>
        <option value="price_asc">Giá thấp đến cao</option>
        <option value="price_desc">Giá cao đến thấp</option>
        <option value="name">Tên A – Z</option>
      </select>
    </div>
  );
}
