package vn.waterbus.desktop.view;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import static org.junit.jupiter.api.Assertions.*;

class PurchasePanelTest {
    @Test void blankDatesDoNotExcludeUnscheduledOrders() {
        assertNull(PurchasePanel.parseDate(""));
        assertTrue(PurchasePanel.inRange("", null, null));
        assertFalse(PurchasePanel.inRange("", LocalDate.of(2026, 12, 1), null));
    }

    @Test void dateRangeIncludesBothBoundariesAndSupportsOneBoundary() {
        LocalDate first = LocalDate.of(2026, 12, 1), last = first.plusDays(2);
        assertTrue(PurchasePanel.inRange("2026-12-01T08:30:00+07:00", first, last));
        assertTrue(PurchasePanel.inRange("2026-12-03", first, last));
        assertFalse(PurchasePanel.inRange("2026-11-30", first, last));
        assertFalse(PurchasePanel.inRange("2026-12-04", first, last));
        assertTrue(PurchasePanel.inRange("2026-11-30", null, last));
        assertTrue(PurchasePanel.inRange("2026-12-04", first, null));
    }

    @Test void rejectsImpossibleCalendarDatesInsteadOfAdjustingThem() {
        assertEquals(LocalDate.of(2026, 12, 2), PurchasePanel.parseDate("02/12/2026"));
        assertEquals(LocalDate.of(2026, 12, 2), PurchasePanel.parseDate("2026-12-02"));
        assertThrows(DateTimeParseException.class, () -> PurchasePanel.parseDate("31/02/2026"));
        assertThrows(DateTimeParseException.class, () -> PurchasePanel.parseDate("29/02/2026"));
        assertEquals(LocalDate.of(2028, 2, 29), PurchasePanel.parseDate("29/02/2028"));
    }
}
