package vn.drinkstore.infrastructure.schema;

import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@DependsOn("orderConfirmationSchema")
public class PromotionSchema {
    public static final String VERSION="20261205_promotion_types";
    public static final String DDL="""
        ALTER TABLE khuyen_mai ADD COLUMN IF NOT EXISTS loai_chuong_trinh varchar(20) NOT NULL DEFAULT 'LEGACY'
          CHECK(loai_chuong_trinh IN ('LEGACY','PRODUCT_PRICE','ORDER_THRESHOLD','VOUCHER'));
        CREATE TABLE IF NOT EXISTS gia_khuyen_mai_san_pham (
          khuyen_mai_id bigint NOT NULL REFERENCES khuyen_mai(id),
          quy_cach_id bigint NOT NULL REFERENCES quy_cach_san_pham(id),
          gia_khuyen_mai numeric(18,2) NOT NULL CHECK(gia_khuyen_mai>0),
          PRIMARY KEY(khuyen_mai_id,quy_cach_id)
        );
        CREATE INDEX IF NOT EXISTS idx_product_promotion_package ON gia_khuyen_mai_san_pham(quy_cach_id);
        CREATE INDEX IF NOT EXISTS idx_promotion_customer_orders ON don_hang(khuyen_mai_id,khach_hang_id);
        CREATE OR REPLACE FUNCTION gia_ban_khuyen_mai(p_quy_cach_id bigint) RETURNS numeric
        LANGUAGE sql STABLE AS $$
          SELECT least(q.gia_ban,coalesce((
            SELECT min(g.gia_khuyen_mai) FROM gia_khuyen_mai_san_pham g
            JOIN khuyen_mai p ON p.id=g.khuyen_mai_id
            WHERE g.quy_cach_id=q.id AND p.loai_chuong_trinh='PRODUCT_PRICE'
              AND p.trang_thai='ACTIVE' AND now() BETWEEN p.bat_dau AND p.ket_thuc
          ),q.gia_ban)) FROM quy_cach_san_pham q WHERE q.id=p_quy_cach_id
        $$;
        INSERT INTO backend_schema_migration(version) VALUES ('20261205_promotion_types') ON CONFLICT DO NOTHING;
        """;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    public PromotionSchema(JdbcTemplate jdbc,org.springframework.transaction.PlatformTransactionManager manager) {
        this.jdbc=jdbc; this.tx=new TransactionTemplate(manager);
    }
    @PostConstruct public void upgrade() {
        tx.executeWithoutResult(status -> {
            jdbc.execute("select pg_advisory_xact_lock(77004135)");
            if(jdbc.queryForObject("select count(*) from backend_schema_migration where version=?",Long.class,VERSION)==0) jdbc.execute(DDL);
        });
    }
}
