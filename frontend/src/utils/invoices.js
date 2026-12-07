export const invoicePaymentLabels = {
  BANK_TRANSFER: 'Chuyển khoản',
  COD: 'Thanh toán khi nhận hàng (COD)',
  CASH: 'Tiền mặt',
  QR: 'Quét mã QR',
  MOMO: 'MoMo',
  VNPAY: 'VNPay',
  ZALOPAY: 'ZaloPay',
  CARD: 'Thẻ',
};
export function invoicePaymentMethods(invoice) {
  const methods = [
    ...(Array.isArray(invoice.payment_methods) ? invoice.payment_methods : []),
    ...(invoice.payments || [])
      .filter((payment) => payment.trang_thai === 'SUCCESS')
      .map((payment) => payment.phuong_thuc),
  ];
  return [...new Set(methods.filter(Boolean))];
}
export function invoiceTotals(invoices) {
  return invoices.reduce(
    (totals, invoice) => ({
      count: totals.count + 1,
      paid: totals.paid + (Number(invoice.tong_thanh_toan) || 0),
    }),
    { count: 0, paid: 0 },
  );
}
const calendarDate = new Intl.DateTimeFormat('vi-VN', {
  timeZone: 'Asia/Ho_Chi_Minh',
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
});
const calendarTime = new Intl.DateTimeFormat('vi-VN', {
  timeZone: 'Asia/Ho_Chi_Minh',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
});
export function invoiceIssuedAt(value) {
  const timestamp = value ? new Date(value) : null;
  return timestamp && Number.isFinite(timestamp.getTime())
    ? { date: calendarDate.format(timestamp), time: calendarTime.format(timestamp) }
    : { date: '—', time: '' };
}
