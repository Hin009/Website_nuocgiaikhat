import { DrinkArt } from '../DrinkArt';

export default function CatalogBanner({ title, products }) {
  return (
    <div className="catalog-banner">
      <div>
        <span className="eyebrow">CHỌN VỊ CỦA RIÊNG BẠN</span>
        <h1>
          {title}
          <span>.</span>
        </h1>
        <p>Những vị ngon quen thuộc. Một chút mới mẻ mỗi ngày.</p>
      </div>
      <div className="catalog-showcase" aria-hidden="true">
        {products.slice(0, 3).map((product) => (
          <div className="catalog-showcase-item" key={product.id}>
            <DrinkArt product={product} />
          </div>
        ))}
      </div>
    </div>
  );
}
