package vn.drinkstore.sales;

import java.math.*;
import java.util.*;
import org.springframework.stereotype.Service;
import vn.drinkstore.common.*;
import vn.drinkstore.sales.repository.PromotionRepository;

@Service
@org.springframework.context.annotation.DependsOn("promotionDeletionSchema")
public class PromotionService {
    private final PromotionRepository repository;
    public PromotionService(PromotionRepository repository) { this.repository=repository; }
    public record Discount(Long promotionId,BigDecimal amount) {}
    public Discount calculate(String code,long customer,List<Map<String,Object>> lines,boolean lock) {
        return calculate(code,customer,lines,lock,null);
    }
    public Discount calculate(String code,long customer,List<Map<String,Object>> lines,boolean lock,Long existingOrder) {
        if(code==null || code.isBlank()) return new Discount(null,BigDecimal.ZERO);
        var candidates=repository.findByCode(code,lock);
        if(candidates.isEmpty()) throw ApiException.bad("Mã giảm giá không tồn tại");
        var p=candidates.getFirst(); long id=RowValues.n(p,"id");
        String kind=Objects.toString(p.get("loai_chuong_trinh"),"LEGACY");
        if("PRODUCT_PRICE".equals(kind)) throw ApiException.bad("Khuyến mãi sản phẩm đã được trừ trực tiếp vào giá, không nhập như voucher.");
        if(repository.quantityRuleCount(id)>0) throw ApiException.bad("Quantity gift rules are not configured for online checkout");
        if(repository.activeCount(id)==0) throw ApiException.bad("Mã đã hết hạn hoặc ngừng hoạt động");
        long total=repository.appliedCount(id);
        long own=repository.customerAppliedCount(id,customer);
        if("VOUCHER".equals(kind)) {
            long excluded=existingOrder==null?-1:existingOrder;
            // A placed order consumes this customer's voucher permanently, including cancelled orders.
            own=repository.customerOrderCount(id,customer,excluded);
            total=repository.orderCount(id,excluded);
            if(own>0) throw ApiException.bad("Bạn đã sử dụng voucher này. Mỗi khách chỉ được dùng một lần.");
        }
        if(p.get("gioi_han_su_dung")!=null && total>=RowValues.n(p,"gioi_han_su_dung")) throw ApiException.bad("Mã đã hết lượt sử dụng");
        if(p.get("gioi_han_moi_khach")!=null && own>=RowValues.n(p,"gioi_han_moi_khach")) throw ApiException.bad("Bạn đã dùng hết lượt mã này");
        BigDecimal subtotal=BigDecimal.ZERO, eligible=BigDecimal.ZERO;
        for(var l:lines) {
            BigDecimal line=RowValues.money(l,"gia_ban").multiply(BigDecimal.valueOf(RowValues.n(l,"so_luong"))); subtotal=subtotal.add(line);
            long matches=repository.matchingScopeCount(id,p.get("pham_vi_ap_dung"),l);
            if("ALL".equals(p.get("pham_vi_ap_dung")) || matches>0) eligible=eligible.add(line);
        }
        if(p.get("don_toi_thieu")!=null && subtotal.compareTo(RowValues.money(p,"don_toi_thieu"))<0) throw ApiException.bad("Đơn chưa đạt giá trị tối thiểu");
        if(eligible.signum()==0) throw ApiException.bad("Giỏ hàng không có sản phẩm thuộc phạm vi mã giảm giá");
        BigDecimal amount="PERCENT".equals(p.get("loai_giam"))?eligible.multiply(RowValues.money(p,"gia_tri_giam")).divide(new BigDecimal("100"),2,RoundingMode.HALF_UP):RowValues.money(p,"gia_tri_giam");
        if(p.get("giam_toi_da")!=null) amount=amount.min(RowValues.money(p,"giam_toi_da"));
        return new Discount(id,amount.min(eligible).setScale(2,RoundingMode.HALF_UP));
    }
}
