package vn.drinkstore.billing;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.drinkstore.common.ApiException;
import vn.drinkstore.common.Db;
import vn.drinkstore.security.Access;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BillingInvoiceTest {
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings={"DA_GIAO","HOAN_TAT"})
    void invoiceUsesRecordedAmountsWhenOrderAmountsDiffer(String status) {
        Db db=mock(Db.class);
        JdbcTemplate jdbc=mock(JdbcTemplate.class);
        when(db.jdbc()).thenReturn(jdbc);
        when(db.one("select * from don_hang where id=?",41L))
            .thenReturn(Map.of("trang_thai",status,"giam_gia",new BigDecimal("999"),"phi_van_chuyen",new BigDecimal("888")));
        var recorded=new HashMap<String,Object>();
        recorded.put("id",7L);
        recorded.put("trang_thai","PAID");
        recorded.put("giam_gia",new BigDecimal("10000"));
        recorded.put("phi_van_chuyen",new BigDecimal("15000"));
        recorded.put("tong_thanh_toan",new BigDecimal("105000"));
        when(db.one(startsWith("select h.*"),eq(41L))).thenReturn(recorded);
        when(db.rows(startsWith("select id,phuong_thuc"),eq(41L)))
            .thenReturn(List.of(Map.of("phuong_thuc","COD","trang_thai","SUCCESS")));
        when(jdbc.queryForList(anyString(),eq(7L))).thenReturn(List.of());

        var result=(Map<?,?>)new BillingService(db,mock(Access.class)).invoice(41L,null);

        assertEquals(new BigDecimal("10000"),result.get("discount"));
        assertEquals(new BigDecimal("15000"),result.get("shippingFee"));
        assertEquals(new BigDecimal("105000"),result.get("tong_thanh_toan"));
        assertEquals("SUCCESS",((Map<?,?>)((List<?>)result.get("payments")).getFirst()).get("trang_thai"));
        verify(jdbc,never()).update(anyString(),any(Object[].class));
    }

    @Test void customerCannotReadAnotherCustomersInvoice() {
        Db db=mock(Db.class);
        when(db.one("select * from don_hang where id=? and khach_hang_id=?",41L,99L))
            .thenThrow(ApiException.missing());
        assertThrows(ApiException.class,()->new BillingService(db,mock(Access.class)).invoice(41L,99L));
        verify(db,never()).one(startsWith("select h.*"),eq(41L));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings={"CHO_XAC_NHAN","DANG_CHUAN_BI","DANG_GIAO","DA_HUY","TU_CHOI"})
    void managementCannotReadInvoicesForUncompletedOrders(String status) {
        Db db=mock(Db.class);
        when(db.one("select * from don_hang where id=?",41L)).thenReturn(Map.of("trang_thai",status));
        var error=assertThrows(ApiException.class,()->new BillingService(db,mock(Access.class)).invoice(41L,null));
        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND,error.status);
        verify(db,never()).one(startsWith("select h.*"),eq(41L));
    }


    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"ISSUED,SUCCESS","PAID,PENDING","PAID,FAILED","PAID,REFUNDED","CANCELLED,SUCCESS"})
    void managementRequiresPaidInvoiceAndSuccessfulPayment(String invoiceStatus,String paymentStatus) {
        Db db=mock(Db.class);
        when(db.one("select * from don_hang where id=?",41L)).thenReturn(Map.of("trang_thai","DA_GIAO"));
        var invoice=new HashMap<String,Object>();
        invoice.put("trang_thai",invoiceStatus);
        when(db.one(startsWith("select h.*"),eq(41L))).thenReturn(invoice);
        when(db.rows(startsWith("select id,phuong_thuc"),eq(41L)))
            .thenReturn(List.of(Map.of("trang_thai",paymentStatus)));
        var error=assertThrows(ApiException.class,()->new BillingService(db,mock(Access.class)).invoice(41L,null));
        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND,error.status);
    }

}