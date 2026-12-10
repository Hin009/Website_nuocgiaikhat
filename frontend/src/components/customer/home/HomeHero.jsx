import { Link } from 'react-router-dom';
import { ArrowUpRight } from 'lucide-react';
import { Button } from '@/components/ui/button';

export default function HomeHero() {
  return (
    <section className="home-hero" aria-label="Bộ sưu tập WaterBus">
      <div className="home-hero-photo">
        <img
          src="/images/storefront/waterbus-hero.png"
          alt="Đồ uống tươi mát bên cam tươi trong ánh nắng, hình ảnh cảm hứng WaterBus"
          width="1536"
          height="1024"
          fetchpriority="high"
        />
      </div>
      <div className="home-hero-copy">
        <span className="home-hero-eyebrow">
          <span /> TRẠM TIẾP NƯỚC CỦA BẠN
        </span>
        <h1>
          Một ngụm tươi mới.
          <br />
          <em>Cả ngày hứng khởi.</em>
        </h1>
        <p>
          Từ vị quen thân thuộc đến những lựa chọn mới mẻ. Tìm thức uống yêu thích, để WaterBus lo
          phần còn lại.
        </p>
        <Button asChild>
          <Link to="/products">
            Khám phá ngay <ArrowUpRight size={18} />
          </Link>
        </Button>
      </div>
    </section>
  );
}
