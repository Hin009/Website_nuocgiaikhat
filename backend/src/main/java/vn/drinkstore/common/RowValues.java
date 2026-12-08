package vn.drinkstore.common;

import java.math.BigDecimal;
import java.util.Map;

/** Converts values in existing API/database records without accessing the database. */
public final class RowValues {
    private RowValues() {}

    public static long n(Map<String, Object> row, String field) {
        return ((Number) row.get(field)).longValue();
    }

    public static BigDecimal money(Map<String, Object> row, String field) {
        return new BigDecimal(row.get(field).toString());
    }
}
