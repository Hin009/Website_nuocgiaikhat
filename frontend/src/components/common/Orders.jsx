import { Fragment, useRef, useState } from 'react';
import * as DialogPrimitive from '@radix-ui/react-dialog';
import { Link, Navigate, useParams, useSearchParams } from 'react-router-dom';
import { ChevronDown, Search, ShoppingBag, ArrowLeft, PackageCheck, Eye, X } from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
import { useOrders, useAction } from '@/hooks/useData';
import { orderService, transitions, isMock } from '@/services';
import { QueryState, EmptyState, PageHeading, StatusBadge, Pagination, Field } from './Shared';
import { Button } from '@/components/ui/button';
import { ConfirmDialog } from '@/components/ui/alert-dialog';
import { DrinkArt } from '@/components/customer/DrinkArt';
import { money, date, normalize, statusLabels, paymentMethodLabels } from '@/utils/format';
import ReportPeriodFilter from '@/pages/admin/ReportPeriodFilter';
import { createReportPeriod, reportPeriodBounds, isWithinReportPeriod } from '@/utils/reports';
import './orders.css';

export function OrdersPage({ admin = false }) {
  const { user } = useAuth();
  const query = useOrders(user);
  const [q, setQ] = useState('');
  const [period, setPeriod] = useState(createReportPeriod);
  const periodBounds = reportPeriodBounds(period);
  const [params, setParams] = useSearchParams();
  const [status, setStatus] = useState(
    statusLabels[params.get('status')] ? params.get('status') : '',
  );
  const [page, setPage] = useState(1);
  const [expandedId, setExpandedId] = useState(null);
  const triggerRef = useRef(null);
  const selectedId = admin ? params.get('order') : expandedId;
  const closeOrder = () =>
    setParams(
      (previous) => {
        const next = new URLSearchParams(previous);
        next.delete('order');
        return next;
      },
      { replace: true },
    );
  const toggleOrder = (id, event) => {
    if (!admin) {
      setExpandedId((previous) => (previous === id ? null : id));
      return;
    }
    triggerRef.current = event.currentTarget;
    setParams(
      (previous) => {
        const next = new URLSearchParams(previous);
        next.set('order', id);
        return next;
      },
      { replace: !!selectedId },
    );
  };
  const orders = (query.data || []).filter(
    (o) =>
      normalize(
        [o.id, o.code, o.receiver, ...(admin ? [o.confirmedByName, o.confirmedByCode] : [])].join(
          ' ',
        ),
      ).includes(normalize(q)) &&
      (!status || o.status === status) &&
      isWithinReportPeriod(o.createdAt, periodBounds),
  );
  const activeOrders = orders.filter((order) => order.status !== 'CANCELLED');
  const totalValue = activeOrders.reduce((sum, order) => sum + (Number(order.total) || 0), 0);
  const completedValue = activeOrders
    .filter((order) => order.status === 'COMPLETED')
    .reduce((sum, order) => sum + (Number(order.total) || 0), 0);
  const current = Math.min(page, Math.max(1, Math.ceil(orders.length / 8)));
  return (
    <>
      <PageHeading
        title={admin ? 'Quản lý đơn hàng' : 'Đơn hàng của tôi'}
        description="Theo dõi và xem chi tiết các đơn hàng."
      />
      <div
        className={admin ? 'data-panel order-management' : 'data-panel'}
        data-detail-open={admin && !!selectedId}
      >
        {admin && (
          <dl
            className="order-overview"
            aria-label="Thông tin chung đơn hàng"
            aria-busy={query.isPending}
          >
            <div>
              <dt>Tổng giá trị đơn hàng</dt>
              <dd>{query.isSuccess ? money(totalValue) : '—'}</dd>
              <small>Không gồm đơn đã hủy</small>
            </div>
            <div>
              <dt>Giá trị đơn hoàn thành</dt>
              <dd>{query.isSuccess ? money(completedValue) : '—'}</dd>
              <small>Theo bộ lọc hiện tại</small>
            </div>
          </dl>
        )}
        <div className="data-toolbar orders-toolbar">
          <div className="inline-search">
            <Search size={17} />
            <input
              aria-label="Tìm đơn hàng"
              placeholder={
                admin ? 'Tìm mã đơn, người nhận, nhân viên xác nhận…' : 'Tìm mã đơn, người nhận…'
              }
              value={q}
              onChange={(e) => {
                setQ(e.target.value);
                setPage(1);
                setExpandedId(null);
              }}
            />
          </div>
          <select
            aria-label="Lọc trạng thái"
            value={status}
            onChange={(e) => {
              setStatus(e.target.value);
              setPage(1);
              setExpandedId(null);
            }}
          >
            <option value="">Tất cả trạng thái</option>
            {Object.entries(statusLabels).map(([id, label]) => (
              <option key={id} value={id}>
                {label}
              </option>
            ))}
          </select>
          <ReportPeriodFilter
            value={period}
            onChange={(next) => {
              setPeriod(next);
              setPage(1);
              setExpandedId(null);
            }}
            label="Lọc thời gian đơn hàng"
            types={admin ? undefined : ['all', 'day', 'month']}
          />
        </div>
        {!periodBounds.valid && (
          <p className="form-error orders-filter-error" role="alert">
            {admin
              ? 'Chọn ngày, tháng, quý hoặc năm hợp lệ để lọc theo ngày đặt đơn.'
              : 'Chọn ngày hoặc tháng hợp lệ để lọc theo ngày đặt đơn.'}
          </p>
        )}
        <QueryState query={query}>
          {orders.length ? (
            <>
              <div className="table-scroll">
                <table>
                  <thead>
                    <tr>
                      <th>Mã đơn hàng</th>
                      {admin && <th>Khách hàng</th>}
                      <th>Ngày đặt</th>
                      <th className={admin ? 'order-money-cell' : undefined}>Tổng tiền</th>
                      <th>Trạng thái</th>
                      <th>
                        <span className="sr-only">Chi tiết</span>
                      </th>
                    </tr>
                  </thead>
                  <tbody>
                    {orders.slice((current - 1) * 8, current * 8).map((o) => (
                      <Fragment key={o.id}>
                        <tr data-selected={admin && selectedId === o.id}>
                          <td>
                            <button
                              type="button"
                              className="order-id order-toggle"
                              onClick={(event) => toggleOrder(o.id, event)}
                              aria-expanded={selectedId === o.id}
                              aria-controls={'order-details-' + o.id}
                            >
                              #{o.id}
                            </button>
                            <small>{o.items.reduce((s, i) => s + i.quantity, 0)} sản phẩm</small>
                          </td>
                          {admin && (
                            <td>
                              {o.receiver}
                              <small>{o.phone}</small>
                            </td>
                          )}
                          <td>{date(o.createdAt)}</td>
                          <td className={admin ? 'order-money-cell' : undefined}>
                            <strong>{money(o.total)}</strong>
                            {!isMock &&
                              o.payments?.map((p) => (
                                <small key={p.id}>
                                  {paymentMethodLabels[p.phuong_thuc] || p.phuong_thuc} ·{' '}
                                  {{
                                    SUCCESS: 'Đã thanh toán',
                                    PENDING: 'Chờ thanh toán',
                                    FAILED: 'Thất bại',
                                    REFUNDED: 'Đã hoàn tiền',
                                  }[p.trang_thai] || p.trang_thai}
                                </small>
                              ))}
                          </td>
                          <td>
                            <StatusBadge status={o.status} />
                          </td>
                          <td className={admin ? 'order-view-cell' : undefined}>
                            {admin ? (
                              <Button
                                variant="outline"
                                size="sm"
                                className="order-view-button"
                                aria-label={'Chi tiết đơn ' + o.id}
                                aria-expanded={selectedId === o.id}
                                aria-controls={'order-details-' + o.id}
                                onClick={(event) => toggleOrder(o.id, event)}
                              >
                                <Eye size={14} /> Xem chi tiết
                              </Button>
                            ) : (
                              <button
                                type="button"
                                className="icon-button order-expand"
                                aria-label={'Chi tiết đơn ' + o.id}
                                aria-expanded={selectedId === o.id}
                                aria-controls={'order-details-' + o.id}
                                onClick={(event) => toggleOrder(o.id, event)}
                              >
                                <ChevronDown size={18} />
                              </button>
                            )}
                          </td>
                        </tr>
                        {!admin && expandedId === o.id && (
                          <tr className="order-expanded-row">
                            <td colSpan={5}>
                              <section
                                id={'order-details-' + o.id}
                                className="order-inline-details"
                                aria-label={'Chi tiết đơn ' + o.id}
                              >
                                <OrderDetails id={o.id} admin={admin} inline />
                              </section>
                            </td>
                          </tr>
                        )}
                      </Fragment>
                    ))}
                  </tbody>
                </table>
              </div>
              <Pagination
                page={current}
                pages={Math.ceil(orders.length / 8)}
                onChange={(nextPage) => {
                  setPage(nextPage);
                  setExpandedId(null);
                }}
              />
            </>
          ) : (
            <EmptyState
              icon={ShoppingBag}
              title="Chưa có đơn hàng phù hợp"
              description="Thử thay đổi bộ lọc hoặc tạo đơn hàng."
            />
          )}
        </QueryState>
      </div>
      {admin && (
        <DialogPrimitive.Root
          modal={false}
          open={!!selectedId}
          onOpenChange={(open) => {
            if (!open) closeOrder();
          }}
        >
          <DialogPrimitive.Portal>
            <DialogPrimitive.Content
              className="dialog-content order-drawer"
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
                  <DialogPrimitive.Title>Chi tiết đơn hàng</DialogPrimitive.Title>
                  <DialogPrimitive.Description>
                    Thông tin và trạng thái xử lý đơn hàng.
                  </DialogPrimitive.Description>
                </div>
                <DialogPrimitive.Close className="icon-button" aria-label="Đóng chi tiết đơn hàng">
                  <X size={20} />
                </DialogPrimitive.Close>
              </div>
              <section
                id={'order-details-' + selectedId}
                className="order-drawer-body"
                aria-label={'Chi tiết đơn ' + selectedId}
              >
                <OrderDetails key={selectedId} id={selectedId} admin inline />
              </section>
            </DialogPrimitive.Content>
          </DialogPrimitive.Portal>
        </DialogPrimitive.Root>
      )}
    </>
  );
}
export function OrderDetailPage({ admin = false }) {
  const { id } = useParams();
  return admin ? (
    <Navigate to={'/admin/orders?order=' + encodeURIComponent(id)} replace />
  ) : (
    <OrderDetails key={id} id={id} />
  );
}
function OrderDetails({ id, admin = false, inline = false }) {
  const { user } = useAuth();
  const query = useOrders(user);
  const [next, setNext] = useState('');
  const [note, setNote] = useState('');
  const [reasonError, setReasonError] = useState(false);
  const action = useAction(
    (values) => orderService.change(user, id, values.status, values.note),
    'Đã cập nhật trạng thái đơn',
  );
  const order = query.data?.find((o) => o.id === id);
  const transfer = order?.payments?.find((payment) => payment.phuong_thuc === 'BANK_TRANSFER');
  const transferBlocked = !!transfer && (!transfer.customer_confirmed_at || user.role !== 'ADMIN');
  const allowed = order
    ? admin
      ? order.channel === 'TAI_QUAY'
        ? []
        : transitions[order.status] || []
      : order.status === 'PENDING'
        ? ['CANCELLED']
        : []
    : [];
  const confirm = async () => {
    if (next === 'CANCELLED' && !note.trim()) {
      setReasonError(true);
      return;
    }
    try {
      await action.mutateAsync({ status: next, note });
      setNext('');
      setNote('');
    } catch {
      /* lỗi đã có toast */
    }
  };
  return (
    <QueryState query={query}>
      {order ? (
        <>
          {!inline && (
            <Link to={admin ? '/admin/orders' : '/account/orders'} className="back-link">
              <ArrowLeft size={16} />
              Danh sách đơn hàng
            </Link>
          )}
          <PageHeading
            headingLevel={inline ? 'h2' : 'h1'}
            title={'Đơn hàng #' + order.id}
            description={'Đặt ngày ' + date(order.createdAt)}
            action={<StatusBadge status={order.status} />}
          />

          <div className="order-detail-grid">
            <div>
              <div className="form-card">
                <h3>Sản phẩm trong đơn</h3>
                {order.items.map((item) => (
                  <div
                    className="order-detail-item"
                    key={item.id || item.packageId || item.productId}
                  >
                    <div className="mini-art" style={{ background: item.accent }}>
                      <DrinkArt product={item} />
                    </div>
                    <div>
                      <strong>{item.name}</strong>
                      <small>
                        {item.volume} · Số lượng {item.purchaseQuantity || item.quantity}{' '}
                        {item.purchaseUnit?.toLowerCase() || 'sản phẩm'}
                      </small>
                    </div>
                    <strong>{money(item.lineTotal ?? item.price * item.quantity)}</strong>
                  </div>
                ))}
                <div className="order-totals">
                  <p>
                    <span>Tạm tính</span>
                    {money(order.subtotal)}
                  </p>
                  {order.discountAmount > 0 && (
                    <p className="order-discount">
                      <span>Giảm giá ({order.voucherCode})</span>
                      <strong>-{money(order.discountAmount)}</strong>
                    </p>
                  )}
                  <p>
                    <span>Phí giao hàng</span>
                    {money(order.shippingFee)}
                  </p>
                  {order.shippingDiscountAmount > 0 && (
                    <p className="order-shipping-discount">
                      <span>Giảm phí giao hàng ({order.voucherCode})</span>
                      <strong>-{money(order.shippingDiscountAmount)}</strong>
                    </p>
                  )}
                  <p>
                    <strong>Tổng cộng</strong>
                    <strong>{money(order.total)}</strong>
                  </p>
                </div>
              </div>
              <div className="form-card">
                <h3>
                  <PackageCheck size={20} />
                  Lịch sử đơn hàng
                </h3>
                {order.history.length ? (
                  order.history.map((h, i) => (
                    <div className="timeline-item" key={i}>
                      <i />
                      <div>
                        <strong>{statusLabels[h.status]}</strong>
                        <small>{new Date(h.at).toLocaleString('vi-VN')}</small>
                        {h.note && <p>{h.note}</p>}
                      </div>
                    </div>
                  ))
                ) : (
                  <p>Đơn hàng chưa có thông tin sản phẩm chi tiết.</p>
                )}
              </div>
            </div>
            <aside>
              <div className="form-card order-confirmation-card">
                <h3>Nhân viên xác nhận</h3>
                <strong>
                  {order.confirmedByName ||
                    (order.status === 'PENDING' ? 'Chưa xác nhận' : 'Chưa ghi nhận thông tin')}
                </strong>
                {order.confirmedByCode && <p>Mã nhân viên: {order.confirmedByCode}</p>}
                {order.confirmedAt && (
                  <p>
                    Xác nhận lúc:{' '}
                    {new Date(order.confirmedAt).toLocaleString('vi-VN', {
                      timeZone: 'Asia/Ho_Chi_Minh',
                    })}
                  </p>
                )}
              </div>
              <div className="form-card">
                <h3>Thông tin nhận hàng</h3>
                <strong>{order.receiver}</strong>
                <p>{order.phone}</p>
                <p>{order.address}</p>
                {order.note && <p>Ghi chú: {order.note}</p>}
                <hr />
                <h3>Thanh toán</h3>
                <p>
                  {paymentMethodLabels[order.paymentMethod] ||
                    order.paymentMethod ||
                    'Thanh toán khi nhận hàng (COD)'}
                </p>
                {!isMock &&
                  order.payments.map((payment) => (
                    <div key={payment.id}>
                      <p>
                        {{
                          PENDING: 'Chờ thanh toán',
                          SUCCESS: 'Đã thanh toán',
                          FAILED: 'Thanh toán thất bại',
                          CANCELLED: 'Đã hủy',
                          REFUNDED: 'Đã hoàn tiền',
                        }[payment.trang_thai] || payment.trang_thai}
                      </p>
                      {payment.environment && <p>Môi trường: {payment.environment}</p>}
                      {payment.ma_giao_dich && <p>Mã giao dịch: {payment.ma_giao_dich}</p>}
                      {payment.phuong_thuc === 'BANK_TRANSFER' &&
                        payment.trang_thai === 'PENDING' && (
                          <p>
                            {payment.customer_confirmed_at
                              ? 'Khách đã xác nhận thanh toán · Chờ admin kiểm tra tiền'
                              : 'Khách chưa xác nhận thanh toán'}
                          </p>
                        )}
                      {payment.paid_at && (
                        <p>Thanh toán lúc: {new Date(payment.paid_at).toLocaleString('vi-VN')}</p>
                      )}
                    </div>
                  ))}
                {isMock && <small>Không phản ánh thanh toán thực tế.</small>}
                {!admin && order.paymentMethod === 'BANK_TRANSFER' && (
                  <p>
                    <Link to={`/payments/bank-transfer/${order.id}`}>
                      Xem mã QR và xác nhận thanh toán
                    </Link>
                  </p>
                )}
              </div>
              {allowed.length > 0 && (
                <div className="form-card">
                  <h3>{admin ? 'Xử lý đơn hàng' : 'Thao tác'}</h3>
                  {admin && order.status === 'PENDING' && transfer && (
                    <p role="status">
                      {!transfer.customer_confirmed_at
                        ? 'Chưa thể xác nhận đơn: khách hàng chưa xác nhận thanh toán.'
                        : user.role !== 'ADMIN'
                          ? 'Chỉ admin được xác nhận đơn chuyển khoản.'
                          : 'Khách đã xác nhận thanh toán. Kiểm tra tiền trong tài khoản trước khi xác nhận đơn.'}
                    </p>
                  )}
                  <div className="form-stack">
                    {allowed.map((status) => (
                      <Button
                        key={status}
                        variant={status === 'CANCELLED' ? 'outline' : 'default'}
                        disabled={action.isPending || (status === 'CONFIRMED' && transferBlocked)}
                        onClick={() => {
                          setNext(status);
                          setReasonError(false);
                        }}
                      >
                        {
                          {
                            CONFIRMED: 'Xác nhận đơn',
                            SHIPPING: 'Bắt đầu giao hàng',
                            COMPLETED: 'Hoàn thành đơn',
                            CANCELLED: 'Hủy đơn hàng',
                          }[status]
                        }
                      </Button>
                    ))}
                  </div>
                </div>
              )}
            </aside>
          </div>
          <ConfirmDialog
            open={!!next}
            onOpenChange={(v) => !v && !action.isPending && setNext('')}
            title={'Chuyển sang “' + (statusLabels[next] || '') + '”?'}
            description={
              isMock
                ? 'Tồn kho đã được giữ khi đặt đơn. Hủy đơn sẽ hoàn lại số lượng đã giữ.'
                : next === 'CONFIRMED' && transfer
                  ? 'Xác nhận bạn đã kiểm tra và nhận đủ tiền chuyển khoản. Thao tác này xác nhận thanh toán và đơn hàng.'
                  : 'Xác nhận đơn sẽ giữ số lượng hàng. Hủy đơn đã xác nhận sẽ hoàn lại số lượng. Vui lòng kiểm tra trước khi tiếp tục.'
            }
            pending={action.isPending}
            onConfirm={confirm}
          >
            {next === 'CANCELLED' && (
              <Field label="Lý do hủy đơn" error={reasonError ? 'Vui lòng nhập lý do hủy.' : null}>
                <textarea value={note} onChange={(e) => setNote(e.target.value)} rows={3} />
              </Field>
            )}
          </ConfirmDialog>
        </>
      ) : (
        <EmptyState
          title="Không tìm thấy đơn hàng"
          description="Đơn hàng không tồn tại hoặc không thuộc tài khoản của bạn."
        />
      )}
    </QueryState>
  );
}
