import { beforeEach, describe, expect, it, vi } from 'vitest';
vi.mock('../src/services/index', () => ({ isMock: true }));
vi.mock('../src/services/mock', () => ({ orderService: { list: vi.fn() } }));
import { orderService } from '../src/services/mock';
import { invoiceService } from '../src/services/invoices';

describe('completed order invoices', () => {
  const user = { id: 'staff', role: 'STAFF' };
  beforeEach(() => {
    orderService.list.mockResolvedValue(
      ['PENDING', 'CONFIRMED', 'SHIPPING', 'COMPLETED', 'CANCELLED', 'REJECTED'].map((status) => ({
        id: status,
        status,
        confirmedAt: '2026-11-01T09:00:00+07:00',
        total: 10000,
        items: [],
      })),
    );
  });
  it('only lists completed orders even when cancelled orders were previously confirmed', async () => {
    expect((await invoiceService.list(user)).map((invoice) => invoice.don_hang_id)).toEqual([
      'COMPLETED',
    ]);
  });
  it.each(['PENDING', 'CONFIRMED', 'SHIPPING', 'CANCELLED', 'REJECTED'])(
    'blocks direct invoice access for %s orders',
    async (status) => {
      await expect(invoiceService.detail(status, user)).rejects.toThrow('Không tìm thấy hóa đơn.');
    },
  );
  it('allows completed invoice details', async () => {
    await expect(invoiceService.detail('COMPLETED', user)).resolves.toMatchObject({
      don_hang_id: 'COMPLETED',
    });
  });
});

it('excludes completed mock orders whose payments have not succeeded', async () => {
  orderService.list.mockResolvedValue([
    { id: 'unpaid', status: 'COMPLETED', items: [], payments: [{ trang_thai: 'PENDING' }] },
  ]);
  expect(await invoiceService.list({ role: 'STAFF' })).toEqual([]);
  await expect(invoiceService.detail('unpaid', {})).rejects.toThrow('Không tìm thấy hóa đơn.');
});
