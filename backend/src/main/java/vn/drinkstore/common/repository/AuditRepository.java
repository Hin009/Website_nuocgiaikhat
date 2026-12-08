package vn.drinkstore.common.repository;

import org.springframework.stereotype.Repository;
import vn.drinkstore.common.Db;

/** Persists audit entries within the calling service's transaction. */
@Repository
public class AuditRepository {
    private final Db db;

    public AuditRepository(Db db) {
        this.db = db;
    }

    public void record(long account, String action, String target, long id) {
        db.audit(account, action, target, id);
    }
}
