package vn.waterbus.desktop.view;

import com.fasterxml.jackson.databind.JsonNode;
import vn.waterbus.desktop.service.ApiClient;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Web-aligned layouts for each management resource; API fields stay out of the UI. */
final class ManagementPage extends JPanel {
    enum Kind {
        PRODUCTS("Quản lý sản phẩm","Sửa số lượng ngay trên danh sách; tính theo đơn vị lẻ, không phải thùng/lốc.","/staff/products","Thêm sản phẩm"),
        CATEGORIES("Quản lý loại sản phẩm","Sắp xếp từng nhóm đồ uống để khách dễ tìm hơn.","/management/categories","Thêm loại sản phẩm"),
        SUPPLIERS("Quản lý nhà cung cấp","Quản lý thông tin liên hệ và trạng thái hợp tác để chọn khi lập đơn đặt hàng.","/management/supplier-editor","Thêm nhà cung cấp"),
        CUSTOMERS("Khách hàng","Theo dõi thông tin khách hàng và lịch sử mua sắm.","/staff/customers",""),
        ACCOUNTS("Tài khoản & nhân viên","Quản lý tài khoản, phân quyền và trạng thái hoạt động.","/management/accounts","Thêm tài khoản"),
        EMPLOYEES("Hồ sơ nhân viên","Theo dõi thông tin công việc và tình trạng làm việc của nhân viên.","/management/employees","Thêm nhân viên");
        final String title,description,path,add;
        Kind(String title,String description,String path,String add) { this.title=title;this.description=description;this.path=path;this.add=add; }
    }
    final Kind kind;
    private final ApiClient api;
    private final Consumer<Exception> error;
    private final BiConsumer<String,JsonNode> action;
    private final JTextField search;
    private final JComboBox<String> status,category=AdminUi.combo("Tất cả loại");
    private final AdminTable table;
    private final JPanel pager=AdminUi.actions();
    private final JLabel resultCount=AdminUi.label("Đang tải dữ liệu…",11,false);
    private List<JsonNode> source=List.of(),categories=List.of(),products=List.of(),brands=List.of();
    private int page=1;
    private String appliedQuery="";
    private int appliedStatus;
    private long appliedCategory;
    private boolean loaded;
    private long generation;
    private record Data(List<JsonNode> rows,List<JsonNode> categories,List<JsonNode> products,List<JsonNode> brands) {}
    ManagementPage(Kind kind,ApiClient api,BiConsumer<String,JsonNode> action,Consumer<Exception> error) {
        super(new BorderLayout()); this.kind=kind;this.api=api;this.action=action;this.error=error;setOpaque(false);
        List<JComponent> topActions=new ArrayList<>();
        if(kind==Kind.PRODUCTS&&api.session().admin()) topActions.add(AdminUi.action("Nhập từ Excel","package",()->action.accept("IMPORT",null)));
        if(kind==Kind.ACCOUNTS&&api.session().admin())topActions.add(AdminUi.action("Hồ sơ nhân viên","users",()->action.accept("EMPLOYEES",null)));
        if(kind==Kind.EMPLOYEES)topActions.add(AdminUi.action("Tài khoản","account",()->action.accept("ACCOUNTS",null)));
        if(!kind.add.isBlank()&&api.session().admin()) { JButton add=AdminUi.button(kind.add,true);add.setIcon(new AdminIcon("plus"));add.setIconTextGap(8);add.addActionListener(e->action.accept("NEW",null));topActions.add(add); }
        JPanel body=AdminUi.body(); AdminUi.full(body,AdminUi.heading(kind.title,kind.description,topActions.toArray(JComponent[]::new)));body.add(Box.createVerticalStrut(28));
        JPanel card=AdminUi.card();card.setLayout(new BorderLayout());
        JPanel toolbar=new FilterBar(FlowLayout.LEFT,12,8);toolbar.setOpaque(false);toolbar.setBorder(new EmptyBorder(10,22,10,22));
        search=PromotionPanel.searchField(switch(kind){case PRODUCTS->"Tìm tên, thương hiệu hoặc SKU…";case CATEGORIES->"Tìm loại sản phẩm…";case SUPPLIERS->"Tìm tên, điện thoại, mã số thuế…";default->"Tìm tên, email, số điện thoại…";});
        toolbar.add(PromotionPanel.searchBox(search,300));
        String[] statuses=switch(kind){case PRODUCTS->new String[]{"Tất cả tình trạng","Đang kinh doanh","Ngừng kinh doanh"};case SUPPLIERS->new String[]{"Tất cả trạng thái","Đang hợp tác","Ngừng hợp tác"};case EMPLOYEES->new String[]{"Tất cả trạng thái","Đang làm","Tạm nghỉ / Đã nghỉ"};default->new String[]{"Tất cả trạng thái","Đang hoạt động","Đã khóa / Ngừng"};};
        status=AdminUi.combo(statuses);status.setPreferredSize(new Dimension(180,38));if(kind!=Kind.CATEGORIES)toolbar.add(status);
        if(kind==Kind.PRODUCTS){category.setPreferredSize(new Dimension(170,38));toolbar.add(category);}
        toolbar.add(AdminUi.filterButton(this::applyFilters));card.add(toolbar,BorderLayout.NORTH);
        table=switch(kind){
            case PRODUCTS->new AdminTable(new String[]{"Sản phẩm","Loại sản phẩm","Giá bán","Tồn kho","Trạng thái","Thao tác"},230,155,135,125,145,205);
            case CATEGORIES->new AdminTable(new String[]{"Loại sản phẩm","Mô tả","Số sản phẩm","Thao tác"},235,350,130,125);
            case SUPPLIERS->new AdminTable(new String[]{"Nhà cung cấp","Liên hệ","Địa chỉ","Xác minh / Hợp tác","Thao tác"},235,225,225,180,180);
            case CUSTOMERS->new AdminTable(new String[]{"Họ tên","Email","Số điện thoại","Đơn hàng","Trạng thái","Thao tác"},200,215,150,110,140,100);
            case ACCOUNTS->new AdminTable(new String[]{"Họ tên","Email","Số điện thoại","Vai trò","Trạng thái","Thao tác"},180,230,140,170,135,140);
            case EMPLOYEES->new AdminTable(new String[]{"Nhân viên","Liên hệ","Chức vụ","Ngày vào làm","Trạng thái","Thao tác"},205,180,160,135,160,140);
        };card.add(table);
        JPanel bottom=new JPanel(new BorderLayout());bottom.setOpaque(false);bottom.setBorder(new EmptyBorder(10,22,10,22));bottom.add(resultCount,BorderLayout.WEST);bottom.add(pager,BorderLayout.EAST);card.add(bottom,BorderLayout.SOUTH);body.add(card);
        if(kind==Kind.CATEGORIES){body.add(Box.createVerticalStrut(15));AdminUi.full(body,AdminUi.note("Loại đã xóa không còn được chọn cho sản phẩm hoặc khuyến mãi mới. Lịch sử liên quan vẫn được giữ lại."));}
        add(AdminUi.scroll(body));
        reload();
    }
    private void applyFilters() {
        appliedQuery=PromotionPanel.normalize(search.getText());
        appliedStatus=status.getSelectedIndex();
        int index=category.getSelectedIndex();
        appliedCategory=index>0?categories.get(index-1).path("id").asLong():0;
        page=1;
        if(loaded)render();else reload();
    }
    void reload() {
        long request=++generation;table.message("Đang tải dữ liệu…");resultCount.setText("Đang tải dữ liệu…");
        AdminUi.load(()->{
            List<JsonNode> rows=api.allPages(kind.path),cats=List.of(),prods=List.of(),brandRows=List.of();
            if(kind==Kind.PRODUCTS){cats=api.allPages(api.session().admin()?"/management/categories":"/categories");if(api.session().admin())brandRows=api.allPages("/management/brands");}
            if(kind==Kind.CATEGORIES)prods=api.allPages("/staff/products");
            return new Data(rows,cats,prods,brandRows);
        },data->{if(request!=generation)return;int selected=category.getSelectedIndex();long draftCategory=selected>0?categories.get(selected-1).path("id").asLong():0;source=data.rows();categories=data.categories();products=data.products();brands=data.brands();category.removeAllItems();category.addItem("Tất cả loại");for(JsonNode c:categories){category.addItem(c.path("ten").asText());if(c.path("id").asLong()==draftCategory)category.setSelectedIndex(category.getItemCount()-1);}loaded=true;render();},ex->{if(request!=generation)return;loaded=false;table.message("Không tải được dữ liệu. Bấm Lọc để thử lại.");resultCount.setText("Tải dữ liệu không thành công");error.accept(ex);});
    }
    private boolean active(JsonNode row) {return switch(kind){case PRODUCTS->"DANG_BAN".equals(row.path("trang_thai").asText());case SUPPLIERS->"HOP_TAC".equals(row.path("trang_thai").asText());case CATEGORIES->row.path("hien_thi").asBoolean(true);default->"ACTIVE".equals(row.path("trang_thai").asText());};}
    private void render() {
        String q=appliedQuery;
        List<JsonNode> visible=source.stream().filter(row->PromotionPanel.normalize(row.path("ten").asText()+" "+row.path("ho_ten").asText()+" "+row.path("email").asText()+" "+row.path("dien_thoai").asText()+" "+row.path("ma_so_thue").asText()+" "+row.path("sku").asText()+" "+AdminUi.name(brands,row.path("thuong_hieu_id").asLong(),"")).contains(q))
            .filter(row->appliedStatus==0||active(row)==(appliedStatus==1))
            .filter(row->kind!=Kind.PRODUCTS||appliedCategory==0||row.path("loai_san_pham_id").asLong()==appliedCategory).toList();
        int pages=Math.max(1,(visible.size()+6)/7);page=Math.min(page,pages);List<JComponent[]> cells=new ArrayList<>();
        for(JsonNode row:visible.subList((page-1)*7,Math.min(page*7,visible.size())))cells.add(cells(row));table.setRows(cells);pager.removeAll();
        if(pages>1){JButton previous=AdminUi.button("Trước",false),next=AdminUi.button("Sau",false);previous.setEnabled(page>1);next.setEnabled(page<pages);previous.addActionListener(e->{page--;render();});next.addActionListener(e->{page++;render();});pager.add(previous);pager.add(AdminUi.label(page+" / "+pages,11,false));pager.add(next);}
        resultCount.setText(visible.size()+" kết quả"+(visible.size()>7?" · 7 dòng mỗi trang":""));
        Container card=table.getParent();if(card!=null){card.setMaximumSize(new Dimension(Integer.MAX_VALUE,card.getPreferredSize().height));AdminUi.refresh((JComponent)card.getParent());}
    }
    private JComponent[] cells(JsonNode row) {
        JPanel actions=AdminUi.actions();
        if(kind==Kind.CUSTOMERS)actions.add(control("Xem lịch sử mua hàng","eye","HISTORY",row));
        else {
            if(api.session().admin())actions.add(control("Chỉnh sửa","edit","EDIT",row));
            if(kind!=Kind.CATEGORIES&&api.session().admin())actions.add(control("Đổi trạng thái","lock","TOGGLE",row));
            if((kind==Kind.CATEGORIES||kind==Kind.PRODUCTS||kind==Kind.ACCOUNTS)&&api.session().admin())actions.add(control("Xóa","delete","DELETE",row));
        }
        boolean enabled=active(row);
        return switch(kind){
            case PRODUCTS->{ JsonNode pack=retail(row);String stock=row.path("so_luong_co_ban").asText("0");JPanel inventory=AdminUi.column();inventory.add(AdminUi.label(stock+" đơn vị lẻ",13,true));if(row.path("so_luong_co_ban").asLong()<=row.path("nguong_canh_bao").asLong(10))inventory.add(AdminUi.badge("Sắp hết hàng",false));if(api.session().admin())inventory.add(AdminUi.action("Sửa số lượng",null,()->action.accept("STOCK",row)));actions.add(control("Hạn sử dụng & lịch sử tồn kho","eye","DETAIL",row));
                JPanel product=new JPanel(new BorderLayout(10,0));product.setOpaque(false);product.add(new ProductThumbnail(api,row),BorderLayout.WEST);product.add(AdminUi.lines(row.path("ten").asText(),AdminUi.name(brands,row.path("thuong_hieu_id").asLong(),"")+" · "+row.path("dung_tich").asText(),row.path("sku").asText()));
                yield new JComponent[]{product,AdminUi.label(AdminUi.name(categories,row.path("loai_san_pham_id").asLong(),"Loại đã lưu"),12,false),AdminUi.lines(pack==null?"Chưa có giá":AdminUi.money(pack.path("gia_ban")),pack==null?null:pack.path("ten_quy_cach").asText()),inventory,AdminUi.badge(enabled?"Đang kinh doanh":"Ngừng kinh doanh",enabled),actions}; }
            case CATEGORIES->new JComponent[]{AdminUi.lines(row.path("ten").asText()),AdminUi.note(row.path("mo_ta").asText("—")),AdminUi.label(Long.toString(products.stream().filter(p->p.path("loai_san_pham_id").asLong()==row.path("id").asLong()).count()),12,false),actions};
            case SUPPLIERS->new JComponent[]{AdminUi.lines(row.path("ten").asText(),switch(row.path("loai_nha_cung_cap").asText()){case "HO_KINH_DOANH"->"Hộ kinh doanh";case "CA_NHAN"->"Cá nhân";default->"Doanh nghiệp";},row.path("ma_so_thue").asText().isBlank()?"Chưa có mã số thuế":"MST: "+row.path("ma_so_thue").asText()),AdminUi.lines(row.path("nguoi_lien_he").asText("—"),row.path("dien_thoai").asText(),row.path("email").asText()),AdminUi.note(row.path("dia_chi").asText("—")),AdminUi.badge(enabled?"Đang hợp tác":"Ngừng hợp tác",enabled),actions};
            case CUSTOMERS->new JComponent[]{AdminUi.lines(row.path("ho_ten").asText()),AdminUi.note(row.path("email").asText()),AdminUi.note(row.path("dien_thoai").asText("—")),AdminUi.note(row.has("order_count")?row.path("order_count").asText():"Xem lịch sử"),AdminUi.badge(enabled?"Hoạt động":"Đã khóa",enabled),actions};
            case ACCOUNTS->{List<String> roles=new ArrayList<>();row.path("roles").forEach(role->roles.add(switch(role.asText()){case "QUAN_TRI_VIEN"->"Quản trị viên";case "NHAN_VIEN"->"Nhân viên";default->"Khách hàng";}));yield new JComponent[]{AdminUi.lines(row.path("ho_ten").asText()),AdminUi.note(row.path("email").asText()),AdminUi.note(row.path("dien_thoai").asText("—")),AdminUi.note(String.join(", ",roles)),AdminUi.badge(enabled?"Hoạt động":"Đã khóa",enabled),actions};}
            case EMPLOYEES->new JComponent[]{AdminUi.lines(row.path("ho_ten").asText(),row.path("ma_nhan_vien").asText()),AdminUi.note(row.path("dien_thoai").asText()),AdminUi.note(row.path("chuc_vu").asText()),AdminUi.note(AdminUi.date(row.path("ngay_vao_lam").asText())),AdminUi.badge(enabled?"Đang làm":row.path("trang_thai").asText().equals("ON_LEAVE")?"Tạm nghỉ":"Đã nghỉ việc",enabled),actions};
        };
    }
    private JButton control(String text,String icon,String actionName,JsonNode row) { return AdminUi.iconButton(text,icon,()->action.accept(actionName,row)); }
    static JsonNode retail(JsonNode product) { JsonNode best=null;for(JsonNode pack:product.path("packages"))if(best==null||pack.path("he_so_quy_doi").asLong()>0&&pack.path("he_so_quy_doi").asLong()<best.path("he_so_quy_doi").asLong())best=pack;return best; }
}
