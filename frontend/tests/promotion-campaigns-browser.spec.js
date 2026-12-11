import { test, expect } from '@playwright/test';
test('admin creates all three promotion types and chooses per-package sale prices', async ({
  page,
}) => {
  const deletions = [];
  let failDelete = true;
  const rows = [],
    writes = [],
    errors = [];
  page.on('pageerror', (error) => errors.push(error.message));
  await page.addInitScript(() =>
    sessionStorage.setItem(
      'waterbus.api.session',
      JSON.stringify({ token: 'campaign-test', portal: 'management' }),
    ),
  );
  await page.route('**/api/v1/**', async (route) => {
    const path = new URL(route.request().url()).pathname.replace('/api/v1', '');
    let data = { items: [], total: 0 };
    if (
      /^\/management\/promotion-editor\/\d+$/.test(path) &&
      route.request().method() === 'DELETE'
    ) {
      if (failDelete) {
        failDelete = false;
        return route.fulfill({
          status: 409,
          json: { message: 'Không thể xóa lúc này. Vui lòng thử lại.' },
        });
      }
      const id = Number(path.split('/').pop());
      deletions.push(id);
      rows.splice(
        rows.findIndex((row) => row.id === id),
        1,
      );
      return route.fulfill({ status: 204, body: '' });
    }
    if (path === '/auth/me')
      data = {
        account: { id: 1, email: 'admin@test.invalid', trang_thai: 'ACTIVE' },
        roles: ['QUAN_TRI_VIEN'],
        permissions: ['PROMOTION_MANAGE'],
      };
    else if (path === '/staff/profile') data = { id: 1, ho_ten: 'Admin' };
    else if (path === '/management/products')
      data = { items: [{ id: 1, ten: 'Nước cam', trang_thai: 'DANG_BAN' }], total: 1 };
    else if (path === '/management/packages')
      data = {
        items: [{ id: 1, san_pham_id: 1, ten_quy_cach: 'Chai', gia_ban: 10000, dang_ban: true }],
        total: 1,
      };
    else if (path === '/management/promotion-editor') {
      if (route.request().method() === 'POST') {
        const body = route.request().postDataJSON();
        writes.push(body);
        data = {
          id: rows.length + 1,
          ma_code: body.code,
          ten: body.fullName,
          loai_chuong_trinh: body.kind,
          loai_giam: body.discountType,
          gia_tri_giam: body.value,
          don_toi_thieu: body.minimumOrder,
          bat_dau: body.startsAt,
          ket_thuc: body.endsAt,
          trang_thai: body.status,
          product_prices: body.productPrices.map((p) => ({
            package_id: p.packageId,
            price: p.price,
          })),
        };
        rows.unshift(data);
      } else data = { items: rows, total: rows.length };
    }
    return route.fulfill({ json: data });
  });
  await page.goto('/admin/promotions');
  for (const kind of ['PRODUCT_PRICE', 'ORDER_THRESHOLD', 'VOUCHER']) {
    await page.getByRole('button', { name: 'Thêm khuyến mãi', exact: true }).click();
    const dialog = page.getByRole('dialog');
    await dialog.getByLabel('Loại khuyến mãi', { exact: true }).selectOption(kind);
    await dialog
      .getByLabel(kind === 'PRODUCT_PRICE' ? 'Mã chương trình' : 'Mã voucher', { exact: true })
      .fill(kind);
    await dialog.getByLabel('Tên chương trình', { exact: true }).fill('Chương trình ' + kind);
    if (kind === 'PRODUCT_PRICE') {
      await dialog.getByRole('checkbox', { name: 'Nước cam · Chai', exact: true }).check();
      const price = dialog.getByLabel('Giá khuyến mãi Nước cam · Chai', { exact: true });
      const percent = dialog.getByLabel('Mức giảm (%) Nước cam · Chai', { exact: true });
      await expect(percent).toHaveValue('10');
      await percent.fill('15.55');
      await expect(price).toHaveValue('8.445');
      await price.fill('7250');
      await expect(percent).toHaveValue('27.5');
      await percent.fill('');
      await expect(price).toHaveValue('');
      for (const invalid of ['0', '-5', '100', '120']) {
        await percent.fill(invalid);
        await dialog.getByRole('button', { name: 'Lưu khuyến mãi', exact: true }).click();
        await expect(dialog).toBeVisible();
        expect(writes).toHaveLength(0);
      }
      await percent.fill('30');
      await expect(price).toHaveValue('7.000');
      await price.fill('7000');
      expect(await price.evaluate((input) => input.getBoundingClientRect().width)).toBeGreaterThan(
        100,
      );
    } else if (kind === 'ORDER_THRESHOLD') {
      await dialog.getByLabel('Mốc tiền hàng tối thiểu (đ)', { exact: true }).fill('200000');
      await dialog.getByLabel('Mức giảm (%)', { exact: true }).fill('15');
    } else {
      await dialog.getByLabel('Số tiền giảm (đ)', { exact: true }).fill('50000');
      await expect(
        dialog.getByText(/Mỗi khách hàng chỉ được sử dụng mỗi voucher một lần/),
      ).toBeVisible();
      await expect(dialog.getByLabel('Lượt tối đa mỗi khách')).toHaveCount(0);
    }
    await dialog.getByRole('button', { name: 'Lưu khuyến mãi', exact: true }).click();
    await expect(dialog).toHaveCount(0);
    await expect(page.getByRole('cell', { name: kind, exact: false }).first()).toBeVisible();
  }
  expect(writes[0]).toMatchObject({
    kind: 'PRODUCT_PRICE',
    scope: 'PRODUCT',
    productPrices: [{ packageId: 1, price: 7000 }],
  });
  expect(writes[1]).toMatchObject({
    kind: 'ORDER_THRESHOLD',
    discountType: 'PERCENT',
    minimumOrder: 200000,
    value: 15,
    scope: 'ALL',
  });
  expect(writes[2]).toMatchObject({
    kind: 'VOUCHER',
    discountType: 'FIXED',
    value: 50000,
    customerLimit: 1,
    minimumOrder: 0,
  });
  await page.getByLabel('Lọc loại khuyến mãi', { exact: true }).selectOption('VOUCHER');
  await expect(page.locator('tbody tr')).toHaveCount(1);
  await page.setViewportSize({ width: 390, height: 844 });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(
    true,
  );

  const voucherId = rows.find((row) => row.loai_chuong_trinh === 'VOUCHER').id;
  await page.getByRole('button', { name: 'Xóa VOUCHER', exact: true }).click();
  const confirmation = page.getByRole('alertdialog');
  await expect(confirmation).toContainText('VOUCHER');
  expect(deletions).toEqual([]);
  await confirmation.getByRole('button', { name: 'Quay lại', exact: true }).click();
  expect(deletions).toEqual([]);
  await expect(page.locator('tbody tr')).toHaveCount(1);
  await page.getByRole('button', { name: 'Xóa VOUCHER', exact: true }).click();
  await confirmation.getByRole('button', { name: 'Xác nhận', exact: true }).click();
  await expect(
    page.getByText('Không thể xóa lúc này. Vui lòng thử lại.', { exact: true }),
  ).toBeVisible();
  await expect(confirmation).toBeVisible();
  await expect(page.locator('tbody tr')).toHaveCount(1);
  await confirmation.getByRole('button', { name: 'Xác nhận', exact: true }).click();
  await expect(confirmation).toHaveCount(0);
  await expect(page.locator('tbody tr')).toHaveCount(0);
  await expect(page.getByText('Chưa có khuyến mãi phù hợp', { exact: true })).toBeVisible();
  expect(deletions).toEqual([voucherId]);

  expect(errors).toEqual([]);
});
