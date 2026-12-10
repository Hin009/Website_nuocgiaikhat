package vn.drinkstore.infrastructure.schema;

import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@DependsOn("promotionSchema")
public class PromotionDeletionSchema {
    public static final String VERSION="20261205_promotion_deletion";
    public static final String DDL="""
        ALTER TABLE khuyen_mai ADD COLUMN IF NOT EXISTS deleted_at timestamptz;
        CREATE OR REPLACE FUNCTION gia_ban_khuyen_mai(p_quy_cach_id bigint) RETURNS numeric
        LANGUAGE sql STABLE AS $$
          SELECT least(q.gia_ban,coalesce((
            SELECT min(g.gia_khuyen_mai) FROM gia_khuyen_mai_san_pham g
            JOIN khuyen_mai p ON p.id=g.khuyen_mai_id
            WHERE g.quy_cach_id=q.id AND p.loai_chuong_trinh='PRODUCT_PRICE'
              AND p.deleted_at IS NULL AND p.trang_thai='ACTIVE'
              AND now() BETWEEN p.bat_dau AND p.ket_thuc
          ),q.gia_ban)) FROM quy_cach_san_pham q WHERE q.id=p_quy_cach_id
        $$;
        INSERT INTO backend_schema_migration(version) VALUES ('20261205_promotion_deletion') ON CONFLICT DO NOTHING;
        """;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    public PromotionDeletionSchema(JdbcTemplate jdbc,org.springframework.transaction.PlatformTransactionManager manager) {
        this.jdbc=jdbc; this.tx=new TransactionTemplate(manager);
    }
    @PostConstruct public void upgrade() {
        tx.executeWithoutResult(status -> {
            jdbc.execute("select pg_advisory_xact_lock(77004136)");
            if(jdbc.queryForObject("select count(*) from backend_schema_migration where version=?",Long.class,VERSION)==0) jdbc.execute(DDL);
        });
    }
}
