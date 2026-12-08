package vn.drinkstore.sales.repository;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Repository;
import vn.drinkstore.common.Db;

/** SQL access for this module; transaction boundaries belong to services. */
@Repository
public class OrderRepository {
    private final Db db;

    public OrderRepository(Db db) {
        this.db = db;
    }

    public Map<String, Object> address(long address, long customer) {
        return db.one("select * from dia_chi_giao_hang where id=? and khach_hang_id=?",address,customer);
    }

    public long create(String code, long customer, String snapshot, String note, BigDecimal shipping, BigDecimal discount, BigDecimal total) {
        return db.id("insert into don_hang(kenh_ban,trang_thai,ma_don,khach_hang_id,dia_chi_nhan,ghi_chu,phi_van_chuyen,giam_gia,tong_tien) values ('ONLINE','CHO_XAC_NHAN',?,?,?,?,?,?,?) returning id",code,customer,snapshot,note,shipping,discount,total);
    }

    public void addLine(long id, Map<String, Object> l) {
        db.jdbc().update("insert into chi_tiet_don_hang(don_hang_id,quy_cach_id,ten_san_pham,ten_quy_cach,he_so_quy_doi,so_luong,don_gia,gia_von_don_vi) values (?,?,?,?,?,?,?,?)",id,l.get("quy_cach_id"),l.get("ten"),l.get("ten_quy_cach"),l.get("he_so_quy_doi"),l.get("so_luong"),l.get("gia_ban"),l.get("gia_von"));
    }

    public void setPromotion(long id, Long promotionId) {
        db.jdbc().update("update don_hang set khuyen_mai_id=? where id=?",promotionId,id);
    }

    public void setRecipient(long id, Map<String, Object> addr) {
        db.jdbc().update("update don_hang set ten_nguoi_nhan=?,sdt_nguoi_nhan=? where id=?",addr.get("ten_nguoi_nhan"),addr.get("so_dien_thoai"),id);
    }

    public void addPayment(long id, String method, BigDecimal total) {
        db.jdbc().update("insert into thanh_toan(don_hang_id,phuong_thuc,so_tien) values (?,?,?)",id,method,total);
    }

    public void removePurchasedCartLine(long cart, long lineId) {
        db.jdbc().update("delete from chi_tiet_gio_hang where gio_hang_id=? and id=?",cart,lineId);
    }

    public void lockCustomer(long customer) {
        db.one("select id from khach_hang where id=? for update",customer);
    }

    public List<Map<String, Object>> checkoutRequests(long customer, UUID key) {
        return db.rows("select * from checkout_request where customer_id=? and request_key=?",customer,key);
    }

    public void saveCheckoutRequest(long customer, UUID key, String fingerprint, long id) {
        db.jdbc().update("insert into checkout_request(customer_id,request_key,fingerprint,order_id) values (?,?,?,?)",customer,key,fingerprint,id);
    }

    public Map<String, Object> find(long id) {
        return db.one("select * from don_hang where id=?",id);
    }

    public Map<String, Object> findForCustomer(long id, long customer) {
        return db.one("select * from don_hang where id=? and khach_hang_id=?",id,customer);
    }

    public long customerAccount(long customer) {
        return db.number("select tai_khoan_id from khach_hang where id=?",customer);
    }

    public List<Map<String, Object>> items(long id) {
        return db.jdbc().queryForList("""
            select c.*,q.san_pham_id,s.dung_tich,s.loai_bao_bi,
                (select h.duong_dan from hinh_anh_san_pham h where h.san_pham_id=q.san_pham_id
                 order by h.anh_chinh desc,h.thu_tu,h.id limit 1) as image_url
            from chi_tiet_don_hang c join quy_cach_san_pham q on q.id=c.quy_cach_id
            join san_pham s on s.id=q.san_pham_id where c.don_hang_id=? order by c.id
            """,id);
    }

    public List<Map<String, Object>> history(long id) {
        return db.jdbc().queryForList("select * from lich_su_trang_thai_don where don_hang_id=? order by id",id);
    }

    public List<Map<String, Object>> payments(long id) {
        return db.jdbc().queryForList("select id,phuong_thuc,so_tien,trang_thai,thoi_gian,ma_giao_dich,customer_confirmed_at from thanh_toan where don_hang_id=? order by id",id);
    }

    public Map<String, Object> lock(long id) {
        return db.one("select * from don_hang where id=? for update",id);
    }

    public List<Map<String, Object>> lockTransfers(long id) {
        return db.rows("select * from thanh_toan where don_hang_id=? and phuong_thuc='BANK_TRANSFER' for update",id);
    }

    public void completeTransfer(long id, long payment) {
        db.jdbc().update("update thanh_toan set trang_thai='SUCCESS',ma_giao_dich=coalesce(ma_giao_dich,?),thoi_gian=now() where id=? and trang_thai='PENDING'","WB"+id,payment);
    }

    public long pendingGatewayPaymentCount(long id) {
        return db.number("select count(*) from thanh_toan where don_hang_id=? and phuong_thuc not in ('COD','BANK_TRANSFER','CASH') and trang_thai<>'SUCCESS'",id);
    }

    public List<Map<String, Object>> products(long id) {
        return db.rows("select distinct q.san_pham_id from chi_tiet_don_hang c join quy_cach_san_pham q on q.id=c.quy_cach_id where c.don_hang_id=? order by q.san_pham_id",id);
    }

    public void lockStock(long product) {
        db.one("select san_pham_id from so_luong_san_pham where san_pham_id=? for update",product);
    }

    public void snapshotCosts(long id) {
        db.jdbc().update("update chi_tiet_don_hang c set gia_von_don_vi=q.gia_von from quy_cach_san_pham q where q.id=c.quy_cach_id and c.don_hang_id=?",id);
    }

    public void setStatus(long id, String status, Long employee) {
        db.jdbc().update("update don_hang set trang_thai=?,nhan_vien_xu_ly_id=coalesce(nhan_vien_xu_ly_id,?) where id=?",status,employee,id);
    }

    public void setHistoryActor(long id, long account, String note) {
        db.jdbc().update("update lich_su_trang_thai_don set tai_khoan_thuc_hien_id=?,ghi_chu=? where id=(select max(id) from lich_su_trang_thai_don where don_hang_id=?)",account,note,id);
    }

    public Map<String, Object> employee(long employee) {
        return db.one("select id,ma_nhan_vien,ho_ten from nhan_vien where id=?",employee);
    }

    public void setConfirmer(long id, Map<String, Object> confirmer) {
        db.jdbc().update("update don_hang set nhan_vien_xac_nhan_id=?,ten_nhan_vien_xac_nhan=?,ma_nhan_vien_xac_nhan=?,thoi_gian_xac_nhan=now() where id=? and ten_nhan_vien_xac_nhan is null",
                confirmer.get("id"),confirmer.get("ho_ten"),confirmer.get("ma_nhan_vien"),id);
    }

    public List<Map<String, Object>> lockPromotion(long id) {
        return db.jdbc().queryForList("select p.id,p.ma_code,p.deleted_at from don_hang d join khuyen_mai p on p.id=d.khuyen_mai_id where d.id=? for update of p",id);
    }

    public List<Map<String, Object>> promotionLines(long id) {
        return db.jdbc().queryForList("select d.quy_cach_id,d.so_luong,d.don_gia as gia_ban,s.id as san_pham_id,s.loai_san_pham_id,s.thuong_hieu_id from chi_tiet_don_hang d join quy_cach_san_pham q on q.id=d.quy_cach_id join san_pham s on s.id=q.san_pham_id where d.don_hang_id=?",id);
    }

    public void recordPromotion(Long promotionId, long id, long customer, BigDecimal amount) {
        db.jdbc().update("insert into su_dung_khuyen_mai(khuyen_mai_id,don_hang_id,khach_hang_id,so_tien_giam) values (?,?,?,?)",promotionId,id,customer,amount);
    }

    public Map<String, Object> listCustomer(long customer, int page, int size) {
        return db.page("select * from don_hang where khach_hang_id=? order by id desc","select count(*) from don_hang where khach_hang_id=?",List.of(customer),page,size);
    }

    public Map<String, Object> listStaff(String status, int page, int size) {
        String where=status==null?"":" where trang_thai=?";
        return db.page("select * from don_hang"+where+" order by id desc","select count(*) from don_hang"+where,status==null?List.of():List.of(status),page,size);
    }
}
