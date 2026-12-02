package vn.waterbus.desktop.view;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import vn.waterbus.desktop.service.ApiClient;
import java.math.BigDecimal;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class PromotionPanelTest {
    private static final Instant NOW = Instant.parse("2026-12-02T06:00:00Z");
    private ObjectNode row() {
        return ApiClient.JSON.createObjectNode().put("trang_thai", "ACTIVE").put("bat_dau", "2026-11-01T00:00:00+07:00").put("ket_thuc", "2026-12-31T23:59:59+07:00").put("luot_da_dung", 5).put("gioi_han_su_dung", 10);
    }

    @Test void enabledExpiredCodeIsExpiredRatherThanActive() {
        ObjectNode row = row().put("ket_thuc", "2026-11-22T15:00:00+07:00");
        assertEquals("Đã hết hạn", PromotionPanel.promotionState(row, NOW));
        row.put("trang_thai", "INACTIVE");
        assertEquals("Ngừng áp dụng", PromotionPanel.promotionState(row, NOW));
    }

    @Test void futureStartAndExhaustedQuotaFollowWebPrecedence() {
        ObjectNode row = row().put("bat_dau", "2026-12-20T00:00:00+07:00").put("gioi_han_su_dung", 0);
        assertEquals("Chưa bắt đầu", PromotionPanel.promotionState(row, NOW));
        row.put("bat_dau", "2026-11-01T00:00:00+07:00");
        assertEquals("Hết lượt dùng", PromotionPanel.promotionState(row, NOW));
        row.putNull("gioi_han_su_dung");
        assertEquals("Đang áp dụng", PromotionPanel.promotionState(row, NOW));
    }

    @Test void exhaustedQuotaIncludesExactLimit() {
        assertEquals("Hết lượt dùng", PromotionPanel.promotionState(row().put("luot_da_dung", 10), NOW));
        assertEquals("Đang áp dụng", PromotionPanel.promotionState(row().put("luot_da_dung", 9), NOW));
    }

    @Test void timestampsUseTheirOffsetAndSearchIgnoresVietnameseAccents() {
        assertEquals(Instant.parse("2026-12-01T17:00:00Z"), PromotionPanel.instant("2026-12-02T00:00:00+07:00"));
        assertEquals(Instant.parse("2026-12-01T17:00:00Z"), PromotionPanel.instant("2026-12-02T00:00:00"));
        assertEquals("giam gia dac biet", PromotionPanel.normalize("  Giảm giá đặc biệt  "));
    }

    private ObjectNode payload() {
        ObjectNode body = ApiClient.JSON.createObjectNode().put("code", "WATERBUS10").put("fullName", "Giảm giá mạnh").put("description", "").put("discountType", "PERCENT").put("value", new BigDecimal("20"))
            .put("minimumOrder", BigDecimal.ZERO).put("maxDiscount", new BigDecimal("50000")).put("startsAt", "2026-12-01T10:00:00+07:00").put("endsAt", "2026-12-31T10:00:00+07:00").put("scope", "CATEGORY").put("status", "ACTIVE");
        body.putArray("scopeIds").add(12); return body;
    }

    @Test void formAllowsZeroQuotaAndUnlimitedQuota() {
        ObjectNode body = payload().put("totalLimit", 0).put("customerLimit", 0);
        assertDoesNotThrow(() -> PromotionDialog.validate(body));
        body.putNull("totalLimit").putNull("customerLimit");
        assertDoesNotThrow(() -> PromotionDialog.validate(body));
    }

    @Test void formRejectsMissingScopeReversedDatesAndExcessivePercentage() {
        ObjectNode noTargets = payload(); noTargets.putArray("scopeIds");
        assertThrows(IllegalArgumentException.class, () -> PromotionDialog.validate(noTargets));
        assertThrows(IllegalArgumentException.class, () -> PromotionDialog.validate(payload().put("endsAt", "2026-11-30T10:00:00+07:00")));
        assertThrows(IllegalArgumentException.class, () -> PromotionDialog.validate(payload().put("value", new BigDecimal("100.01"))));
        assertDoesNotThrow(() -> PromotionDialog.validate(payload().put("discountType", "FIXED").put("value", new BigDecimal("10000"))));
        assertThrows(IllegalArgumentException.class, () -> PromotionDialog.validate(payload().put("minimumOrder", new BigDecimal("-1"))));
        assertThrows(IllegalArgumentException.class, () -> PromotionDialog.validate(payload().put("value", new BigDecimal("2.555"))));
    }
}
