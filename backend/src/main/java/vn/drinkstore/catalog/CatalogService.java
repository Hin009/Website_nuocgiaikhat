package vn.drinkstore.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.drinkstore.billing.BankTransferConfig;
import vn.drinkstore.catalog.repository.CatalogRepository;
import vn.drinkstore.common.ApiException;

@Service
public class CatalogService {
    private final CatalogRepository repository;
    private final BigDecimal shipping;
    private final BankTransferConfig bankTransfer;

    public CatalogService(CatalogRepository repository, @Value("${app.shipping-fee}") BigDecimal shipping,
                          BankTransferConfig bankTransfer) {
        this.repository = repository;
        this.shipping = shipping;
        this.bankTransfer = bankTransfer;
    }

    public Map<String, Object> checkoutOptions() {
        return Map.of("shippingFee", shipping, "bankTransfer", bankTransfer.details(), "paymentMethods", List.of(
            Map.of("code", "COD", "label", "Thanh toán khi nhận hàng (COD)",
                "description", "Thanh toán khi đơn hàng được giao."),
            Map.of("code", "BANK_TRANSFER", "label", "Chuyển khoản ngân hàng (QR)", "enabled", bankTransfer.ready(),
                "description", "Đặt hàng để nhận mã QR. Sau khi chuyển khoản, bấm Xác nhận thanh toán để admin kiểm tra và xác nhận đơn.")));
    }

    public Object products(String q, Long categoryId, Long brandId, Boolean inStock, String sort, int page, int size) {
        if (!Set.of("newest", "name", "priceAsc", "priceDesc").contains(sort)) {
            throw ApiException.bad("sort: newest, name, priceAsc, priceDesc");
        }
        return repository.products(q, categoryId, brandId, inStock, sort, page, size);
    }

    public Object product(long id) { return repository.product(id); }
    public Object categories() { return repository.categories(); }
    public Object brands() { return repository.brands(); }
    public Object promotions(Long account) { return repository.promotions(account); }

    public Object reviews(long id, int page, int size) {
        repository.product(id);
        return repository.reviews(id, page, size);
    }
}
