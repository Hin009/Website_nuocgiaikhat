import { useId, useState } from 'react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { EmptyState, QueryState } from '@/components/common/Shared';
import {
  bestSellerPeriodLabel,
  rankProductsByRevenue,
  buildTopProductSeries,
} from '@/utils/best-seller-report';
import { money } from '@/utils/format';
import './best-seller-report.css';

const colors = ['#0ea5e9', '#f59e0b', '#10b981', '#8b5cf6', '#f43f5e'];
const count = (value) => Number(value).toLocaleString('vi-VN');

export default function BestSellerReport({ rows, period, ordersQuery }) {
  const headingId = useId();
  const [selectedId, setSelectedId] = useState('all');
  const top = rankProductsByRevenue(rows);
  const series = buildTopProductSeries(top, ordersQuery.data || [], period);
  const selected = top.find((row) => String(row.product_id) === selectedId);
  const visible = selected ? [selected] : top;
  const revenue = visible.reduce((sum, row) => sum + row.net_sales, 0);
  const quantity = visible.reduce((sum, row) => sum + Number(row.sold_qty || 0), 0);
  const periodLabel = bestSellerPeriodLabel(period);
  const type = { month: 'tháng', quarter: 'quý', year: 'năm' }[period.type];
  const selectProduct = (id) => setSelectedId((previous) => (previous === id ? 'all' : id));
  return (
    <aside className="data-panel best-seller-chart-panel" aria-labelledby={headingId}>
      <div className="panel-heading">
        <div>
          <h3 id={headingId}>
            {type ? `Số lượng bán theo ${type}` : 'Số lượng bán toàn bộ thời gian'}
          </h3>
          <p className="best-seller-subtitle">
            {selected ? selected.product_name : 'Tất cả sản phẩm trong Top 5'}
          </p>
          <p>Top 5 theo doanh thu · {periodLabel}</p>
        </div>
      </div>
      {top.length ? (
        <>
          <label className="best-seller-select">
            Xem sản phẩm
            <select
              aria-label="Sản phẩm trên biểu đồ"
              value={selected ? selectedId : 'all'}
              onChange={(event) => setSelectedId(event.target.value)}
            >
              <option value="all">Tất cả sản phẩm trong Top 5</option>
              {top.map((row) => (
                <option key={row.product_id} value={String(row.product_id)}>
                  {row.product_name}
                </option>
              ))}
            </select>
          </label>
          <dl className="best-seller-totals" aria-live="polite">
            <div>
              <dt>Tổng số lượng</dt>
              <dd>{count(quantity)}</dd>
            </div>
            <div className="best-seller-total">
              <dt>{selected ? 'Doanh thu sản phẩm' : 'Doanh thu Top 5'}</dt>
              <dd>{money(revenue)}</dd>
            </div>
          </dl>
          <QueryState query={ordersQuery}>
            <div
              className="best-seller-chart-scroll"
              role="region"
              aria-label="Biểu đồ cột số lượng bán của Top 5 doanh thu"
              tabIndex={0}
            >
              <div
                className="best-seller-chart"
                style={{ minWidth: series.length * (visible.length > 1 ? 82 : 38) }}
              >
                <ResponsiveContainer width="100%" height={300}>
                  <BarChart
                    data={series}
                    margin={{ top: 12, right: 14, bottom: 8, left: 0 }}
                    accessibilityLayer
                  >
                    <CartesianGrid vertical={false} strokeDasharray="3 4" stroke="#e8eee8" />
                    <XAxis
                      dataKey="name"
                      tickLine={false}
                      axisLine={false}
                      tick={{ fontSize: 12 }}
                    />
                    <YAxis
                      allowDecimals={false}
                      tickLine={false}
                      axisLine={false}
                      width={40}
                      tick={{ fontSize: 12 }}
                    />
                    <Tooltip
                      labelFormatter={(_, payload) => payload?.[0]?.payload?.label || ''}
                      formatter={(value, name) => [count(value) + ' sản phẩm', name]}
                      cursor={{ fill: '#edf4e980' }}
                    />
                    {visible.map((row) => (
                      <Bar
                        key={row.product_id}
                        dataKey={'product' + top.indexOf(row)}
                        name={row.product_name}
                        fill={colors[top.indexOf(row)]}
                        radius={[4, 4, 0, 0]}
                        maxBarSize={26}
                        isAnimationActive={false}
                      />
                    ))}
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
          </QueryState>
          <ul className="best-seller-legend" aria-label="Chú giải Top 5 sản phẩm theo doanh thu">
            {top.map((row, index) => (
              <li key={row.product_id}>
                <button
                  type="button"
                  aria-pressed={selected === row}
                  onClick={() => selectProduct(String(row.product_id))}
                >
                  <i style={{ background: colors[index] }} aria-hidden="true" />
                  {row.product_name}
                </button>
              </li>
            ))}
          </ul>
          {period.type === 'month' && (
            <p className="best-seller-caption">
              Cuộn ngang biểu đồ để xem đủ các ngày trong tháng.
            </p>
          )}
        </>
      ) : (
        <EmptyState
          title="Chưa có doanh thu trong kỳ"
          description="Biểu đồ hiển thị tối đa 5 sản phẩm có doanh thu cao nhất."
        />
      )}
      <p className="best-seller-caption">
        Số lượng theo đơn vị cơ bản · {periodLabel}
        <br />
        Doanh thu sau giảm giá, chưa gồm phí giao hàng.
      </p>
    </aside>
  );
}
