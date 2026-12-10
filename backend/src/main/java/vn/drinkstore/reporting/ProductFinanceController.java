package vn.drinkstore.reporting;

import java.time.LocalDate;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/v1/management/reports")
@PreAuthorize("@access.admin() and @access.has('REPORT_ALL')")
public class ProductFinanceController {
    private final ProductFinanceService service;

    public ProductFinanceController(ProductFinanceService service) {
        this.service = service;
    }

    @GetMapping("/product-profit")
    public Object products(@RequestParam(required=false) LocalDate from,@RequestParam(required=false) LocalDate to) {
        return service.products(from,to);
    }

}
