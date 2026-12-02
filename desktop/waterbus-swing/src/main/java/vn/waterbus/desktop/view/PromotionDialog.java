package vn.waterbus.desktop.view;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import vn.waterbus.desktop.service.ApiClient;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Promotion form mirrors the web editor, including named scope selection. */
final class PromotionDialog extends JDialog {
    private final ApiClient api;
    private final JsonNode original;
    private final Consumer<Exception> error;
    private final JTextField code, name, value, maximum, minimum, total, customer;
    private final JTextArea description;
    private final JComboBox<String> discount = new JComboBox<>(new String[]{"Phần trăm (%)", "Số tiền (đ)"});
    private final JComboBox<String> scope = new JComboBox<>(new String[]{"Loại sản phẩm", "Thương hiệu được chọn"});
    private final JComboBox<String> status = new JComboBox<>(new String[]{"Cho phép áp dụng", "Ngừng áp dụng"});
    private final JSpinner starts, ends;
    private final JTextField targetSearch = PromotionPanel.searchField("Tìm đối tượng áp dụng…");
    private final JPanel targets = new JPanel(new GridLayout(0, 2, 10, 8));
    private final JLabel count = PromotionPanel.text("Đã chọn 0", 11, false, PromotionPanel.MUTED), feedback = PromotionPanel.text(" ", 12, false, new Color(153, 65, 53)), amountLabel = PurchasePanel.label("Mức giảm (%)", 12, false);
    private final JButton save = PurchasePanel.button("Lưu mã khuyến mãi", true), retry = PurchasePanel.button("Thử tải lại đối tượng", false);
    private List<JsonNode> categories = List.of(), brands = List.of();
    private final Set<Long> selected = new LinkedHashSet<>();
    private boolean optionsLoaded;
    private final JButton cancel = PurchasePanel.button("Hủy", false);
    private String appliedTargetQuery = "";

    PromotionDialog(Window owner, ApiClient api, JsonNode row, Runnable success, Consumer<Exception> error) {
        super(owner, row == null ? "Thêm mã khuyến mãi" : "Chỉnh sửa mã khuyến mãi", ModalityType.APPLICATION_MODAL);
        this.api = api; this.original = row; this.error = error;
        code = input(row, "ma_code", ""); name = input(row, "ten", ""); value = input(row, "gia_tri_giam", "10"); maximum = input(row, "giam_toi_da", ""); minimum = input(row, "don_toi_thieu", "0"); total = input(row, "gioi_han_su_dung", ""); customer = input(row, "gioi_han_moi_khach", "");
        description = new JTextArea(row == null ? "" : row.path("mo_ta").asText(""), 3, 20); description.setLineWrap(true); description.setWrapStyleWord(true); PurchasePanel.style(description);
        discount.setSelectedIndex(row != null && "FIXED".equals(row.path("loai_giam").asText()) ? 1 : 0);
        scope.setSelectedIndex(row != null && "BRAND".equals(row.path("pham_vi_ap_dung").asText()) ? 1 : 0);
        status.setSelectedIndex(row != null && !"ACTIVE".equals(row.path("trang_thai").asText()) ? 1 : 0);
        if (row != null && List.of("CATEGORY", "BRAND").contains(row.path("pham_vi_ap_dung").asText())) row.path("scope_ids").forEach(id -> selected.add(id.asLong()));
        starts = dateTime(row, "bat_dau", Instant.now()); ends = dateTime(row, "ket_thuc", Instant.now().plus(Duration.ofDays(7)));
        JPanel content = new JPanel(new BorderLayout()); content.setBackground(Color.WHITE);
        content.add(DialogUi.header(getTitle(), ""), BorderLayout.NORTH);
        PromotionPanel.PageBody body = new PromotionPanel.PageBody(); body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS)); body.setBackground(Color.WHITE); body.setBorder(new EmptyBorder(0, 20, 12, 20));
        JPanel fields = new JPanel(new GridLayout(0, 2, 14, 12)); fields.setOpaque(false);
        fields.add(field("Mã khuyến mãi", code)); fields.add(field("Tên chương trình", name)); fields.add(field("Loại giảm giá", discount)); fields.add(field(amountLabel, value));
        fields.add(field("Giảm tối đa (đ, trống nếu không giới hạn)", maximum)); fields.add(field("Giá trị đơn tối thiểu (đ)", minimum));
        fields.add(field("Bắt đầu", starts)); fields.add(field("Kết thúc", ends)); fields.add(field("Tổng lượt dùng tối đa", total)); fields.add(field("Lượt tối đa mỗi khách", customer));
        PurchasePanel.addFull(body, fields); body.add(Box.createVerticalStrut(14));
        PurchasePanel.addFull(body, PromotionPanel.text("Để trống giới hạn lượt dùng nếu không giới hạn. Nhập 0 để không cho sử dụng mã.", 11, false, PromotionPanel.MUTED)); body.add(Box.createVerticalStrut(20));
        PurchasePanel.addFull(body, field("Phạm vi áp dụng", scope)); body.add(Box.createVerticalStrut(16));
        if (row != null && !List.of("CATEGORY", "BRAND").contains(row.path("pham_vi_ap_dung").asText())) { PurchasePanel.addFull(body, DialogUi.note("Mã này dùng phạm vi cũ. Chọn loại sản phẩm hoặc thương hiệu trước khi lưu chỉnh sửa.")); body.add(Box.createVerticalStrut(12)); }
        JPanel targetBox = PromotionPanel.surface(); targetBox.setLayout(new BorderLayout(0, 12)); targetBox.setBorder(new EmptyBorder(15, 16, 15, 16));
        JPanel targetHead = PurchasePanel.stack(); targetHead.add(PromotionPanel.text("Chọn đối tượng áp dụng", 13, true, PromotionPanel.TEXT)); targetHead.add(Box.createVerticalStrut(12));
        JPanel searchRow = new FilterBar(FlowLayout.LEFT, 12, 6); searchRow.setOpaque(false); searchRow.add(PromotionPanel.searchBox(targetSearch, 330)); searchRow.add(AdminUi.filterButton(() -> { appliedTargetQuery=PromotionPanel.normalize(targetSearch.getText()); renderTargets(); })); searchRow.add(count); PurchasePanel.addFull(targetHead, searchRow);
        JPanel targetActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); targetActions.setOpaque(false); targetActions.setBorder(new EmptyBorder(12, 0, 0, 0));
        JButton selectAll = PurchasePanel.button("Chọn tất cả kết quả", false), clear = PurchasePanel.button("Bỏ chọn tất cả", false);
        selectAll.addActionListener(e -> { visibleOptions().forEach(option -> selected.add(option.path("id").asLong())); renderTargets(); }); clear.addActionListener(e -> { selected.clear(); renderTargets(); }); targetActions.add(selectAll); targetActions.add(clear); PurchasePanel.addFull(targetHead, targetActions);
        targetBox.add(targetHead, BorderLayout.NORTH); targets.setOpaque(false); targets.setBorder(new EmptyBorder(4, 0, 4, 0)); JScrollPane targetScroll = new JScrollPane(targets); targetScroll.setPreferredSize(new Dimension(0, 150)); targetScroll.setBorder(BorderFactory.createEmptyBorder()); targetScroll.getViewport().setBackground(Color.WHITE); targetScroll.getVerticalScrollBar().setUnitIncrement(20); AdminUi.styleScroll(targetScroll); targetBox.add(targetScroll);
        retry.addActionListener(e -> loadOptions()); retry.setVisible(false); targetBox.add(retry, BorderLayout.SOUTH); PurchasePanel.addFull(body, targetBox); body.add(Box.createVerticalStrut(18));
        PurchasePanel.addFull(body, field("Trạng thái mã", status)); body.add(Box.createVerticalStrut(16)); PurchasePanel.addFull(body, field("Mô tả", new JScrollPane(description)));
        if (row != null) { body.add(Box.createVerticalStrut(12)); PurchasePanel.addFull(body, DialogUi.note("Đổi điều kiện có thể ảnh hưởng các đơn sử dụng mã chưa được cửa hàng xác nhận.")); }
        JScrollPane scroll = new JScrollPane(body, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER); scroll.setBorder(BorderFactory.createEmptyBorder()); scroll.getVerticalScrollBar().setUnitIncrement(22); AdminUi.styleScroll(scroll); content.add(scroll);
        JPanel footer = new JPanel(new BorderLayout(12, 10)); footer.setBackground(Color.WHITE); footer.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, PromotionPanel.LINE), new EmptyBorder(10, 20, 12, 20))); DialogUi.collapseWhenBlank(feedback); footer.add(feedback);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0)); actions.setOpaque(false); cancel.addActionListener(e -> dispose()); actions.add(cancel); actions.add(save); footer.add(actions, BorderLayout.SOUTH); content.add(footer, BorderLayout.SOUTH);
        save.setEnabled(false); save.addActionListener(e -> save(success)); discount.addActionListener(e -> amountLabel.setText(discount.getSelectedIndex() == 0 ? "Mức giảm (%)" : "Mức giảm (đ)")); amountLabel.setText(discount.getSelectedIndex() == 0 ? "Mức giảm (%)" : "Mức giảm (đ)");
        scope.addActionListener(e -> { selected.clear(); targetSearch.setText(""); appliedTargetQuery=""; renderTargets(); });
        setContentPane(content); setDefaultCloseOperation(DISPOSE_ON_CLOSE); DialogUi.fit(this, 700, 620); getRootPane().registerKeyboardAction(e -> { if(cancel.isEnabled())dispose(); }, KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW); loadOptions();
    }

    private void loadOptions() {
        optionsLoaded = false; save.setEnabled(false); retry.setVisible(false); targets.removeAll(); targets.add(PromotionPanel.text("Đang tải đối tượng áp dụng…", 12, false, PromotionPanel.MUTED));
        new SwingWorker<List<List<JsonNode>>, Void>() {
            protected List<List<JsonNode>> doInBackground() { return List.of(api.allPages("/management/categories"), api.allPages("/management/brands")); }
            protected void done() { try { var result = get(); categories = result.get(0); brands = result.get(1); optionsLoaded = true; save.setEnabled(true); renderTargets(); feedback.setText(" "); } catch (Exception ex) { targets.removeAll(); targets.add(PromotionPanel.text("Không tải được đối tượng áp dụng.", 12, false, PromotionPanel.TEXT)); retry.setVisible(true); error.accept(ex); } targets.revalidate(); targets.repaint(); }
        }.execute();
    }

    private List<JsonNode> visibleOptions() { return (scope.getSelectedIndex() == 0 ? categories : brands).stream().filter(option -> PromotionPanel.normalize(option.path("ten").asText()).contains(appliedTargetQuery)).toList(); }
    private void renderTargets() {
        if (!optionsLoaded) return; targets.removeAll(); count.setText("Đã chọn " + selected.size());
        for (JsonNode option : visibleOptions()) {
            long id = option.path("id").asLong(); JCheckBox box = new JCheckBox(option.path("ten").asText(), selected.contains(id)); box.setFont(new Font("Segoe UI", Font.PLAIN, 12)); box.setForeground(PromotionPanel.TEXT); box.setOpaque(true); box.setBackground(box.isSelected() ? new Color(240, 245, 234) : Color.WHITE); box.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(PromotionPanel.LINE), new EmptyBorder(10, 10, 10, 10))); box.setBorderPainted(true);
            box.addActionListener(e -> { if (box.isSelected()) selected.add(id); else selected.remove(id); box.setBackground(box.isSelected() ? new Color(240, 245, 234) : Color.WHITE); count.setText("Đã chọn " + selected.size()); }); targets.add(box);
        }
        if (targets.getComponentCount() == 0) targets.add(PromotionPanel.text("Không có kết quả phù hợp.", 12, false, PromotionPanel.MUTED)); targets.revalidate(); targets.repaint();
    }

    private void save(Runnable success) {
        try {
            starts.commitEdit(); ends.commitEdit();
            ObjectNode body = ApiClient.JSON.createObjectNode().put("code", code.getText().trim().toUpperCase(java.util.Locale.ROOT)).put("fullName", name.getText().trim()).put("description", description.getText().trim())
                .put("discountType", discount.getSelectedIndex() == 0 ? "PERCENT" : "FIXED").put("value", decimal(value)).put("minimumOrder", decimal(minimum))
                .put("startsAt", offset(starts)).put("endsAt", offset(ends)).put("scope", scope.getSelectedIndex() == 0 ? "CATEGORY" : "BRAND").put("status", status.getSelectedIndex() == 0 ? "ACTIVE" : "INACTIVE");
            if (maximum.getText().isBlank()) body.putNull("maxDiscount"); else body.put("maxDiscount", decimal(maximum)); optionalLimit(body, "totalLimit", total); optionalLimit(body, "customerLimit", customer);
            var ids = body.putArray("scopeIds"); selected.forEach(ids::add); validate(body);
            if (!optionsLoaded) throw new IllegalArgumentException("Chờ tải đối tượng áp dụng trước khi lưu.");
            save.setEnabled(false); cancel.setEnabled(false); setDefaultCloseOperation(DO_NOTHING_ON_CLOSE); feedback.setText("Đang lưu…");
            new SwingWorker<Void, Void>() {
                protected Void doInBackground() { if (original == null) api.post("/management/promotion-editor", body); else api.put("/management/promotion-editor/" + original.path("id").asLong(), body); return null; }
                protected void done() { try { get(); dispose(); success.run(); } catch (Exception ex) { feedback.setText("Chưa lưu được. Thông tin đã nhập vẫn được giữ lại."); save.setEnabled(true); cancel.setEnabled(true); setDefaultCloseOperation(DISPOSE_ON_CLOSE); error.accept(ex); } }
            }.execute();
        } catch (NumberFormatException ex) { feedback.setText("Nhập số hợp lệ; dùng dấu chấm cho phần thập phân, không nhập dấu phân cách hàng nghìn."); }
        catch (java.text.ParseException ex) { feedback.setText("Ngày giờ không hợp lệ. Nhập theo dd/MM/yyyy HH:mm:ss."); }
        catch (IllegalArgumentException ex) { feedback.setText(ex.getMessage()); }
    }

    static void validate(ObjectNode body) {
        String code = body.path("code").asText(), name = body.path("fullName").asText();
        if (!code.matches("[A-Za-z0-9_-]{1,60}")) throw new IllegalArgumentException("Mã gồm 1–60 ký tự: chữ, số, gạch ngang hoặc gạch dưới.");
        if (name.length() < 2 || name.length() > 150) throw new IllegalArgumentException("Tên chương trình cần từ 2 đến 150 ký tự.");
        if (body.path("description").asText().length() > 3000) throw new IllegalArgumentException("Mô tả tối đa 3.000 ký tự.");
        BigDecimal amount = body.path("value").decimalValue();
        if (amount.signum() <= 0) throw new IllegalArgumentException("Mức giảm phải lớn hơn 0.");
        if ("PERCENT".equals(body.path("discountType").asText()) && amount.compareTo(BigDecimal.valueOf(100)) > 0) throw new IllegalArgumentException("Mức giảm không vượt quá 100%.");
        for (String key : List.of("value", "minimumOrder", "maxDiscount")) if (body.hasNonNull(key)) { BigDecimal number = body.path(key).decimalValue(); if (number.signum() < 0 || number.stripTrailingZeros().scale() > 2 || number.compareTo(new BigDecimal("1000000000000")) > 0) throw new IllegalArgumentException("Giá trị tiền phải từ 0 đến 1.000.000.000.000 và tối đa 2 số thập phân."); }
        for (String key : List.of("totalLimit", "customerLimit")) if (body.hasNonNull(key) && body.path(key).asInt() < 0) throw new IllegalArgumentException("Giới hạn lượt dùng phải là số nguyên từ 0.");
        if (!OffsetDateTime.parse(body.path("endsAt").asText()).isAfter(OffsetDateTime.parse(body.path("startsAt").asText()))) throw new IllegalArgumentException("Kết thúc phải sau thời gian bắt đầu.");
        if (body.path("scopeIds").isEmpty()) throw new IllegalArgumentException("Chọn ít nhất một đối tượng áp dụng.");
        if (body.path("scopeIds").size() > 500) throw new IllegalArgumentException("Chọn tối đa 500 đối tượng áp dụng.");
    }

    private static JTextField input(JsonNode row, String key, String fallback) { JTextField field = new JTextField(row == null || !row.hasNonNull(key) ? fallback : row.path(key).asText()); PurchasePanel.style(field); return field; }
    private static JPanel field(String name, JComponent input) { return field(PurchasePanel.label(name, 12, false), input); }
    private static JPanel field(JLabel name, JComponent input) { JPanel panel = PurchasePanel.stack(); panel.add(name); panel.add(Box.createVerticalStrut(8)); if (input instanceof JComboBox<?> combo) { @SuppressWarnings("unchecked") JComboBox<String> choices = (JComboBox<String>) combo; PromotionPanel.styleCombo(choices); } PurchasePanel.addFull(panel, input); return panel; }
    private static BigDecimal decimal(JTextField field) { return new BigDecimal(field.getText().trim()); }
    private static void optionalLimit(ObjectNode body, String key, JTextField field) { if (field.getText().isBlank()) body.putNull(key); else body.put(key, Integer.parseInt(field.getText().trim())); }
    private static String offset(JSpinner spinner) { return ((java.util.Date) spinner.getValue()).toInstant().atZone(PromotionPanel.ZONE).toOffsetDateTime().toString(); }
    private static JSpinner dateTime(JsonNode row, String key, Instant fallback) {
        Instant initial = row == null ? fallback : PromotionPanel.instant(row.path(key).asText());
        JSpinner spinner = new JSpinner(new SpinnerDateModel(java.util.Date.from(initial == null ? fallback : initial), null, null, java.util.Calendar.MINUTE));
        JSpinner.DateEditor editor = new JSpinner.DateEditor(spinner, "dd/MM/yyyy HH:mm:ss"); editor.getFormat().setTimeZone(java.util.TimeZone.getTimeZone(PromotionPanel.ZONE)); editor.getFormat().setLenient(false); spinner.setEditor(editor); PurchasePanel.style(editor.getTextField()); spinner.setBorder(BorderFactory.createLineBorder(PromotionPanel.LINE)); return spinner;
    }
}
