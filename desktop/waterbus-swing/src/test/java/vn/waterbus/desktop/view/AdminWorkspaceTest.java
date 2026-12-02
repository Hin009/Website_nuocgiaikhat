package vn.waterbus.desktop.view;

import com.sun.net.httpserver.HttpServer;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import vn.waterbus.desktop.model.Session;
import vn.waterbus.desktop.service.ApiClient;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import static org.junit.jupiter.api.Assertions.*;

class AdminWorkspaceTest {
    @Test void managementLayoutsLoadPaginateFilterAndKeepActionsOnTheirRows() throws Exception {
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        JsonNode products=ApiClient.JSON.readTree("""
          [{"id":1,"ten":"Trà đào","sku":"TRA01","loai_san_pham_id":2,"thuong_hieu_id":3,"dung_tich":"Chai 350ml","trang_thai":"DANG_BAN","so_luong_co_ban":5,"packages":[{"id":11,"he_so_quy_doi":1,"ten_quy_cach":"Chai","gia_ban":15000}]},
          {"id":2,"ten":"Nước cam","sku":"CAM02","loai_san_pham_id":2,"thuong_hieu_id":3,"trang_thai":"DANG_BAN","so_luong_co_ban":50,"packages":[{"id":12,"he_so_quy_doi":1,"ten_quy_cach":"Chai","gia_ban":20000}]}]
          """);
        var list=ApiClient.JSON.createArrayNode();products.forEach(list::add);for(int i=3;i<=8;i++)list.addObject().put("id",i).put("ten","Sản phẩm "+i).put("loai_san_pham_id",2).put("trang_thai","DANG_BAN");
        Map<String,JsonNode> fixtures=new HashMap<>();fixtures.put("/staff/products",list);fixtures.put("/management/categories",ApiClient.JSON.readTree("[{\"id\":2,\"ten\":\"Đồ uống\",\"mo_ta\":\"Giải khát mỗi ngày\"}]"));fixtures.put("/management/brands",ApiClient.JSON.readTree("[{\"id\":3,\"ten\":\"WaterBus\"}]"));
        fixtures.put("/management/supplier-editor",ApiClient.JSON.readTree("[{\"id\":1,\"ten\":\"Công ty đồ uống WaterBus\",\"loai_nha_cung_cap\":\"DOANH_NGHIEP\",\"nguoi_lien_he\":\"Nguyễn An\",\"dien_thoai\":\"0901234567\",\"email\":\"contact@example.test\",\"dia_chi\":\"Thành phố Hồ Chí Minh\",\"trang_thai\":\"HOP_TAC\"}]"));
        JsonNode people=ApiClient.JSON.readTree("[{\"id\":1,\"ho_ten\":\"Nguyễn Minh An\",\"email\":\"an@example.test\",\"dien_thoai\":\"0901234567\",\"roles\":[\"NHAN_VIEN\"],\"trang_thai\":\"ACTIVE\",\"ma_nhan_vien\":\"NV001\",\"chuc_vu\":\"Quản lý cửa hàng\",\"ngay_vao_lam\":\"2026-01-01\"}]");
        fixtures.put("/staff/customers",people);fixtures.put("/management/accounts",people);fixtures.put("/management/employees",people);
        fixtures.put("/management/reports/product-profit",ApiClient.JSON.readTree("[{\"product_id\":1,\"product_name\":\"Trà đào\",\"sku\":\"TRA01\",\"imported_qty\":120,\"import_amount\":1200000,\"sold_qty\":20,\"net_sales\":300000,\"discount\":0,\"cost_of_goods\":240000,\"gross_profit\":60000,\"margin_percent\":20,\"current_stock\":100}]"));
        fixtures.put("/staff/orders",ApiClient.JSON.readTree("[{\"id\":1,\"ma_don\":\"WB-001\",\"ngay_dat\":\"2026-12-01T10:00:00+07:00\",\"ten_nguoi_nhan\":\"Minh An\",\"tong_tien\":230000,\"phi_van_chuyen\":30000,\"trang_thai\":\"HOAN_TAT\"}]"));
        fixtures.put("/purchases",ApiClient.JSON.createArrayNode());fixtures.put("/receipts",ApiClient.JSON.readTree("[{\"id\":1,\"nha_cung_cap\":\"WaterBus\",\"ngay_nhap\":\"2026-12-01\",\"trang_thai\":\"DRAFT\",\"items\":[{\"id\":1,\"ten_san_pham\":\"Trà đào\",\"ten_quy_cach\":\"Chai\",\"so_luong_thuc_nhan\":24,\"gia_nhap_thuc_te\":12000}]}]"));
        AtomicInteger profitRequests=new AtomicInteger();
        ((com.fasterxml.jackson.databind.node.ArrayNode)fixtures.get("/receipts")).addObject().put("id",2).put("nha_cung_cap","WaterBus").put("ngay_nhap","2026-12-01").put("trang_thai","CONFIRMED").putArray("items");
        server.createContext("/",exchange->{if(exchange.getRequestURI().getPath().contains("product-profit"))profitRequests.incrementAndGet();JsonNode data=fixtures.get(exchange.getRequestURI().getPath());if(data==null){exchange.sendResponseHeaders(404,-1);exchange.close();return;}JsonNode response=data;if(!exchange.getRequestURI().getPath().contains("product-profit")){var page=ApiClient.JSON.createObjectNode().put("total",data.size());page.set("items",data);response=page;}byte[] bytes=response.toString().getBytes(StandardCharsets.UTF_8);exchange.sendResponseHeaders(200,bytes.length);try(var out=exchange.getResponseBody()){out.write(bytes);}});server.start();
        try{ApiClient api=new ApiClient("http://127.0.0.1:"+server.getAddress().getPort());api.setSession(new Session("preview","admin@example.test",Set.of("QUAN_TRI_VIEN"),Set.of(),null));AtomicReference<Exception> error=new AtomicReference<>();AtomicReference<ManagementPage> current=new AtomicReference<>();AtomicReference<String> action=new AtomicReference<>();
            SwingUtilities.invokeAndWait(()->current.set(new ManagementPage(ManagementPage.Kind.PRODUCTS,api,(name,row)->action.set(name+":"+(row==null?0:row.path("id").asLong())),error::set)));await(()->label(current.get(),"Trà đào")!=null,error);SwingUtilities.invokeAndWait(()->{ManagementPage page=current.get();prepare(page);snapshot(page,"products");assertNull(label(page,"Sản phẩm 8"));button(page,"Sau").doClick();assertNotNull(label(page,"Sản phẩm 8"));JTextField search=components(page).stream().filter(c->c instanceof JTextField).map(c->(JTextField)c).findFirst().orElseThrow();search.setText("tra dao");assertNotNull(label(page,"Sản phẩm 8"));button(page,"Lọc").doClick();assertNotNull(label(page,"Trà đào"));button(page,"Sửa số lượng").doClick();assertEquals("STOCK:1",action.get());search.setText("");assertNull(label(page,"Nước cam"));button(page,"Lọc").doClick();});
            for(ManagementPage.Kind kind:List.of(ManagementPage.Kind.CATEGORIES,ManagementPage.Kind.SUPPLIERS,ManagementPage.Kind.CUSTOMERS,ManagementPage.Kind.ACCOUNTS,ManagementPage.Kind.EMPLOYEES)){SwingUtilities.invokeAndWait(()->current.set(new ManagementPage(kind,api,(name,row)->{},error::set)));String expected=kind==ManagementPage.Kind.CATEGORIES?"Đồ uống":kind==ManagementPage.Kind.SUPPLIERS?"Công ty đồ uống WaterBus":"Nguyễn Minh An";await(()->label(current.get(),expected)!=null,error);SwingUtilities.invokeAndWait(()->{prepare(current.get());snapshot(current.get(),kind.name().toLowerCase(Locale.ROOT));assertVisibleRows(current.get(),expected);
                ManagementPage page=current.get();JTextField query=field(page,0);query.setText("no matching record");assertNotNull(label(page,expected));button(page,"Lọc").doClick();assertNull(label(page,expected));query.setText("");assertNull(label(page,expected));button(page,"Lọc").doClick();assertNotNull(label(page,expected));
                var options=components(page).stream().filter(c->c instanceof JComboBox<?>).map(c->(JComboBox<?>)c).toList();
                if(!options.isEmpty()){options.get(0).setSelectedIndex(2);assertNotNull(label(page,expected));button(page,"Lọc").doClick();assertNull(label(page,expected));options.get(0).setSelectedIndex(0);button(page,"Lọc").doClick();}
                assertFalse(components(page).stream().anyMatch(c->c instanceof JButton b&&"Tải lại dữ liệu".equals(b.getToolTipText())));});}
            AtomicReference<ReportPanel> report=new AtomicReference<>();SwingUtilities.invokeAndWait(()->report.set(new ReportPanel(api,error::set)));await(()->components(report.get()).stream().anyMatch(c->c instanceof JTable t&&t.getRowCount()==1),error);SwingUtilities.invokeAndWait(()->{prepare(report.get());snapshot(report.get(),"reports");JTable table=components(report.get()).stream().filter(c->c instanceof JTable).map(c->(JTable)c).findFirst().orElseThrow();assertEquals(java.math.BigDecimal.class,table.getColumnClass(4));assertEquals(new java.math.BigDecimal("300000"),table.getValueAt(0,4));});
            int reportRequests=profitRequests.get();
            SwingUtilities.invokeAndWait(()->{ReportPanel panel=report.get();field(panel,0).setText("no matching product");combo(panel).setSelectedIndex(1);field(panel,1).setText("01/01/2000");assertEquals(1,reportTable(panel).getRowCount());});
            Thread.sleep(150);assertEquals(reportRequests,profitRequests.get(),"Editing report filters must not request data");
            SwingUtilities.invokeAndWait(()->button(report.get(),"Lọc").doClick());await(()->profitRequests.get()==reportRequests+1&&reportTable(report.get()).getRowCount()==0,error);
            SwingUtilities.invokeAndWait(()->{field(report.get(),0).setText("");assertEquals(0,reportTable(report.get()).getRowCount());button(report.get(),"Lọc").doClick();});await(()->reportTable(report.get()).getRowCount()==1,error);
            AtomicReference<DashboardPanel> dashboard=new AtomicReference<>();SwingUtilities.invokeAndWait(()->dashboard.set(new DashboardPanel(api,key->{},error::set)));await(()->components(dashboard.get()).stream().anyMatch(c->c instanceof JLabel l && l.getText().contains("200.000")),error);SwingUtilities.invokeAndWait(()->{prepare(dashboard.get());snapshot(dashboard.get(),"dashboard");});
            int dashboardRequests=profitRequests.get();
            SwingUtilities.invokeAndWait(()->{DashboardPanel panel=dashboard.get();combo(panel).setSelectedIndex(3);field(panel,0).setText("01/01/2000");field(panel,1).setText("31/12/2000");assertTrue(hasText(panel,"200.000"));});
            Thread.sleep(150);assertEquals(dashboardRequests,profitRequests.get(),"Editing dashboard dates must not request data");
            SwingUtilities.invokeAndWait(()->button(dashboard.get(),"Lọc").doClick());await(()->profitRequests.get()==dashboardRequests+1&&hasText(dashboard.get(),"Doanh thu sản phẩm")&&!hasText(dashboard.get(),"200.000"),error);
            AtomicReference<PurchasePanel> purchases=new AtomicReference<>();SwingUtilities.invokeAndWait(()->purchases.set(new PurchasePanel(api,()->{},id->{},error::set)));await(()->buttonOrNull(purchases.get(),"Xác nhận nhập")!=null,error);SwingUtilities.invokeAndWait(()->{prepare(purchases.get());snapshot(purchases.get(),"purchases");assertFalse(button(purchases.get(),"Xác nhận nhập").isEnabled(),"Missing product dates must block receipt confirmation");
                PurchasePanel panel=purchases.get();assertNotNull(label(panel,"#2"));field(panel,0).setText("01/01/2000");field(panel,1).setText("31/12/2000");assertNotNull(label(panel,"#2"));button(panel,"Lọc").doClick();assertNull(label(panel,"#2"));assertNotNull(label(panel,"#1"),"Pending receipts remain available outside the date filter");
                button(panel,"Xóa bộ lọc").doClick();assertNull(label(panel,"#2"));button(panel,"Lọc").doClick();assertNotNull(label(panel,"#2"));field(panel,0).setText("invalid date");assertNotNull(label(panel,"#2"));button(panel,"Lọc").doClick();assertNotNull(label(panel,"#2"),"Invalid drafts must preserve the last valid results");});
            SwingUtilities.invokeAndWait(()->{ProfilePanel profile=new ProfilePanel(api,people.get(0),()->{},error::set);prepare(profile);snapshot(profile,"profile");});assertNull(error.get());
        }finally{server.stop(0);}
    }
    private static JTextField field(Component root,int index){return components(root).stream().filter(c->c instanceof JTextField).map(c->(JTextField)c).toList().get(index);}
    private static JComboBox<?> combo(Component root){return components(root).stream().filter(c->c instanceof JComboBox<?>).map(c->(JComboBox<?>)c).findFirst().orElseThrow();}
    private static JTable reportTable(Component root){return components(root).stream().filter(c->c instanceof JTable).map(c->(JTable)c).findFirst().orElseThrow();}
    private static boolean hasText(Component root,String value){return components(root).stream().anyMatch(c->c instanceof JLabel l&&l.getText()!=null&&l.getText().contains(value));}
    private static void await(BooleanSupplier ready,AtomicReference<Exception> error)throws Exception{boolean[] value={false};for(int i=0;i<400;i++){SwingUtilities.invokeAndWait(()->value[0]=ready.getAsBoolean());if(value[0]||error.get()!=null)break;Thread.sleep(30);}assertNull(error.get());assertTrue(value[0],"Asynchronous page did not finish loading");}
    private static void prepare(JComponent page){page.setBorder(BorderFactory.createEmptyBorder(28,28,28,28));page.setBackground(AdminUi.PAGE);page.setOpaque(true);page.setSize(1180,800);layout(page);}
    private static void layout(Component root){if(root instanceof Container container){container.doLayout();for(Component child:container.getComponents())layout(child);}}
    private static void snapshot(JComponent page,String name){if(!Boolean.getBoolean("waterbus.preview"))return;try{Path path=Path.of("desktop/waterbus-swing/target/admin-preview");Files.createDirectories(path);BufferedImage image=new BufferedImage(page.getWidth(),page.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);page.printAll(g);g.dispose();ImageIO.write(image,"png",path.resolve(name+".png").toFile());int width=page.getWidth(),height=page.getHeight();page.setSize(720,height);layout(page);layout(page);BufferedImage narrow=new BufferedImage(page.getWidth(),page.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D ng=narrow.createGraphics();page.printAll(ng);ng.dispose();ImageIO.write(narrow,"png",path.resolve(name+"-narrow.png").toFile());page.setSize(width,height);layout(page);layout(page);}catch(Exception ex){throw new RuntimeException(ex);}}
    private static void assertVisibleRows(JComponent page,String text){JLabel label=label(page,text);assertNotNull(label);for(Container ancestor=label.getParent();ancestor!=null;ancestor=ancestor.getParent())if(ancestor instanceof JViewport viewport){Rectangle bounds=SwingUtilities.convertRectangle(label.getParent(),label.getBounds(),viewport);assertTrue(bounds.y>=0&&bounds.y+bounds.height<=viewport.getHeight(),"Row clipped: "+text);}}
    private static List<Component> components(Component root){List<Component> result=new ArrayList<>();result.add(root);if(root instanceof Container container)for(Component child:container.getComponents())result.addAll(components(child));return result;}
    private static JLabel label(Component root,String text){return components(root).stream().filter(c->c instanceof JLabel l&&text.equals(l.getText())).map(c->(JLabel)c).findFirst().orElse(null);}
    private static JButton buttonOrNull(Component root,String text){return components(root).stream().filter(c->c instanceof JButton b&&text.equals(b.getText())).map(c->(JButton)c).findFirst().orElse(null);}
    private static JButton button(Component root,String text){return Objects.requireNonNull(buttonOrNull(root,text),text);}
}
