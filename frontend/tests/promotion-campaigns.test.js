import { describe, it, expect } from 'vitest';
import { promotionCampaignSchema } from '../src/schemas/business';
import { mapProduct } from '../src/services/mappers';
const base = {
  code: 'save50',
  fullName: 'Ưu đãi',
  description: '',
  kind: 'VOUCHER',
  value: 50000,
  minimumOrder: 0,
  maxDiscount: '',
  startsAt: '2026-12-01T10:00',
  endsAt: '2027-01-01T10:00',
  totalLimit: '',
  status: 'ACTIVE',
  productPrices: [],
};
describe('three promotion campaigns', () => {
  it('forces fixed vouchers to one use per customer', () => {
    expect(promotionCampaignSchema.parse(base)).toMatchObject({
      discountType: 'FIXED',
      customerLimit: 1,
      scope: 'ALL',
      value: 50000,
      code: 'SAVE50',
    });
  });
  it('requires a positive threshold and percent at most 100', () => {
    expect(
      promotionCampaignSchema.safeParse({ ...base, kind: 'ORDER_THRESHOLD', value: 10 }).success,
    ).toBe(false);
    expect(
      promotionCampaignSchema.safeParse({
        ...base,
        kind: 'ORDER_THRESHOLD',
        value: 101,
        minimumOrder: 200000,
      }).success,
    ).toBe(false);
    expect(
      promotionCampaignSchema.parse({
        ...base,
        kind: 'ORDER_THRESHOLD',
        value: 10,
        minimumOrder: 200000,
      }),
    ).toMatchObject({ discountType: 'PERCENT', minimumOrder: 200000 });
  });
  it('requires product prices and rejects non-positive prices', () => {
    expect(promotionCampaignSchema.safeParse({ ...base, kind: 'PRODUCT_PRICE' }).success).toBe(
      false,
    );
    expect(
      promotionCampaignSchema.safeParse({
        ...base,
        kind: 'PRODUCT_PRICE',
        productPrices: [{ packageId: 1, price: 0 }],
      }).success,
    ).toBe(false);
  });
  it('keeps original and promotion prices for each purchase unit', () => {
    const product = mapProduct({ id: 1, loai_san_pham_id: 1 }, [
      { id: 1, he_so_quy_doi: 1, gia_ban: 8000, gia_goc: 10000 },
      { id: 2, he_so_quy_doi: 6, gia_ban: 45000, gia_goc: 60000 },
    ]);
    expect(product).toMatchObject({ price: 8000, originalPrice: 10000 });
    expect(product.packages[1]).toMatchObject({ price: 45000, originalPrice: 60000 });
  });
});
