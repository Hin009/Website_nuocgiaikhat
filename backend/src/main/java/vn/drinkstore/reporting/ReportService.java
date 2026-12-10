package vn.drinkstore.reporting;

import java.time.LocalDate;
import java.util.Set;
import org.springframework.stereotype.Service;
import vn.drinkstore.common.ApiException;
import vn.drinkstore.reporting.repository.ReportRepository;

@Service
public class ReportService {
    private final ReportRepository repository;

    public ReportService(ReportRepository repository) {
        this.repository = repository;
    }

    public Object health() { return repository.health(); }
    public Object products(int page, int size) { return repository.products(page, size); }
    public Object inventoryDetails(long id) { return repository.inventoryDetails(id); }
    public Object stock(boolean lowOnly, int page, int size) { return repository.stock(lowOnly, page, size); }
    public Object status() { return repository.status(); }
    public Object promotions() { return repository.promotions(); }
    public Object expiring() { return repository.expiring(); }

    public Object purchases(LocalDate from, LocalDate to) {
        validateRange(from, to);
        return repository.purchases(from, to);
    }

    public Object revenue(LocalDate from, LocalDate to, String group) {
        validateRange(from, to);
        if (!Set.of("day", "week", "month", "quarter", "year").contains(group)) {
            throw ApiException.bad("group: day, week, month, quarter, year");
        }
        return repository.revenue(from, to, group);
    }

    private void validateRange(LocalDate from, LocalDate to) {
        if (to.isBefore(from) || to.isAfter(from.plusYears(5))) {
            throw ApiException.bad("Khoảng thời gian không hợp lệ hoặc vượt 5 năm");
        }
    }
}
