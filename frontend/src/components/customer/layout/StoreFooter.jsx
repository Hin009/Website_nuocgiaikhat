import { Link } from 'react-router-dom';
import { ArrowUp, ArrowUpRight, Leaf, ShoppingBag, ShieldCheck } from 'lucide-react';
import { Brand } from './Brand';

export default function StoreFooter() {
  return (
    <footer className="store-footer">
      <div className="container footer-grid">
        <div className="footer-brand">
          <Brand light />
          <p>
            Một trạm nhỏ. Thật nhiều tươi mát.
            <br />
            Đồ uống bạn yêu, luôn trong tầm tay.
          </p>
          <span className="footer-signature">
            <Leaf size={16} /> Chọn vị ngon. Gửi niềm vui.
          </span>
        </div>
        <div>
          <h3>Khám phá WaterBus</h3>
          <Link to="/products">Tất cả sản phẩm</Link>
          <Link to="/products?sale=1">Ưu đãi hôm nay</Link>
          <Link to="/about">Câu chuyện của chúng tôi</Link>
        </div>
        <div>
          <h3>Chăm sóc khách hàng</h3>
          <Link to="/shopping-guide">Hướng dẫn mua hàng</Link>
          <Link to="/shipping-returns">Giao hàng & đổi trả</Link>
          <Link to="/account/orders">Theo dõi đơn hàng</Link>
          <Link to="/account">Tài khoản của bạn</Link>
        </div>
        <div className="footer-cta">
          <span className="eyebrow">TRẠM TIẾP NƯỚC CỦA BẠN</span>
          <h3>Hôm nay, uống gì?</h3>
          <p>
            Tìm một vị quen, hay thử một chút mới.
            <br />
            WaterBus luôn có lựa chọn dành cho bạn.
          </p>
          <Link className="footer-shop" to="/products">
            Ghé trạm WaterBus <ArrowUpRight size={17} />
          </Link>
        </div>
      </div>
      <div className="container footer-bottom">
        <span>© 2026 WaterBus. Tươi mát mỗi ngày.</span>
        <div className="footer-payments">
          <span>
            <ShoppingBag size={14} /> COD
          </span>
          <span>
            <ShieldCheck size={14} /> Chuyển khoản
          </span>
        </div>
        <button
          type="button"
          className="back-to-top"
          onClick={() =>
            window.scrollTo({
              top: 0,
              behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches
                ? 'instant'
                : 'smooth',
            })
          }
          aria-label="Về đầu trang"
        >
          <ArrowUp size={18} />
        </button>
      </div>
    </footer>
  );
}
