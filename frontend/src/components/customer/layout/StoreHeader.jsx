import { useState } from 'react';
import { Link, NavLink, useNavigate, useSearchParams } from 'react-router-dom';
import {
  Search,
  ShoppingBag,
  ShoppingCart,
  UserRound,
  Menu,
  X,
  Leaf,
  LogOut,
  ArrowRight,
  Package,
  Sparkles,
} from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
import { useCart } from '@/contexts/CartContext';
import { Brand } from './Brand';

const navigation = [
  ['/', 'Trang chủ'],
  ['/products', 'Tất cả sản phẩm'],
  ['/about', 'Câu chuyện WaterBus'],
  ['/shopping-guide', 'Hướng dẫn mua hàng'],
];

function SearchForm({ mobile = false, onSearch }) {
  const [params] = useSearchParams();
  // A new URL query resets both search inputs to the current search.
  return (
    <SearchInput
      key={params.get('q') || ''}
      query={params.get('q') || ''}
      mobile={mobile}
      onSearch={onSearch}
    />
  );
}

function SearchInput({ query, mobile, onSearch }) {
  const [value, setValue] = useState(query);
  const navigate = useNavigate();
  return (
    <form
      className={mobile ? 'mobile-search' : 'header-search'}
      role="search"
      onSubmit={(event) => {
        event.preventDefault();
        const search = value.trim();
        navigate('/products' + (search ? '?q=' + encodeURIComponent(search) : ''));
        onSearch();
      }}
    >
      <input
        aria-label={mobile ? 'Tìm sản phẩm trên điện thoại' : 'Tìm đồ uống'}
        value={value}
        onChange={(event) => setValue(event.target.value)}
        placeholder="Hôm nay bạn muốn uống gì?"
      />
      <button type="submit" aria-label="Tìm kiếm">
        <Search size={20} />
      </button>
    </form>
  );
}

export default function StoreHeader() {
  const [open, setOpen] = useState(false);
  const { user, logout } = useAuth();
  const { count } = useCart();
  const customer = user?.role === 'CUSTOMER' ? user : null;
  const close = () => setOpen(false);
  return (
    <>
      <div className="announcement">
        <div className="container announcement-inner">
          <span>
            <Leaf size={13} /> Một ngụm tươi mới, một ngày hứng khởi.
          </span>
          <Link to="/shipping-returns">
            Giao hàng & đổi trả <ArrowRight size={13} />
          </Link>
        </div>
      </div>
      <header className="store-header">
        <div className="container header-main">
          <Brand />
          <SearchForm onSearch={close} />
          <div className="header-actions">
            <Link className="header-help" to="/account/orders">
              <Package size={22} />
              <span>
                <small>Theo dõi</small>
                <strong>Đơn hàng</strong>
              </span>
            </Link>
            <div className="account-menu">
              <Link to={customer ? '/account' : '/login'} className="account-link">
                <UserRound size={23} />
                <span>
                  <small>{customer ? 'Xin chào,' : 'Chào bạn,'}</small>
                  <strong>
                    {customer ? customer.name.split(' ').slice(-2).join(' ') : 'Đăng nhập'}
                  </strong>
                </span>
              </Link>
              {customer && (
                <div className="account-dropdown">
                  <Link to="/account">
                    <UserRound size={17} />
                    Thông tin cá nhân
                  </Link>
                  <Link to="/account/orders">
                    <ShoppingBag size={17} />
                    Đơn hàng
                  </Link>
                  <button type="button" onClick={logout}>
                    <LogOut size={17} />
                    Đăng xuất
                  </button>
                </div>
              )}
            </div>
            <Link to="/cart" className="cart-link" aria-label={'Giỏ hàng, ' + count + ' sản phẩm'}>
              <ShoppingCart size={24} />
              <span>{count}</span>
              <strong>Giỏ hàng</strong>
            </Link>
            <button
              type="button"
              className="icon-button mobile-menu-toggle"
              aria-label={open ? 'Đóng menu' : 'Mở menu'}
              aria-expanded={open}
              aria-controls="store-navigation"
              onClick={() => setOpen(!open)}
            >
              {open ? <X /> : <Menu />}
            </button>
          </div>
        </div>
        <nav
          id="store-navigation"
          aria-label="Điều hướng cửa hàng"
          className={'store-nav ' + (open ? 'is-open' : '')}
        >
          <div className="container nav-inner">
            <div className="nav-links">
              {navigation.map(([to, label]) => (
                <NavLink
                  key={to}
                  to={to}
                  end={to === '/'}
                  onClick={close}
                  className={({ isActive }) => (isActive ? 'active' : '')}
                >
                  {label}
                </NavLink>
              ))}
            </div>
            <Link className="nav-offer" onClick={close} to="/products?sale=1">
              <Sparkles size={15} /> Ưu đãi hôm nay <ArrowRight size={14} />
            </Link>
          </div>
          <SearchForm mobile onSearch={close} />
          {customer && (
            <div className="mobile-user">
              <Link onClick={close} to="/account">
                Tài khoản của tôi
              </Link>
              <button
                type="button"
                onClick={() => {
                  logout();
                  close();
                }}
              >
                <LogOut size={15} />
                Đăng xuất
              </button>
            </div>
          )}
        </nav>
      </header>
    </>
  );
}
