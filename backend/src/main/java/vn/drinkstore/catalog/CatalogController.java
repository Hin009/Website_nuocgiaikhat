package vn.drinkstore.catalog;

import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
@RequestMapping("/api/v1/catalog")
public class CatalogController {
    private final CatalogService service;

    public CatalogController(CatalogService service) {
        this.service = service;
    }

    @GetMapping("/checkout-options")
    public Object checkoutOptions() {
        return service.checkoutOptions();
    }
    @GetMapping("/products")
    public Object products(@RequestParam(defaultValue="") String q,
                           @RequestParam(required=false) Long categoryId,
                           @RequestParam(required=false) Long brandId,
                           @RequestParam(required=false) Boolean inStock,
                           @RequestParam(defaultValue="newest") String sort,
                           @RequestParam(defaultValue="0") int page,
                           @RequestParam(defaultValue="20") int size) {
        return service.products(q, categoryId, brandId, inStock, sort, page, size);
    }

    @GetMapping("/products/{id}")
    public Object product(@PathVariable long id) {
        return service.product(id);
    }

    @GetMapping("/categories")
    public Object categories() {
        return service.categories();
    }

    @GetMapping("/brands")
    public Object brands() {
        return service.brands();
    }

    @GetMapping("/promotions")
    public Object promotions(@AuthenticationPrincipal Long account) {
        return service.promotions(account);
    }

    @GetMapping("/products/{id}/reviews")
    public Object reviews(@PathVariable long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return service.reviews(id,page,size);
    }

}
