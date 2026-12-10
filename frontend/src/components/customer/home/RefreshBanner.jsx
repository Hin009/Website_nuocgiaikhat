import { Link } from 'react-router-dom';
import { ArrowRight, Sparkles } from 'lucide-react';

export default function RefreshBanner() {
  return (
    <section className="refresh-banner">
      <div>
        <span className="eyebrow">
          <Sparkles size={15} /> MỘT KHOẢNG NGHỈ THẬT NGON
        </span>
        <h2>
          Nạp chút tươi mát.
          <br />
          Tiếp thêm cảm hứng.
        </h2>
        <p>
          Vị quen bạn thích, lựa chọn mới bạn cần.
          <br />
          Ghé WaterBus, tìm đồ uống hợp gu.
        </p>
        <Link className="btn btn-primary" to="/products">
          Chọn đồ uống của bạn <ArrowRight size={18} />
        </Link>
      </div>
      <img
        src="/posters/citrus.svg"
        alt="Minh họa bộ sưu tập đồ uống trái cây WaterBus"
        width="640"
        height="560"
        loading="lazy"
      />
      <span className="refresh-stamp" aria-hidden="true">
        good drinks.
        <br />
        good mood.
      </span>
    </section>
  );
}
