package vn.drinkstore.sales.repository;

import java.util.*;
import org.springframework.stereotype.Repository;
import vn.drinkstore.common.Db;

/** SQL access for this module; transaction boundaries belong to services. */
@Repository
public class CartRepository {
    private final Db db;

    public CartRepository(Db db) {
        this.db = db;
    }

    public void ensureCart(long customer) {
        db.jdbc().update("insert into gio_hang(khach_hang_id) values (?) on conflict(khach_hang_id) do nothing",customer);
    }

    public long lockCart(long customer) {
        return db.id("select id from gio_hang where khach_hang_id=? for update",customer);
    }

    public List<Map<String, Object>> lines(long cart) {
        return db.jdbc().queryForList("""
            select c.id,c.quy_cach_id,c.so_luong,c.gia_tam_tinh,q.ten_quy_cach,q.don_vi_tinh,
              q.he_so_quy_doi,gia_ban_khuyen_mai(q.id) as gia_ban,q.gia_von,s.id as san_pham_id,s.ten,k.so_luong_co_ban,
              s.trang_thai,s.loai_san_pham_id,s.thuong_hieu_id,
              (s.trang_thai='DANG_BAN' and s.hien_thi and l.hien_thi and b.hien_thi and q.dang_ban) as available,
              (c.gia_tam_tinh<>gia_ban_khuyen_mai(q.id)) as price_changed
            from chi_tiet_gio_hang c join quy_cach_san_pham q on q.id=c.quy_cach_id
            join san_pham s on s.id=q.san_pham_id join so_luong_san_pham k on k.san_pham_id=s.id
            join loai_san_pham l on l.id=s.loai_san_pham_id
            join thuong_hieu b on b.id=s.thuong_hieu_id where c.gio_hang_id=? order by s.id,q.id
            """,cart);
    }

    public Map<String, Object> packagePrice(long packageId) {
        return db.one("select gia_ban_khuyen_mai(id) as gia_ban from quy_cach_san_pham where id=?",packageId);
    }

    public void putLine(long cart, long packageId, int quantity, Object price) {
        db.jdbc().update("insert into chi_tiet_gio_hang(gio_hang_id,quy_cach_id,so_luong,gia_tam_tinh) values (?,?,?,?) on conflict(gio_hang_id,quy_cach_id) do update set so_luong=excluded.so_luong,gia_tam_tinh=excluded.gia_tam_tinh",cart,packageId,quantity,price);
    }

    public void touch(long cart) {
        db.jdbc().update("update gio_hang set ngay_cap_nhat=now() where id=?",cart);
    }

    public void remove(long cart, long packageId) {
        db.jdbc().update("delete from chi_tiet_gio_hang where gio_hang_id=? and quy_cach_id=?",cart,packageId);
    }

    public void requireOwnedOrder(long order, long customer) {
        db.one("select id from don_hang where id=? and khach_hang_id=?",order,customer);
    }

    public List<Map<String, Object>> previousLines(long order) {
        return db.jdbc().queryForList("select quy_cach_id,sum(so_luong)::int as so_luong from chi_tiet_don_hang where don_hang_id=? group by quy_cach_id",order);
    }

    public long quantity(long cart, long packageId) {
        return db.number("select coalesce(sum(so_luong),0) from chi_tiet_gio_hang where gio_hang_id=? and quy_cach_id=?",cart,packageId);
    }
}
