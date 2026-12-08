export const MAX_PURCHASE_LINES = 100;

export function purchaseLineInfo(line, products) {
  const product = products.find((item) => String(item.id) === String(line.productId));
  const retail = product?.packages?.find((item) => Number(item.size) === 1);
  const packaging = ['LOC', 'THUNG'].includes(line.choice) ? line.choice : null;
  const size = packaging ? Number(line.factor) : line.choice === 'LE' ? 1 : 0;
  const unitName =
    line.choice === 'LOC'
      ? 'lốc'
      : line.choice === 'THUNG'
        ? 'thùng'
        : line.choice === 'LE'
          ? 'lẻ'
          : 'quy cách';
  const quantity = Number(line.quantity);
  const cost = Number(line.cost);
  const units =
    Number.isSafeInteger(quantity) && quantity > 0 && Number.isSafeInteger(size) && size > 0
      ? quantity * size
      : 0;
  const amount =
    Number.isFinite(cost) && cost >= 0 && Number.isSafeInteger(quantity) && quantity > 0
      ? (Math.round(cost * 100) * quantity) / 100
      : 0;
  return { product, retail, packaging, size, unitName, quantity, cost, units, amount };
}

export function buildPurchaseItems(lines, products) {
  if (!lines.length || lines.length > MAX_PURCHASE_LINES)
    throw new Error('Đơn nhập cần từ 1 đến 100 dòng sản phẩm.');
  const seen = new Map();
  return lines.map((line, index) => {
    const fail = (message) => {
      throw new Error(`Dòng ${index + 1}: ${message}`);
    };
    const info = purchaseLineInfo(line, products);
    if (!info.product) fail('chọn sản phẩm thuộc nhà cung cấp đã chọn.');
    if (!['LE', 'LOC', 'THUNG'].includes(line.choice)) fail('chọn quy cách nhập hàng.');
    if (!Number.isSafeInteger(info.quantity) || info.quantity < 1 || info.quantity > 1000000)
      fail('số lượng phải là số nguyên từ 1 đến 1.000.000.');
    if (!/^\d{1,16}(?:\.\d{0,2})?$/.test(String(line.cost)) || !Number.isFinite(info.cost))
      fail('nhập đơn giá hợp lệ, tối đa 2 chữ số thập phân.');
    if (
      info.packaging &&
      (!Number.isSafeInteger(info.size) || info.size < 2 || info.size > 1000000)
    )
      fail('số đơn vị lẻ trong quy cách phải từ 2 đến 1.000.000.');
    if (!info.packaging && !info.retail?.packageId) fail('sản phẩm chưa có quy cách lẻ.');
    const key = info.packaging
      ? `${info.product.id}:${info.packaging}:${info.size}`
      : 'package:' + info.retail.packageId;
    if (seen.has(key))
      fail(`sản phẩm và quy cách trùng dòng ${seen.get(key)}; hãy gộp số lượng vào một dòng.`);
    seen.set(key, index + 1);
    return {
      ...(info.packaging
        ? {
            productId: Number(info.product.id),
            packaging: info.packaging,
            unitsPerPackage: info.size,
          }
        : { packageId: Number(info.retail.packageId) }),
      quantity: info.quantity,
      unitCost: info.cost,
    };
  });
}
