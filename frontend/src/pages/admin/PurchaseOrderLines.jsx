import { Trash2 } from 'lucide-react';
import { Field, EmptyState } from '@/components/common/Shared';
import { MoneyInput } from '@/components/common/MoneyInput';
import { purchaseLineInfo } from '@/utils/purchase-order';
import { money } from '@/utils/format';

export default function PurchaseOrderLines({ lines, products, disabled, onChange, onRemove }) {
  if (!lines.length)
    return (
      <EmptyState
        title="Chưa có dòng sản phẩm"
        description="Bấm Thêm sản phẩm để nhập chi tiết đơn hàng."
      />
    );
  return (
    <div className="table-scroll purchase-lines-scroll">
      <table className="purchase-lines-table">
        <colgroup>
          <col className="purchase-col-index" />
          <col className="purchase-col-product" />
          <col />
          <col />
          <col />
          <col className="purchase-col-cost" />
          <col className="purchase-col-total" />
          <col className="purchase-col-remove" />
        </colgroup>
        <thead>
          <tr>
            <th scope="col">STT</th>
            <th scope="col">Sản phẩm</th>
            <th scope="col">Quy cách</th>
            <th scope="col">Đơn vị lẻ / quy cách</th>
            <th scope="col">Số lượng</th>
            <th scope="col">Đơn giá nhập</th>
            <th scope="col">Thành tiền</th>
            <th scope="col">
              <span className="sr-only">Xóa</span>
            </th>
          </tr>
        </thead>
        <tbody>
          {lines.map((line, index) => {
            const info = purchaseLineInfo(line, products);
            return (
              <tr key={line.id} data-line-id={line.id}>
                <td>{index + 1}</td>
                <td>
                  <Field label="Sản phẩm" className="purchase-cell-field">
                    <select
                      required
                      value={line.productId}
                      disabled={disabled}
                      onChange={(event) =>
                        onChange(line.id, {
                          productId: event.target.value,
                          choice: '',
                          factor: '',
                          quantity: '',
                          cost: '',
                        })
                      }
                    >
                      <option value="">Chọn sản phẩm</option>
                      {products.map((product) => (
                        <option key={product.id} value={product.id}>
                          {product.name}
                        </option>
                      ))}
                    </select>
                  </Field>
                  {info.units > 0 && (
                    <small className="purchase-line-conversion" role="status">
                      {info.quantity.toLocaleString('vi-VN')} {info.unitName} ×{' '}
                      {info.size.toLocaleString('vi-VN')} = {info.units.toLocaleString('vi-VN')} đơn
                      vị lẻ
                    </small>
                  )}
                </td>
                <td>
                  <Field label="Quy cách" className="purchase-cell-field">
                    <select
                      required
                      value={line.choice}
                      disabled={!info.product || disabled}
                      onChange={(event) => {
                        const choice = event.target.value;
                        const factor = ['LOC', 'THUNG'].includes(choice)
                          ? String(
                              info.product?.packages.find((item) => item.unit === choice)?.size ||
                                (choice === 'LOC' ? 6 : 24),
                            )
                          : '';
                        onChange(line.id, { choice, factor, cost: '' });
                      }}
                    >
                      <option value="">Chọn quy cách</option>
                      <option value="THUNG">Thùng</option>
                      <option value="LOC">Lốc</option>
                      <option value="LE" disabled={!info.retail}>
                        Lẻ
                      </option>
                    </select>
                  </Field>
                </td>
                <td>
                  {info.packaging ? (
                    <Field
                      label={`Số đơn vị lẻ trong 1 ${info.unitName}`}
                      className="purchase-cell-field"
                    >
                      <input
                        type="number"
                        min="2"
                        max="1000000"
                        step="1"
                        required
                        value={line.factor}
                        onChange={(event) => onChange(line.id, { factor: event.target.value })}
                      />
                    </Field>
                  ) : (
                    <span className="purchase-unit-factor">{line.choice === 'LE' ? '1' : '—'}</span>
                  )}
                </td>
                <td>
                  <Field
                    label={`Số lượng ${info.unitName} đặt nhập`}
                    className="purchase-cell-field"
                  >
                    <input
                      type="number"
                      min="1"
                      max="1000000"
                      step="1"
                      required
                      disabled={!info.product || disabled}
                      value={line.quantity}
                      onChange={(event) => onChange(line.id, { quantity: event.target.value })}
                    />
                  </Field>
                </td>
                <td>
                  <Field label="Giá nhập mỗi quy cách (đ)" className="purchase-cell-field">
                    <MoneyInput
                      data-field-control
                      required
                      disabled={!line.choice || disabled}
                      value={line.cost}
                      onChange={(cost) => onChange(line.id, { cost })}
                    />
                  </Field>
                </td>
                <td className="purchase-line-amount">
                  <strong>{money(info.amount)}</strong>
                </td>
                <td>
                  <button
                    type="button"
                    className="icon-button purchase-remove-line"
                    aria-label={`Xóa dòng ${index + 1}`}
                    onClick={() => onRemove(line.id)}
                  >
                    <Trash2 size={16} />
                  </button>
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}
