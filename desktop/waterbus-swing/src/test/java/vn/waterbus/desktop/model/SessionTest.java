package vn.waterbus.desktop.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;
import java.math.BigDecimal;
import java.time.LocalDate;
import vn.waterbus.desktop.service.ReceiptPayloadFactory;

import static org.junit.jupiter.api.Assertions.*;

class SessionTest {
    @Test void adminGetsEffectivePermissionAndRecognizesAdminRole() {
        Session session = new Session("opaque", "admin@example.test", Set.of("QUAN_TRI_VIEN"), Set.of(), Instant.now().plusSeconds(60));
        assertTrue(session.admin());
        assertTrue(session.has("PRODUCT_MANAGE"));
        assertFalse(session.expired());
    }

    @Test void employeeNeedsGrantedPermission() {
        Session session = new Session("opaque", "staff@example.test", Set.of("NHAN_VIEN"), Set.of("IMPORT_RECEIVE"), Instant.now().plusSeconds(60));
        assertFalse(session.admin());
        assertTrue(session.has("IMPORT_RECEIVE"));
        assertFalse(session.has("IMPORT_APPROVE"));
    }

    @Test void expiredTokenIsDetected() {
        Session session = new Session("opaque", "staff@example.test", Set.of("NHAN_VIEN"), Set.of(), Instant.now().minusSeconds(1));
        assertTrue(session.expired());
    }

    @Test void receivePayloadSeparatesGoodUnitsFromRejectedUnits() {
        var line = ReceiptPayloadFactory.line(17, 12, 3, "Vỡ", new BigDecimal("2500.00"), LocalDate.now(), LocalDate.now().plusDays(10));
        assertEquals(9, line.path("quantity").asInt());
        assertEquals(3, line.path("rejectedQuantity").asInt());
        assertEquals(12, line.path("quantity").asInt() + line.path("rejectedQuantity").asInt());
    }

    @Test void receivePayloadRejectsFaultyCountGreaterThanDelivered() {
        assertThrows(IllegalArgumentException.class, () -> ReceiptPayloadFactory.line(17, 2, 3, "Vỡ", BigDecimal.ONE, LocalDate.now(), LocalDate.now().plusDays(1)));
    }

    @Test void expiredItemsCannotBeCountedAsAcceptedStock() {
        assertThrows(IllegalArgumentException.class, () -> ReceiptPayloadFactory.line(17, 2, 0, "", BigDecimal.ONE, LocalDate.now().minusDays(10), LocalDate.now().minusDays(1)));
    }
}
