import { Link } from 'react-router-dom';
import { CupSoda, Citrus, Droplets, Coffee, Milk, Zap, ArrowUpRight } from 'lucide-react';
import { QueryState, SectionHeading } from '@/components/common/Shared';
import { DrinkArt } from '../DrinkArt';
import { normalize } from '@/utils/format';

const icons = {
  cup: CupSoda,
  citrus: Citrus,
  water: Droplets,
  coffee: Coffee,
  milk: Milk,
  zap: Zap,
};

function categoryIcon(category) {
  const name = normalize(category.name);
  if (/sua/.test(name)) return Milk;
  if (/ca phe/.test(name)) return Coffee;
  if (/trai cay|ep/.test(name)) return Citrus;
  if (/khoang|tinh khiet/.test(name)) return Droplets;
  if (/tang luc/.test(name)) return Zap;
  return icons[category.icon] || CupSoda;
}

export default function CategorySection({ categories, products }) {
  return (
    <section className="category-section" aria-label="Danh mục đồ uống">
      <SectionHeading
        eyebrow="TÌM CHÚT TƯƠI MÁT"
        title="Hôm nay, bạn muốn uống gì?"
        to="/products"
        label="Khám phá danh mục"
      />
      <QueryState query={categories}>
        <div className="category-grid">
          {categories.data?.map((category) => {
            const product = products.find(
              (item) => item.categoryId === category.id && item.imageUrl,
            );
            const Icon = categoryIcon(category);
            return (
              <Link
                key={category.id}
                className="category-card"
                to={'/products?category=' + category.id}
              >
                <span className="category-icon">
                  {product ? <DrinkArt product={product} /> : <Icon size={34} strokeWidth={1.3} />}
                </span>
                <h3>{category.name}</h3>
                <ArrowUpRight className="category-arrow" size={15} />
              </Link>
            );
          })}
        </div>
      </QueryState>
    </section>
  );
}
