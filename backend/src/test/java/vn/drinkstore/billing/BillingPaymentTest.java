package vn.drinkstore.billing;

import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import vn.drinkstore.billing.repository.BillingRepository;
import vn.drinkstore.common.ApiException;
import vn.drinkstore.common.repository.AuditRepository;
import vn.drinkstore.sales.repository.OrderRepository;
import vn.drinkstore.security.Access;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BillingPaymentTest {
    private final BillingRepository payments = mock(BillingRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final AuditRepository audit = mock(AuditRepository.class);
    private final Access access = mock(Access.class);
    private final BillingService service = new BillingService(payments, orders, audit, access);

    @BeforeEach
    void setup() {
        when(payments.paymentOrder(7L)).thenReturn(Map.of("don_hang_id", 41L));
        when(access.account()).thenReturn(3L);
        when(access.employee()).thenReturn(8L);
    }

    @Test
    void collectsCodWithOrderLockBeforePaymentLock() {
        when(orders.lock(41L)).thenReturn(Map.of("trang_thai", "DA_GIAO"));
        when(payments.lockPayment(7L)).thenReturn(Map.of("phuong_thuc", "COD", "trang_thai", "PENDING"));
        var received = Map.<String, Object>of("trang_thai", "SUCCESS");
        when(payments.payment(7L)).thenReturn(received);
        assertSame(received, service.received(7L, "COD-41"));
        var sequence = inOrder(payments, orders, audit);
        sequence.verify(payments).paymentOrder(7L);
        sequence.verify(orders).lock(41L);
        sequence.verify(payments).lockPayment(7L);
        sequence.verify(payments).receive(7L, "COD-41");
        sequence.verify(audit).record(3L, "PAYMENT_RECEIVED", "thanh_toan", 7L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CHO_XAC_NHAN", "DANG_CHUAN_BI", "DANG_GIAO", "DA_HUY", "TU_CHOI"})
    void refusesCodBeforeDeliveryOrAfterCancellation(String status) {
        when(orders.lock(41L)).thenReturn(Map.of("trang_thai", status));
        when(payments.lockPayment(7L)).thenReturn(Map.of("phuong_thuc", "COD", "trang_thai", "PENDING"));
        assertThrows(ApiException.class, () -> service.received(7L, null));
        verify(payments, never()).receive(anyLong(), any());
        verifyNoInteractions(audit);
    }

    @Test
    void successfulPaymentIsNotCollectedTwice() {
        when(orders.lock(41L)).thenReturn(Map.of("trang_thai", "DA_GIAO"));
        var received = Map.<String, Object>of("trang_thai", "SUCCESS");
        when(payments.lockPayment(7L)).thenReturn(received);
        assertSame(received, service.received(7L, null));
        verify(payments, never()).receive(anyLong(), any());
        verifyNoInteractions(audit);
    }

    @Test
    void refundsRecordedPaymentAmountForCancelledOrder() {
        when(orders.lock(41L)).thenReturn(Map.of("trang_thai", "DA_HUY"));
        var amount = new BigDecimal("105000");
        when(payments.lockPayment(7L)).thenReturn(Map.of("phuong_thuc", "COD", "trang_thai", "SUCCESS", "so_tien", amount));
        when(payments.createRefund(7L, amount, "Cancelled", 8L)).thenReturn(9L);
        var refund = Map.<String, Object>of("id", 9L);
        when(payments.refund(9L)).thenReturn(refund);
        assertSame(refund, service.refund(7L, "Cancelled"));
        var sequence = inOrder(orders, payments, audit);
        sequence.verify(orders).lock(41L);
        sequence.verify(payments).lockPayment(7L);
        sequence.verify(payments).createRefund(7L, amount, "Cancelled", 8L);
        sequence.verify(payments).markRefunded(7L);
        sequence.verify(audit).record(3L, "MANUAL_REFUND_RECORDED", "hoan_tien", 9L);
    }
}
