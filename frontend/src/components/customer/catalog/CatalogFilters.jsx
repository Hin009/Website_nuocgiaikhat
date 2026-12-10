import { X } from 'lucide-react';
import { Button } from '@/components/ui/button';
import BrandFilter from '../BrandFilter';

export default function CatalogFilters({
  open,
  values,
  products,
  categories,
  brands,
  resultCount,
  onChange,
  onReset,
  onClose,
}) {
  const { category, price, brand, sale, inStock } = values;
  return (
    <aside className={'filters ' + (open ? 'filters-open' : '')}>
      <div className="filter-heading">
        <h3>Bộ lọc sản phẩm</h3>
        <button
          onClick={() => {
            onReset();
            onClose();
          }}
          className="text-button"
        >
          Đặt lại
        </button>
        <button
          className="icon-button mobile-only"
          aria-label="Đóng bộ lọc"
          onClick={() => onClose()}
        >
          <X size={18} />
        </button>
      </div>
      <fieldset>
        <legend>Loại sản phẩm</legend>
        <label className="radio-row">
          <input
            type="radio"
            name="category"
            checked={!category}
            onChange={() => onChange('category', '')}
          />
          Tất cả đồ uống <span>{products?.length || 0}</span>
        </label>
        {categories?.map((c) => (
          <label key={c.id} className="radio-row">
            <input
              type="radio"
              name="category"
              checked={category === c.id}
              onChange={() => onChange('category', c.id)}
            />
            {c.name}
            <span>{products?.filter((p) => p.categoryId === c.id).length || 0}</span>
          </label>
        ))}
      </fieldset>
      <fieldset>
        <legend>Khoảng giá</legend>
        {[
          ['', 'Tất cả mức giá'],
          ['under10', 'Dưới 10.000đ'],
          ['10to20', '10.000đ – 20.000đ'],
          ['above20', 'Trên 20.000đ'],
        ].map(([value, label]) => (
          <label key={value} className="radio-row">
            <input
              type="radio"
              name="price"
              checked={price === value}
              onChange={() => onChange('price', value)}
            />
            {label}
          </label>
        ))}
      </fieldset>
      <fieldset>
        <legend>Thương hiệu</legend>
        <BrandFilter brands={brands} value={brand} onChange={(value) => onChange('brand', value)} />
      </fieldset>
      <fieldset>
        <legend>Lựa chọn khác</legend>
        <label className="radio-row">
          <input
            type="checkbox"
            checked={sale}
            onChange={(e) => onChange('sale', e.target.checked ? '1' : '')}
          />
          Đang có ưu đãi
        </label>
        <label className="radio-row">
          <input
            type="checkbox"
            checked={inStock}
            onChange={(e) => onChange('stock', e.target.checked ? '1' : '')}
          />
          Chỉ xem còn hàng
        </label>
      </fieldset>
      <Button className="filter-apply mobile-only" onClick={() => onClose()}>
        Xem {resultCount} sản phẩm
      </Button>
    </aside>
  );
}
