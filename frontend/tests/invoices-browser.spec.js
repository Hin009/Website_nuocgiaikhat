import { test, expect } from '@playwright/test';

for (const role of ['QUAN_TRI_VIEN', 'NHAN_VIEN']) {
  test(role + ' can search, filter, view and print invoices', async ({ page }) => {
    const errors = [];
    page.on('pageerror', (error) => errors.push(error.message));
    await page.addInitScript(() =>
      sessionStorage.setItem(
        'waterbus.api.session',
        JSON.stringify({ token: 'invoice-test', portal: 'management' }),
      ),
    );
    const rows = [
      {
        id: 1,
        don_hang_id: 41,
        trang_thai_don: 'DA_GIAO',
        ma_hoa_don: 'HD-41',
        ma_don: 'DH-41',
        ten_nguoi_nhan: 'Nguyễn An',
        sdt_nguoi_nhan: '0901234567',
        ten_nguoi_lap: 'Lê Bình',
        ngay_lap: '2026-11-01T09:00:00+07:00',
        tong_thanh_toan: 105000,
        trang_thai: 'PAID',
        thanh_toan_thanh_cong: true,
        payment_methods: ['BANK_TRANSFER'],
        kenh_ban: 'ONLINE',
        giam_gia: 10000,
        phi_van_chuyen: 15000,
      },
      {
        id: 2,
        don_hang_id: 42,
        trang_thai_don: 'HOAN_TAT',
        ma_hoa_don: 'HD-42',
        ma_don: 'DH-42',
        ten_nguoi_nhan: 'Trần Minh',
        ngay_lap: '2026-10-15T09:00:00+07:00',
        tong_thanh_toan: 20000,
        trang_thai: 'ISSUED',
      },
    ];
    rows.push(
      {
        id: 3,
        don_hang_id: 43,
        ma_hoa_don: 'HD-43',
        trang_thai_don: 'DA_HUY',
        trang_thai: 'CANCELLED',
      },
      {
        id: 4,
        don_hang_id: 44,
        ma_hoa_don: 'HD-44',
        trang_thai_don: 'CHO_XAC_NHAN',
        trang_thai: 'ISSUED',
      },
      {
        id: 5,
        don_hang_id: 45,
        ma_hoa_don: 'HD-45',
        trang_thai_don: 'DANG_GIAO',
        trang_thai: 'PAID',
        thanh_toan_thanh_cong: true,
      },
    );
    rows.push(
      {
        id: 6,
        don_hang_id: 46,
        trang_thai_don: 'DA_GIAO',
        ma_hoa_don: 'HD-46',
        ma_don: 'DH-46',
        ten_nguoi_nhan: 'Khách tiền mặt',
        ngay_lap: '2026-10-15T09:00:00+07:00',
        tong_thanh_toan: 76000,
        trang_thai: 'PAID',
        thanh_toan_thanh_cong: true,
        payment_methods: ['CASH'],
      },
      {
        id: 7,
        don_hang_id: 47,
        trang_thai_don: 'DA_GIAO',
        ma_hoa_don: 'HD-47',
        ma_don: 'DH-47',
        ten_nguoi_nhan: 'Khách COD',
        ngay_lap: '2026-09-15T09:00:00+07:00',
        tong_thanh_toan: 85000,
        trang_thai: 'PAID',
        thanh_toan_thanh_cong: true,
        payment_methods: ['COD'],
      },
    );
    let failDetail = false;
    await page.route('**/api/v1/**', (route) => {
      const path = new URL(route.request().url()).pathname.replace('/api/v1', '');
      let data = { items: [], total: 0 };
      if (path === '/auth/me')
        data = {
          account: { id: 1, email: 'staff@test.invalid', trang_thai: 'ACTIVE' },
          roles: [role],
          permissions: ['INVOICE_READ'],
        };
      else if (path === '/staff/profile') data = { id: 7, ho_ten: 'Lê Bình' };
      else if (path === '/staff/invoices') data = { items: rows, total: rows.length };
      else if (path === '/staff/orders/41/invoice') {
        if (failDetail)
          return route.fulfill({ status: 404, json: { message: 'Không tìm thấy hóa đơn.' } });
        data = {
          ...rows[0],
          trang_thai_don: 'DA_GIAO',
          dia_chi_nhan: '12 Nguyễn Huệ',
          items: [
            {
              id: 1,
              ten_san_pham: 'Nước cam',
              ten_quy_cach: 'Chai',
              so_luong: 2,
              don_gia: 50000,
              thanh_tien: 100000,
            },
          ],
          history: [
            { id: 1, trang_thai_moi: 'PAID', ly_do: 'Đã nhận tiền', thoi_gian: rows[0].ngay_lap },
          ],
          payments: [{ id: 1, phuong_thuc: 'BANK_TRANSFER', trang_thai: 'SUCCESS' }],
        };
      } else if (path === '/staff/orders/46/invoice')
        data = {
          ...rows.find((row) => row.don_hang_id === 46),
          ten_nguoi_lap: 'Mai An',
          giam_gia: 0,
          phi_van_chuyen: 1000,
          items: [
            {
              id: 2,
              ten_san_pham: 'Nước suối',
              ten_quy_cach: 'Chai',
              so_luong: 3,
              don_gia: 25000,
              thanh_tien: 75000,
            },
          ],
          payments: [{ id: 2, phuong_thuc: 'CASH', trang_thai: 'SUCCESS' }],
          history: [],
        };
      return route.fulfill({ json: data });
    });
    await page.goto('/admin/invoices');
    await expect(page.getByRole('link', { name: 'Hóa đơn', exact: true })).toBeVisible();
    await expect(page.locator('.invoice-list-table .invoice-code')).toHaveText([
      'HD-41',
      'HD-46',
      'HD-47',
    ]);
    await expect(page.getByLabel('Trạng thái hóa đơn', { exact: true })).toHaveCount(0);
    await expect(page.getByRole('columnheader', { name: 'Nhân viên', exact: true })).toHaveCount(0);
    await expect(page.getByRole('columnheader', { name: 'Thanh toán', exact: true })).toBeVisible();
    await expect(page.locator('.invoice-management')).not.toContainText('Lê Bình');
    const stats = page.locator('.invoice-overview dd');
    await expect(stats).toHaveCount(2);
    await expect(stats.nth(0)).toHaveText('3');
    await expect(stats.nth(1)).toContainText('266.000');
    const search = page.getByRole('textbox', { name: 'Tìm hóa đơn' });
    await search.fill('nguyen an');
    await expect(page.locator('.invoice-list-table .invoice-code')).toHaveText(['HD-41']);
    await expect(stats.nth(0)).toHaveText('1');
    await search.fill('le binh');
    await expect(page.getByText('Không có hóa đơn', { exact: true })).toBeVisible();
    await search.fill('DH-41');
    await expect(
      page.locator('.invoice-list-table .invoice-code').filter({ hasText: /^HD-41$/ }),
    ).toBeVisible();
    await search.fill('');
    const method = page.getByLabel('Phương thức thanh toán', { exact: true });
    await method.selectOption('BANK_TRANSFER');
    await expect(page.locator('.invoice-list-table .invoice-code')).toHaveText(['HD-41']);
    await expect(stats.nth(1)).toContainText('105.000');
    await method.selectOption('CASH');
    await expect(page.locator('.invoice-list-table .invoice-code')).toHaveText(['HD-46']);
    await expect(stats.nth(1)).toContainText('76.000');
    await method.selectOption('COD');
    await expect(page.locator('.invoice-list-table .invoice-code')).toHaveText(['HD-47']);
    await method.selectOption('QR');
    await expect(stats.nth(0)).toHaveText('0');
    await expect(page.getByText('Không có hóa đơn', { exact: true })).toBeVisible();
    await method.selectOption('');
    const timeFilter = page.getByLabel('Lọc theo', { exact: true });
    await timeFilter.selectOption('day');
    await page.getByLabel('Ngày', { exact: true }).fill('2026-11-01');
    await expect(page.locator('.invoice-list-table .invoice-code')).toHaveText(['HD-41']);
    await timeFilter.selectOption('quarter');
    await page.getByLabel('Năm', { exact: true }).fill('2026');
    await page.getByLabel('Quý', { exact: true }).selectOption('4');
    await expect(page.locator('.invoice-list-table .invoice-code')).toHaveText(['HD-41', 'HD-46']);
    await page.getByLabel('Quý', { exact: true }).selectOption('3');
    await expect(page.locator('.invoice-list-table .invoice-code')).toHaveText(['HD-47']);
    await timeFilter.selectOption('year');
    await page.getByLabel('Năm', { exact: true }).fill('2026');
    await expect(stats.nth(0)).toHaveText('3');
    await page.getByLabel('Năm', { exact: true }).fill('2025');
    await expect(stats.nth(0)).toHaveText('0');
    await page.getByLabel('Năm', { exact: true }).fill('2026');
    const originalViewport = page.viewportSize();
    for (const width of [1440, 1024, 768, 390]) {
      await page.setViewportSize({ width, height: 900 });
      for (const type of ['all', 'day', 'month', 'quarter', 'year']) {
        await timeFilter.selectOption(type);
        const group = page.getByRole('group', { name: 'Lọc theo ngày lập hóa đơn', exact: true });
        await expect(group).toHaveAttribute('data-period-type', type);
        const layout = await group.evaluate((node) => {
          const parent = node.getBoundingClientRect();
          const controls = [
            ...node.querySelectorAll(
              ':scope > label > select, :scope > label > input, .report-month-input > input',
            ),
          ].map((input) => {
            const box = input.getBoundingClientRect();
            return { x: box.x, y: box.y, right: box.right, height: box.height, width: box.width };
          });
          return { controls, left: parent.left, right: parent.right };
        });
        expect(layout.controls).toHaveLength(type === 'all' ? 1 : type === 'quarter' ? 3 : 2);
        const tops = layout.controls.map((box) => box.y);
        expect(Math.max(...tops) - Math.min(...tops)).toBeLessThan(1);
        for (const box of layout.controls) {
          expect(Math.round(box.height)).toBe(46);
          expect(box.width).toBeGreaterThan(60);
          expect(box.x).toBeGreaterThanOrEqual(layout.left - 1);
          expect(box.right).toBeLessThanOrEqual(layout.right + 1);
        }
        for (let index = 1; index < layout.controls.length; index++) {
          expect(layout.controls[index - 1].right).toBeLessThanOrEqual(
            layout.controls[index].x + 1,
          );
        }
        expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(
          true,
        );
      }
    }
    await page.setViewportSize(originalViewport);
    await page.getByLabel('Lọc theo', { exact: true }).selectOption('month');
    await page.getByLabel('Tháng', { exact: true }).fill('11/2026');
    await expect(page.locator('.invoice-list-table .invoice-code')).toHaveText(['HD-41']);
    await expect(page.locator('.invoice-issued-at').first()).toContainText('01/11/2026');
    await expect(page.locator('.invoice-issued-at').first()).toContainText('09:00');
    await search.fill('khong ton tai');
    await expect(page.getByText('Không có hóa đơn', { exact: true })).toBeVisible();
    await search.fill('');
    const viewInvoice = page.getByRole('button', { name: 'Xem chi tiết HD-41', exact: true });
    await expect(page.locator('.invoice-management a[href^="/admin/orders"]')).toHaveCount(0);
    await expect(page.locator('.invoice-management a[href^="/admin/invoices/"]')).toHaveCount(0);
    await viewInvoice.click();
    const drawer = page.getByRole('dialog', { name: 'Chi tiết hóa đơn', exact: true });
    await expect(drawer).toBeVisible();
    expect(new URL(page.url()).pathname).toBe('/admin/invoices');
    await expect
      .poll(async () => {
        const box = await drawer.boundingBox();
        return Math.abs(box.x + box.width - page.viewportSize().width);
      })
      .toBeLessThan(1);
    await expect(page.locator('.invoice-drawer-overlay')).toHaveCount(0);
    await expect(page.locator('.invoice-list-table tr[data-selected="true"]')).toContainText(
      'HD-41',
    );
    await timeFilter.selectOption('all');
    await expect(drawer).toBeVisible();
    await page
      .locator('.invoice-list-table tr')
      .filter({ hasText: 'HD-46' })
      .getByRole('button')
      .click();
    await expect(drawer.locator('.invoice-meta')).toContainText('HD-46');
    await expect(drawer.locator('.invoice-meta')).not.toContainText('HD-41');
    await expect(page.locator('.invoice-list-table tr[data-selected="true"]')).toContainText(
      'HD-46',
    );
    const listBox = await page.locator('.invoice-management').boundingBox();
    const detailBox = await drawer.boundingBox();
    expect(listBox.x + listBox.width).toBeLessThanOrEqual(detailBox.x);
    await viewInvoice.click();
    await expect(drawer.locator('.invoice-meta')).toContainText('HD-41');
    await timeFilter.selectOption('month');
    await page.getByLabel('Tháng', { exact: true }).fill('11/2026');
    await expect(drawer).toBeVisible();
    await drawer.locator('.dialog-heading h2').click();
    await expect(drawer.locator('.invoice-document')).toContainText('Nước cam');
    await expect(drawer.locator('.invoice-meta')).toContainText('Nhân viên lập hóa đơn');
    await expect(drawer.locator('.invoice-meta')).toContainText('Lê Bình');
    await expect(drawer.locator('.invoice-totals')).toContainText('105.000');
    await expect(drawer.locator('.invoice-payment-details')).toContainText('Chuyển khoản');
    await expect(drawer.locator('.invoice-payment-details')).toContainText('Đã thanh toán');
    await expect(drawer.locator('a[href^="/admin/orders"]')).toHaveCount(0);
    await page.evaluate(() => {
      window.print = () => {
        window.invoicePrinted = true;
      };
    });
    await drawer.getByRole('button', { name: 'In hóa đơn / Xuất PDF', exact: true }).click();
    expect(await page.evaluate(() => window.invoicePrinted)).toBe(true);
    await page.emulateMedia({ media: 'print' });
    await expect(page.locator('#root')).toBeHidden();
    await expect(drawer.locator('.dialog-heading')).toBeHidden();
    await expect(drawer.locator('.invoice-drawer-actions')).toBeHidden();
    await expect(drawer.locator('.invoice-document')).toBeVisible();
    await expect(drawer.locator('.invoice-print-heading')).toBeVisible();
    expect(await drawer.evaluate((node) => getComputedStyle(node).position)).toBe('static');
    await page.emulateMedia({ media: 'screen' });
    await page.keyboard.press('Escape');
    await expect(drawer).toHaveCount(0);
    await expect(viewInvoice).toBeFocused();
    await expect(page.getByLabel('Lọc theo', { exact: true })).toHaveValue('month');
    await expect(page.getByLabel('Tháng', { exact: true })).toHaveValue('11/2026');
    await page.getByLabel('Lọc theo', { exact: true }).selectOption('all');
    await page.getByRole('button', { name: 'Xem chi tiết HD-46', exact: true }).click();
    await expect(drawer.locator('.invoice-meta')).toContainText('HD-46');
    await expect(drawer.locator('.invoice-meta')).not.toContainText('HD-41');
    await expect(drawer.locator('.invoice-meta')).toContainText('Mai An');
    await expect(drawer.locator('.invoice-payment-details')).toContainText('Tiền mặt');
    await expect(drawer.locator('.invoice-totals')).toContainText('76.000');
    await drawer.getByRole('button', { name: 'Đóng chi tiết hóa đơn', exact: true }).click();
    await expect(drawer).toHaveCount(0);
    await method.selectOption('BANK_TRANSFER');
    await viewInvoice.click();
    await page.setViewportSize({ width: 390, height: 844 });
    await expect(drawer).toBeVisible();
    expect(
      await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth),
    ).toBe(true);
    const mobileBox = await drawer.boundingBox();
    expect(Math.round(mobileBox.width)).toBeLessThanOrEqual(390);
    failDetail = true;
    await page.reload();
    await expect(drawer.getByRole('alert')).toContainText('Không tìm thấy hóa đơn.');
    await expect(
      drawer.getByRole('button', { name: 'In hóa đơn / Xuất PDF', exact: true }),
    ).toBeDisabled();
    await drawer.getByRole('button', { name: 'Đóng chi tiết hóa đơn', exact: true }).click();
    await expect(drawer).toHaveCount(0);
    await page.goto('/admin/invoices/41');
    await expect(page).toHaveURL(/\/admin\/invoices\?invoice=41$/);
    await expect(drawer.getByRole('alert')).toContainText('Không tìm thấy hóa đơn.');
    expect(errors).toEqual([]);
  });
}
