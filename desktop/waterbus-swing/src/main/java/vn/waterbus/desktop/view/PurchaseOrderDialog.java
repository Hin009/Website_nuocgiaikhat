package vn.waterbus.desktop.view;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import vn.waterbus.desktop.service.ApiClient;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import static vn.waterbus.desktop.view.PurchasePanel.*;

final class PurchaseOrderDialog extends JDialog {
    private record Choice(long id, String name, JsonNode row) { public String toString() { return name; } }
    private final ApiClient api;
    private final Consumer<Exception> error;
    private final JComboBox<Choice> suppliers = new JComboBox<>(), products = new JComboBox<>();
    private final JComboBox<String> packaging = new JComboBox<>(new String[]{"Chọn quy cách", "Thùng", "Lốc", "Lẻ"});
    private final JTextField expected = new JTextField(), quantity = new JTextField(), cost = new JTextField(), factor = new JTextField();
    private final JPanel factorField;
    private final JLabel hint = DialogUi.note("Đang tải nhà cung cấp và sản phẩm...");
    private final JButton submit = button("Tạo đơn nhập hàng", true);
    private List<JsonNode> allProducts = List.of();
    private long supplierRequest;
    private final JButton cancel = button("Hủy", false);

    PurchaseOrderDialog(JFrame owner, ApiClient api, Runnable success, Consumer<Exception> error) {
        super(owner, "Tạo đơn nhập hàng từ nhà cung cấp", true); this.api = api; this.error = error;
        JPanel content = new JPanel(new BorderLayout()); content.setBackground(Color.WHITE);
        content.add(DialogUi.header(getTitle(), "Điền thông tin bên dưới để tiếp tục."), BorderLayout.NORTH);
        JPanel body = AdminUi.body(); body.setBackground(Color.WHITE); body.setOpaque(true); body.setBorder(new EmptyBorder(0, 20, 14, 20));
        suppliers.addItem(new Choice(0, "Chọn nhà cung cấp", null)); products.addItem(new Choice(0, "Chọn sản phẩm", null));
        addFull(body, field("Nhà cung cấp", suppliers)); addFull(body, field("Ngày giao dự kiến", dateInput(expected)));
        addFull(body, DialogUi.note("Chọn ngày nhà cung cấp dự kiến giao hàng, từ hôm nay trở đi. Ngày nhập thực tế được ghi nhận riêng khi nhận hàng.")); body.add(Box.createVerticalStrut(14));
        addFull(body, field("Sản phẩm", products)); addFull(body, field("Quy cách", packaging));
        factorField = field("Số đơn vị lẻ trong một quy cách", factor); addFull(body, factorField); factorField.setVisible(false);
        addFull(body, field("Số lượng quy cách đặt nhập", quantity)); addFull(body, field("Giá nhập mỗi quy cách (đ)", cost));
        addFull(body, DialogUi.note("Giá của nguyên một quy cách, không phải giá của một đơn vị lẻ. Sau khi tạo có thể nhận hàng ngay; chưa cộng tồn hoặc công nợ."));
        products.setEnabled(false); packaging.setEnabled(false); submit.setEnabled(false);
        suppliers.addActionListener(e -> loadAssigned());
        products.addActionListener(e -> { packaging.setSelectedIndex(0); packaging.setEnabled(selected(products) != null); });
        packaging.addActionListener(e -> { boolean packed = packaging.getSelectedIndex() == 1 || packaging.getSelectedIndex() == 2; factorField.setVisible(packed); factor.setText(packaging.getSelectedIndex() == 1 ? "24" : "6"); body.revalidate(); });
        submit.addActionListener(e -> save(success));
        content.add(AdminUi.scroll(body));
        JPanel footer = new JPanel(new BorderLayout(0,8)); footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1,0,0,0,AdminUi.LINE),new EmptyBorder(10,20,12,20)));
        cancel.addActionListener(e -> dispose()); DialogUi.collapseWhenBlank(hint); footer.add(hint, BorderLayout.NORTH);
        JPanel actions=AdminUi.actions(cancel, submit); ((FlowLayout)actions.getLayout()).setAlignment(FlowLayout.RIGHT); footer.add(actions); content.add(footer, BorderLayout.SOUTH);
        setContentPane(content); DialogUi.fit(this, 580, 620); setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().setDefaultButton(submit);
        getRootPane().registerKeyboardAction(e -> cancel.doClick(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        new SwingWorker<List<List<JsonNode>>, Void>() {
            protected List<List<JsonNode>> doInBackground() { return List.of(api.allPages("/management/supplier-editor"), api.allPages("/staff/products")); }
            protected void done() { try { var data = get(); allProducts = data.get(1); for (JsonNode s : data.get(0)) if ("HOP_TAC".equals(s.path("trang_thai").asText())) suppliers.addItem(new Choice(s.path("id").asLong(), s.path("ten").asText(), s)); hint.setText("Chọn nhà cung cấp để xem sản phẩm đã được gán."); } catch (Exception ex) { hint.setText("Không tải được dữ liệu. Đóng và mở lại để thử lại."); error.accept(ex); } }
        }.execute();
    }

    private void loadAssigned() {
        long request = ++supplierRequest; Choice supplier = selected(suppliers); products.removeAllItems(); products.addItem(new Choice(0, "Chọn sản phẩm", null)); products.setEnabled(false); submit.setEnabled(false);
        if (supplier == null) return;
        hint.setText("Đang tải sản phẩm của nhà cung cấp...");
        new SwingWorker<JsonNode, Void>() {
            protected JsonNode doInBackground() { return api.get("/management/supplier-editor/" + supplier.id() + "/products"); }
            protected void done() { if (request != supplierRequest || !isDisplayable()) return; try { Set<Long> ids = new HashSet<>(); get().forEach(id -> ids.add(id.asLong())); for (JsonNode p : allProducts) if (ids.contains(p.path("id").asLong())) products.addItem(new Choice(p.path("id").asLong(), p.path("ten").asText(), p)); products.setEnabled(true); submit.setEnabled(true); hint.setText(products.getItemCount() > 1 ? " " : "NCC chưa được gán sản phẩm. Cập nhật tại mục Nhà cung cấp trước khi lập đơn."); } catch (Exception ex) { hint.setText("Không tải được sản phẩm. Chọn lại nhà cung cấp để thử lại."); error.accept(ex); } }
        }.execute();
    }

    private void save(Runnable success) {
        try {
            Choice supplier = selected(suppliers), product = selected(products);
            if (supplier == null || product == null || packaging.getSelectedIndex() == 0) throw new IllegalArgumentException("Chọn nhà cung cấp, sản phẩm và quy cách.");
            LocalDate date = parseDate(expected.getText()); if (date == null || date.isBefore(LocalDate.now())) throw new IllegalArgumentException("Ngày giao dự kiến phải từ hôm nay trở đi (dd/MM/yyyy).");
            int count = Integer.parseInt(quantity.getText().trim()); if (count < 1 || count > 1000000) throw new IllegalArgumentException("Số lượng phải từ 1 đến 1.000.000 quy cách.");
            BigDecimal price = new BigDecimal(cost.getText().trim()); if (price.signum() < 0 || price.scale() > 2 || price.precision() - price.scale() > 16) throw new IllegalArgumentException("Giá nhập phải từ 0, tối đa 16 chữ số nguyên và 2 chữ số thập phân.");
            ObjectNode body = ApiClient.JSON.createObjectNode().put("supplierId", supplier.id()).put("expectedDate", date.toString()); ObjectNode line = body.putArray("items").addObject().put("quantity", count).put("unitCost", price);
            if (packaging.getSelectedIndex() == 3) {
                JsonNode retail = null; for (JsonNode pack : product.row().path("packages")) if (pack.path("he_so_quy_doi").asInt() == 1) { retail = pack; break; }
                if (retail == null) throw new IllegalArgumentException("Sản phẩm chưa có quy cách lẻ."); line.put("packageId", retail.path("id").asLong());
            } else { int units = Integer.parseInt(factor.getText().trim()); if (units < 2 || units > 1000000) throw new IllegalArgumentException("Số đơn vị trong quy cách phải từ 2 đến 1.000.000."); line.put("productId", product.id()).put("packaging", packaging.getSelectedIndex() == 1 ? "THUNG" : "LOC").put("unitsPerPackage", units); }
            submit.setEnabled(false); cancel.setEnabled(false); setDefaultCloseOperation(DO_NOTHING_ON_CLOSE); suppliers.setEnabled(false); products.setEnabled(false);
            new SwingWorker<Void, Void>() {
                protected Void doInBackground() { api.post("/purchases", body); return null; }
                protected void done() { try { get(); dispose(); success.run(); } catch (Exception ex) { error.accept(ex); submit.setEnabled(true); cancel.setEnabled(true); setDefaultCloseOperation(DISPOSE_ON_CLOSE); suppliers.setEnabled(true); products.setEnabled(true); } }
            }.execute();
        } catch (NumberFormatException ex) { JOptionPane.showMessageDialog(this, "Nhập số lượng nguyên và giá nhập hợp lệ (ví dụ: 120000 hoặc 120000.50)."); }
        catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Kiểm tra thông tin", JOptionPane.WARNING_MESSAGE); }
    }

    private static Choice selected(JComboBox<Choice> combo) { Choice choice = (Choice) combo.getSelectedItem(); return choice == null || choice.id() == 0 ? null : choice; }
    private static JPanel field(String name, JComponent input) { JPanel field = stack(); field.add(label(name, 12, false)); field.add(Box.createVerticalStrut(6)); if (input instanceof JComboBox<?> combo) PromotionPanel.styleCombo(combo); else if (!(input instanceof JPanel)) style(input); addFull(field, input); field.add(Box.createVerticalStrut(14)); return field; }
}
