package vn.drinkstore.architecture;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;
import vn.drinkstore.billing.BillingController;
import vn.drinkstore.billing.BillingService;
import vn.drinkstore.billing.repository.BillingRepository;
import vn.drinkstore.common.repository.AuditRepository;
import vn.drinkstore.sales.*;
import vn.drinkstore.sales.repository.*;
import static org.junit.jupiter.api.Assertions.*;

/** Boundaries for migrated modules; expand this list as the remaining modules are migrated. */
class ThreeLayerArchitectureTest {
    static Stream<Class<?>> applicationClasses() {
        return Stream.of(SalesController.class, BillingController.class, OrderService.class,
            CartService.class, PromotionService.class, BillingService.class);
    }

    static Stream<Class<?>> repositoryClasses() {
        return Stream.of(OrderRepository.class, CartRepository.class, PromotionRepository.class,
            BillingRepository.class, AuditRepository.class);
    }

    @ParameterizedTest
    @MethodSource("applicationClasses")
    void controllersAndServicesDoNotExecuteSql(Class<?> type) throws Exception {
        var source = Files.readString(Path.of("src/main/java", type.getName().replace('.', '/') + ".java"));
        var sql = Pattern.compile("(?is)\"(?:\"\"\\s*)?(?:select\\b|insert\\s+into\\b|update\\s+\\w|delete\\s+from\\b)");
        assertFalse(sql.matcher(source).find(), type.getSimpleName() + " contains SQL");
        for (var field : type.getDeclaredFields()) {
            String dependency = field.getType().getName();
            assertFalse(dependency.equals("vn.drinkstore.common.Db")
                || dependency.startsWith("org.springframework.jdbc.")
                || dependency.equals("javax.sql.DataSource"), type.getSimpleName() + " accesses persistence directly");
            if (type.isAnnotationPresent(RestController.class)) {
                assertFalse(dependency.contains(".repository."), "Controllers must go through services");
            } else {
                assertFalse(field.getType().isAnnotationPresent(RestController.class), "Services cannot call controllers");
            }
        }
    }

    @ParameterizedTest
    @MethodSource("repositoryClasses")
    void repositoriesDoNotDependOnUpperLayers(Class<?> type) {
        for (var field : type.getDeclaredFields()) {
            assertFalse(field.getType().isAnnotationPresent(Service.class)
                || field.getType().isAnnotationPresent(RestController.class), "Repository points to an upper layer");
        }
    }

    @Test
    void writeTransactionsRemainOnServices() {
        for (var type : List.of(OrderService.class, CartService.class, BillingService.class)) {
            var writes = type == OrderService.class ? List.of("checkout", "checkoutOnce", "transition", "quote")
                : type == CartService.class ? List.of("view", "put", "remove", "reorder")
                : List.of("received", "refund");
            for (var method : type.getDeclaredMethods()) {
                if (writes.contains(method.getName())) {
                    assertTrue(method.isAnnotationPresent(Transactional.class), method + " lost its transaction");
                }
            }
        }
    }
}
