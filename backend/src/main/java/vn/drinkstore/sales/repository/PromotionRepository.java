package vn.drinkstore.sales.repository;

import java.util.*;
import org.springframework.stereotype.Repository;
import vn.drinkstore.common.Db;

/** SQL access for this module; transaction boundaries belong to services. */
@Repository
public class PromotionRepository {
    private final Db db;

    public PromotionRepository(Db db) {
        this.db = db;
    }

    public List<Map<String, Object>> findByCode(String code, boolean lock) {
        return db.jdbc().queryForList("select * from khuyen_mai where deleted_at is null and upper(ma_code)=?"+(lock?" for update":""),code.trim().toUpperCase(Locale.ROOT));
    }

    public long quantityRuleCount(long id) {
        return db.number("select count(*) from uu_dai_so_luong where khuyen_mai_id=?",id);
    }

    public long activeCount(long id) {
        return db.number("select count(*) from khuyen_mai where id=? and trang_thai='ACTIVE' and now() between bat_dau and ket_thuc",id);
    }

    public long appliedCount(long id) {
        return db.number("select count(*) from su_dung_khuyen_mai where khuyen_mai_id=? and trang_thai='APPLIED'",id);
    }

    public long customerAppliedCount(long id, long customer) {
        return db.number("select count(*) from su_dung_khuyen_mai where khuyen_mai_id=? and khach_hang_id=? and trang_thai='APPLIED'",id,customer);
    }

    public long customerOrderCount(long id, long customer, long excluded) {
        return db.number("select count(*) from don_hang where khuyen_mai_id=? and khach_hang_id=? and id<>?",id,customer,excluded);
    }

    public long orderCount(long id, long excluded) {
        return db.number("select count(*) from don_hang where khuyen_mai_id=? and id<>?",id,excluded);
    }

    public long matchingScopeCount(long id, Object scope, Map<String, Object> l) {
        return db.number("select count(*) from pham_vi_khuyen_mai where khuyen_mai_id=? and ((?='PRODUCT' and san_pham_id=?) or (?='CATEGORY' and loai_san_pham_id=?) or (?='BRAND' and thuong_hieu_id=?))",id,scope,l.get("san_pham_id"),scope,l.get("loai_san_pham_id"),scope,l.get("thuong_hieu_id"));
    }
}
