package vn.drinkstore.sales;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.drinkstore.billing.repository.BillingRepository;
import vn.drinkstore.common.ApiException;
import vn.drinkstore.common.repository.AuditRepository;
import vn.drinkstore.sales.repository.OrderRepository;
import vn.drinkstore.security.Access;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OrderServiceTest {
    private final OrderRepository orders = mock(OrderRepository.class);
    private final BillingRepository billing = mock(BillingRepository.class);
    private final AuditRepository audit = mock(AuditRepository.class);
    private final CartService carts = mock(CartService.class);
    private final PromotionService promotions = mock(PromotionService.class);
    private final Access access = mock(Access.class);
    private final OrderService service = new OrderService(orders, billing, audit, carts, promotions, access, BigDecimal.ZERO);

    @Test
    void customerDetailsHideRecordedCost() {
        when(orders.findForCustomer(41L, 9L)).thenReturn(new HashMap<>(Map.of("id", 41L, "khach_hang_id", 9L)));
        when(orders.customerAccount(9L)).thenReturn(99L);
        var item = new HashMap<String, Object>(Map.of("gia_von_don_vi", 1000, "don_gia", 2000));
        when(orders.items(41L)).thenReturn(List.of(item));
        var result = (Map<?, ?>) service.detail(41L, 9L);
        assertEquals(99L, result.get("tai_khoan_khach_id"));
        assertFalse(((Map<?, ?>) ((List<?>) result.get("items")).getFirst()).containsKey("gia_von_don_vi"));
        verify(orders, never()).find(anyLong());
    }

    @Test
    void retryReturnsExistingOrderWithoutCreatingAnotherCheckout() {
        var key = UUID.randomUUID();
        when(orders.checkoutRequests(9L, key)).thenReturn(List.of(Map.of("fingerprint", "same", "order_id", 41L)));
        when(orders.findForCustomer(41L, 9L)).thenReturn(new HashMap<>(Map.of("id", 41L)));
        var result = (Map<?, ?>) service.checkoutOnce(9L, 1L, "", "COD", null, null, key, "same");
        assertEquals(41L, result.get("id"));
        verify(orders).lockCustomer(9L);
        verifyNoInteractions(carts, promotions, billing, audit);
    }

    @Test
    void retryWithChangedPayloadIsRejectedBeforeCheckout() {
        var key = UUID.randomUUID();
        when(orders.checkoutRequests(9L, key)).thenReturn(List.of(Map.of("fingerprint", "original", "order_id", 41L)));
        assertThrows(ApiException.class,
            () -> service.checkoutOnce(9L, 1L, "changed", "COD", null, null, key, "changed"));
        verifyNoInteractions(carts, promotions, billing, audit);
    }

    @Test
    void mismatchedTransferAmountCannotConfirmOrderOrIssueStock() {
        when(orders.lock(41L)).thenReturn(Map.of("id", 41L, "trang_thai", "CHO_XAC_NHAN",
            "kenh_ban", "ONLINE", "tong_tien", new BigDecimal("10000")));
        when(orders.lockTransfers(41L)).thenReturn(List.of(Map.of("id", 7L, "trang_thai", "PENDING",
            "customer_confirmed_at", "recorded", "so_tien", new BigDecimal("9000"))));
        when(access.admin()).thenReturn(true);
        assertThrows(ApiException.class, () -> service.transition(41L, "DANG_CHUAN_BI", null));
        verify(orders, never()).completeTransfer(anyLong(), anyLong());
        verify(orders, never()).snapshotCosts(anyLong());
        verify(orders, never()).setStatus(anyLong(), anyString(), any());
        verifyNoInteractions(billing, audit);
    }
}
