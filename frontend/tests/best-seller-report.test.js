import { describe, expect, it } from 'vitest';
import {
  bestSellerPeriodLabel,
  rankProductsByRevenue,
  buildTopProductSeries,
} from '../src/utils/best-seller-report';

describe('Top 5 by revenue from the finance table', () => {
  it('ranks decimal strings numerically by revenue, regardless of quantity or profit, and keeps the full table intact', () => {
    const rows = [
      { product_id: 1, net_sales: '9000', sold_qty: 999, gross_profit: 9000 },
      { product_id: 2, net_sales: '100000', sold_qty: 1, gross_profit: 10 },
      { product_id: 3, net_sales: '30000', sold_qty: 2 },
      { product_id: 4, net_sales: '20000', sold_qty: 3 },
      { product_id: 5, net_sales: '10000', sold_qty: 4 },
      { product_id: 6, net_sales: '90000', sold_qty: 5 },
      { product_id: 7, net_sales: '40000', sold_qty: 6 },
    ];
    expect(rankProductsByRevenue(rows).map((row) => row.product_id)).toEqual([2, 6, 7, 3, 4]);
    expect(rows).toHaveLength(7);
    expect(rows[0].product_id).toBe(1);
  });
  it('uses recorded net revenue including discounts without recalculating order values', () => {
    const result = rankProductsByRevenue([
      { product_id: 1, net_sales: '9666.67', discount: '333.33' },
    ]);
    expect(result[0].net_sales).toBe(9666.67);
  });
  it('excludes zero, negative and invalid revenue and supports fewer than five sellers', () => {
    const rows = [0, -10, NaN, Infinity, 100].map((net_sales, product_id) => ({
      product_id,
      net_sales,
    }));
    expect(rankProductsByRevenue(rows).map((row) => row.net_sales)).toEqual([100]);
    expect(rankProductsByRevenue([])).toEqual([]);
  });
  it('resolves revenue ties consistently by product ID', () => {
    expect(
      rankProductsByRevenue([
        { product_id: 10, net_sales: '100' },
        { product_id: 2, net_sales: '100' },
      ]).map((row) => row.product_id),
    ).toEqual([2, 10]);
  });
  it('labels the selected month, quarter and year', () => {
    expect(bestSellerPeriodLabel({ type: 'all' })).toBe('Toàn bộ thời gian');
    expect(bestSellerPeriodLabel({ type: 'month', month: '2026-11' })).toBe('Tháng 11/2026');
    expect(bestSellerPeriodLabel({ type: 'quarter', quarter: '4', year: '2026' })).toBe(
      'Quý 4/2026',
    );
    expect(bestSellerPeriodLabel({ type: 'year', year: '2026' })).toBe('Năm 2026');
  });
});

describe('grouped quantity columns for the revenue Top 5', () => {
  const top = [{ product_id: 2 }, { product_id: 4 }];
  const period = { type: 'month', month: '2026-11', quarter: '4', year: '2026' };
  const order = (createdAt, status = 'COMPLETED') => ({
    createdAt,
    status,
    items: [
      { productId: '2', quantity: 24, purchaseQuantity: 2, unitSize: 12 },
      { productId: 4, quantity: 3 },
      { productId: 9, quantity: 999 },
    ],
  });
  it('plots daily base-unit quantities only for selected products and completed orders within the Vietnam month', () => {
    const series = buildTopProductSeries(
      top,
      [
        order('2026-10-31T17:00:00Z'),
        order('2026-10-31T16:59:59.999Z'),
        order('2026-11-30T17:00:00Z'),
        order('2026-11-10', 'PENDING'),
        order('2026-11-10', 'CANCELLED'),
      ],
      period,
    );
    expect(series).toHaveLength(30);
    expect(series[0]).toMatchObject({ name: '1', product0: 24, product1: 3 });
    expect(series[29]).toMatchObject({ name: '30', product0: 0, product1: 0 });
    expect(series.reduce((sum, point) => sum + point.product0, 0)).toBe(24);
  });
  it('groups the selected quarter into months and the selected year into Q1–Q4 without changing the ranking', () => {
    const orders = [order('2026-01-10'), order('2026-11-10'), order('2026-12-10')];
    const quarter = buildTopProductSeries(top, orders, { ...period, type: 'quarter' });
    expect(quarter.map((point) => [point.name, point.product0])).toEqual([
      ['T10', 0],
      ['T11', 24],
      ['T12', 24],
    ]);
    const year = buildTopProductSeries(top, orders, { ...period, type: 'year' });
    expect(year.map((point) => [point.name, point.product0])).toEqual([
      ['Q1', 24],
      ['Q2', 0],
      ['Q3', 0],
      ['Q4', 48],
    ]);
  });
  it('shows all years chronologically when no period is selected and ignores invalid or unfinished orders', () => {
    const series = buildTopProductSeries(
      top,
      [
        order('2026-11-10'),
        order('2024-01-10'),
        order('2026-12-31T18:00:00Z'),
        order('invalid'),
        order('2023-01-01', 'PENDING'),
        order('2026-12-10'),
      ],
      { type: 'all' },
    );
    expect(series.map((point) => [point.name, point.product0])).toEqual([
      ['2024', 24],
      ['2026', 48],
      ['2027', 24],
    ]);
    expect(buildTopProductSeries(top, [], { type: 'all' })).toEqual([]);
  });
  it('supports leap-month empty buckets and rejects invalid periods', () => {
    expect(buildTopProductSeries(top, [], { ...period, month: '2024-02' })).toHaveLength(29);
    expect(buildTopProductSeries(top, [], { ...period, month: '' })).toEqual([]);
  });
});
