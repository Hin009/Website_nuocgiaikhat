import { useRef, useState } from 'react';
import * as DialogPrimitive from '@radix-ui/react-dialog';
import { Navigate, useParams, useSearchParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Search, Printer, Eye, X, RefreshCw } from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
import { invoiceService, isManagedInvoice } from '@/services/invoices';
import { PageHeading, QueryState, EmptyState, Pagination } from '@/components/common/Shared';
import { Button } from '@/components/ui/button';
import {
  invoicePaymentLabels,
  invoicePaymentMethods,
  invoiceTotals,
  invoiceIssuedAt,
} from '@/utils/invoices';
import { money, normalize } from '@/utils/format';
import ReportPeriodFilter from './ReportPeriodFilter';
import { createReportPeriod, reportPeriodBounds, isWithinReportPeriod } from '@/utils/reports';
import './invoices.css';

const labels = { ISSUED: 'Đã lập · Chờ thanh toán', PAID: 'Đã thanh toán', CANCELLED: 'Đã hủy' };
function InvoiceStatus({ status }) {
  return (
    <span
      className={
        'status-badge status-' +
        ({ PAID: 'completed', ISSUED: 'pending', CANCELLED: 'cancelled' }[status] || 'pending')
      }
    >
      {labels[status] || status}
    </span>
  );
}
function IssuedAt({ value }) {
  const issued = invoiceIssuedAt(value);
  return (
    <time className="invoice-issued-at" dateTime={value || undefined}>
      <span>{issued.date}</span>
      <small>{issued.time}</small>
    </time>
  );
}
export default function InvoicesPage() {
  const { user } = useAuth();
  const query = useQuery({
    queryKey: ['invoices', 'completed-paid-orders', 'payment-overview', user.id],
    queryFn: () => invoiceService.list(user),
    refetchInterval: 10000,
  });
  const [search, setSearch] = useState('');
  const [paymentMethod, setPaymentMethod] = useState('');
  const [period, setPeriod] = useState(createReportPeriod);
  const [page, setPage] = useState(1);
  const [params, setParams] = useSearchParams();
  const selectedInvoice = params.get('invoice');
  const triggerRef = useRef(null);
  const closeInvoice = () =>
    setParams(
      (previous) => {
        const next = new URLSearchParams(previous);
        next.delete('invoice');
        return next;
      },
      { replace: true },
    );
  const bounds = reportPeriodBounds(period);
  const available = (query.data || []).filter(isManagedInvoice);
  const methods = [
    ...new Set([...Object.keys(invoicePaymentLabels), ...available.flatMap(invoicePaymentMethods)]),
  ];
  const rows = available.filter(
    (row) =>
      normalize(
        [row.ma_hoa_don, row.ma_don, row.ten_nguoi_nhan, row.sdt_nguoi_nhan].join(' '),
      ).includes(normalize(search)) &&
      (!paymentMethod || invoicePaymentMethods(row).includes(paymentMethod)) &&
      isWithinReportPeriod(row.ngay_lap, bounds),
  );
  const totals = invoiceTotals(rows);
  const pages = Math.max(1, Math.ceil(rows.length / 10));
  const current = Math.min(page, pages);
  return (
    <div className="data-panel invoice-management" data-detail-open={!!selectedInvoice}>
      <PageHeading
        title="Quản lý hóa đơn"
        action={
          <Button variant="outline" disabled={query.isFetching} onClick={() => query.refetch()}>
            <RefreshCw size={15} /> Làm mới
          </Button>
        }
      />
      <dl
        className="invoice-overview"
        aria-label="Thông tin chung hóa đơn"
        aria-busy={query.isPending}
      >
        <div>
          <dt>Tổng số hóa đơn</dt>
          <dd>{query.isSuccess ? totals.count : '—'}</dd>
        </div>
        <div>
          <dt>Tổng tiền đã thanh toán</dt>
          <dd>{query.isSuccess ? money(totals.paid) : '—'}</dd>
        </div>
      </dl>
      <div className="invoice-filters">
        <div className="inline-search invoice-search">
          <Search size={16} aria-hidden="true" />
          <input
            aria-label="Tìm hóa đơn"
            placeholder="Tìm mã hóa đơn, mã đơn, khách hàng…"
            value={search}
            onChange={(e) => {
              setSearch(e.target.value);
              setPage(1);
            }}
          />
        </div>
        <div className="invoice-filter-controls">
          <label className="invoice-payment-filter">
            <span>Phương thức thanh toán</span>
            <select
              aria-label="Phương thức thanh toán"
              value={paymentMethod}
              onChange={(e) => {
                setPaymentMethod(e.target.value);
                setPage(1);
              }}
            >
              <option value="">Tất cả thanh toán</option>
              {methods.map((method) => (
                <option key={method} value={method}>
                  {invoicePaymentLabels[method] || method}
                </option>
              ))}
            </select>
          </label>
          <ReportPeriodFilter
            showTypeLabel
            value={period}
            onChange={(value) => {
              setPeriod(value);
              setPage(1);
            }}
            label="Lọc theo ngày lập hóa đơn"
          />
        </div>
        {!bounds.valid && (
          <p className="form-error" role="alert">
            Vui lòng chọn thời gian hợp lệ.
          </p>
        )}
      </div>
      <QueryState query={query}>
        <p className="invoice-summary">
          {totals.count} hóa đơn · Tổng tiền: <strong>{money(totals.paid)}</strong>
        </p>
        {rows.length ? (
          <>
            <div className="table-scroll">
              <table className="invoice-list-table">
                <thead>
                  <tr>
                    <th>Mã HĐ</th>
                    <th>Mã đơn</th>
                    <th>Khách hàng</th>
                    <th>Ngày lập</th>
                    <th>Thanh toán</th>
                    <th className="invoice-money-cell">Tổng tiền</th>
                    <th>Trạng thái</th>
                    <th className="invoice-view-heading">Chi tiết</th>
                  </tr>
                </thead>
                <tbody>
                  {rows.slice((current - 1) * 10, current * 10).map((row) => (
                    <tr key={row.id} data-selected={selectedInvoice === String(row.don_hang_id)}>
                      <td>
                        <span className="invoice-code">{row.ma_hoa_don}</span>
                      </td>
                      <td>
                        <span className="invoice-order-code">
                          {row.ma_don || '#' + row.don_hang_id}
                        </span>
                      </td>
                      <td>
                        <span className="invoice-customer-name">
                          {row.ten_nguoi_nhan || 'Khách tại quầy'}
                        </span>
                        <small>{row.sdt_nguoi_nhan}</small>
                      </td>
                      <td>
                        <IssuedAt value={row.ngay_lap} />
                      </td>
                      <td>
                        <span className="invoice-method">
                          {invoicePaymentMethods(row)
                            .map((method) => invoicePaymentLabels[method] || method)
                            .join(' · ') || 'Chưa ghi nhận'}
                        </span>
                      </td>
                      <td className="invoice-money-cell">
                        <strong>{money(row.tong_thanh_toan)}</strong>
                      </td>
                      <td>
                        <InvoiceStatus status={row.trang_thai} />
                      </td>
                      <td className="invoice-view-cell">
                        <Button
                          variant="outline"
                          size="sm"
                          className="invoice-view-button"
                          aria-pressed={selectedInvoice === String(row.don_hang_id)}
                          aria-label={'Xem chi tiết ' + row.ma_hoa_don}
                          onClick={(event) => {
                            triggerRef.current = event.currentTarget;
                            setParams((previous) => {
                              const next = new URLSearchParams(previous);
                              next.set('invoice', String(row.don_hang_id));
                              return next;
                            });
                          }}
                        >
                          <Eye size={14} /> Xem chi tiết
                        </Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination page={current} pages={pages} onChange={setPage} />
          </>
        ) : (
          <EmptyState
            title="Không có hóa đơn"
            description="Chưa có hóa đơn phù hợp với điều kiện tìm kiếm."
          />
        )}
      </QueryState>
      <InvoiceDrawer
        orderId={selectedInvoice}
        onOpenChange={(open) => {
          if (!open) closeInvoice();
        }}
        triggerRef={triggerRef}
      />
    </div>
  );
}
function InvoiceDrawer({ orderId, onOpenChange, triggerRef }) {
  const { user } = useAuth();
  const query = useQuery({
    queryKey: ['invoices', 'completed-paid-orders', user.id, orderId],
    queryFn: () => invoiceService.detail(orderId, user),
    enabled: !!orderId,
    staleTime: 0,
    refetchInterval: orderId ? 10000 : false,
  });
  const invoice = query.data;
  const issued = invoiceIssuedAt(invoice?.ngay_lap);
  const methods = invoice
    ? invoicePaymentMethods(invoice)
        .map((method) => invoicePaymentLabels[method] || method)
        .join(' · ')
    : '';
  const canPrint = query.isSuccess && !!invoice;
  return (
    <DialogPrimitive.Root modal={false} open={!!orderId} onOpenChange={onOpenChange}>
      <DialogPrimitive.Portal>
        <DialogPrimitive.Content
          className="dialog-content invoice-drawer"
          onInteractOutside={(event) => event.preventDefault()}
          onCloseAutoFocus={(event) => {
            if (triggerRef.current?.isConnected) {
              event.preventDefault();
              triggerRef.current.focus();
            }
          }}
        >
          <div className="dialog-heading">
            <div>
              <DialogPrimitive.Title>Chi tiết hóa đơn</DialogPrimitive.Title>
              <DialogPrimitive.Description>
                Thông tin bán hàng và thanh toán của hóa đơn.
              </DialogPrimitive.Description>
            </div>
            <DialogPrimitive.Close className="icon-button" aria-label="Đóng chi tiết hóa đơn">
              <X size={20} />
            </DialogPrimitive.Close>
          </div>
          <div className="invoice-drawer-body">
            <QueryState query={query}>
              {invoice && (
                <article className="invoice-document">
                  <h2 className="invoice-print-heading">WaterBus · Hóa đơn bán hàng</h2>
                  <dl className="invoice-meta">
                    <div>
                      <dt>Mã hóa đơn</dt>
                      <dd>
                        <strong>{invoice.ma_hoa_don}</strong>
                      </dd>
                    </div>
                    <div>
                      <dt>Ngày lập</dt>
                      <dd>
                        {issued.date}
                        {issued.time && ' - ' + issued.time}
                      </dd>
                    </div>
                    <div>
                      <dt>Mã đơn</dt>
                      <dd className="invoice-detail-order">
                        {invoice.ma_don || '#' + invoice.don_hang_id}
                      </dd>
                    </div>
                    <div>
                      <dt>Khách hàng</dt>
                      <dd>{invoice.ten_nguoi_nhan || 'Khách tại quầy'}</dd>
                    </div>
                    <div>
                      <dt>Nhân viên lập hóa đơn</dt>
                      <dd>{invoice.ten_nguoi_lap || 'Chưa ghi nhận'}</dd>
                    </div>
                  </dl>
                  <table className="invoice-detail-table">
                    <thead>
                      <tr>
                        <th>Sản phẩm</th>
                        <th className="invoice-quantity-cell">SL</th>
                        <th className="invoice-money-cell">Đơn giá</th>
                        <th className="invoice-money-cell">Thành tiền</th>
                      </tr>
                    </thead>
                    <tbody>
                      {invoice.items.map((item) => (
                        <tr key={item.id}>
                          <td>
                            <span>{item.ten_san_pham}</span>
                            <small>{item.ten_quy_cach}</small>
                          </td>
                          <td className="invoice-quantity-cell">{item.so_luong}</td>
                          <td className="invoice-money-cell">{money(item.don_gia)}</td>
                          <td className="invoice-money-cell">{money(item.thanh_tien)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                  <dl className="invoice-totals">
                    <div>
                      <dt>Tạm tính</dt>
                      <dd>
                        {money(
                          invoice.items.reduce((sum, item) => sum + Number(item.thanh_tien), 0),
                        )}
                      </dd>
                    </div>
                    <div>
                      <dt>Giảm giá</dt>
                      <dd>
                        {Number(invoice.giam_gia) > 0 ? '−' : ''}
                        {money(invoice.giam_gia)}
                      </dd>
                    </div>
                    <div>
                      <dt>Phí vận chuyển</dt>
                      <dd>{money(invoice.phi_van_chuyen)}</dd>
                    </div>
                    <div className="invoice-grand-total">
                      <dt>Tổng thanh toán</dt>
                      <dd>
                        <strong>{money(invoice.tong_thanh_toan)}</strong>
                      </dd>
                    </div>
                  </dl>
                  <dl className="invoice-payment-details">
                    <div>
                      <dt>Phương thức thanh toán</dt>
                      <dd>{methods || 'Chưa ghi nhận'}</dd>
                    </div>
                    <div>
                      <dt>Trạng thái</dt>
                      <dd className="invoice-detail-status">
                        {labels[invoice.trang_thai] || invoice.trang_thai}
                      </dd>
                    </div>
                  </dl>
                </article>
              )}
            </QueryState>
            <div className="invoice-drawer-actions">
              <Button
                variant="outline"
                className="invoice-print-button"
                disabled={!canPrint}
                onClick={() => {
                  if (canPrint) window.print();
                }}
                title="Mở hộp thoại in để in hoặc lưu PDF"
              >
                <Printer size={16} /> In hóa đơn / Xuất PDF
              </Button>
            </div>
          </div>
        </DialogPrimitive.Content>
      </DialogPrimitive.Portal>
    </DialogPrimitive.Root>
  );
}
export function InvoiceDetailPage() {
  const { orderId } = useParams();
  return <Navigate to={'/admin/invoices?invoice=' + encodeURIComponent(orderId)} replace />;
}
