import { Outlet, useLocation } from 'react-router-dom';
import StoreHeader from '@/components/customer/layout/StoreHeader';
import StoreFooter from '@/components/customer/layout/StoreFooter';
import StoreBenefits from '@/components/customer/layout/StoreBenefits';
import '@/styles/storefront/index.css';

export default function CustomerLayout() {
  const { pathname } = useLocation();
  return (
    <div className="customer-storefront">
      <StoreHeader />
      <main id="main-content">
        <Outlet />
      </main>
      {pathname !== '/' && <StoreBenefits />}
      <StoreFooter />
    </div>
  );
}
