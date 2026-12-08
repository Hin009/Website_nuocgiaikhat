package vn.drinkstore.sales;

import java.util.*;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.drinkstore.common.*;
import vn.drinkstore.sales.repository.CartRepository;

@Service
public class CartService {
    private final CartRepository repository;
    private final PromotionService promotions;
    public CartService(CartRepository repository,PromotionService promotions) { this.repository=repository; this.promotions=promotions; }
    public long cart(long customer) {
        repository.ensureCart(customer);
        return repository.lockCart(customer);
    }
    public List<Map<String,Object>> lines(long cart) {
        return repository.lines(cart);
    }
    public List<Map<String,Object>> selectedLines(long customer,List<Long> packages) {
        var all=lines(cart(customer));
        if(packages==null) return all;
        var ids=new HashSet<>(packages);
        if(ids.isEmpty()) throw ApiException.bad("Chưa chọn sản phẩm");
        var selected=all.stream().filter(l->ids.contains(RowValues.n(l,"quy_cach_id"))).toList();
        if(selected.size()!=ids.size()) throw ApiException.bad("Giỏ hàng đã thay đổi; vui lòng tải lại");
        return selected;
    }
    public static void validateStock(List<Map<String,Object>> lines) {
        var needed=new HashMap<Long,Long>();
        for(var l:lines) {
            if(!Boolean.TRUE.equals(l.get("available"))) throw ApiException.bad("Sản phẩm ngừng bán hoặc bị ẩn: "+l.get("ten"));
            long product=RowValues.n(l,"san_pham_id");
            long qty=Math.multiplyExact(RowValues.n(l,"so_luong"),RowValues.n(l,"he_so_quy_doi"));
            long total=needed.merge(product,qty,Long::sum);
            if(total>RowValues.n(l,"so_luong_co_ban")) throw ApiException.bad("Không đủ số lượng: "+l.get("ten"));
        }
    }
    @Transactional public Object view(long customer,String code) {
        var lines=lines(cart(customer));
        var discount=promotions.calculate(code,customer,lines,false);
        BigDecimal total=lines.stream().map(l->RowValues.money(l,"gia_ban").multiply(BigDecimal.valueOf(RowValues.n(l,"so_luong")))).reduce(BigDecimal.ZERO,BigDecimal::add);
        var publicLines=lines.stream().map(l->{var copy=new LinkedHashMap<>(l); copy.remove("gia_von"); return copy;}).toList();
        return Map.of("items",publicLines,"subtotal",total,"discount",discount.amount(),"total",total.subtract(discount.amount()));
    }
    @Transactional public Object put(long customer,long packageId,int quantity) {
        long cart=cart(customer);
        var p=repository.packagePrice(packageId);
        repository.putLine(cart,packageId,quantity,p.get("gia_ban"));
        validateStock(lines(cart));
        repository.touch(cart);
        return view(customer,null);
    }
    @Transactional public void remove(long customer,long packageId) { repository.remove(cart(customer),packageId); }
    @Transactional public Object reorder(long customer,long order) {
        repository.requireOwnedOrder(order,customer);
        long cart=cart(customer);
        var previous=repository.previousLines(order);
        for(var l:previous) {
            long existing=repository.quantity(cart,RowValues.n(l,"quy_cach_id"));
            put(customer,RowValues.n(l,"quy_cach_id"),Math.toIntExact(existing+RowValues.n(l,"so_luong")));
        }
        return view(customer,null);
    }
}
