package vn.drinkstore.billing.repository;

import java.util.*;
import org.springframework.stereotype.Repository;
import vn.drinkstore.common.Db;

/** SQL access for this module; transaction boundaries belong to services. */
@Repository
public class BillingRepository {
    private final Db db;

    public BillingRepository(Db db) {
        this.db = db;
    }

    public void issueForOrder(long id, long employee) {
        db.jdbc().queryForObject("select lap_hoa_don_tu_don(?,?)",Long.class,id,employee);
    }

    public void syncInvoicePayment(long id) {
        db.jdbc().update("update hoa_don set trang_thai='PAID' where don_hang_id=? and exists(select 1 from thanh_toan where don_hang_id=? and trang_thai='SUCCESS')",id,id);
    }

    public Map<String, Object> invoice(long order) {
        return db.one("select h.*,d.ma_don,d.ten_nguoi_nhan,d.sdt_nguoi_nhan,d.dia_chi_nhan,d.trang_thai as trang_thai_don,n.ho_ten as ten_nguoi_lap from hoa_don h join don_hang d on d.id=h.don_hang_id left join nhan_vien n on n.id=h.nguoi_lap_id where h.don_hang_id=?",order);
    }

    public List<Map<String, Object>> payments(long order) {
        return db.rows("select id,phuong_thuc,trang_thai,so_tien from thanh_toan where don_hang_id=? order by id",order);
    }

    public List<Map<String, Object>> items(long invoiceId) {
        return db.jdbc().queryForList("select * from chi_tiet_hoa_don where hoa_don_id=? order by id",invoiceId);
    }

    public List<Map<String, Object>> history(long invoiceId) {
        return db.jdbc().queryForList("select * from lich_su_hoa_don where hoa_don_id=? order by id",invoiceId);
    }

    public Map<String, Object> paymentOrder(long payment) {
        return db.one("select don_hang_id from thanh_toan where id=?",payment);
    }

    public Map<String, Object> lockPayment(long payment) {
        return db.one("select * from thanh_toan where id=? for update",payment);
    }

    public void receive(long payment, String reference) {
        db.jdbc().update("update thanh_toan set trang_thai='SUCCESS',ma_giao_dich=? where id=?",reference,payment);
    }

    public Map<String, Object> payment(long payment) {
        return db.one("select * from thanh_toan where id=?",payment);
    }

    public long createRefund(long payment, Object amount, String reason, long employee) {
        return db.id("insert into hoan_tien(thanh_toan_id,so_tien,ly_do,nguoi_xu_ly_id,trang_thai,ngay_hoan) values (?,?,?,?,'COMPLETED',now()) returning id",payment,amount,reason,employee);
    }

    public void markRefunded(long payment) {
        db.jdbc().update("update thanh_toan set trang_thai='REFUNDED' where id=?",payment);
    }

    public Map<String, Object> refund(long id) {
        return db.one("select * from hoan_tien where id=?",id);
    }

    public Map<String, Object> listInvoices(int page, int size) {
        return db.page("select h.*,array(select distinct p.phuong_thuc from thanh_toan p where p.don_hang_id=h.don_hang_id and p.trang_thai='SUCCESS' order by p.phuong_thuc) as payment_methods,exists(select 1 from thanh_toan p where p.don_hang_id=h.don_hang_id and p.trang_thai='SUCCESS') as thanh_toan_thanh_cong,d.trang_thai as trang_thai_don,d.ma_don,d.ten_nguoi_nhan,d.sdt_nguoi_nhan,n.ho_ten as ten_nguoi_lap from hoa_don h join don_hang d on d.id=h.don_hang_id left join nhan_vien n on n.id=h.nguoi_lap_id where d.trang_thai in ('DA_GIAO','HOAN_TAT') and h.trang_thai='PAID' and exists(select 1 from thanh_toan p where p.don_hang_id=h.don_hang_id and p.trang_thai='SUCCESS') order by h.ngay_lap desc,h.id desc","select count(*) from hoa_don h join don_hang d on d.id=h.don_hang_id where d.trang_thai in ('DA_GIAO','HOAN_TAT') and h.trang_thai='PAID' and exists(select 1 from thanh_toan p where p.don_hang_id=h.don_hang_id and p.trang_thai='SUCCESS')",List.of(),page,size);
    }

    public Map<String, Object> listPayments(int page, int size) {
        return db.page("select * from thanh_toan order by id desc","select count(*) from thanh_toan",List.of(),page,size);
    }
}
