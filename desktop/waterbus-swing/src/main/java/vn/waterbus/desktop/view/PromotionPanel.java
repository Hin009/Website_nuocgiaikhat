package vn.waterbus.desktop.view;

import com.fasterxml.jackson.databind.JsonNode;
import vn.waterbus.desktop.service.ApiClient;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.time.*;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Dedicated web-style promotion management; rows contain their own actions. */
final class PromotionPanel extends JPanel {
    static final Color GREEN = new Color(32, 76, 59), TEXT = new Color(91, 113, 80), MUTED = new Color(151, 163, 139), LINE = new Color(226, 232, 219);
    static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String[] COLUMNS = {"Mã khuyến mãi", "Mức giảm", "Thời gian", "Phạm vi / Lượt dùng", "Trạng thái", "Thao tác"};
    private static final int[] WIDTHS = {150, 140, 150, 165, 115, 190};
    private final ApiClient api;
    private final Consumer<Exception> error;
    private final JTextField search = searchField("Tìm mã hoặc tên chương trình…");
    private final JComboBox<String> status = new JComboBox<>(new String[]{"Tất cả trạng thái", "Cho phép áp dụng", "Ngừng áp dụng"});
    private final JPanel rows = PurchasePanel.stack(), pagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
    private List<JsonNode> source = List.of();
    private int page = 1;
    private String appliedQuery = "";
    private int appliedStatus;
    private boolean loaded;
    private final Timer clock;

    PromotionPanel(ApiClient api, Consumer<Exception> error) {
        super(new BorderLayout()); this.api = api; this.error = error; setOpaque(false);
        JPanel body = new PageBody(); body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS)); body.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout(20, 0)); heading.setOpaque(false);
        JPanel title = PurchasePanel.stack(); title.add(PurchasePanel.label("Quản lý mã khuyến mãi", 26, true)); title.add(Box.createVerticalStrut(10));
        title.add(PurchasePanel.label("Thiết lập điều kiện, thời gian và phạm vi cho mã giảm giá của khách hàng.", 12, false)); heading.add(title);
        JButton add = PurchasePanel.button("Thêm mã khuyến mãi", true); add.setIcon(new LineIcon("plus")); add.setIconTextGap(9); add.addActionListener(e -> openDialog(null));
        JPanel action = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 5)); action.setOpaque(false); action.add(add); heading.add(action, BorderLayout.EAST);
        PurchasePanel.addFull(body, heading); body.add(Box.createVerticalStrut(30));
        JPanel card = surface(); card.setLayout(new BorderLayout());
        JPanel toolbar = new FilterBar(FlowLayout.LEFT, 12, 6); toolbar.setOpaque(false); toolbar.setBorder(new EmptyBorder(14, 22, 14, 22));
        toolbar.add(searchBox(search, 350)); styleCombo(status); status.setPreferredSize(new Dimension(180, 38)); toolbar.add(status); toolbar.add(AdminUi.filterButton(() -> { appliedQuery = normalize(search.getText()); appliedStatus = status.getSelectedIndex(); page = 1; if (loaded) render(); else reload(); })); card.add(toolbar, BorderLayout.NORTH);
        JPanel table = new JPanel(new BorderLayout()); table.setOpaque(false);
        JComponent[] headers = new JComponent[COLUMNS.length]; for (int i = 0; i < headers.length; i++) headers[i] = text(COLUMNS[i], 11, true, MUTED);
        JPanel tableHead = grid(headers, true); table.add(tableHead, BorderLayout.NORTH); table.add(rows);
        JScrollPane horizontal = new JScrollPane(table, JScrollPane.VERTICAL_SCROLLBAR_NEVER, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED); horizontal.setBorder(BorderFactory.createEmptyBorder()); horizontal.setOpaque(false); horizontal.getViewport().setBackground(Color.WHITE); horizontal.getHorizontalScrollBar().setUnitIncrement(25);
        horizontal.setMinimumSize(new Dimension(0, 0)); card.add(horizontal); pagination.setOpaque(false); card.add(pagination, BorderLayout.SOUTH);
        card.setAlignmentX(LEFT_ALIGNMENT); body.add(card); body.add(Box.createVerticalGlue());
        JScrollPane scroll = new JScrollPane(body, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER); scroll.setBorder(BorderFactory.createEmptyBorder()); scroll.setOpaque(false); scroll.getViewport().setOpaque(false); scroll.getVerticalScrollBar().setUnitIncrement(20); AdminUi.styleScroll(scroll); add(scroll);
        clock = new Timer(60000, e -> render());
        reload();
    }

    @Override public void addNotify() { super.addNotify(); clock.start(); }
    @Override public void removeNotify() { clock.stop(); super.removeNotify(); }

    void reload() {
        if (!loaded) message("Đang tải mã khuyến mãi…", null);
        new SwingWorker<List<JsonNode>, Void>() {
            protected List<JsonNode> doInBackground() { return api.allPages("/management/promotion-editor"); }
            protected void done() { try { source = get(); loaded = true; render(); } catch (Exception ex) { message("Không tải được mã khuyến mãi.", PromotionPanel.this::reload); error.accept(ex); } }
        }.execute();
    }

    private void openDialog(JsonNode row) { Window owner = SwingUtilities.getWindowAncestor(this); new PromotionDialog(owner, api, row, () -> { page = 1; reload(); }, error).setVisible(true); }

    private void render() {
        if (!loaded) return;
        String q = appliedQuery;
        List<JsonNode> filtered = source.stream().filter(r -> normalize(r.path("ma_code").asText() + " " + r.path("ten").asText()).contains(q))
            .filter(r -> appliedStatus == 0 || ("ACTIVE".equals(r.path("trang_thai").asText()) == (appliedStatus == 1))).toList();
        rows.removeAll(); pagination.removeAll(); int pages = Math.max(1, (filtered.size() + 6) / 7); page = Math.min(page, pages);
        for (JsonNode row : filtered.subList((page - 1) * 7, Math.min(page * 7, filtered.size()))) {
            String amount = "PERCENT".equals(row.path("loai_giam").asText()) ? row.path("gia_tri_giam").decimalValue().stripTrailingZeros().toPlainString() + "%" : money(row.path("gia_tri_giam"));
            JPanel discount = lines(amount, false, "Đơn từ " + money(row.path("don_toi_thieu")), row.hasNonNull("giam_toi_da") ? "Tối đa " + money(row.path("giam_toi_da")) : null);
            String scope = switch (row.path("pham_vi_ap_dung").asText()) { case "CATEGORY" -> "Loại sản phẩm"; case "BRAND" -> "Thương hiệu được chọn"; default -> "Phạm vi cũ"; };
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0)); actions.setOpaque(false);
            JButton edit = PurchasePanel.button("", false); edit.setIcon(new LineIcon("edit")); edit.setPreferredSize(new Dimension(30, 32)); edit.setBorder(new EmptyBorder(5, 5, 5, 5)); edit.setToolTipText("Sửa " + row.path("ma_code").asText()); edit.getAccessibleContext().setAccessibleName(edit.getToolTipText()); edit.addActionListener(e -> openDialog(row));
            JButton toggle = PurchasePanel.button("ACTIVE".equals(row.path("trang_thai").asText()) ? "Ngừng áp dụng" : "Cho phép áp dụng", false); toggle.addActionListener(e -> toggle(row, toggle)); actions.add(edit); actions.add(toggle);
            JPanel record = grid(new JComponent[]{lines(row.path("ma_code").asText("Không có mã"), true, row.path("ten").asText()), discount,
                lines(date(row.path("bat_dau").asText()), false, "đến " + date(row.path("ket_thuc").asText())),
                lines(scope, false, row.path("luot_da_dung").asText("0") + " / " + (row.hasNonNull("gioi_han_su_dung") ? row.path("gioi_han_su_dung").asText() : "không giới hạn") + " lượt"),
                text(promotionState(row, Instant.now()), 12, false, TEXT), actions}, false);
            record.setAlignmentX(LEFT_ALIGNMENT); rows.add(record);
        }
        if (filtered.isEmpty()) { JLabel empty = text("Chưa có mã khuyến mãi phù hợp", 15, true, TEXT); empty.setBorder(new EmptyBorder(35, 24, 35, 24)); rows.add(empty); }
        if (pages > 1) {
            JButton previous = PurchasePanel.button("Trước", false), next = PurchasePanel.button("Sau", false); previous.setEnabled(page > 1); next.setEnabled(page < pages);
            previous.addActionListener(e -> { page--; render(); }); next.addActionListener(e -> { page++; render(); }); pagination.add(previous); pagination.add(text(page + " / " + pages, 12, false, TEXT)); pagination.add(next);
        }
        pagination.setVisible(pages > 1); resizeCard();
    }

    private void toggle(JsonNode row, JButton button) {
        boolean active = "ACTIVE".equals(row.path("trang_thai").asText()); String verb = active ? "Ngừng áp dụng" : "Cho phép áp dụng";
        if (JOptionPane.showConfirmDialog(this, verb + " mã “" + row.path("ma_code").asText() + "”?", "Cập nhật mã khuyến mãi", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) != JOptionPane.YES_OPTION) return;
        button.setEnabled(false);
        new SwingWorker<Void, Void>() {
            protected Void doInBackground() { api.patch("/management/promotion-editor/" + row.path("id").asLong() + "/status", ApiClient.JSON.createObjectNode().put("status", active ? "INACTIVE" : "ACTIVE")); return null; }
            protected void done() { try { get(); reload(); } catch (Exception ex) { button.setEnabled(true); error.accept(ex); } }
        }.execute();
    }

    private void message(String value, Runnable retry) {
        rows.removeAll(); pagination.removeAll(); JPanel box = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 25)); box.setOpaque(false); box.add(text(value, 13, false, TEXT)); if (retry != null) { JButton button = PurchasePanel.button("Thử lại", false); button.addActionListener(e -> retry.run()); box.add(button); } rows.add(box); resizeCard();
    }
    private void resizeCard() {
        // Keep the card only as tall as its contents, as on the website.
        Container table = rows.getParent(); if (table != null && table.getParent() instanceof JViewport viewport && viewport.getParent() instanceof JScrollPane scroll) {
            int height = 0, width = 0;
            for (Component child : rows.getComponents()) { Dimension size = child.getPreferredSize(); height += size.height; width = Math.max(width, size.width); }
            rows.setPreferredSize(new Dimension(width, height)); rows.invalidate();
            Component header = ((BorderLayout) table.getLayout()).getLayoutComponent(BorderLayout.NORTH);
            Dimension headerSize = header.getPreferredSize();
            table.setPreferredSize(new Dimension(Math.max(width, headerSize.width), height + headerSize.height));
            scroll.setPreferredSize(new Dimension(0, height + headerSize.height + 18));
            Container card = scroll.getParent(); card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
            card.invalidate();
            Container body = card.getParent();
            if (body != null) {
                body.invalidate();
                if (body.getLayout() instanceof BoxLayout layout) layout.invalidateLayout(body);
            }
        }
        revalidate(); repaint();
    }

    static String promotionState(JsonNode row, Instant now) {
        if (!"ACTIVE".equals(row.path("trang_thai").asText())) return "Ngừng áp dụng";
        Instant start = instant(row.path("bat_dau").asText()), end = instant(row.path("ket_thuc").asText());
        if (start != null && start.isAfter(now)) return "Chưa bắt đầu";
        if (end != null && end.isBefore(now)) return "Đã hết hạn";
        if (row.hasNonNull("gioi_han_su_dung") && row.path("luot_da_dung").asLong() >= row.path("gioi_han_su_dung").asLong()) return "Hết lượt dùng";
        return "Đang áp dụng";
    }
    static Instant instant(String raw) { if (raw.isBlank()) return null; try { return OffsetDateTime.parse(raw).toInstant(); } catch (java.time.format.DateTimeParseException ex) { return LocalDateTime.parse(raw).atZone(ZONE).toInstant(); } }
    private static String date(String raw) { Instant value = instant(raw); if (value == null) return "—"; LocalDate d = value.atZone(ZONE).toLocalDate(); return d.getDayOfMonth() + " thg " + d.getMonthValue() + ", " + d.getYear(); }
    static String money(JsonNode value) { NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")); format.setMaximumFractionDigits(2); return format.format(value.isNumber() ? value.decimalValue() : BigDecimal.ZERO) + " đ"; }
    static String normalize(String value) { return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT).trim(); }
    static <T> void styleCombo(JComboBox<T> combo) {
        PurchasePanel.style(combo);
        combo.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            public void paintCurrentValueBackground(Graphics graphics,Rectangle bounds,boolean focus){graphics.setColor(Color.WHITE);graphics.fillRect(bounds.x,bounds.y,bounds.width,bounds.height);}
            public void paintCurrentValue(Graphics graphics,Rectangle bounds,boolean focus){JLabel label=new JLabel(combo.getSelectedItem()==null?"":combo.getSelectedItem().toString());label.setFont(combo.getFont());label.setForeground(GREEN);label.setBackground(Color.WHITE);label.setOpaque(true);label.setBorder(new EmptyBorder(0,5,0,4));currentValuePane.paintComponent(graphics,label,comboBox,bounds.x,bounds.y,bounds.width,bounds.height,true);}
            protected JButton createArrowButton() {
                JButton arrow = new JButton() { protected void paintComponent(Graphics g) { Graphics2D canvas = (Graphics2D) g.create(); canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); canvas.setColor(GREEN); canvas.setStroke(new BasicStroke(1.5f)); int x = getWidth() / 2, y = getHeight() / 2; canvas.drawLine(x - 4, y - 2, x, y + 2); canvas.drawLine(x, y + 2, x + 4, y - 2); canvas.dispose(); } };
                arrow.setPreferredSize(new Dimension(22, 24)); arrow.setBorder(BorderFactory.createEmptyBorder()); arrow.setOpaque(false); arrow.setContentAreaFilled(false); arrow.setFocusable(false); return arrow;
            }
        });
        combo.setRenderer(new DefaultListCellRenderer() { public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) { JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus); label.setFont(combo.getFont()); label.setBorder(new EmptyBorder(index < 0 ? 0 : 8, 5, index < 0 ? 0 : 8, 5)); label.setForeground(GREEN); label.setBackground(selected ? new Color(237, 243, 230) : Color.WHITE); return label; } });
    }
    static JLabel text(String value, int size, boolean bold, Color color) { JLabel label = PurchasePanel.label(value, size, bold); label.setForeground(color); label.setToolTipText(value); return label; }
    static JPanel lines(String main, boolean bold, String... notes) { JPanel panel = PurchasePanel.stack(); panel.add(text(main, 12, bold, TEXT)); for (String note : notes) if (note != null) { panel.add(Box.createVerticalStrut(7)); panel.add(text(note, 10, false, MUTED)); } return panel; }
    private static JPanel grid(JComponent[] cells, boolean header) {
        JPanel panel = new JPanel(new GridBagLayout()); panel.setBackground(header ? new Color(249, 250, 246) : Color.WHITE);
        panel.setBorder(BorderFactory.createMatteBorder(header ? 1 : 0, 0, 1, 0, LINE));
        for (int i = 0; i < cells.length; i++) { GridBagConstraints c = new GridBagConstraints(); c.gridx = i; c.weightx = WIDTHS[i]; c.fill = GridBagConstraints.HORIZONTAL; c.anchor = GridBagConstraints.WEST; c.insets = new Insets(header ? 15 : 22, i == 0 ? 22 : 10, header ? 15 : 22, i == cells.length - 1 ? 22 : 6); cells[i].setMinimumSize(new Dimension(WIDTHS[i] - c.insets.left - c.insets.right, cells[i].getPreferredSize().height)); cells[i].setPreferredSize(new Dimension(WIDTHS[i] - c.insets.left - c.insets.right, cells[i].getPreferredSize().height)); panel.add(cells[i], c); }
        return panel;
    }
    static JPanel surface() { JPanel panel = new JPanel() { protected void paintComponent(Graphics g) { Graphics2D canvas = (Graphics2D) g.create(); canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); canvas.setColor(Color.WHITE); canvas.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18); canvas.dispose(); } protected void paintBorder(Graphics g) { Graphics2D canvas = (Graphics2D) g.create(); canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); canvas.setColor(LINE); canvas.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18); canvas.dispose(); } }; panel.setOpaque(false); panel.setBorder(new EmptyBorder(1, 1, 1, 1)); return panel; }
    static JTextField searchField(String placeholder) { JTextField field = new JTextField() { protected void paintComponent(Graphics g) { super.paintComponent(g); if (getText().isEmpty()) { Graphics2D canvas = (Graphics2D) g.create(); canvas.setColor(MUTED); canvas.setFont(getFont()); canvas.drawString(placeholder, getInsets().left + 2, (getHeight() - getFontMetrics(getFont()).getHeight()) / 2 + getFontMetrics(getFont()).getAscent()); canvas.dispose(); } } }; field.setFont(new Font("Segoe UI", Font.PLAIN, 12)); field.setForeground(TEXT); field.setOpaque(false); field.setBorder(new EmptyBorder(6, 0, 6, 6)); field.getAccessibleContext().setAccessibleName(placeholder); return field; }
    static JPanel searchBox(JTextField field, int width) { JPanel box = surface(); box.setLayout(new BorderLayout(10, 0)); box.setBorder(new EmptyBorder(0, 12, 0, 8)); JLabel icon = new JLabel(new LineIcon("search")); icon.setForeground(MUTED); box.add(icon, BorderLayout.WEST); box.add(field); box.setPreferredSize(new Dimension(width, 38)); return box; }
    static final class LineIcon implements Icon {
        private final String kind; LineIcon(String kind) { this.kind = kind; } public int getIconWidth() { return 17; } public int getIconHeight() { return 17; }
        public void paintIcon(Component c, Graphics g, int x, int y) { Graphics2D canvas = (Graphics2D) g.create(); canvas.translate(x, y); canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); canvas.setColor(c.getForeground()); canvas.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (kind) { case "plus" -> { canvas.drawLine(8, 2, 8, 14); canvas.drawLine(2, 8, 14, 8); } case "search" -> { canvas.drawOval(2, 2, 10, 10); canvas.drawLine(11, 11, 15, 15); } case "edit" -> { canvas.drawPolygon(new int[]{3, 11, 15, 7, 2}, new int[]{11, 3, 7, 15, 16}, 5); canvas.drawLine(10, 4, 14, 8); } } canvas.dispose(); }
    }
    static class PageBody extends JPanel implements Scrollable {
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); } public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 20; } public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return Math.max(20, r.height - 20); } public boolean getScrollableTracksViewportWidth() { return true; } public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
