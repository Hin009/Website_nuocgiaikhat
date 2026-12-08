import { describe, expect, it, vi } from 'vitest';
vi.mock('../src/services/http', () => ({
  get: vi.fn(),
  post: vi.fn(),
  put: vi.fn(),
  patch: vi.fn(),
  del: vi.fn(),
  allPages: vi.fn(),
}));
import { post } from '../src/services/http';
import { purchasingService } from '../src/services/api';
import { buildPurchaseItems, purchaseLineInfo } from '../src/utils/purchase-order';
const products = [
  { id: 1, packages: [{ packageId: 10, size: 1 }] },
  { id: 2, packages: [{ packageId: 20, size: 1 }] },
];
const base = { productId: '1', choice: 'THUNG', factor: '24', quantity: '2', cost: '240000' };
describe('purchase master and detail validation', () => {
  it('keeps multiple products, retail units, and distinct packaging in one order', () => {
    expect(
      buildPurchaseItems(
        [
          base,
          { ...base, productId: '2', choice: 'LE', quantity: '3', cost: '5000' },
          { ...base, choice: 'LOC', factor: '6' },
        ],
        products,
      ),
    ).toEqual([
      { productId: 1, packaging: 'THUNG', unitsPerPackage: 24, quantity: 2, unitCost: 240000 },
      { packageId: 20, quantity: 3, unitCost: 5000 },
      { productId: 1, packaging: 'LOC', unitsPerPackage: 6, quantity: 2, unitCost: 240000 },
    ]);
  });
  it('calculates base units and decimal line amounts', () => {
    expect(purchaseLineInfo({ ...base, cost: '1234.56', quantity: '3' }, products)).toMatchObject({
      units: 72,
      amount: 3703.68,
    });
  });
  it.each(['THUNG', 'LE'])('blocks duplicate %s details before saving', (choice) => {
    const line = { ...base, choice };
    expect(() => buildPurchaseItems([line, { ...line, quantity: '5' }], products)).toThrow(
      'trùng dòng 1',
    );
  });
  it.each([
    { productId: '99' },
    { choice: '' },
    { quantity: '0' },
    { quantity: '1.5' },
    { quantity: '1000001' },
    { factor: '1' },
    { factor: '2.5' },
    { factor: '1000001' },
    { cost: '' },
    { cost: '-1' },
    { cost: '1.123' },
  ])('rejects invalid or unassigned details %j', (patch) => {
    expect(() => buildPurchaseItems([{ ...base, ...patch }], products)).toThrow('Dòng 1:');
  });
  it('rejects empty and oversized orders', () => {
    expect(() => buildPurchaseItems([], products)).toThrow('1 đến 100');
    expect(() => buildPurchaseItems(Array(101).fill(base), products)).toThrow('1 đến 100');
  });
  it('sends all details in one request with one supplier/date and numeric values', async () => {
    await purchasingService.create({
      supplierId: '7',
      expectedDate: '2027-01-01',
      items: [
        {
          productId: '1',
          packaging: 'THUNG',
          unitsPerPackage: '24',
          quantity: '2',
          unitCost: '240000',
        },
        { packageId: '20', quantity: '3', unitCost: '5000', id: 'ui-only' },
      ],
    });
    expect(post).toHaveBeenCalledExactlyOnceWith('/purchases', {
      supplierId: 7,
      expectedDate: '2027-01-01',
      items: [
        { productId: 1, packaging: 'THUNG', unitsPerPackage: 24, quantity: 2, unitCost: 240000 },
        { packageId: 20, quantity: 3, unitCost: 5000 },
      ],
    });
  });
});
