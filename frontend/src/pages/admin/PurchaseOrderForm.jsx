import { useRef, useState } from 'react';
import { Plus } from 'lucide-react';
import { purchasingDate } from '@/utils/purchasing-dates';
import { useQuery } from '@tanstack/react-query';
import { supplierService } from '@/services/business';
import { Link } from 'react-router-dom';
import { Field } from '@/components/common/Shared';
import { Button } from '@/components/ui/button';
import { money } from '@/utils/format';
import { MAX_PURCHASE_LINES, buildPurchaseItems, purchaseLineInfo } from '@/utils/purchase-order';
import PurchaseOrderLines from './PurchaseOrderLines';
import './purchase-order.css';

const blankLine = (id) => ({ id, productId: '', choice: '', factor: '', quantity: '', cost: '' });

export default function PurchaseOrderForm({ suppliers, products, onSubmit }) {
  const [supplierId, setSupplierId] = useState('');
  const [lines, setLines] = useState(() => [blankLine(1)]);
  const [error, setError] = useState('');
  const nextId = useRef(2);
  const assigned = useQuery({
    queryKey: ['supplier-products', supplierId],
    queryFn: () => supplierService.products(supplierId),
    enabled: !!supplierId,
  });
  const allowed = new Set((assigned.data || []).map(String));
  const availableProducts =
    supplierId && !assigned.isError
      ? (products.data || []).filter((product) => allowed.has(String(product.id)))
      : [];
  const disabled =
    !supplierId ||
    assigned.isPending ||
    assigned.isFetching ||
    assigned.isError ||
    products.isPending ||
    products.isError;
  const totals = lines.reduce(
    (sum, line) => {
      const info = purchaseLineInfo(line, availableProducts);
      return {
        count: sum.count + (info.product ? 1 : 0),
        units: sum.units + info.units,
        amount: sum.amount + Math.round(info.amount * 100),
      };
    },
    { count: 0, units: 0, amount: 0 },
  );
  const update = (id, patch) => {
    setError('');
    setLines((previous) => previous.map((line) => (line.id === id ? { ...line, ...patch } : line)));
  };
  return (
    <form
      className="purchase-order-form"
      onSubmit={(event) => {
        event.preventDefault();
        try {
          setError('');
          if (disabled) throw new Error('Chờ tải đầy đủ sản phẩm của nhà cung cấp trước khi lưu.');
          if (
            !suppliers.data?.some(
              (supplier) => String(supplier.id) === supplierId && supplier.trang_thai === 'HOP_TAC',
            )
          )
            throw new Error('Chọn nhà cung cấp đang hợp tác.');
          const data = new FormData(event.currentTarget);
          const items = buildPurchaseItems(lines, availableProducts);
          onSubmit({ supplierId, expectedDate: data.get('expectedDate'), items });
        } catch (error) {
          setError(error.message);
        }
      }}
    >
      <fieldset className="purchase-order-header">
        <legend>Thông tin đơn nhập</legend>
        <div className="purchase-order-header-fields">
          <Field label="Nhà cung cấp">
            <select
              name="supplier"
              required
              value={supplierId}
              onChange={(event) => {
                setSupplierId(event.target.value);
                setLines([blankLine(nextId.current++)]);
                setError('');
              }}
            >
              <option value="">Chọn nhà cung cấp</option>
              {(suppliers.data || [])
                .filter((supplier) => supplier.trang_thai === 'HOP_TAC')
                .map((supplier) => (
                  <option value={supplier.id} key={supplier.id}>
                    {supplier.ten}
                  </option>
                ))}
            </select>
          </Field>
          <Field label="Ngày giao dự kiến">
            <input type="date" name="expectedDate" required min={purchasingDate()} />
          </Field>
        </div>
        <p className="muted-note">
          Ngày nhập thực tế được ghi nhận khi nhận hàng. Đổi nhà cung cấp sẽ làm mới danh sách sản
          phẩm bên dưới.
        </p>
      </fieldset>
      {suppliers.isError && (
        <p className="form-error" role="alert">
          {suppliers.error.message}
        </p>
      )}
      {!suppliers.isPending &&
        !suppliers.isError &&
        !suppliers.data?.some((supplier) => supplier.trang_thai === 'HOP_TAC') && (
          <p className="muted-note">
            Chưa có nhà cung cấp đang hợp tác.{' '}
            <Link className="text-link" to="/admin/suppliers">
              Đến quản lý nhà cung cấp
            </Link>{' '}
            để thêm hoặc khôi phục hợp tác.
          </p>
        )}
      {assigned.isError && (
        <p className="form-error" role="alert">
          Không tải được sản phẩm của NCC: {assigned.error.message}{' '}
          <button type="button" onClick={() => assigned.refetch()}>
            Thử lại
          </button>
        </p>
      )}
      {products.isError && (
        <p className="form-error" role="alert">
          {products.error.message}
        </p>
      )}
      {supplierId && !disabled && availableProducts.length === 0 && (
        <p className="muted-note">
          NCC chưa được gán sản phẩm.{' '}
          <Link className="text-link" to="/admin/suppliers">
            Chọn sản phẩm trong quản lý nhà cung cấp
          </Link>{' '}
          trước khi lập đơn đặt hàng.
        </p>
      )}
      <fieldset className="purchase-order-details">
        <legend>Chi tiết sản phẩm</legend>
        <div className="purchase-lines-heading">
          <p>Mỗi dòng là một sản phẩm và quy cách nhập.</p>
          <Button
            type="button"
            variant="outline"
            disabled={disabled || !availableProducts.length || lines.length >= MAX_PURCHASE_LINES}
            onClick={() => {
              const line = blankLine(nextId.current++);
              setLines((previous) => [...previous, line]);
              setError('');
            }}
          >
            <Plus size={15} /> Thêm sản phẩm
          </Button>
        </div>
        <PurchaseOrderLines
          lines={lines}
          products={availableProducts}
          disabled={disabled}
          onChange={update}
          onRemove={(id) => {
            setLines((previous) => previous.filter((line) => line.id !== id));
            setError('');
          }}
        />
        <p className="muted-note">
          Đơn giá là giá nguyên một lốc/thùng hoặc đơn vị lẻ đã chọn. Quy cách nhập mới không tự mở
          bán. Tối đa 100 dòng.
        </p>
      </fieldset>
      <dl className="purchase-order-totals" aria-live="polite">
        <div>
          <dt>Số dòng sản phẩm</dt>
          <dd>{totals.count}</dd>
        </div>
        <div>
          <dt>Tổng đơn vị lẻ</dt>
          <dd>{totals.units.toLocaleString('vi-VN')}</dd>
        </div>
        <div>
          <dt>Tổng tiền dự kiến</dt>
          <dd>{money(totals.amount / 100)}</dd>
        </div>
      </dl>
      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
      <div className="purchase-order-actions">
        <p className="muted-note">
          Lưu chung toàn bộ đơn và các dòng chi tiết. Chưa cộng tồn kho hoặc công nợ.
        </p>
        <Button type="submit" disabled={disabled || !availableProducts.length || !lines.length}>
          Tạo đơn nhập hàng
        </Button>
      </div>
    </form>
  );
}
