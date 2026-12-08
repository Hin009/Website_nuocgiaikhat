import { useEffect, useRef } from 'react';
import { ChevronDown } from 'lucide-react';

export default function BrandFilter({ brands, value, onChange }) {
  const root = useRef(null);
  useEffect(() => {
    const dismiss = (event) => {
      if (root.current && !root.current.contains(event.target)) root.current.open = false;
    };
    document.addEventListener('pointerdown', dismiss);
    return () => document.removeEventListener('pointerdown', dismiss);
  }, []);
  return (
    <details
      className="brand-filter"
      ref={root}
      onBlur={(event) => {
        if (event.relatedTarget && !event.currentTarget.contains(event.relatedTarget))
          root.current.open = false;
      }}
      onKeyDown={(event) => {
        if (event.key === 'Escape') {
          root.current.open = false;
          root.current.querySelector('summary').focus();
        }
      }}
    >
      <summary aria-label="Lọc thương hiệu">
        <span>{value || 'Tất cả thương hiệu'}</span>
        <ChevronDown size={16} aria-hidden="true" />
      </summary>
      <div className="brand-filter-options" role="group" aria-label="Chọn thương hiệu">
        {['', ...brands].map((brand) => (
          <label key={brand}>
            <input
              type="radio"
              name="store-brand"
              value={brand}
              checked={value === brand}
              onChange={() => {
                onChange(brand);
                root.current.open = false;
              }}
            />
            <span>{brand || 'Tất cả thương hiệu'}</span>
          </label>
        ))}
      </div>
    </details>
  );
}
