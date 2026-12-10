package vn.drinkstore.reporting;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import vn.drinkstore.common.ApiException;
import vn.drinkstore.reporting.repository.ProductFinanceRepository;

@Service
public class ProductFinanceService {
    private final ProductFinanceRepository repository;

    public ProductFinanceService(ProductFinanceRepository repository) {
        this.repository = repository;
    }

    public List<Map<String, Object>> products(LocalDate from, LocalDate to) {
        if ((from == null) != (to == null)
            || (from != null && (to.isBefore(from) || to.isAfter(from.plusYears(5))))) {
            throw ApiException.bad("Chọn khoảng thời gian hợp lệ, tối đa 5 năm; bỏ cả hai ngày để xem toàn bộ.");
        }
        LocalDate first = from == null ? LocalDate.of(1900, 1, 1) : from;
        LocalDate last = to == null ? LocalDate.of(9999, 12, 30) : to;
        return repository.products(first, last);
    }
}
