import { Link } from 'react-router-dom';
import { ArrowUpRight, Leaf, Check } from 'lucide-react';

export default function StorySection() {
  return (
    <section className="story-banner">
      <div className="story-visual">
        <Leaf size={54} strokeWidth={1} />
        <span>
          vị ngon.
          <br />
          ngày vui.
        </span>
        <i>waterbus.</i>
      </div>
      <div className="story-copy">
        <span className="eyebrow">CÂU CHUYỆN WATERBUS</span>
        <h2>
          Một trạm nhỏ.
          <br />
          Thật nhiều niềm vui.
        </h2>
        <p>
          Chúng tôi tin rằng một thức uống hợp vị có thể làm ngày của bạn dễ chịu hơn. WaterBus là
          nơi bạn tìm thấy những lựa chọn thân quen, và cả cảm hứng để thử một điều mới.
        </p>
        <div className="story-checks">
          <span>
            <Check size={16} /> Lựa chọn đa dạng
          </span>
          <span>
            <Check size={16} /> Mua sắm dễ dàng
          </span>
        </div>
        <Link className="text-link" to="/about">
          Gặp gỡ WaterBus <ArrowUpRight size={18} />
        </Link>
      </div>
    </section>
  );
}
