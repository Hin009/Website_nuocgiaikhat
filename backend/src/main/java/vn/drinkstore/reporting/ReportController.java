package vn.drinkstore.reporting;

import java.time.LocalDate;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/v1")
public class ReportController {
    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Object health() {
        return service.health();
    }

    @GetMapping("/staff/products")
    @PreAuthorize("@access.has('REPORT_STOCK')")
    public Object products(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return service.products(page,size);
    }

    @GetMapping("/staff/products/{id}/inventory-details")
    @PreAuthorize("@access.admin() or @access.has('REPORT_STOCK')")
    public Object inventoryDetails(@PathVariable long id) {
        return service.inventoryDetails(id);
    }

    @GetMapping("/staff/reports/stock")
    @PreAuthorize("@access.has('REPORT_STOCK')")
    public Object stock(@RequestParam(defaultValue="false") boolean lowOnly,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return service.stock(lowOnly,page,size);
    }

    @GetMapping("/staff/reports/purchases")
    @PreAuthorize("@access.has('REPORT_STOCK')")
    public Object purchases(@RequestParam LocalDate from,@RequestParam LocalDate to) {
        return service.purchases(from,to);
    }

    @GetMapping("/management/reports/revenue")
    @PreAuthorize("@access.admin()")
    public Object revenue(@RequestParam LocalDate from,@RequestParam LocalDate to,@RequestParam(defaultValue="day") String group) {
        return service.revenue(from,to,group);
    }

    @GetMapping("/management/reports/order-status")
    @PreAuthorize("@access.admin()")
    public Object status() {
        return service.status();
    }

    @GetMapping("/management/reports/promotions")
    @PreAuthorize("@access.admin()")
    public Object promotions() {
        return service.promotions();
    }

    @GetMapping("/management/reports/expiring-documents")
    @PreAuthorize("@access.admin()")
    public Object expiring() {
        return service.expiring();
    }

}
