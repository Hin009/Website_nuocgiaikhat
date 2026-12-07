import { beforeEach, describe, expect, it, vi } from 'vitest';
vi.mock('../src/services/index', () => ({ isMock: false }));
vi.mock('../src/services/http', () => ({ allPages: vi.fn(), get: vi.fn() }));
import { allPages, get } from '../src/services/http';
import { invoiceService } from '../src/services/invoices';

describe('invoice API filtering', () => {
  beforeEach(() => vi.clearAllMocks());
  it('rejects cancelled invoices and uncompleted orders even if the API returns them', async () => {
    allPages.mockResolvedValue([
      { id: 1, trang_thai_don: 'DA_GIAO', trang_thai: 'PAID', thanh_toan_thanh_cong: true },
      { id: 2, trang_thai_don: 'HOAN_TAT', trang_thai: 'PAID', thanh_toan_thanh_cong: true },
      { id: 3, trang_thai_don: 'DA_HUY', trang_thai: 'CANCELLED' },
      { id: 4, trang_thai_don: 'CHO_XAC_NHAN', trang_thai: 'ISSUED' },
      { id: 5, trang_thai_don: 'DANG_GIAO', trang_thai: 'PAID', thanh_toan_thanh_cong: true },
      { id: 6, trang_thai_don: 'DA_GIAO', trang_thai: 'CANCELLED' },
      { id: 7, trang_thai: 'PAID', thanh_toan_thanh_cong: true },
      { id: 8, trang_thai_don: 'DA_GIAO', trang_thai: 'ISSUED', thanh_toan_thanh_cong: false },
      { id: 9, trang_thai_don: 'DA_GIAO', trang_thai: 'PAID', thanh_toan_thanh_cong: false },
    ]);
    expect((await invoiceService.list({})).map((row) => row.id)).toEqual([1, 2]);
  });
  it.each(['DA_HUY', 'CHO_XAC_NHAN', 'DANG_CHUAN_BI', 'DANG_GIAO', 'TU_CHOI'])(
    'blocks direct details for %s',
    async (status) => {
      get.mockResolvedValue({
        trang_thai_don: status,
        trang_thai: 'PAID',
        thanh_toan_thanh_cong: true,
      });
      await expect(invoiceService.detail('41', {})).rejects.toThrow('Không tìm thấy hóa đơn.');
    },
  );
});

it.each(['PENDING', 'FAILED', 'REFUNDED'])(
  'blocks completed invoice with payment %s',
  async (status) => {
    get.mockResolvedValue({
      trang_thai_don: 'DA_GIAO',
      trang_thai: 'PAID',
      payments: [{ trang_thai: status }],
    });
    await expect(invoiceService.detail('41', {})).rejects.toThrow('Không tìm thấy hóa đơn.');
  },
);
