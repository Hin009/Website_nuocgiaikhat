package vn.drinkstore.billing;

import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.drinkstore.common.*;
import vn.drinkstore.billing.repository.BillingRepository;
import vn.drinkstore.security.Access;
import vn.drinkstore.sales.repository.OrderRepository;
import vn.drinkstore.common.repository.AuditRepository;

@Service
public class BillingService {
    private final BillingRepository repository;
    private final OrderRepository orders;
    private final AuditRepository audit;
    private final Access access;
    public BillingService(BillingRepository repository,OrderRepository orders,AuditRepository audit,Access access) { this.repository=repository; this.orders=orders; this.audit=audit; this.access=access; }
    public Map<String,Object> listInvoices(int page,int size) {
        return repository.listInvoices(page,size);
    }
    public Map<String,Object> listPayments(int page,int size) {
        return repository.listPayments(page,size);
    }
    public Object invoice(long order,Long customer) {
        var o=customer==null?orders.find(order):orders.findForCustomer(order,customer);
        if(customer==null && !Set.of("DA_GIAO","HOAN_TAT").contains(o.get("trang_thai"))) throw ApiException.missing();
        var invoice=repository.invoice(order);
        if(customer==null && !"PAID".equals(invoice.get("trang_thai"))) throw ApiException.missing();
        invoice.put("discount",invoice.get("giam_gia")); invoice.put("shippingFee",invoice.get("phi_van_chuyen"));
        var payments=repository.payments(order);
        if(customer==null && payments.stream().noneMatch(p -> "SUCCESS".equals(p.get("trang_thai")))) throw ApiException.missing();
        invoice.put("payments",payments);
        invoice.put("items",repository.items(RowValues.n(invoice,"id")));
        invoice.put("history",repository.history(RowValues.n(invoice,"id"))); return invoice;
    }
    @Transactional public Object received(long payment,String reference) {
        // Lock order before payment; cancellation and collection cannot race.
        var initial=repository.paymentOrder(payment);
        var order=orders.lock(RowValues.n(initial,"don_hang_id"));
        var p=repository.lockPayment(payment);
        if("SUCCESS".equals(p.get("trang_thai"))) return p;
        if(!"PENDING".equals(p.get("trang_thai"))) throw ApiException.bad("Giao dịch không còn chờ thanh toán");
        if(Set.of("DA_HUY","TU_CHOI").contains(order.get("trang_thai"))) throw ApiException.bad("Đơn hàng đã hủy");
        if("COD".equals(p.get("phuong_thuc")) && !"DA_GIAO".equals(order.get("trang_thai"))) throw ApiException.bad("Chỉ thu COD khi đơn đã giao");
        if(!Set.of("COD","BANK_TRANSFER").contains(p.get("phuong_thuc"))) throw ApiException.bad("Giao dịch cổng thanh toán cần callback được xác thực");
        if("BANK_TRANSFER".equals(p.get("phuong_thuc")) && (reference==null || reference.isBlank())) throw ApiException.bad("Cần mã đối soát chuyển khoản");
        if("BANK_TRANSFER".equals(p.get("phuong_thuc"))) {
            if(!access.admin()) throw new org.springframework.security.access.AccessDeniedException("Chỉ admin được xác nhận chuyển khoản");
            if(p.get("customer_confirmed_at")==null) throw ApiException.bad("Khách hàng chưa xác nhận thanh toán");
        }
        repository.receive(payment,reference);
        audit.record(access.account(),"PAYMENT_RECEIVED","thanh_toan",payment); return repository.payment(payment);
    }
    @Transactional public Object refund(long payment,String reason) {
        var initial=repository.paymentOrder(payment);
        var order=orders.lock(RowValues.n(initial,"don_hang_id"));
        var p=repository.lockPayment(payment);
        if(!Set.of("DA_HUY","TU_CHOI").contains(order.get("trang_thai")) || !"SUCCESS".equals(p.get("trang_thai"))) throw ApiException.bad("Chỉ hoàn tiền đơn đã hủy và đã thanh toán");
        if(!Set.of("COD","BANK_TRANSFER").contains(p.get("phuong_thuc"))) throw ApiException.bad("Cần tích hợp hoàn tiền của cổng thanh toán");
        long id=repository.createRefund(payment,p.get("so_tien"),reason,access.employee());
        repository.markRefunded(payment);
        audit.record(access.account(),"MANUAL_REFUND_RECORDED","hoan_tien",id); return repository.refund(id);
    }
}
