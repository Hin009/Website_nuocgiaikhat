import { Link } from 'react-router-dom';
import { Leaf } from 'lucide-react';

export function Brand({ light = false, to = '/' }) {
  return (
    <Link
      to={to}
      className={'brand ' + (light ? 'brand-light' : '')}
      aria-label={to === '/admin' ? 'WaterBus - Tổng quan quản lý' : 'WaterBus - Trang chủ'}
    >
      <span className="brand-mark">
        w<Leaf size={14} />
      </span>
      <span>
        waterbus<span className="brand-period">.</span>
        <small>TƯƠI MÁT MỖI NGÀY</small>
      </span>
    </Link>
  );
}
