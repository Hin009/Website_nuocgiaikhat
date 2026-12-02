package vn.waterbus.desktop.view;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import vn.waterbus.desktop.service.ApiClient;
import vn.waterbus.desktop.service.ReceiptPayloadFactory;
import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

final class ReceiptAcceptanceDialog {
    private record Line(JsonNode source,JTextField delivered,JTextField rejected,JTextField reason,JTextField cost,JTextField manufactured,JTextField expires) {}
    static void open(Window owner,ApiClient api,String orderId,Runnable success) {
        AdminDialog d=new AdminDialog(owner,"Nhận hàng từ nhà cung cấp","Kiểm tra từng sản phẩm trước khi lập phiếu nhập kho.");d.save.setText("Lập phiếu nhận hàng");d.save.setEnabled(false);d.addSection(AdminUi.note("Đang tải chi tiết đơn nhập…"));
        AdminUi.load(()->List.of(api.get("/purchases/"+Long.parseLong(orderId)),api.session().has("REPORT_STOCK")?api.allPages("/staff/products"):List.<JsonNode>of()),result->{JsonNode order=(JsonNode)result.get(0);@SuppressWarnings("unchecked") List<JsonNode> products=(List<JsonNode>)result.get(1);d.body.removeAll();d.addSection(AdminUi.note("Hàng lỗi được trả ngay nhà cung cấp, không cộng tồn và không tính công nợ. Đủ số lượng giao đã xử lý (nhập + trả) thì kết thúc đơn, không chờ giao bù."));List<Line> inputs=new ArrayList<>();
            for(JsonNode line:order.path("items")){long remaining=line.path("so_luong_con_lai").asLong(line.path("so_luong_dat").asLong());if(remaining<=0)continue;JTextField delivered=field(Long.toString(remaining)),rejected=field("0"),reason=field(""),cost=field(line.path("gia_nhap_du_kien").asText("0")),manufactured=field(""),expires=field("");
                JPanel section=AdminUi.card();section.setLayout(new BorderLayout(0,14));section.setBorder(javax.swing.BorderFactory.createEmptyBorder(18,18,18,18));section.add(AdminUi.lines(packageName(products,line.path("quy_cach_id").asLong()),"Còn chờ xử lý: "+remaining+" quy cách · 1 quy cách = "+line.path("he_so_quy_doi").asText("1")+" đơn vị lẻ"),BorderLayout.NORTH);
                JPanel fields=AdminUi.form("Số lượng giao đợt này",delivered,"Hàng lỗi trả ngay nhà cung cấp",rejected,"Ngày sản xuất",PurchasePanel.dateInput(manufactured),"Ngày hết hạn",PurchasePanel.dateInput(expires),"Giá thực tế mỗi quy cách (đ)",cost,"Lý do trả hàng lỗi",reason);section.add(fields);d.addSection(section);inputs.add(new Line(line,delivered,rejected,reason,cost,manufactured,expires));}
            d.save.setEnabled(!inputs.isEmpty());d.save.addActionListener(e->{try{ObjectNode body=ApiClient.JSON.createObjectNode();var lines=body.putArray("items");for(Line input:inputs){int delivered=Integer.parseInt(input.delivered.getText().trim()),rejected=Integer.parseInt(input.rejected.getText().trim());long remaining=input.source.path("so_luong_con_lai").asLong(input.source.path("so_luong_dat").asLong());if(delivered<0||delivered>remaining||rejected<0||rejected>delivered)throw new IllegalArgumentException("Số giao không vượt số chờ xử lý; hàng lỗi không vượt số giao.");if(delivered==0)continue;lines.add(ReceiptPayloadFactory.line(input.source.path("id").asLong(),delivered,rejected,input.reason.getText(),new BigDecimal(input.cost.getText().trim()),PurchasePanel.parseDate(input.manufactured.getText()),PurchasePanel.parseDate(input.expires.getText())));}if(lines.isEmpty())throw new IllegalArgumentException("Nhập số lượng giao lớn hơn 0 cho ít nhất một sản phẩm.");if(JOptionPane.showConfirmDialog(d,"Lập phiếu nhận cho các sản phẩm đã kiểm? Phiếu sẽ chờ xác nhận nhập kho.","Kiểm tra phiếu nhận",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;d.submit(()->api.post("/purchases/"+orderId+"/receipts",body),success);}catch(Exception ex){d.feedback.setText("<html>"+AdminUi.escape(ex instanceof NumberFormatException?"Nhập số lượng và giá nhập hợp lệ.":ex.getMessage())+"</html>");}});AdminUi.refresh(d.body);
        },ex->d.feedback.setText(AdminDialog.cause(ex).getMessage()));d.setVisible(true);
    }
    static void dates(Window owner,ApiClient api,JsonNode receipt,Runnable success) {
        AdminDialog d=new AdminDialog(owner,"Ngày sản xuất và hạn sử dụng","Phiếu nhập #"+receipt.path("id").asText());List<JsonNode> lines=new ArrayList<>();List<JTextField[]> dates=new ArrayList<>();
        for(JsonNode line:receipt.path("items")){JTextField manufactured=field(line.path("ngay_san_xuat").asText("")),expires=field(line.path("ngay_het_han").asText(""));d.addSection(AdminUi.lines(line.path("ten_san_pham").asText(),line.path("ten_quy_cach").asText()));d.addSection(AdminUi.form("Ngày sản xuất",PurchasePanel.dateInput(manufactured),"Ngày hết hạn",PurchasePanel.dateInput(expires)));lines.add(line);dates.add(new JTextField[]{manufactured,expires});}
        d.save.addActionListener(e->{try{List<ObjectNode> payloads=new ArrayList<>();for(JTextField[] fields:dates){LocalDate manufactured=PurchasePanel.parseDate(fields[0].getText()),expires=PurchasePanel.parseDate(fields[1].getText());if(manufactured==null||expires==null||manufactured.isAfter(LocalDate.now())||expires.isBefore(manufactured))throw new IllegalArgumentException("Điền đủ NSX/HSD hợp lệ; NSX không sau hôm nay và HSD không trước NSX.");payloads.add(ApiClient.JSON.createObjectNode().put("manufacturedOn",manufactured.toString()).put("expiresOn",expires.toString()));}d.submit(()->{for(int i=0;i<lines.size();i++)api.patch("/receipts/"+receipt.path("id").asLong()+"/lines/"+lines.get(i).path("id").asLong()+"/dates",payloads.get(i));return null;},success);}catch(Exception ex){d.feedback.setText(ex.getMessage());}});d.setVisible(true);
    }
    private static JTextField field(String text){JTextField field=new JTextField(text);AdminUi.input(field);return field;}
    private static String packageName(List<JsonNode> products,long id){for(JsonNode product:products)for(JsonNode pack:product.path("packages"))if(pack.path("id").asLong()==id)return product.path("ten").asText()+" — "+pack.path("ten_quy_cach").asText();return "Quy cách #"+id;}
}
