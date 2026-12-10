import { Truck, ShieldCheck, Leaf, Headphones } from 'lucide-react';

const benefits = [
  [Truck, 'Giao hàng thuận tiện', 'Chọn đồ uống, nhận tận nơi'],
  [ShieldCheck, 'Mua sắm an tâm', 'Thông tin rõ ràng, dễ lựa chọn'],
  [Leaf, 'Đa dạng lựa chọn', 'Đồ uống cho mọi khoảnh khắc'],
  [Headphones, 'Hỗ trợ mua hàng', 'Đồng hành cùng lựa chọn của bạn'],
];

export default function StoreBenefits({ home = false }) {
  return (
    <section className={home ? 'home-benefits' : 'benefits-strip'} aria-label="Tiện ích mua sắm">
      <div className={(home ? '' : 'container ') + 'benefits-grid'}>
        {benefits.map(([Icon, title, description]) => (
          <div key={title}>
            <span className="benefit-icon">
              <Icon size={24} strokeWidth={1.5} />
            </span>
            <span>
              <strong>{title}</strong>
              <small>{description}</small>
            </span>
          </div>
        ))}
      </div>
    </section>
  );
}
