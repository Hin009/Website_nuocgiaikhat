import { sortReportRows, reportPeriodBounds, isWithinReportPeriod } from './reports';

export function bestSellerPeriodLabel(period) {
  if (period.type === 'month') return 'Tháng ' + period.month.split('-').reverse().join('/');
  if (period.type === 'quarter') return `Quý ${period.quarter}/${period.year}`;
  if (period.type === 'year') return 'Năm ' + period.year;
  return 'Toàn bộ thời gian';
}

// Use the same server-calculated net revenue as the finance table, including discounts.
export function rankProductsByRevenue(rows, limit = 5) {
  return sortReportRows(
    rows.filter((row) => Number.isFinite(Number(row.net_sales)) && Number(row.net_sales) > 0),
    'net_sales',
    'desc',
  )
    .slice(0, limit)
    .map((row) => ({ ...row, net_sales: Number(row.net_sales) }));
}

const storeDate = new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Ho_Chi_Minh' });

// Rank by finance revenue; plot base-unit quantities for those same products over time.
export function buildTopProductSeries(top, orders, period) {
  const bounds = reportPeriodBounds(period);
  if (!bounds.valid) return [];
  let buckets;
  if (period.type === 'all') {
    const years = new Set(
      orders
        .filter(
          (order) =>
            order.status === 'COMPLETED' && Number.isFinite(new Date(order.createdAt).getTime()),
        )
        .map((order) => storeDate.format(new Date(order.createdAt)).slice(0, 4)),
    );
    buckets = [...years].sort().map((year) => ({ key: year, name: year, label: 'Năm ' + year }));
  } else if (period.type === 'month') {
    buckets = Array.from({ length: Number(bounds.to.slice(8)) }, (_, index) => ({
      key: `${period.month}-${String(index + 1).padStart(2, '0')}`,
      name: String(index + 1),
      label: `Ngày ${index + 1}`,
    }));
  } else if (period.type === 'quarter') {
    const first = Number(period.quarter) * 3 - 2;
    buckets = Array.from({ length: 3 }, (_, index) => ({
      key: `${period.year}-${String(first + index).padStart(2, '0')}`,
      name: 'T' + (first + index),
      label: 'Tháng ' + (first + index),
    }));
  } else if (period.type === 'year') {
    buckets = Array.from({ length: 4 }, (_, index) => ({
      key: `${period.year}-Q${index + 1}`,
      name: 'Q' + (index + 1),
      label: 'Quý ' + (index + 1),
    }));
  } else return [];
  const result = buckets.map((bucket) => ({
    ...bucket,
    ...Object.fromEntries(top.map((_, index) => ['product' + index, 0])),
  }));
  const byBucket = new Map(result.map((bucket) => [bucket.key, bucket]));
  const byProduct = new Map(top.map((row, index) => [String(row.product_id), 'product' + index]));
  for (const order of orders) {
    if (
      order.status !== 'COMPLETED' ||
      !Number.isFinite(new Date(order.createdAt).getTime()) ||
      !isWithinReportPeriod(order.createdAt, bounds)
    )
      continue;
    const day = storeDate.format(new Date(order.createdAt));
    const key =
      period.type === 'all'
        ? day.slice(0, 4)
        : period.type === 'month'
          ? day
          : period.type === 'quarter'
            ? day.slice(0, 7)
            : `${day.slice(0, 4)}-Q${Math.ceil(Number(day.slice(5, 7)) / 3)}`;
    const bucket = byBucket.get(key);
    if (!bucket) continue;
    for (const line of order.items || []) {
      const series = byProduct.get(String(line.productId));
      const quantity = Number(line.quantity);
      if (series && Number.isFinite(quantity) && quantity > 0) bucket[series] += quantity;
    }
  }
  return result;
}
