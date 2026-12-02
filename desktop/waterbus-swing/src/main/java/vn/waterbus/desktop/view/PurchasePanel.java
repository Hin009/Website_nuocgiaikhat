package vn.waterbus.desktop.view;

import com.fasterxml.jackson.databind.JsonNode;
import vn.waterbus.desktop.service.ApiClient;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.ArrayList;
import java.util.function.Consumer;

/** Purchasing workspace, with the same sections and date rules as the web admin. */
final class PurchasePanel extends JPanel {
    static final Color INK = new Color(38, 62, 51), MUTED = new Color(123, 132, 126);
    private final ApiClient api;
    private final Consumer<Exception> error;
    private final Consumer<String> receive;
    private final JPanel results = stack();
    private final JLabel message = label("Đang tải dữ liệu...", 13, false);
    private final JComboBox<String> dateField = new JComboBox<>(new String[]{"Ngày giao dự kiến", "Ngày tạo đơn"});
    private final JTextField from = new JTextField(10), to = new JTextField(10);
    private List<JsonNode> orders = List.of(), receipts = List.of(), suppliers = List.of(), products = List.of();
    private LocalDate appliedFrom, appliedTo;
    private int appliedDateField;
    private record Data(List<JsonNode> orders, List<JsonNode> receipts, List<JsonNode> suppliers, List<JsonNode> products) {}

    PurchasePanel(ApiClient api, Runnable create, Consumer<String> receive, Consumer<Exception> error) {
        super(new BorderLayout()); this.api = api; this.receive = receive; this.error = error; setOpaque(false);
        JPanel body = AdminUi.body(), heading = new JPanel(new BorderLayout(15, 0)); heading.setOpaque(false);
        JPanel titles = stack(); titles.add(label(api.session().admin() ? "Tạo đơn nhập hàng" : "Nhập hàng", 28, true));
        titles.add(Box.createVerticalStrut(10)); titles.add(label("Theo dõi đơn nhập hàng, lịch giao dự kiến và từng lần nhập hàng.", 13, false));
        heading.add(titles, BorderLayout.CENTER);
        if (api.session().admin() && api.session().has("IMPORT_CREATE")) { JButton button = button("Tạo đơn nhập hàng", true); button.addActionListener(e -> create.run()); JPanel action = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0)); action.setOpaque(false); action.add(button); heading.add(action, BorderLayout.EAST); }
        addFull(body, heading); body.add(Box.createVerticalStrut(30));
        JPanel filters = new FilterBar(FlowLayout.LEFT, 10, 6); filters.setOpaque(false);
        PromotionPanel.styleCombo(dateField);
        filters.add(label("Lọc đơn nhập hàng theo", 12, false)); style(dateField); filters.add(dateField);
        filters.add(label("Từ ngày", 12, false)); filters.add(dateInput(from)); filters.add(label("Đến ngày", 12, false)); filters.add(dateInput(to));
        JButton clear = button("Xóa bộ lọc", false); clear.addActionListener(e -> { from.setText(""); to.setText(""); dateField.setSelectedIndex(0); }); filters.add(clear);
        JButton reload = button("Tải lại", false); reload.addActionListener(e -> reload()); filters.add(reload);
        filters.add(AdminUi.filterButton(this::applyFilters)); addFull(body, filters);
        body.add(Box.createVerticalStrut(15));
        addFull(body, note("Đơn đặt hàng lọc theo ngày đã chọn. Các lần nhập hàng lọc theo ngày nhập. Để trống hai mốc để xem tất cả. Phiếu chờ xác nhận luôn hiển thị để hoàn tất nhập kho."));
        body.add(Box.createVerticalStrut(12)); body.add(message); body.add(Box.createVerticalStrut(15)); body.add(results);
        JScrollPane scroll = new JScrollPane(body); scroll.setBorder(BorderFactory.createEmptyBorder()); scroll.setOpaque(false); scroll.getViewport().setOpaque(false); scroll.getVerticalScrollBar().setUnitIncrement(20); AdminUi.styleScroll(scroll); add(scroll);
        reload();
    }

    void reload() {
        message.setText("Đang tải dữ liệu...");
        new SwingWorker<Data, Void>() {
            protected Data doInBackground() {
                List<JsonNode> detailed = new ArrayList<>();
                for (JsonNode row : api.allPages("/purchases")) detailed.add(api.get("/purchases/" + row.path("id").asLong()));
                return new Data(detailed, api.allPages("/receipts"), api.session().admin() && api.session().has("SUPPLIER_MANAGE") ? api.allPages("/management/supplier-editor") : List.of(), api.session().has("REPORT_STOCK") ? api.allPages("/staff/products") : List.of());
            }
            protected void done() { try { Data data = get(); orders = data.orders(); receipts = data.receipts(); suppliers = data.suppliers(); products = data.products(); render(); } catch (Exception ex) { message.setText("Không tải được dữ liệu. Bấm Tải lại để thử lại."); error.accept(ex); } }
        }.execute();
    }

    private void applyFilters() {
        LocalDate start, end;
        try { start = parseDate(from.getText()); end = parseDate(to.getText()); if (start != null && end != null && start.isAfter(end)) throw new IllegalArgumentException(); }
        catch (Exception ex) { message.setText("Nhập ngày theo dd/MM/yyyy; Từ ngày phải nhỏ hơn hoặc bằng Đến ngày."); return; }
        appliedFrom=start; appliedTo=end; appliedDateField=dateField.getSelectedIndex(); render();
    }

    private void render() {
        LocalDate start=appliedFrom, end=appliedTo;
        message.setText(" "); results.removeAll();
        List<JsonNode> pending = orders.stream().filter(o -> !"DA_NHAN_DU".equals(o.path("trang_thai").asText()))
            .filter(o -> receipts.stream().noneMatch(r -> "DRAFT".equals(r.path("trang_thai").asText()) && r.path("don_ncc_id").asLong() == o.path("id").asLong()))
            .filter(o -> inRange(o.path(appliedDateField == 0 ? "ngay_giao_du_kien" : "ngay_dat").asText(), start, end)).toList();
        if (pending.isEmpty()) {
            JPanel empty = stack(); empty.setBorder(new EmptyBorder(45, 15, 50, 15));
            JLabel icon = new JLabel(new AdminIcon("package")); icon.setForeground(AdminUi.MUTED); icon.setAlignmentX(CENTER_ALIGNMENT); empty.add(icon); empty.add(Box.createVerticalStrut(14));
            JLabel title = label(start != null || end != null ? "Không có đơn nhập hàng trong khoảng ngày đã chọn" : "Không đơn nhập hàng chờ nhận", 21, true); title.setAlignmentX(CENTER_ALIGNMENT); empty.add(title);
            empty.add(Box.createVerticalStrut(14)); JLabel description = note("Đơn đã lập phiếu nhận hoặc đã nhận đủ được theo dõi ở bảng nhập hàng bên dưới.<br>Đơn nhận một phần sẽ hiện lại sau khi xác nhận phiếu."); description.setAlignmentX(CENTER_ALIGNMENT); empty.add(description); addFull(results, empty);
        } else for (JsonNode order : pending) addFull(results, orderCard(order));
        results.add(Box.createVerticalStrut(25)); results.add(label("Các lần nhập hàng", 28, true)); results.add(Box.createVerticalStrut(12));
        List<JsonNode> shown = receipts.stream().filter(r -> "DRAFT".equals(r.path("trang_thai").asText()) || inRange(r.path("ngay_nhap").asText(), start, end)).toList();
        AdminTable table = new AdminTable(new String[]{"Lần nhập", "Nhà cung cấp", "Chi tiết", "Trạng thái", "Thao tác"},160,180,350,145,235);
        List<JComponent[]> receiptRows = new ArrayList<>();
        for (JsonNode r : shown) {
            JPanel detail = stack(), actions = stack(); boolean missingDates = false;
            for (JsonNode line : r.path("items")) {
                missingDates |= !line.hasNonNull("ngay_san_xuat") || !line.hasNonNull("ngay_het_han") || line.path("ngay_san_xuat").asText().isBlank() || line.path("ngay_het_han").asText().isBlank();
                detail.add(AdminUi.lines(line.path("ten_san_pham").asText() + " — " + line.path("ten_quy_cach").asText(),line.path("so_luong_thuc_nhan").asText()+" × "+AdminUi.money(line.path("gia_nhap_thuc_te")),"NSX: "+AdminUi.date(line.path("ngay_san_xuat").asText())+" · HSD: "+AdminUi.date(line.path("ngay_het_han").asText()),line.path("so_luong_loai").asInt()>0?"Trả lỗi NCC: "+line.path("so_luong_loai").asText()+" · "+line.path("ly_do_loai").asText():null)); detail.add(Box.createVerticalStrut(8));
            }
            if ("DRAFT".equals(r.path("trang_thai").asText()) && api.session().has("IMPORT_RECEIVE")) {
                JButton dates = button("Ghi ngày sản xuất / HSD",false); dates.addActionListener(e -> ReceiptAcceptanceDialog.dates(SwingUtilities.getWindowAncestor(this),api,r,this::reload)); actions.add(dates); actions.add(Box.createVerticalStrut(8));
                JButton confirm = button("Xác nhận nhập",true); confirm.setEnabled(!missingDates); confirm.setToolTipText(missingDates?"Ghi đủ NSX/HSD cho từng sản phẩm trước khi xác nhận":"Xác nhận hàng đạt nhập kho và trả hàng lỗi"); confirm.addActionListener(e -> {
                    if(JOptionPane.showConfirmDialog(this,"Xác nhận phiếu #"+r.path("id").asText()+"? Hàng đạt cập nhật tồn kho; hàng lỗi trả nhà cung cấp.","Xác nhận nhập",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
                    confirm.setEnabled(false); AdminUi.load(() -> api.post("/receipts/"+r.path("id").asLong()+"/confirm",ApiClient.JSON.createObjectNode()),value -> reload(),ex -> {confirm.setEnabled(true);error.accept(ex);});
                }); actions.add(confirm);
            }
            receiptRows.add(new JComponent[]{AdminUi.lines("#"+r.path("id").asText(),displayDate(r.path("ngay_nhap").asText())),AdminUi.note(r.path("nha_cung_cap").asText()),detail,AdminUi.badge(status(r.path("trang_thai").asText()),"CONFIRMED".equals(r.path("trang_thai").asText())),actions});
        }
        table.setRows(receiptRows); addFull(results,table);
        results.revalidate(); results.repaint();
    }

    private JPanel orderCard(JsonNode order) {
        JPanel card = new JPanel(new BorderLayout(15, 10)); card.setBackground(Color.WHITE); card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(223, 229, 220)), new EmptyBorder(18, 20, 18, 20)));
        String supplier = suppliers.stream().filter(s -> s.path("id").asLong() == order.path("nha_cung_cap_id").asLong()).map(s -> s.path("ten").asText()).findFirst().orElse("NCC #" + order.path("nha_cung_cap_id").asText());
        JPanel info = stack(); info.add(label(order.path("ma_don_nhap").asText() + " · " + supplier, 15, true)); info.add(Box.createVerticalStrut(8)); info.add(label("Ngày giao dự kiến: " + displayDate(order.path("ngay_giao_du_kien").asText()) + " · " + status(order.path("trang_thai").asText()), 13, false));
        boolean canReceive = false;
        for (JsonNode line : order.path("items")) {
            String name = "Quy cách #" + line.path("quy_cach_id").asText();
            for (JsonNode product : products) for (JsonNode pack : product.path("packages")) if (pack.path("id").asLong() == line.path("quy_cach_id").asLong()) name = product.path("ten").asText() + " — " + pack.path("ten_quy_cach").asText();
            long remaining = line.path("so_luong_con_lai").asLong(); canReceive |= remaining > 0;
            info.add(Box.createVerticalStrut(8)); info.add(label(name + " × " + line.path("so_luong_dat").asText() + " · Chờ nhận: " + remaining, 13, false));
        }
        card.add(info); String state = order.path("trang_thai").asText();
        if (canReceive && List.of("DA_DUYET", "DANG_GIAO", "DA_NHAN_MOT_PHAN").contains(state) && api.session().has("IMPORT_RECEIVE")) { JButton button = button("Nhận hàng", true); button.addActionListener(e -> receive.accept(order.path("id").asText())); JPanel action = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0)); action.setOpaque(false); action.add(button); card.add(action, BorderLayout.EAST); }
        return card;
    }

    static String status(String value) { return switch (value) { case "CHO_DUYET" -> "Chờ duyệt"; case "DA_DUYET" -> "Chờ nhận hàng"; case "DANG_GIAO" -> "Đang giao"; case "DA_NHAN_MOT_PHAN" -> "Đã nhận một phần"; case "DA_NHAN_DU" -> "Đã nhận đủ"; case "DRAFT" -> "Chờ xác nhận"; case "CONFIRMED" -> "Đã nhập kho"; case "TU_CHOI" -> "Từ chối"; case "DA_HUY", "CANCELLED" -> "Đã hủy"; default -> value; }; }
    static LocalDate parseDate(String raw) { if (raw.isBlank()) return null; return raw.contains("/") ? LocalDate.parse(raw.trim(), DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)) : LocalDate.parse(raw.trim()); }
    static boolean inRange(String raw, LocalDate start, LocalDate end) { if (start == null && end == null) return true; if (raw.length() < 10) return false; LocalDate date = LocalDate.parse(raw.substring(0, 10)); return (start == null || !date.isBefore(start)) && (end == null || !date.isAfter(end)); }
    private static String displayDate(String raw) { return raw.length() < 10 ? "Chưa hẹn" : LocalDate.parse(raw.substring(0, 10)).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); }
    static JPanel stack() { JPanel panel = new JPanel(); panel.setOpaque(false); panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS)); panel.setAlignmentX(LEFT_ALIGNMENT); return panel; }
    static void addFull(JPanel parent, JComponent child) { child.setAlignmentX(LEFT_ALIGNMENT); child.setMaximumSize(new Dimension(Integer.MAX_VALUE, child.getPreferredSize().height)); parent.add(child); }
    static JLabel label(String text, int size, boolean bold) { JLabel label = new JLabel(text); label.setForeground(bold ? INK : MUTED); label.setFont(label.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size)); label.setAlignmentX(LEFT_ALIGNMENT); return label; }
    static JLabel note(String text) { return label("<html><body style='width:600px;line-height:1.8'>" + text + "</body></html>", 13, false); }
    static void style(JComponent field) { field.setFont(new Font("Segoe UI",Font.PLAIN,12)); field.setForeground(INK); field.setBackground(Color.WHITE); field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(218, 226, 215)), new EmptyBorder(8, 10, 8, 10))); }
    static JButton button(String text, boolean primary) {
        JButton b = new JButton(text) {
            @Override public Dimension getPreferredSize() {
                Dimension size = super.getPreferredSize();
                if (!isPreferredSizeSet()) size.height = primary ? 36 : 34;
                return size;
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D canvas = (Graphics2D) g.create();
                canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean hover = getModel().isRollover(), pressed = getModel().isPressed();
                Color fill = !isEnabled() ? new Color(228, 234, 226) : primary
                    ? (pressed ? new Color(23, 60, 46) : hover ? new Color(44, 94, 73) : new Color(32, 76, 59))
                    : (pressed ? new Color(227, 234, 222) : hover ? new Color(241, 245, 237) : Color.WHITE);
                canvas.setColor(fill); canvas.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                if (!primary) { canvas.setColor(new Color(213, 222, 207)); canvas.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10); }
                if (isFocusOwner()) { canvas.setColor(new Color(133, 161, 115)); canvas.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 8, 8); }
                canvas.dispose(); super.paintComponent(g);
            }
        };
        b.setFont(b.getFont().deriveFont(primary ? Font.BOLD : Font.PLAIN, 12f));
        b.setForeground(primary ? Color.WHITE : INK); b.setBackground(primary ? new Color(32, 76, 59) : Color.WHITE);
        b.setOpaque(false); b.setContentAreaFilled(false); b.setBorderPainted(false); b.setFocusPainted(false); b.setRolloverEnabled(true);
        b.setBorder(new EmptyBorder(8, primary ? 16 : 12, 8, primary ? 16 : 12));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
    static JPanel dateInput(JTextField field) {
        style(field); field.setToolTipText("dd/MM/yyyy; để trống để xem tất cả"); JPanel input = new JPanel(new BorderLayout()); input.setOpaque(false); input.add(field);
        JButton choose = button("", false);
        choose.setIcon(new Icon() {
            public int getIconWidth() { return 16; }
            public int getIconHeight() { return 16; }
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D canvas = (Graphics2D) g.create(); canvas.translate(x, y);
                canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                canvas.setColor(INK); canvas.setStroke(new BasicStroke(1.3f));
                canvas.drawRoundRect(2, 3, 12, 11, 3, 3); canvas.drawLine(2, 7, 14, 7);
                canvas.drawLine(5, 1, 5, 5); canvas.drawLine(11, 1, 11, 5);
                canvas.fillRect(5, 9, 2, 2); canvas.fillRect(9, 9, 2, 2); canvas.dispose();
            }
        });
        choose.setPreferredSize(new Dimension(34, 34)); choose.setToolTipText("Chọn ngày"); choose.getAccessibleContext().setAccessibleName("Chọn ngày"); choose.addActionListener(e -> {
            LocalDate initial; try { initial = parseDate(field.getText()); } catch (Exception ex) { initial = null; } if (initial == null) initial = LocalDate.now();
            JSpinner picker = new JSpinner(new SpinnerDateModel(java.sql.Date.valueOf(initial), null, null, java.util.Calendar.DAY_OF_MONTH)); picker.setEditor(new JSpinner.DateEditor(picker, "dd/MM/yyyy"));
            if (JOptionPane.showConfirmDialog(field, picker, "Chọn ngày", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) field.setText(new java.text.SimpleDateFormat("dd/MM/yyyy").format(picker.getValue()));
        }); input.add(choose, BorderLayout.EAST); return input;
    }
}
