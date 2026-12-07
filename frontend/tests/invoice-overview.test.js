import { describe, expect, it } from 'vitest';
import { invoicePaymentMethods, invoiceTotals, invoiceIssuedAt } from '../src/utils/invoices';

describe('invoice overview and payment methods', () => {
  it('uses successful payment methods and removes duplicates', () => {
    expect(
      invoicePaymentMethods({
        payment_methods: ['CASH', 'BANK_TRANSFER'],
        payments: [
          { phuong_thuc: 'CASH', trang_thai: 'SUCCESS' },
          { phuong_thuc: 'MOMO', trang_thai: 'FAILED' },
          { phuong_thuc: 'CARD', trang_thai: 'PENDING' },
        ],
      }),
    ).toEqual(['CASH', 'BANK_TRANSFER']);
  });
  it('counts each invoice once even when it has multiple payment methods', () => {
    expect(
      invoiceTotals([
        {
          tong_thanh_toan: '105000.00',
          payment_methods: ['CASH', 'BANK_TRANSFER'],
        },
        { tong_thanh_toan: '76000' },
        { tong_thanh_toan: 85000 },
      ]),
    ).toEqual({ count: 3, paid: 266000 });
  });
  it('returns zero totals for an empty filtered result', () => {
    expect(invoiceTotals([])).toEqual({ count: 0, paid: 0 });
  });
  it('shows the issue date and time in Vietnam including midnight boundaries', () => {
    expect(invoiceIssuedAt('2026-11-20T17:01:00Z')).toEqual({ date: '21/11/2026', time: '00:01' });
    expect(invoiceIssuedAt(null)).toEqual({ date: '—', time: '' });
  });
});
