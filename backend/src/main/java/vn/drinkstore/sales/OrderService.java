package vn.drinkstore.sales;

import java.util.*;
import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.drinkstore.common.*;
import vn.drinkstore.sales.repository.OrderRepository;
import vn.drinkstore.security.Access;
import vn.drinkstore.billing.repository.BillingRepository;
import vn.drinkstore.common.repository.AuditRepository;

@Service
@org.springframework.context.annotation.DependsOn({"orderConfirmationSchema","bankTransferSchema"})
public class OrderService {
    @org.springframework.beans.factory.annotation.Autowired private vn.drinkstore.billing.BankTransferConfig bankTransfer;
    private final OrderRepository repository;
    private final BillingRepository billing;
    private final AuditRepository audit;
    private final CartService carts;
    private final PromotionService promotions;
    private final Access access;
    private final BigDecimal shipping;
    public OrderService(OrderRepository repository,BillingRepository billing,AuditRepository audit,CartService carts,PromotionService promotions,Access access,@Value("${app.shipping-fee}") BigDecimal shipping) {
        this.repository=repository; this.billing=billing; this.audit=audit; this.carts=carts; this.promotions=promotions; this.access=access; this.shipping=shipping;
    }
    public Map<String,Object> listCustomer(long customer,int page,int size) {
        return repository.listCustomer(customer,page,size);
    }
    public Map<String,Object> listStaff(String status,int page,int size) {
        return repository.listStaff(status,page,size);
    }
    @Transactional public Object checkout(long customer,long address,String note,String method,String coupon) {
        return checkout(customer,address,note,method,coupon,null);
    }
    @Transactional public Map<String,Object> quote(long customer,List<Long> packages,String coupon) {
        var lines=carts.selectedLines(customer,packages);
        if(lines.isEmpty()) throw ApiException.bad("Giỏ hàng trống");
        CartService.validateStock(lines);
        var discount=promotions.calculate(coupon,customer,lines,false);
        BigDecimal subtotal=lines.stream().map(l->RowValues.money(l,"gia_ban").multiply(BigDecimal.valueOf(RowValues.n(l,"so_luong")))).reduce(BigDecimal.ZERO,BigDecimal::add);
        return Map.of("subtotal",subtotal,"discount",discount.amount(),"shippingFee",shipping,"total",subtotal.subtract(discount.amount()).add(shipping));
    }
    @Transactional public Object checkout(long customer,long address,String note,String method,String coupon,List<Long> packages) {
        if(!Set.of("COD","BANK_TRANSFER").contains(method)) throw ApiException.bad("Chỉ hỗ trợ COD và chuyển khoản ngân hàng");
        if("BANK_TRANSFER".equals(method)) bankTransfer.requireReady();
        long cart=carts.cart(customer);
        var lines=carts.selectedLines(customer,packages);
        if(lines.isEmpty()) throw ApiException.bad("Giỏ hàng trống");
        CartService.validateStock(lines);
        // Require explicit acceptance of current prices before checkout.
        if(lines.stream().anyMatch(l->Boolean.TRUE.equals(l.get("price_changed")))) throw ApiException.bad("Giá đã thay đổi. Cập nhật lại giỏ hàng trước khi đặt");
        var addr=repository.address(address,customer);
        PhoneNumbers.validate(addr.get("so_dien_thoai"),true);
        String snapshot=addr.get("ten_nguoi_nhan")+" | "+addr.get("so_dien_thoai")+" | "+addr.get("dia_chi")+", "+Objects.toString(addr.get("phuong_xa"),"")+", "+Objects.toString(addr.get("quan_huyen"),"")+", "+addr.get("tinh_thanh");
        var discount=promotions.calculate(coupon,customer,lines,true);
        BigDecimal subtotal=lines.stream().map(l->RowValues.money(l,"gia_ban").multiply(BigDecimal.valueOf(RowValues.n(l,"so_luong")))).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal total=subtotal.subtract(discount.amount()).add(shipping);
        long id=repository.create("DH-"+UUID.randomUUID(),customer,snapshot,note,shipping,discount.amount(),total);
        for(var l:lines) repository.addLine(id,l);
        if(discount.promotionId()!=null) repository.setPromotion(id,discount.promotionId());
        repository.setRecipient(id,addr);
        if(total.signum()>0 || "BANK_TRANSFER".equals(method)) repository.addPayment(id,method,total);
        for(var l:lines) repository.removePurchasedCartLine(cart,RowValues.n(l,"id"));
        audit.record(access.account(),"CHECKOUT","don_hang",id);
        return detail(id,customer);
    }
    @Transactional public Object checkoutOnce(long customer,long address,String note,String method,String coupon,List<Long> packages,UUID key,String fingerprint) {
        if(key==null) throw ApiException.bad("Thiếu requestKey tạo đơn");
        repository.lockCustomer(customer);
        var previous=repository.checkoutRequests(customer,key);
        if(!previous.isEmpty()) {
            if(!fingerprint.equals(previous.getFirst().get("fingerprint"))) throw ApiException.bad("requestKey đã dùng cho nội dung khác");
            return detail(RowValues.n(previous.getFirst(),"order_id"),customer);
        }
        var order=(Map<String,Object>)checkout(customer,address,note,method,coupon,packages);
        repository.saveCheckoutRequest(customer,key,fingerprint,RowValues.n(order,"id"));
        return order;
    }
    public Object detail(long id,Long customer) {
        var order=customer==null?repository.find(id):repository.findForCustomer(id,customer);
        if(order.get("khach_hang_id")!=null) order.put("tai_khoan_khach_id",repository.customerAccount(RowValues.n(order,"khach_hang_id")));
        var items=repository.items(id);
        if(customer!=null) items.forEach(l->l.remove("gia_von_don_vi"));
        order.put("items",items);
        order.put("history",repository.history(id));
        order.put("payments",repository.payments(id)); return order;
    }
    @Transactional public Object transition(long id,String status,Long customer) { return transition(id,status,customer,null); }
    @Transactional public Object transition(long id,String status,Long customer,String note) {
        var order=repository.lock(id);
        if(customer!=null) {
            if(RowValues.n(order,"khach_hang_id")!=customer) throw ApiException.missing();
            if(!"DA_HUY".equals(status) || !"CHO_XAC_NHAN".equals(order.get("trang_thai"))) throw ApiException.bad("Khách hàng chỉ được hủy đơn chờ xác nhận");
        }
        if(status.equals(order.get("trang_thai"))) return detail(id,customer);
        if(!"ONLINE".equals(order.get("kenh_ban"))) throw ApiException.bad("This endpoint processes online orders only");
        String old=order.get("trang_thai").toString();
        boolean valid=(old.equals("CHO_XAC_NHAN") && Set.of("DANG_CHUAN_BI","DA_HUY","TU_CHOI").contains(status))
            || (old.equals("DANG_CHUAN_BI") && Set.of("DANG_GIAO","DA_HUY").contains(status))
            || (old.equals("DANG_GIAO") && Set.of("DA_GIAO","DA_HUY").contains(status));
        if(!valid) throw ApiException.bad("Invalid online order transition");
        if("DANG_CHUAN_BI".equals(status)) {
            var transfers=repository.lockTransfers(id);
            if(!transfers.isEmpty()) {
                if(!access.admin()) throw new org.springframework.security.access.AccessDeniedException("Chỉ admin được xác nhận đơn chuyển khoản");
                for(var transfer:transfers) {
                    if(transfer.get("customer_confirmed_at")==null) throw ApiException.bad("Khách hàng chưa xác nhận thanh toán");
                    if(!Set.of("PENDING","SUCCESS").contains(transfer.get("trang_thai"))) throw ApiException.bad("Thanh toán không hợp lệ");
                    if(RowValues.money(transfer,"so_tien").compareTo(RowValues.money(order,"tong_tien"))!=0) throw ApiException.bad("Số tiền thanh toán không khớp đơn hàng");
                    repository.completeTransfer(id,RowValues.n(transfer,"id"));
                }
            }
            if(repository.pendingGatewayPaymentCount(id)>0) throw ApiException.bad("Đơn thanh toán trực tuyến cần thanh toán thành công trước khi xác nhận");
            confirmCoupon(order);
            // Snapshot weighted cost at stock issue, while the lines are still editable.
            for(var p:repository.products(id))
                repository.lockStock(RowValues.n(p,"san_pham_id"));
            repository.snapshotCosts(id);
        }
        // Database trigger is the ONLY writer of stock and cancellation rollback.
        repository.setStatus(id,status,customer==null?access.employee():null);
        repository.setHistoryActor(id,access.account(),note);
        if("DANG_CHUAN_BI".equals(status)) {
            var confirmer=repository.employee(access.employee());
            repository.setConfirmer(id,confirmer);
            invoice(id);
        }
        audit.record(access.account(),"ORDER_"+status,"don_hang",id);
        return detail(id,customer);
    }
    private void confirmCoupon(Map<String,Object> order) {
        long id=RowValues.n(order,"id");
        var selected=repository.lockPromotion(id);
        if(selected.isEmpty()) return;
        var lines=repository.promotionLines(id);
        var discount=selected.getFirst().get("deleted_at")!=null
            ? new PromotionService.Discount(RowValues.n(selected.getFirst(),"id"),RowValues.money(order,"giam_gia"))
            : promotions.calculate(selected.getFirst().get("ma_code").toString(),RowValues.n(order,"khach_hang_id"),lines,true,id);
        if(discount.amount().compareTo(RowValues.money(order,"giam_gia"))!=0) throw ApiException.bad("Khuyến mãi thay đổi; cần hủy và đặt lại đơn");
        repository.recordPromotion(discount.promotionId(),id,RowValues.n(order,"khach_hang_id"),discount.amount());
    }
    private void invoice(long id) {
        billing.issueForOrder(id,access.employee());
        billing.syncInvoicePayment(id);
    }
}
