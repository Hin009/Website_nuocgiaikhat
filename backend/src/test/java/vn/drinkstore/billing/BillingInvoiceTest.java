package vn.drinkstore.billing;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.drinkstore.billing.repository.BillingRepository;
import vn.drinkstore.common.ApiException;
import vn.drinkstore.common.repository.AuditRepository;
import vn.drinkstore.sales.repository.OrderRepository;
import vn.drinkstore.security.Access;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BillingInvoiceTest {
    private final BillingRepository invoices = mock(BillingRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final AuditRepository audit = mock(AuditRepository.class);
    private final BillingService service = new BillingService(invoices, orders, audit, mock(Access.class));

    @ParameterizedTest
    @ValueSource(strings = {"DA_GIAO", "HOAN_TAT"})
    void invoiceUsesRecordedAmountsWhenOrderAmountsDiffer(String status) {
        when(orders.find(41L)).thenReturn(Map.of("trang_thai", status,
            "giam_gia", new BigDecimal("999"), "phi_van_chuyen", new BigDecimal("888")));
        var recorded = new HashMap<String, Object>();
        recorded.put("id", 7L);
        recorded.put("trang_thai", "PAID");
        recorded.put("giam_gia", new BigDecimal("10000"));
        recorded.put("phi_van_chuyen", new BigDecimal("15000"));
        recorded.put("tong_thanh_toan", new BigDecimal("105000"));
        when(invoices.invoice(41L)).thenReturn(recorded);
        when(invoices.payments(41L)).thenReturn(List.of(Map.of("phuong_thuc", "COD", "trang_thai", "SUCCESS")));
        when(invoices.items(7L)).thenReturn(List.of());
        when(invoices.history(7L)).thenReturn(List.of());

        var result = (Map<?, ?>) service.invoice(41L, null);

        assertEquals(new BigDecimal("10000"), result.get("discount"));
        assertEquals(new BigDecimal("15000"), result.get("shippingFee"));
        assertEquals(new BigDecimal("105000"), result.get("tong_thanh_toan"));
        assertEquals("SUCCESS", ((Map<?, ?>) ((List<?>) result.get("payments")).getFirst()).get("trang_thai"));
        verifyNoInteractions(audit);
    }

    @Test
    void customerCannotReadAnotherCustomersInvoice() {
        when(orders.findForCustomer(41L, 99L)).thenThrow(ApiException.missing());
        assertThrows(ApiException.class, () -> service.invoice(41L, 99L));
        verifyNoInteractions(invoices);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CHO_XAC_NHAN", "DANG_CHUAN_BI", "DANG_GIAO", "DA_HUY", "TU_CHOI"})
    void managementCannotReadInvoicesForUncompletedOrders(String status) {
        when(orders.find(41L)).thenReturn(Map.of("trang_thai", status));
        var error = assertThrows(ApiException.class, () -> service.invoice(41L, null));
        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND, error.status);
        verifyNoInteractions(invoices);
    }

    @ParameterizedTest
    @CsvSource({"ISSUED,SUCCESS", "PAID,PENDING", "PAID,FAILED", "PAID,REFUNDED", "CANCELLED,SUCCESS"})
    void managementRequiresPaidInvoiceAndSuccessfulPayment(String invoiceStatus, String paymentStatus) {
        when(orders.find(41L)).thenReturn(Map.of("trang_thai", "DA_GIAO"));
        var invoice = new HashMap<String, Object>();
        invoice.put("trang_thai", invoiceStatus);
        when(invoices.invoice(41L)).thenReturn(invoice);
        when(invoices.payments(41L)).thenReturn(List.of(Map.of("trang_thai", paymentStatus)));
        var error = assertThrows(ApiException.class, () -> service.invoice(41L, null));
        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND, error.status);
        verify(invoices, never()).items(org.mockito.ArgumentMatchers.anyLong());
    }
}
