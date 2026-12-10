import { useSearchParams } from 'react-router-dom';
import { useProducts, useCategories } from './useData';
import { canPurchase } from '@/utils/inventory';
import { sortByExpiry } from '@/utils/expiry';
import { normalize } from '@/utils/format';

// URL state and product selection live here; visual components only render props.
export default function useCatalog() {
  const [params, setParams] = useSearchParams();
  const products = useProducts();
  const categories = useCategories();
  const q = params.get('q') || '';
  const category = params.get('category') || '';
  const requestedSort = params.get('sort') || 'popular';
  const sort = requestedSort === 'newest' ? 'expiry' : requestedSort;
  const sale = params.get('sale') === '1';
  const page = Math.max(1, Number(params.get('page')) || 1);
  const brand = params.get('brand') || '';
  const price = params.get('price') || '';
  const inStock = params.get('stock') === '1';
  const setFilter = (key, value) => {
    const next = new URLSearchParams(params);
    value ? next.set(key, value) : next.delete(key);
    if (key !== 'page') next.delete('page');
    setParams(next);
  };
  let filtered = (products.data || []).filter(
    (p) =>
      (!q || normalize(p.name + ' ' + p.brand).includes(normalize(q))) &&
      (!category || p.categoryId === category) &&
      (!brand || p.brand === brand) &&
      (!sale || p.originalPrice > p.price) &&
      (!inStock || canPurchase(p)) &&
      (!price ||
        (price === 'under10'
          ? p.price < 10000
          : price === '10to20'
            ? p.price >= 10000 && p.price <= 20000
            : p.price > 20000)),
  );
  filtered =
    sort === 'expiry'
      ? sortByExpiry(filtered)
      : [...filtered].sort((a, b) =>
          sort === 'price_asc'
            ? a.price - b.price
            : sort === 'price_desc'
              ? b.price - a.price
              : sort === 'name'
                ? a.name.localeCompare(b.name, 'vi')
                : 0,
        );
  const pages = Math.ceil(filtered.length / 9);
  const current = Math.min(page, pages || 1);
  const brands = [...new Set((products.data || []).map((p) => p.brand))];
  const title = sale
    ? 'Ưu đãi hôm nay'
    : categories.data?.find((c) => c.id === category)?.name || 'Thế giới đồ uống';
  return {
    products,
    categories,
    filtered,
    current,
    pages,
    brands,
    title,
    values: { q, category, sort, sale, brand, price, inStock },
    setFilter,
    reset: () => setParams({}),
  };
}
