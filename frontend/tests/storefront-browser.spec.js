import { test, expect } from '@playwright/test';
import { readFile } from 'node:fs/promises';
import { purchasingDate } from '../src/utils/purchasing-dates';

test('home posters navigate and catalog prioritizes products by expiry', async ({ page }) => {
  const errors = [],
    unexpected = [];
  page.on('pageerror', (e) => errors.push(e.message));
  const rows = [
    { id: 1, ten: 'HSD chưa ghi', next_expiry: null, ngay_tao: '2026-11-07' },
    { id: 2, ten: 'HSD còn xa', next_expiry: '2099-12-01', ngay_tao: '2026-11-01' },
    { id: 3, ten: 'HSD gần nhất', next_expiry: purchasingDate(), ngay_tao: '2026-10-01' },
  ].map((r) => ({
    ...r,
    so_luong_co_ban: 20,
    trang_thai: 'DANG_BAN',
    hien_thi: true,
    loai_san_pham_id: 1,
    thuong_hieu_id: 1,
    loai_bao_bi: 'LON',
    packages: [{ id: r.id, he_so_quy_doi: 1, gia_ban: 10000, dang_ban: true }],
    images: [],
  }));
  await page.route('**/api/v1/**', async (route) => {
    const path = new URL(route.request().url()).pathname.replace('/api/v1', '');
    let data;
    if (path === '/catalog/products') data = { items: rows, total: rows.length };
    else if (/^\/catalog\/products\/\d+$/.test(path))
      data = rows.find((r) => r.id === Number(path.split('/').at(-1)));
    else if (path === '/catalog/categories') data = [{ id: 1, ten: 'Nước giải khát' }];
    else if (path === '/catalog/brands') data = [{ id: 1, ten: 'WaterBus' }];
    else if (path === '/catalog/promotions') data = [];
    else {
      unexpected.push(path);
      await route.fulfill({ status: 404, json: { message: 'Unexpected API' } });
      return;
    }
    await route.fulfill({ json: data });
  });
  await page.goto('/');
  const carousel = page.getByRole('region', { name: 'Bộ sưu tập WaterBus', exact: true });
  await expect(carousel.getByRole('heading')).toContainText('Một ngụm tươi mới.');
  await expect(page.locator('.hero-proof')).toHaveCount(0);
  for (const width of [1440, 1024, 768, 390, 320]) {
    await page.setViewportSize({ width, height: 900 });
    const sizes = [];
    const controls = [];
    for (let i = 1; i <= 3; i++) {
      await carousel.getByRole('button', { name: 'Xem poster ' + i, exact: true }).click();
      await expect(carousel.getByRole('heading')).toHaveCount(1);
      sizes.push(await carousel.boundingBox());
      const controlBox = await carousel.locator('.carousel-controls').boundingBox();
      controls.push({ y: controlBox.y - sizes.at(-1).y });
      await expect(carousel.getByRole('link')).toHaveCount(1);
    }
    expect(
      Math.max(...sizes.map((r) => r.height)) - Math.min(...sizes.map((r) => r.height)),
    ).toBeLessThan(1);
    expect(
      Math.max(...sizes.map((r) => r.width)) - Math.min(...sizes.map((r) => r.width)),
    ).toBeLessThan(1);
    expect(
      Math.max(...controls.map((r) => r.y)) - Math.min(...controls.map((r) => r.y)),
    ).toBeLessThan(1);
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(
      true,
    );
  }
  await page.setViewportSize({ width: 1280, height: 800 });
  await carousel.getByRole('button', { name: 'Xem poster 1', exact: true }).click();

  await carousel.getByRole('button', { name: 'Poster tiếp theo', exact: true }).click();
  await expect(carousel.getByRole('heading')).toContainText('Bật nắp tươi mát.');
  await expect(carousel.locator('.carousel-slide[aria-hidden="false"] img')).toBeVisible();
  expect(
    await carousel
      .locator('.carousel-slide[aria-hidden="false"] img')
      .evaluate((img) => img.complete && img.naturalWidth > 0),
  ).toBe(true);
  await page.screenshot({ path: 'test-results/home-carousel-citrus.png', fullPage: false });
  await carousel.getByRole('button', { name: 'Poster trước', exact: true }).click();
  await carousel.getByRole('button', { name: 'Poster trước', exact: true }).click();
  await expect(carousel.getByRole('heading')).toContainText('Chậm một chút.');
  await carousel.getByRole('button', { name: 'Xem poster 2', exact: true }).click();
  await page.setViewportSize({ width: 390, height: 844 });
  await expect(
    carousel.getByRole('button', { name: 'Poster tiếp theo', exact: true }),
  ).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(
    true,
  );
  await page.screenshot({ path: 'test-results/home-carousel-mobile.png', fullPage: false });
  await page.setViewportSize({ width: 1280, height: 800 });
  await page.goto('/products');
  await page.getByLabel('Sắp xếp sản phẩm').selectOption('expiry');
  await expect(page.locator('.catalog-grid .product-name')).toHaveText([
    'HSD gần nhất',
    'HSD còn xa',
    'HSD chưa ghi',
  ]);
  await page.goto('/products?sort=newest');
  await expect(page.getByLabel('Sắp xếp sản phẩm')).toHaveValue('expiry');
  await expect(page.locator('.catalog-grid .product-name').first()).toHaveText('HSD gần nhất');
  expect(unexpected).toEqual([]);
  expect(errors).toEqual([]);
});

test('customer storefront keeps real images proportional, supports broken-image fallback and shopping on desktop and mobile', async ({
  page,
}) => {
  const errors = [];
  page.on('pageerror', (error) => errors.push(error.message));
  const image = await readFile(
    new URL(
      '../../backend/product-images/98e4c4ed-3a47-33a0-9f56-80112e74bbda.png',
      import.meta.url,
    ),
  );
  await page.route('**/store-test-product.png', (route) =>
    route.fulfill({ contentType: 'image/png', body: image }),
  );
  await page.route('**/store-test-missing.png', (route) =>
    route.fulfill({ status: 404, body: '' }),
  );
  const products = [
    { id: 1, ten: 'Sữa hộp kiểm thử', loai_san_pham_id: 1, image: '/store-test-product.png' },
    { id: 2, ten: 'Nước trái cây kiểm thử', loai_san_pham_id: 2, image: '/store-test-product.png' },
    { id: 3, ten: 'Đồ uống ảnh dự phòng', loai_san_pham_id: 1, image: '/store-test-missing.png' },
  ].map((product) => ({
    ...product,
    thuong_hieu_id: 1,
    trang_thai: 'DANG_BAN',
    hien_thi: true,
    so_luong_co_ban: 30,
    loai_bao_bi: 'HOP',
    dung_tich: '180ml',
    mo_ta: 'Thông tin sản phẩm kiểm thử.',
    packages: [
      { id: product.id, ten_quy_cach: 'Hộp', he_so_quy_doi: 1, gia_ban: 15000, dang_ban: true },
    ],
    images: [{ anh_chinh: true, duong_dan: product.image }],
  }));
  await page.route('**/api/v1/**', (route) => {
    const path = new URL(route.request().url()).pathname.replace('/api/v1', '');
    let data = [];
    if (path === '/catalog/products') data = { items: products, total: products.length };
    else if (/^\/catalog\/products\/\d+$/.test(path))
      data = products.find((product) => product.id === Number(path.split('/').pop()));
    else if (path === '/catalog/categories')
      data = [
        { id: 1, ten: 'Sữa hộp' },
        { id: 2, ten: 'Nước trái cây' },
      ];
    else if (path === '/catalog/brands') data = [{ id: 1, ten: 'WaterBus' }];
    return route.fulfill({ json: data });
  });
  await page.setViewportSize({ width: 1440, height: 1000 });
  await page.goto('/products');
  await expect(page.locator('.catalog-grid .product-card')).toHaveCount(3);
  const firstPhoto = page.locator('.catalog-grid .product-photo').first();
  await expect(firstPhoto).toBeVisible();
  await firstPhoto.evaluate((img) => img.decode());
  const photo = await firstPhoto.evaluate((img) => ({
    fit: getComputedStyle(img).objectFit,
    width: img.getBoundingClientRect().width,
    frameWidth: img.parentElement.getBoundingClientRect().width,
    height: img.getBoundingClientRect().height,
    natural: [img.naturalWidth, img.naturalHeight],
  }));
  expect(photo.fit).toBe('contain');
  expect(photo.width / photo.frameWidth).toBeGreaterThan(0.85);
  expect(photo.height).toBeGreaterThan(220);
  expect(photo.natural).toEqual([800, 1000]);
  await expect(page.locator('.catalog-grid .product-illustration')).toHaveCount(1);
  await page.getByRole('button', { name: 'Nước trái cây', exact: true }).click();
  await expect(page.locator('.catalog-grid .product-card')).toHaveCount(1);
  await page.getByRole('button', { name: 'Tất cả đồ uống', exact: true }).click();
  await expect(page.locator('.catalog-grid .product-card')).toHaveCount(3);
  await page.getByRole('button', { name: 'Thêm Sữa hộp kiểm thử vào giỏ', exact: true }).click();
  await expect(page.getByRole('link', { name: 'Giỏ hàng, 1 sản phẩm', exact: true })).toBeVisible();
  for (const width of [1440, 1024, 768, 390, 320]) {
    await page.setViewportSize({ width, height: 900 });
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(
      true,
    );
    await expect(firstPhoto).toBeVisible();
  }
  await page.setViewportSize({ width: 390, height: 844 });
  await page.getByRole('button', { name: 'Lọc', exact: true }).click();
  await expect(page.locator('.filters-open')).toBeVisible();
  await page.getByLabel('Chỉ xem còn hàng').check();
  await page.getByRole('button', { name: 'Xem 3 sản phẩm', exact: true }).click();
  await expect(page.locator('.filters-open')).toHaveCount(0);
  await page.locator('.catalog-grid .product-name').first().click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Sữa hộp kiểm thử');
  const detailImage = page.locator('.detail-art img');
  await expect(detailImage).toBeVisible();
  expect(await detailImage.evaluate((img) => getComputedStyle(img).objectFit)).toBe('contain');
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  await page.getByRole('button', { name: 'Thêm vào giỏ hàng', exact: true }).click();
  await page.getByRole('link', { name: 'Xem giỏ hàng', exact: true }).click();
  await expect(page.locator('.cart-item')).toHaveCount(1);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  expect(errors).toEqual([]);
});
