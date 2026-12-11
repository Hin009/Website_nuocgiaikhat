import './promotions.css';
import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import {
  Plus,
  Search,
  Pencil,
  Package,
  ReceiptText,
  Ticket,
  Tag,
  UsersRound,
  CalendarDays,
  Power,
  Trash2,
} from 'lucide-react';
import { promotionService } from '@/services/business';
import { useAction } from '@/hooks/useData';
import { promotionCampaignSchema, localDateTime } from '@/schemas/business';
import { PageHeading, QueryState, EmptyState, Pagination, Field } from '@/components/common/Shared';
import { Button } from '@/components/ui/button';
import { ConfirmDialog } from '@/components/ui/alert-dialog';
import { Dialog, DialogContent } from '@/components/ui/dialog';
import { MoneyInput } from '@/components/common/MoneyInput';
import { money, date, normalize } from '@/utils/format';

export const campaignLabels = {
  PRODUCT_PRICE: 'Khuyến mãi theo sản phẩm',
  ORDER_THRESHOLD: 'Khuyến mãi theo mốc hóa đơn',
  VOUCHER: 'Voucher giảm tiền',
  LEGACY: 'Khuyến mãi cũ',
};
function ProductPromotionPriceFields({ pack, price, onChange }) {
  const [percentDraft, setPercentDraft] = useState(null);
  const originalPrice = Number(pack.gia_ban);
  const label = pack.productName + ' · ' + pack.ten_quy_cach;
  const percent =
    percentDraft ??
    (price === '' ? '' : Number(((1 - Number(price) / originalPrice) * 100).toFixed(2)));

  return (
    <div className="form-grid promotion-price-fields">
      <Field label={'Mức giảm (%) ' + label}>
        <input
          type="number"
          min="0.01"
          max="99.99"
          step="0.01"
          value={percent}
          onChange={(event) => {
            const draft = event.target.value;
            setPercentDraft(draft);
            const discount = Number(draft);
            onChange(
              draft !== '' && discount >= 0.01 && discount <= 99.99
                ? Number((originalPrice * (1 - discount / 100)).toFixed(2))
                : '',
            );
          }}
        />
      </Field>
      <Field label={'Giá khuyến mãi ' + label}>
        <MoneyInput
          data-field-control
          value={price}
          onChange={(nextPrice) => {
            setPercentDraft(null);
            onChange(nextPrice);
          }}
        />
      </Field>
    </div>
  );
}

function CampaignForm({ item, onClose }) {
  const initialKind =
    item?.loai_chuong_trinh && item.loai_chuong_trinh !== 'LEGACY'
      ? item.loai_chuong_trinh
      : item?.loai_giam === 'FIXED'
        ? 'VOUCHER'
        : 'ORDER_THRESHOLD';
  const [values, setValues] = useState({
    kind: initialKind,
    code: item?.ma_code || '',
    fullName: item?.ten || '',
    description: item?.mo_ta || '',
    value: item?.gia_tri_giam ?? 10,
    minimumOrder: item?.don_toi_thieu || 0,
    maxDiscount: item?.giam_toi_da ?? '',
    startsAt: localDateTime(item?.bat_dau || new Date()),
    endsAt: localDateTime(item?.ket_thuc || Date.now() + 7 * 86400000),
    totalLimit: item?.gioi_han_su_dung ?? '',
    status: item?.trang_thai || 'ACTIVE',
    productPrices: (item?.product_prices || []).map((p) => ({
      packageId: Number(p.package_id),
      price: Number(p.price),
    })),
  });
  const [errors, setErrors] = useState({});
  const [search, setSearch] = useState('');
  const productMode = values.kind === 'PRODUCT_PRICE';
  const threshold = values.kind === 'ORDER_THRESHOLD';
  const products = useQuery({
    queryKey: ['admin', 'promotion-products'],
    queryFn: promotionService.products,
    enabled: productMode,
  });
  const action = useAction(
    (body) => promotionService.save(item?.id, body),
    'Đã lưu chương trình khuyến mãi',
  );
  const set = (key, value) => {
    setValues((previous) => ({ ...previous, [key]: value }));
    setErrors({});
  };
  const selectKind = (kind) => {
    setValues((v) => ({
      ...v,
      kind,
      value: kind === 'VOUCHER' ? 50000 : 10,
      minimumOrder: kind === 'ORDER_THRESHOLD' ? 200000 : 0,
      maxDiscount: '',
      productPrices: [],
    }));
    setErrors({});
  };
  const options = (products.data || []).flatMap((product) =>
    product.packages
      .filter((pack) => pack.dang_ban !== false && Number(pack.gia_ban) > 0)
      .map((pack) => ({ ...pack, productName: product.ten, productId: product.id })),
  );
  const toggle = (pack) => {
    const selected = values.productPrices.some((p) => p.packageId === pack.id);
    set(
      'productPrices',
      selected
        ? values.productPrices.filter((p) => p.packageId !== pack.id)
        : [
            ...values.productPrices,
            {
              packageId: pack.id,
              price: Math.max(0.01, Math.round(Number(pack.gia_ban) * 90) / 100),
            },
          ],
    );
  };
  const submit = async (event) => {
    event.preventDefault();
    const parsed = promotionCampaignSchema.safeParse(values);
    if (!parsed.success) {
      setErrors(
        Object.fromEntries(parsed.error.issues.map((issue) => [issue.path[0], issue.message])),
      );
      return;
    }
    if (
      productMode &&
      parsed.data.productPrices.some(
        (line) =>
          line.price >= Number(options.find((pack) => pack.id === line.packageId)?.gia_ban || 0),
      )
    ) {
      setErrors({ productPrices: 'Giá khuyến mãi phải nhỏ hơn giá bán gốc của từng quy cách.' });
      return;
    }
    try {
      await action.mutateAsync(parsed.data);
      onClose();
    } catch {
      /* useAction shows the error. */
    }
  };
  return (
    <form className="form-stack campaign-form" onSubmit={submit} noValidate>
      <Field label="Loại khuyến mãi" error={errors.kind}>
        <select value={values.kind} onChange={(e) => selectKind(e.target.value)}>
          {Object.entries(campaignLabels)
            .filter(([kind]) => kind !== 'LEGACY')
            .map(([kind, label]) => (
              <option key={kind} value={kind}>
                {label}
              </option>
            ))}
        </select>
      </Field>
      <div className="form-grid">
        <Field label={productMode ? 'Mã chương trình' : 'Mã voucher'} error={errors.code}>
          <input
            value={values.code}
            onChange={(e) => set('code', e.target.value)}
            placeholder="VD: WATERBUS50"
          />
        </Field>
        <Field label="Tên chương trình" error={errors.fullName}>
          <input value={values.fullName} onChange={(e) => set('fullName', e.target.value)} />
        </Field>
        {!productMode && (
          <Field label={threshold ? 'Mức giảm (%)' : 'Số tiền giảm (đ)'} error={errors.value}>
            {threshold ? (
              <input
                type="number"
                min="0.01"
                max="100"
                step="0.01"
                value={values.value}
                onChange={(e) => set('value', e.target.value)}
              />
            ) : (
              <MoneyInput
                data-field-control
                value={values.value}
                onChange={(value) => set('value', value)}
              />
            )}
          </Field>
        )}
        {threshold && (
          <>
            <Field label="Mốc tiền hàng tối thiểu (đ)" error={errors.minimumOrder}>
              <MoneyInput
                data-field-control
                value={values.minimumOrder}
                onChange={(value) => set('minimumOrder', value)}
              />
            </Field>
            <Field label="Giảm tối đa (đ, để trống nếu không giới hạn)" error={errors.maxDiscount}>
              <MoneyInput
                data-field-control
                value={values.maxDiscount}
                onChange={(value) => set('maxDiscount', value)}
              />
            </Field>
          </>
        )}
        <Field label="Bắt đầu" error={errors.startsAt}>
          <input
            type="datetime-local"
            step="1"
            value={values.startsAt}
            onChange={(e) => set('startsAt', e.target.value)}
          />
        </Field>
        <Field label="Kết thúc" error={errors.endsAt}>
          <input
            type="datetime-local"
            step="1"
            value={values.endsAt}
            onChange={(e) => set('endsAt', e.target.value)}
          />
        </Field>
        {!productMode && (
          <Field
            label="Tổng lượt dùng tối đa (để trống nếu không giới hạn)"
            error={errors.totalLimit}
          >
            <input
              type="number"
              min="1"
              step="1"
              value={values.totalLimit}
              onChange={(e) => set('totalLimit', e.target.value)}
            />
          </Field>
        )}
      </div>
      {productMode && (
        <fieldset className="promotion-targets">
          <legend>Chọn sản phẩm / quy cách và giá khuyến mãi</legend>
          <p className="muted-note">
            Giá giảm tự động hiển thị khi mua sắm, không cần nhập mã. Nếu nhiều chương trình trùng
            nhau, áp dụng giá thấp nhất. Nhập mức giảm (%) hoặc giá khuyến mãi; hai giá trị tự cập
            nhật theo nhau.
          </p>
          <div className="inline-search">
            <Search size={17} />
            <input
              aria-label="Tìm sản phẩm khuyến mãi"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Tìm tên hoặc mã sản phẩm…"
            />
          </div>
          <QueryState query={products}>
            <div className="promotion-target-grid">
              {options
                .filter(
                  (pack) =>
                    normalize(pack.productName + ' ' + pack.productId).includes(
                      normalize(search),
                    ) || values.productPrices.some((p) => p.packageId === pack.id),
                )
                .map((pack) => {
                  const selected = values.productPrices.find((p) => p.packageId === pack.id);
                  return (
                    <div
                      key={pack.id}
                      className={'promotion-target' + (selected ? ' is-selected' : '')}
                    >
                      <label>
                        <input type="checkbox" checked={!!selected} onChange={() => toggle(pack)} />{' '}
                        {pack.productName} · {pack.ten_quy_cach}
                      </label>
                      <small>Giá gốc: {money(pack.gia_ban)}</small>
                      {selected && (
                        <ProductPromotionPriceFields
                          pack={pack}
                          price={selected.price}
                          onChange={(price) =>
                            set(
                              'productPrices',
                              values.productPrices.map((p) =>
                                p.packageId === pack.id ? { ...p, price } : p,
                              ),
                            )
                          }
                        />
                      )}
                    </div>
                  );
                })}
            </div>
          </QueryState>
          {errors.productPrices && (
            <p className="form-error" role="alert">
              {errors.productPrices}
            </p>
          )}
        </fieldset>
      )}
      {values.kind === 'VOUCHER' && (
        <p className="muted-note">
          Mỗi khách hàng chỉ được sử dụng mỗi voucher một lần. Sau khi đặt đơn thành công, voucher
          sẽ bị ẩn và không thể dùng lại, kể cả khi đơn bị hủy.
        </p>
      )}
      {threshold && (
        <p className="muted-note">
          Mốc được tính trên tiền sản phẩm sau giảm giá trực tiếp, chưa gồm phí vận chuyển. Mỗi đơn
          chọn một voucher.
        </p>
      )}
      <Field label="Trạng thái">
        <select value={values.status} onChange={(e) => set('status', e.target.value)}>
          <option value="ACTIVE">Cho phép áp dụng</option>
          <option value="INACTIVE">Ngừng áp dụng</option>
        </select>
      </Field>
      <Field label="Mô tả" error={errors.description}>
        <textarea
          rows={3}
          value={values.description}
          onChange={(e) => set('description', e.target.value)}
        />
      </Field>
      <div className="form-actions">
        <Button type="button" variant="outline" onClick={onClose}>
          Hủy
        </Button>
        <Button disabled={action.isPending || (productMode && !products.isSuccess)} type="submit">
          Lưu khuyến mãi
        </Button>
      </div>
    </form>
  );
}
const campaignKinds = {
  PRODUCT_PRICE: { label: 'Theo sản phẩm', tone: 'green', icon: Package },
  ORDER_THRESHOLD: { label: 'Theo mốc hóa đơn', tone: 'amber', icon: ReceiptText },
  VOUCHER: { label: 'Voucher giảm tiền', tone: 'blue', icon: Ticket },
  LEGACY: { label: 'Ưu đãi hiện có', tone: 'neutral', icon: Tag },
};
const campaignStates = {
  all: 'Tất cả',
  active: 'Đang áp dụng',
  scheduled: 'Sắp diễn ra',
  ended: 'Đã kết thúc',
  inactive: 'Tạm ngưng',
};
function campaignState(row) {
  if (row.trang_thai !== 'ACTIVE') return 'inactive';
  if (new Date(row.bat_dau) > new Date()) return 'scheduled';
  if (new Date(row.ket_thuc) < new Date()) return 'ended';
  return 'active';
}
function CampaignRow({ row, onEdit, onToggle, onDelete, pending }) {
  const kind = campaignKinds[row.loai_chuong_trinh] || campaignKinds.LEGACY;
  const Icon = kind.icon;
  const state = campaignState(row);
  const product = row.loai_chuong_trinh === 'PRODUCT_PRICE';
  const prices = (row.product_prices || [])
    .map((price) => Number(price.price))
    .filter(Number.isFinite);
  const benefit = product
    ? prices.length
      ? 'Từ ' + money(Math.min(...prices))
      : 'Giá ưu đãi'
    : '−' +
      (row.loai_giam === 'PERCENT' ? Number(row.gia_tri_giam) + '%' : money(row.gia_tri_giam));
  const condition = product
    ? prices.length + ' quy cách sản phẩm'
    : row.loai_chuong_trinh === 'VOUCHER'
      ? 'Mỗi khách sử dụng 1 lần'
      : Number(row.don_toi_thieu) > 0
        ? 'Đơn từ ' + money(row.don_toi_thieu)
        : 'Không yêu cầu mức tối thiểu';
  const toggleLabel = row.trang_thai === 'ACTIVE' ? 'Ngừng áp dụng' : 'Kích hoạt';
  return (
    <tr>
      <td className="campaign-identity-cell">
        <div className="campaign-identity">
          <span className={'campaign-mark campaign-tone-' + kind.tone}>
            <Icon size={19} strokeWidth={1.7} aria-hidden="true" />
          </span>
          <div>
            <strong className="campaign-code">{row.ma_code}</strong>
            <span className="campaign-name">{row.ten}</span>
          </div>
        </div>
      </td>
      <td className="campaign-kind-cell">
        <span className={'campaign-kind campaign-tone-' + kind.tone}>{kind.label}</span>
      </td>
      <td className="campaign-benefit-cell" data-label="Ưu đãi">
        <strong className="campaign-benefit">{benefit}</strong>
        <span className="campaign-condition">{condition}</span>
        {!product && (
          <span className="campaign-usage">
            <UsersRound size={12} aria-hidden="true" /> {row.luot_da_dung || 0} lượt đã xác nhận
          </span>
        )}
      </td>
      <td className="campaign-date-cell" data-label="Thời gian">
        <span className="campaign-date">
          <CalendarDays size={14} aria-hidden="true" />
          <span>
            {date(row.bat_dau)}
            <span className="campaign-date-end">đến {date(row.ket_thuc)}</span>
          </span>
        </span>
      </td>
      <td className="campaign-status-cell">
        <span className={'campaign-state campaign-state-' + state}>
          <i />
          {campaignStates[state]}
        </span>
      </td>
      <td className="campaign-actions-cell">
        <div className="campaign-row-actions">
          <Button
            variant="outline"
            size="sm"
            className="campaign-edit"
            onClick={() => onEdit(row)}
            disabled={pending}
            aria-label={'Sửa ' + row.ma_code}
          >
            <Pencil size={14} /> Sửa
          </Button>
          <Button
            variant="ghost"
            size="icon"
            className={'campaign-toggle ' + (row.trang_thai === 'ACTIVE' ? 'is-enabled' : '')}
            disabled={pending}
            onClick={() => onToggle(row)}
            aria-label={toggleLabel}
            title={toggleLabel}
          >
            <Power size={16} />
          </Button>
          <Button
            variant="ghost"
            size="icon"
            className="campaign-delete"
            disabled={pending}
            onClick={() => onDelete(row)}
            aria-label={'Xóa ' + row.ma_code}
            title="Xóa khuyến mãi"
          >
            <Trash2 size={15} />
          </Button>
        </div>
      </td>
    </tr>
  );
}
export default function PromotionManagementPage() {
  const query = useQuery({
    queryKey: ['admin', 'promotions'],
    queryFn: promotionService.list,
    refetchInterval: 10000,
  });
  const [search, setSearch] = useState('');
  const [kind, setKind] = useState('');
  const [status, setStatus] = useState('all');
  const [page, setPage] = useState(1);
  const [edit, setEdit] = useState(undefined);
  const [deleting, setDeleting] = useState(null);
  const remove = useAction((id) => promotionService.remove(id), 'Đã xóa khuyến mãi');
  const confirmDelete = async () => {
    if (!deleting || remove.isPending) return;
    try {
      await remove.mutateAsync(deleting.id);
      setDeleting(null);
    } catch {
      /* useAction shows errors. */
    }
  };
  const action = useAction(
    ({ row, status }) => promotionService.status(row.id, status),
    'Đã cập nhật trạng thái khuyến mãi',
  );
  const matching = (query.data || []).filter(
    (row) =>
      normalize(row.ten + ' ' + row.ma_code).includes(normalize(search)) &&
      (!kind || (row.loai_chuong_trinh || 'LEGACY') === kind),
  );
  const rows = matching.filter((row) => status === 'all' || campaignState(row) === status);
  const current = Math.min(page, Math.max(1, Math.ceil(rows.length / 8)));
  return (
    <div className="campaign-management">
      <PageHeading
        title="Quản lý khuyến mãi"
        description="Quản lý các ưu đãi dành cho khách hàng của WaterBus."
        action={
          <Button onClick={() => setEdit(null)}>
            <Plus size={17} /> Thêm khuyến mãi
          </Button>
        }
      />
      <div className="data-panel campaign-list">
        <div className="campaign-list-toolbar">
          <div className="campaign-list-title">
            <h2>Danh sách khuyến mãi</h2>
            <span>
              {query.isSuccess ? (query.data?.length || 0) + ' chương trình' : 'Đang tải…'}
            </span>
          </div>
          <div className="campaign-search-filters">
            <div className="inline-search">
              <Search size={17} aria-hidden="true" />
              <input
                aria-label="Tìm khuyến mãi"
                placeholder="Tìm mã, tên chương trình…"
                value={search}
                onChange={(e) => {
                  setSearch(e.target.value);
                  setPage(1);
                }}
              />
            </div>
            <select
              aria-label="Lọc loại khuyến mãi"
              value={kind}
              onChange={(e) => {
                setKind(e.target.value);
                setPage(1);
              }}
            >
              <option value="">Tất cả loại khuyến mãi</option>
              {Object.entries(campaignLabels).map(([id, label]) => (
                <option key={id} value={id}>
                  {label}
                </option>
              ))}
            </select>
          </div>
        </div>
        <div
          className="campaign-status-filters"
          role="group"
          aria-label="Lọc trạng thái khuyến mãi"
        >
          {Object.entries(campaignStates).map(([id, label]) => (
            <button
              type="button"
              key={id}
              aria-pressed={status === id}
              className={status === id ? 'is-active' : ''}
              onClick={() => {
                setStatus(id);
                setPage(1);
              }}
            >
              {label}
              <span>
                {id === 'all'
                  ? matching.length
                  : matching.filter((row) => campaignState(row) === id).length}
              </span>
            </button>
          ))}
        </div>
        <QueryState query={query}>
          {rows.length ? (
            <>
              <div className="table-scroll campaign-table-scroll">
                <table className="campaign-table">
                  <colgroup>
                    <col />
                    <col className="campaign-col-kind" />
                    <col className="campaign-col-benefit" />
                    <col className="campaign-col-date" />
                    <col className="campaign-col-state" />
                    <col className="campaign-col-actions" />
                  </colgroup>
                  <thead>
                    <tr>
                      <th>Chương trình</th>
                      <th>Loại ưu đãi</th>
                      <th>Ưu đãi & điều kiện</th>
                      <th>Thời gian áp dụng</th>
                      <th>Trạng thái</th>
                      <th className="campaign-action-heading">Thao tác</th>
                    </tr>
                  </thead>
                  <tbody>
                    {rows.slice((current - 1) * 8, current * 8).map((row) => (
                      <CampaignRow
                        key={row.id}
                        row={row}
                        onEdit={setEdit}
                        onDelete={setDeleting}
                        pending={action.isPending || remove.isPending}
                        onToggle={(row) =>
                          action.mutate({
                            row,
                            status: row.trang_thai === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE',
                          })
                        }
                      />
                    ))}
                  </tbody>
                </table>
              </div>
              <div className="campaign-list-footer">
                <span>
                  Hiển thị {(current - 1) * 8 + 1}–{Math.min(current * 8, rows.length)} trên{' '}
                  {rows.length} chương trình
                </span>
                <Pagination page={current} pages={Math.ceil(rows.length / 8)} onChange={setPage} />
              </div>
            </>
          ) : (
            <EmptyState
              title="Chưa có khuyến mãi phù hợp"
              description="Thử thay đổi bộ lọc hoặc tìm theo mã chương trình khác."
            />
          )}
        </QueryState>
      </div>
      <ConfirmDialog
        open={!!deleting}
        onOpenChange={(open) => {
          if (!open && !remove.isPending) setDeleting(null);
        }}
        title="Xóa khuyến mãi?"
        description={
          deleting
            ? `Bạn có chắc muốn xóa chương trình "${deleting.ma_code}"? Chương trình sẽ ngừng áp dụng và không còn trong danh sách. Đơn hàng đã đặt và lịch sử sử dụng được giữ nguyên.`
            : ''
        }
        onConfirm={confirmDelete}
        pending={remove.isPending}
      />
      <Dialog
        open={edit !== undefined}
        onOpenChange={(open) => {
          if (!open) setEdit(undefined);
        }}
      >
        {edit !== undefined && (
          <DialogContent
            title={edit ? 'Sửa khuyến mãi' : 'Thêm khuyến mãi'}
            description="Chọn loại chương trình và thiết lập điều kiện áp dụng."
            className="campaign-dialog"
          >
            <CampaignForm key={edit?.id || 'new'} item={edit} onClose={() => setEdit(undefined)} />
          </DialogContent>
        )}
      </Dialog>
    </div>
  );
}
