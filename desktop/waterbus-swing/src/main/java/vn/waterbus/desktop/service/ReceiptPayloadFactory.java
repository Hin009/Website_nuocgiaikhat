package vn.waterbus.desktop.service;

import com.fasterxml.jackson.databind.node.ObjectNode;
import vn.waterbus.desktop.service.ApiClient;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Maps the operator's delivered/rejected counts to the backend's accepted/rejected fields. */
public final class ReceiptPayloadFactory {
    private ReceiptPayloadFactory() { }

    public static ObjectNode line(long purchaseLineId, int delivered, int rejected, String reason,
                                  BigDecimal actualCost, LocalDate manufacturedOn, LocalDate expiresOn) {
        if (purchaseLineId <= 0 || delivered <= 0 || rejected < 0 || rejected > delivered)
            throw new IllegalArgumentException("Số thực giao phải lớn hơn 0; số lỗi không được vượt số thực giao.");
        if (rejected > 0 && (reason == null || reason.isBlank())) throw new IllegalArgumentException("Cần nhập lý do hàng lỗi.");
        if (actualCost == null || actualCost.signum() < 0) throw new IllegalArgumentException("Giá nhập thực tế không hợp lệ.");
        if (manufacturedOn == null || expiresOn == null || manufacturedOn.isAfter(LocalDate.now()) || expiresOn.isBefore(manufacturedOn))
            throw new IllegalArgumentException("Ngày sản xuất/hết hạn không hợp lệ.");
        if (delivered > rejected && expiresOn.isBefore(LocalDate.now()))
            throw new IllegalArgumentException("Hàng hết hạn phải được ghi nhận là hàng lỗi, không nhập kho.");
        return ApiClient.JSON.createObjectNode()
                .put("purchaseLineId", purchaseLineId)
                .put("quantity", delivered - rejected)
                .put("rejectedQuantity", rejected)
                .put("rejectionReason", reason == null ? "" : reason.trim())
                .put("actualCost", actualCost)
                .put("manufacturedOn", manufacturedOn.toString())
                .put("expiresOn", expiresOn.toString());
    }
}
