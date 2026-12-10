import { canPurchase } from '@/utils/inventory';
import { Link } from 'react-router-dom';
import { ShoppingCart, ArrowUpRight } from 'lucide-react';
import { DrinkArt } from './DrinkArt';
import { useCart } from '@/contexts/CartContext';
import { money } from '@/utils/format';
export function ProductCard({ product }) {
  const { add, items } = useCart();
  const inCart = items.some((p) => p.productId === product.id);
  const unavailable = !canPurchase(product);
  const sale = product.originalPrice > product.price;
  return (
    <article className={'product-card' + (unavailable ? ' is-unavailable' : '')}>
      <Link
        to={'/products/' + product.id}
        className="product-image"
        aria-label={'Xem ' + product.name}
      >
        {sale ? (
          <span className="product-tag sale">
            −{Math.round((1 - product.price / product.originalPrice) * 100)}%
          </span>
        ) : (
          product.tag && <span className="product-tag">{product.tag}</span>
        )}
        <DrinkArt product={product} />
        {product.volume && <span className="product-size">{product.volume}</span>}
        <span className="product-view">
          <ArrowUpRight size={18} />
        </span>
        {unavailable && <span className="out-stock">Tạm hết hàng</span>}
      </Link>
      <div className="product-info">
        <div className="product-meta">
          <span>{product.brand}</span>
          <span className={'product-availability' + (unavailable ? ' unavailable' : '')}>
            <i aria-hidden="true" />
            {unavailable ? 'Hết hàng' : 'Còn hàng'}
          </span>
        </div>
        <Link to={'/products/' + product.id} className="product-name">
          {product.name}
        </Link>
        <div className="product-bottom">
          <div>
            <strong>{money(product.price)}</strong>
            {sale && <del>{money(product.originalPrice)}</del>}
          </div>
          {sale && (
            <small className="product-saving">
              Tiết kiệm {money(product.originalPrice - product.price)}
            </small>
          )}
        </div>
        <button
          type="button"
          className={'add-button ' + (inCart ? 'in-cart' : '')}
          disabled={unavailable}
          onClick={() => add(product)}
          aria-label={'Thêm ' + product.name + ' vào giỏ'}
        >
          <ShoppingCart size={17} />
          <span className="add-button-label">
            {unavailable ? 'Tạm hết hàng' : inCart ? 'Thêm nữa' : 'Thêm vào giỏ'}
          </span>
        </button>
      </div>
    </article>
  );
}
