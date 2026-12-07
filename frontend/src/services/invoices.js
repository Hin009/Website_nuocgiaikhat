import { allPages, get } from './http';
import { isMock } from './index';
import { orderService } from './mock';

function mockInvoice(order) {
  return {
    id: order.id,
    don_hang_id: order.id,
    ma_hoa_don: 'HD-' + order.id,
    ma_don: order.code || order.id,
    ngay_lap: order.confirmedAt || order.createdAt,
    kenh_ban: order.channel || 'ONLINE',
    trang_thai:
      order.status === 'CANCELLED' ? 'CANCELLED' : order.status === 'COMPLETED' ? 'PAID' : 'ISSUED',
    trang_thai_don: order.status,
    ten_nguoi_nhan: order.receiver,
    sdt_nguoi_nhan: order.phone,
    dia_chi_nhan: order.address,
    ten_nguoi_lap: order.confirmedByName || '',
    tong_thanh_toan: order.total,
    giam_gia: order.discountAmount || 0,
    phi_van_chuyen: order.shippingFee || 0,
    items: order.items.map((item, index) => ({
      id: index,
      ten_san_pham: item.name,
      ten_quy_cach: item.purchaseUnit || item.volume || '',
      so_luong: item.purchaseQuantity || item.quantity,
      don_gia: item.purchasePrice ?? item.price,
      thanh_tien: item.lineTotal ?? item.price * item.quantity,
    })),
    history: [],
    payments: order.payments?.length
      ? order.payments
      : [
          {
            phuong_thuc: order.paymentMethod,
            trang_thai: order.status === 'COMPLETED' ? 'SUCCESS' : 'PENDING',
          },
        ],
  };
}
async function mockList(user) {
  return (await orderService.list(user))
    .filter((order) => order.status === 'COMPLETED')
    .map(mockInvoice);
}
export function isManagedInvoice(invoice) {
  return (
    ['DA_GIAO', 'HOAN_TAT', 'COMPLETED'].includes(invoice.trang_thai_don) &&
    invoice.trang_thai === 'PAID' &&
    (invoice.thanh_toan_thanh_cong === true ||
      invoice.payments?.some((payment) => payment.trang_thai === 'SUCCESS'))
  );
}
export const invoiceService = {
  async list(user) {
    const invoices = isMock ? await mockList(user) : await allPages('/staff/invoices');
    return invoices.filter(isManagedInvoice);
  },
  async detail(orderId, user) {
    if (!isMock) {
      const invoice = await get('/staff/orders/' + encodeURIComponent(orderId) + '/invoice');
      if (!isManagedInvoice(invoice)) throw new Error('Không tìm thấy hóa đơn.');
      return invoice;
    }
    const invoice = (await mockList(user)).find((row) => String(row.don_hang_id) === orderId);
    if (!invoice || !isManagedInvoice(invoice)) throw new Error('Không tìm thấy hóa đơn.');
    return invoice;
  },
};
