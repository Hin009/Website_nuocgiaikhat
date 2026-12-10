import HomeHero from '@/components/customer/home/HomeHero';
import StoreBenefits from '@/components/customer/layout/StoreBenefits';
import CategorySection from '@/components/customer/home/CategorySection';
import ProductSection from '@/components/customer/home/ProductSection';
import RefreshBanner from '@/components/customer/home/RefreshBanner';
import StorySection from '@/components/customer/home/StorySection';
import { useProducts, useCategories } from '@/hooks/useData';

// The order here is the order of the sections on the home page.
export default function HomePage() {
  const products = useProducts();
  const categories = useCategories();
  return (
    <div className="container home-content">
      <HomeHero />
      <StoreBenefits home />
      <CategorySection categories={categories} products={products.data || []} />
      <ProductSection
        query={products}
        eyebrow="GHÉ TRẠM, CHỌN VỊ NGON"
        title="Những vị ngon quen thuộc"
        description="Một chút tươi mát cho mọi khoảnh khắc trong ngày."
        limit={8}
      />
      <RefreshBanner />
      <ProductSection
        query={products}
        eyebrow="THÊM MỘT CHÚT CẢM HỨNG"
        title="Thử một vị khác, vui một ngày mới"
        description="Khám phá thêm những lựa chọn trong bộ sưu tập WaterBus."
        offset={8}
        limit={4}
      />
      <StorySection />
    </div>
  );
}
