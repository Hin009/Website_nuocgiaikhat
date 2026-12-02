package vn.waterbus.desktop.view;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import vn.waterbus.desktop.model.Session;
import vn.waterbus.desktop.service.ApiClient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Main MVC-backed workspace; individual actions are authorized by the server session. */
public final class MainFrame extends JFrame {
    private static final Color SIDEBAR = new Color(25, 60, 47);
    private static final Color SIDEBAR_ACTIVE = new Color(58, 89, 65);
    private static final Color SIDEBAR_TEXT = new Color(167, 185, 154);
    private static final Color PAGE = new Color(246, 247, 243);
    private static final Color INK = new Color(38, 62, 51);
    private static final Color MUTED = new Color(123, 132, 126);
    private final ApiClient api;
    private final Session session;
    private final JPanel content = new JPanel(new BorderLayout());
    private final CollapsibleSidebar sidebar = new CollapsibleSidebar();
    private final JScrollPane sidebarScroll;
    private final JLabel breadcrumbTitle = new JLabel("Tổng quan");
    private JButton selectedNav;
    private final java.util.Map<String, JButton> navigation = new java.util.LinkedHashMap<>();

    public MainFrame(ApiClient api) {
        super("WaterBus · Quản lý cửa hàng"); this.api = api; this.session = api.session();
        setIconImage(WaterBusLogo.image(64));
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE); setSize(1360, 860); setMinimumSize(new Dimension(1000, 660)); setLocationRelativeTo(null);
        addWindowListener(new java.awt.event.WindowAdapter() { @Override public void windowClosing(java.awt.event.WindowEvent e) { logout(); } });
        JPanel root = new JPanel(new BorderLayout()); root.setBackground(PAGE);
        sidebar.setBackground(SIDEBAR); sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        JPanel brand = new JPanel(new BorderLayout(11, 0)); brand.setOpaque(false); brand.setBorder(new EmptyBorder(25, 20, 27, 14)); brand.setAlignmentX(Component.LEFT_ALIGNMENT); brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 95));
        JLabel brandLogo = new JLabel(new WaterBusLogo(38)); brand.add(brandLogo, BorderLayout.WEST);
        JPanel brandText = new JPanel(); brandText.setOpaque(false); brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel wordmark = new JLabel("waterbus."); wordmark.setForeground(new Color(239, 244, 230)); wordmark.setFont(wordmark.getFont().deriveFont(Font.BOLD, 23f));
        JLabel tagline = new JLabel("TƯƠI MÁT MỖI NGÀY"); tagline.setForeground(new Color(149, 168, 136)); tagline.setFont(tagline.getFont().deriveFont(Font.PLAIN, 8f));
        brandText.add(wordmark); brandText.add(Box.createVerticalStrut(3)); brandText.add(tagline); brand.add(brandText, BorderLayout.CENTER); sidebar.add(brand); sidebar.registerBrand(brand, brandLogo, brandText);
        JLabel section = new JLabel("KHÔNG GIAN QUẢN LÝ"); section.setForeground(new Color(139, 158, 125)); section.setFont(section.getFont().deriveFont(Font.BOLD, 9f)); section.setBorder(new EmptyBorder(3, 23, 10, 10)); section.setAlignmentX(Component.LEFT_ALIGNMENT); sidebar.add(section); sidebar.registerExpandedOnly(section);
        addNav("Tổng quan", this::dashboard);
        if (session.admin() || session.has("REPORT_STOCK")) addNav("Sản phẩm", () -> managementPage(ManagementPage.Kind.PRODUCTS));
        if (session.admin()) {
            addNav("Loại sản phẩm", () -> managementPage(ManagementPage.Kind.CATEGORIES));
            addNav("Nhà cung cấp", () -> managementPage(ManagementPage.Kind.SUPPLIERS));
            if (session.has("PROMOTION_MANAGE")) addNav("Mã khuyến mãi", this::promotionsPage);
        }
        if (session.has("ORDER_UPDATE")) addNav("Đơn hàng", this::ordersPage);
        if (session.admin() || session.has("IMPORT_READ")) addNav(session.admin() ? "Tạo đơn nhập hàng" : "Nhập hàng", this::purchasePage);
        if (session.has("CUSTOMER_READ")) addNav("Khách hàng", () -> managementPage(ManagementPage.Kind.CUSTOMERS));
        if (session.admin()) addNav("Báo cáo & thống kê", this::revenuePage);
        if (session.has("ROLE_MANAGE")) {
            JPanel divider = new JPanel(); divider.setOpaque(true); divider.setBackground(new Color(55, 83, 59));
            divider.setPreferredSize(new Dimension(1, 1)); divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
            divider.setAlignmentX(Component.LEFT_ALIGNMENT); divider.setBorder(new EmptyBorder(0, 24, 0, 24)); sidebar.add(divider);
            JLabel adminSection = new JLabel("QUẢN TRỊ"); adminSection.setForeground(new Color(139, 158, 125));
            adminSection.setFont(adminSection.getFont().deriveFont(Font.BOLD, 9f));
            adminSection.setBorder(new EmptyBorder(16, 25, 10, 10)); adminSection.setAlignmentX(Component.LEFT_ALIGNMENT); sidebar.add(adminSection); sidebar.registerExpandedOnly(adminSection);
            addNav("Tài khoản & nhân viên", () -> managementPage(ManagementPage.Kind.ACCOUNTS));
        }
        sidebar.add(Box.createVerticalGlue());
        JButton logout = navButton("Đăng xuất"); logout.setForeground(SIDEBAR_TEXT); logout.addActionListener(e -> logout());
        String initial = session.email().isBlank() ? "W" : session.email().substring(0, 1).toUpperCase();
        String roleText = session.admin() ? "Quản trị viên" : "Nhân viên";
        JButton profile = new JButton("<html><b>" + escape(session.email()) + "</b><br><span style='color:#95a888'>" + roleText + " · Hồ sơ</span></html>", new UserInitialIcon(initial));
        profile.setHorizontalAlignment(SwingConstants.LEFT); profile.setIconTextGap(11); profile.setBackground(SIDEBAR); profile.setForeground(new Color(220, 229, 204)); profile.setOpaque(true); profile.setContentAreaFilled(true); profile.setBorderPainted(false); profile.setFocusPainted(false); profile.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(55, 83, 59)), new EmptyBorder(14, 20, 15, 12))); profile.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68)); profile.setAlignmentX(Component.LEFT_ALIGNMENT); profile.addActionListener(e -> profilePage());
        sidebar.registerButton(profile, "Thông tin tài khoản");
        JPanel bottom = new JPanel(new BorderLayout()); bottom.setOpaque(false); bottom.setAlignmentX(Component.LEFT_ALIGNMENT); bottom.setMaximumSize(new Dimension(Integer.MAX_VALUE, 118)); bottom.add(logout, BorderLayout.NORTH); bottom.add(profile, BorderLayout.SOUTH); sidebar.add(bottom);
        sidebar.setPreferredSize(new Dimension(240, Math.max(1, sidebar.getPreferredSize().height)));
        sidebarScroll = new JScrollPane(sidebar, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sidebarScroll.setPreferredSize(new Dimension(240, 0)); sidebarScroll.setBorder(BorderFactory.createEmptyBorder()); sidebarScroll.getViewport().setBackground(SIDEBAR); sidebarScroll.getVerticalScrollBar().setUnitIncrement(20);
        AdminUi.styleScroll(sidebarScroll);
        sidebar.bind(sidebarScroll);
        JPanel workspace = new JPanel(new BorderLayout()); workspace.setBackground(PAGE);
        JPanel header = new JPanel(new BorderLayout()); header.setBackground(Color.WHITE); header.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(232, 236, 226)), new EmptyBorder(20, 35, 20, 35)));
        JPanel breadcrumb = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0)); breadcrumb.setOpaque(false);
        JButton sidebarToggle = AdminUi.iconButton("Thu gọn thanh điều hướng", "sidebar-collapse", () -> {});
        sidebarToggle.addActionListener(e -> { sidebar.setCollapsed(!sidebar.isCollapsed()); sidebarToggle.setIcon(new AdminIcon(sidebar.isCollapsed() ? "sidebar-expand" : "sidebar-collapse")); String action = sidebar.isCollapsed() ? "Mở rộng thanh điều hướng" : "Thu gọn thanh điều hướng"; sidebarToggle.setToolTipText(action); sidebarToggle.getAccessibleContext().setAccessibleName(action); root.revalidate(); root.repaint(); });
        breadcrumbTitle.setForeground(new Color(101, 118, 90)); breadcrumbTitle.setFont(breadcrumbTitle.getFont().deriveFont(Font.BOLD, 12f));
        breadcrumb.add(sidebarToggle);
        breadcrumb.add(breadcrumbTitle); header.add(breadcrumb, BorderLayout.WEST);
        JButton headerProfile = new JButton(new UserInitialIcon(initial)); headerProfile.setContentAreaFilled(false); headerProfile.setBorderPainted(false); headerProfile.setFocusPainted(false); headerProfile.setToolTipText("Thông tin tài khoản"); headerProfile.getAccessibleContext().setAccessibleName("Thông tin tài khoản"); headerProfile.addActionListener(e -> profilePage()); header.add(headerProfile, BorderLayout.EAST);
        content.setOpaque(false); content.setBorder(new EmptyBorder(30, 35, 30, 35));
        JLabel footer = new JLabel("Không gian quản lý WaterBus"); footer.setForeground(new Color(148, 157, 146)); footer.setFont(footer.getFont().deriveFont(10f)); footer.setBorder(new EmptyBorder(0, 35, 17, 35));
        workspace.add(header, BorderLayout.NORTH); workspace.add(content, BorderLayout.CENTER); workspace.add(footer, BorderLayout.SOUTH);
        root.add(sidebarScroll, BorderLayout.WEST); root.add(workspace, BorderLayout.CENTER); setContentPane(root); dashboard();
    }

    private JButton navButton(String label) {
        JButton b = new JButton(label) {
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getBackground().equals(SIDEBAR_ACTIVE) || getModel().isRollover()) { g.setColor(getBackground().equals(SIDEBAR_ACTIVE) ? SIDEBAR_ACTIVE : new Color(35, 73, 55)); g.fillRoundRect(15, 2, getWidth() - 30, getHeight() - 4, 12, 12); }
                g.dispose(); super.paintComponent(graphics);
            }
        };
        b.setHorizontalAlignment(SwingConstants.LEFT); b.setForeground(SIDEBAR_TEXT); b.setBackground(SIDEBAR); b.setOpaque(false); b.setContentAreaFilled(false); b.setRolloverEnabled(true); b.setBorder(new EmptyBorder(13, 28, 13, 20)); b.setFocusPainted(false); b.setBorderPainted(false); b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 49)); b.setAlignmentX(Component.LEFT_ALIGNMENT); b.setFont(new Font("Segoe UI", Font.PLAIN, 12)); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); b.setIconTextGap(13);
        b.setIcon(new AdminIcon(switch(label) { case "Tổng quan" -> "dashboard"; case "Sản phẩm" -> "package"; case "Loại sản phẩm" -> "category"; case "Nhà cung cấp" -> "supplier"; case "Mã khuyến mãi" -> "promotion"; case "Đơn hàng" -> "orders"; case "Tạo đơn nhập hàng", "Nhập hàng" -> "truck"; case "Khách hàng" -> "users"; case "Báo cáo & thống kê" -> "reports"; case "Đăng xuất" -> "logout"; default -> "account"; })); sidebar.registerButton(b, label); return b;
    }
    private void addNav(String label, Runnable action) {
        JButton b = navButton(label); sidebar.add(b); navigation.put(label, b);
        b.addActionListener(e -> { selectNav(b, label); action.run(); });
        if (selectedNav == null) selectNav(b, label);
    }
    private void selectNav(JButton button, String label) {
        if (selectedNav != null) { selectedNav.setBackground(SIDEBAR); selectedNav.setForeground(SIDEBAR_TEXT); }
        selectedNav = button; selectedNav.setBackground(SIDEBAR_ACTIVE); selectedNav.setForeground(new Color(229, 237, 207));
        breadcrumbTitle.setText(label);
    }
    private void navigateAdmin(String page) {
        String label = switch (page) { case "products" -> "Sản phẩm"; case "orders" -> "Đơn hàng"; case "purchases" -> session.admin() ? "Tạo đơn nhập hàng" : "Nhập hàng"; default -> "Tổng quan"; };
        JButton button = navigation.get(label); if (button != null) button.doClick();
    }
    private void dashboard() {
        content.removeAll();
        content.add(new DashboardPanel(api, this::navigateAdmin, this::showError));
        content.revalidate(); content.repaint();
    }

    private JPanel dashboardListPanel(String heading) {
        JPanel panel = new JPanel(new BorderLayout(0, 10)); panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(232, 236, 228)), new EmptyBorder(15, 17, 15, 17)));
        JLabel title = new JLabel(heading); title.setForeground(INK); title.setFont(title.getFont().deriveFont(Font.BOLD, 14f)); panel.add(title, BorderLayout.NORTH); return panel;
    }
    private static String dashboardStatus(String status) {
        return switch (status) { case "CHO_XAC_NHAN" -> "Chờ xác nhận"; case "DANG_CHUAN_BI" -> "Đang chuẩn bị"; case "DANG_GIAO" -> "Đang giao"; case "DA_GIAO" -> "Đã giao"; case "HOAN_TAT" -> "Hoàn tất"; case "DA_HUY" -> "Đã hủy"; default -> status; };
    }
    private String escape(String text) { return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }
    private void styleAction(JButton button) { button.setUI(new javax.swing.plaf.basic.BasicButtonUI()); button.setForeground(new Color(32, 76, 59)); button.setBackground(Color.WHITE); button.setOpaque(true); button.setFocusPainted(false); button.setFont(new Font("Segoe UI",Font.PLAIN,12)); button.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(223, 229, 220)), new EmptyBorder(8, 13, 8, 13))); }
    private void runAsync(java.util.concurrent.Callable<?> action, Runnable success) {
        new SwingWorker<Object, Void>() {
            protected Object doInBackground() throws Exception { return action.call(); }
            protected void done() { try { get(); if (success != null) success.run(); } catch (Exception e) { showError(e); } }
        }.execute();
    }
    private void showError(Exception e) { Throwable t = e.getCause() == null ? e : e.getCause(); JOptionPane.showMessageDialog(this, t.getMessage(), "Không thực hiện được", JOptionPane.ERROR_MESSAGE); if(t instanceof vn.waterbus.desktop.service.ApiException apiError && apiError.status()==401){dispose();new LoginFrame(new vn.waterbus.desktop.controller.LoginController(api),api).setVisible(true);} }
    private ManagementPage management;
    private void managementPage(ManagementPage.Kind kind) {
        content.removeAll();
        management = new ManagementPage(kind, api, (action, row) -> managementAction(kind, action, row), this::showError);
        content.add(management); content.revalidate(); content.repaint();
    }
    private void managementAction(ManagementPage.Kind kind, String action, JsonNode row) {
        Runnable reload = () -> { if (management != null) management.reload(); };
        switch (action) {
            case "NEW", "EDIT" -> AdminEditors.open(this, api, kind, row, reload);
            case "STOCK" -> AdminEditors.stock(this, api, row, reload);
            case "DETAIL" -> AdminEditors.inventory(this, api, row);
            case "IMPORT" -> ProductImportDialog.open(this, api, reload);
            case "EMPLOYEES" -> managementPage(ManagementPage.Kind.EMPLOYEES);
            case "ACCOUNTS" -> managementPage(ManagementPage.Kind.ACCOUNTS);
            case "HISTORY" -> customerHistory(row);
            case "DELETE" -> {
                if (kind == ManagementPage.Kind.ACCOUNTS && session.email().equalsIgnoreCase(row.path("email").asText())) { JOptionPane.showMessageDialog(this, "Không thể xóa tài khoản đang sử dụng."); return; }
                if (JOptionPane.showConfirmDialog(this, "Xóa “" + row.path("ten").asText(row.path("ho_ten").asText()) + "”? Lịch sử liên quan được giữ lại.", "Xác nhận xóa", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
                String endpoint = switch (kind) { case PRODUCTS -> "/management/products"; case CATEGORIES -> "/management/categories"; default -> "/management/accounts"; };
                runAsync(() -> api.delete(endpoint + "/" + row.path("id").asLong()), reload);
            }
            case "TOGGLE" -> {
                if (kind == ManagementPage.Kind.ACCOUNTS && session.email().equalsIgnoreCase(row.path("email").asText())) { JOptionPane.showMessageDialog(this, "Không thể khóa tài khoản đang sử dụng."); return; }
                String current = row.path("trang_thai").asText(), endpoint; ObjectNode body = ApiClient.JSON.createObjectNode(); long id = row.path("id").asLong();
                switch (kind) {
                    case PRODUCTS -> { endpoint = "/management/products/" + id; body.put("trang_thai", "DANG_BAN".equals(current) ? "NGUNG_KINH_DOANH" : "DANG_BAN"); }
                    case SUPPLIERS -> { endpoint = "/management/supplier-editor/" + id + "/status"; body.put("status", "HOP_TAC".equals(current) ? "NGUNG_HOP_TAC" : "HOP_TAC"); }
                    case EMPLOYEES -> { String[] states = {"Đang làm", "Tạm nghỉ", "Đã nghỉ việc"}; String selected = (String) JOptionPane.showInputDialog(this, "Chọn tình trạng làm việc", "Nhân viên", JOptionPane.PLAIN_MESSAGE, null, states, states[0]); if (selected == null) return; endpoint = "/management/employees/" + id + "/employment"; body.put("status", selected.equals(states[0]) ? "ACTIVE" : selected.equals(states[1]) ? "ON_LEAVE" : "RESIGNED").put("position", row.path("chuc_vu").asText()); }
                    default -> { endpoint = "/management/accounts/" + id + "/status"; body.put("status", "ACTIVE".equals(current) ? "LOCKED" : "ACTIVE"); }
                }
                if (JOptionPane.showConfirmDialog(this, "Cập nhật trạng thái cho mục đã chọn?", "Xác nhận thay đổi", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) runAsync(() -> api.patch(endpoint, body), reload);
            }
        }
    }
    private void customerHistory(JsonNode customer) {
        AdminDialog dialog = new AdminDialog(this, customer.path("ho_ten").asText("Thông tin khách hàng"), "Thông tin liên hệ và lịch sử mua sắm.");
        dialog.save.setVisible(false); dialog.cancel.setText("Đóng"); dialog.compactSize(640, 600);
        CustomerHistoryPanel history = new CustomerHistoryPanel(customer, code -> {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new java.awt.datatransfer.StringSelection(code), null);
        });
        dialog.addSection(history);
        history.load(api, () -> { if (dialog.isShowing()) dialog.fitToContent(); });
        dialog.setVisible(true);
    }
    private void promotionsPage() {
        content.removeAll();
        content.add(new PromotionPanel(api, this::showError), BorderLayout.CENTER);
        content.revalidate(); content.repaint();
    }

    private PurchasePanel purchasePanel;
    private void purchasePage() {
        content.removeAll();
        purchasePanel = new PurchasePanel(api, this::purchaseDialog, this::receiveWizard, this::showError);
        content.add(purchasePanel, BorderLayout.CENTER);
        content.revalidate(); content.repaint();
    }
    private void purchaseDialog() {
        new PurchaseOrderDialog(this, api, () -> { if (purchasePanel != null) purchasePanel.reload(); }, this::showError).setVisible(true);
    }

    private void ordersPage() {
        content.removeAll();
        JPanel page = new JPanel(new BorderLayout(0, 12)); page.setOpaque(false);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); buttons.setOpaque(false);
        JButton reload = AdminUi.button("Tải lại", false);
        buttons.add(reload);
        JPanel top = AdminUi.heading("Đơn hàng", "Theo dõi đơn đặt hàng, kiểm tra chi tiết và cập nhật tiến độ xử lý.", reload); page.add(top, BorderLayout.NORTH);
        JPanel orderRows = new JPanel(); orderRows.setOpaque(false); orderRows.setLayout(new BoxLayout(orderRows, BoxLayout.Y_AXIS));
        JLabel hint = new JLabel("Đang tải đơn hàng..."); hint.setForeground(MUTED);
        JScrollPane rowsScroll = new JScrollPane(orderRows); rowsScroll.setBorder(BorderFactory.createLineBorder(new Color(228, 233, 222))); rowsScroll.getViewport().setBackground(Color.WHITE);
        JPanel filterBar = new FilterBar(FlowLayout.LEFT, 10, 8); filterBar.setOpaque(false); filterBar.setBorder(new EmptyBorder(10, 12, 10, 12));
        JTextField search = PromotionPanel.searchField("Tìm mã đơn, người nhận hoặc nhân viên…"); search.setPreferredSize(new Dimension(300, 38));
        JComboBox<String> status = new JComboBox<>(new String[]{"Tất cả trạng thái", "Chờ xác nhận", "Đang chuẩn bị", "Đang giao", "Đã giao", "Hoàn tất", "Đã hủy", "Từ chối"}); styleReportInput(status); status.setPreferredSize(new Dimension(185, 38)); status.setOpaque(true);
        JComboBox<String> period = new JComboBox<>(new String[]{"Toàn bộ", "Ngày", "Tháng", "Năm"}); styleReportInput(period); period.setPreferredSize(new Dimension(135, 38)); period.setOpaque(true);
        JTextField date = new JTextField(9); styleReportInput(date); date.setPreferredSize(new Dimension(150, 38)); date.setToolTipText("Ngày YYYY-MM-DD, tháng MM/YYYY hoặc năm YYYY"); date.setVisible(false);
        JButton apply = AdminUi.filterButton(() -> {});
        period.addActionListener(e -> { boolean show = period.getSelectedIndex() != 0; date.setVisible(show); if (show && date.getText().isBlank()) date.setText(switch (period.getSelectedIndex()) { case 1 -> LocalDate.now().toString(); case 2 -> YearMonth.now().format(java.time.format.DateTimeFormatter.ofPattern("MM/yyyy")); default -> Integer.toString(LocalDate.now().getYear()); }); filterBar.revalidate(); });
        PromotionPanel.styleCombo(status); PromotionPanel.styleCombo(period);
        filterBar.add(PromotionPanel.searchBox(search, 300)); filterBar.add(status); filterBar.add(period); filterBar.add(date); filterBar.add(apply);
        JPanel center = AdminUi.card(); center.setLayout(new BorderLayout(0, 0)); center.add(rowsScroll, BorderLayout.CENTER); center.add(filterBar, BorderLayout.NORTH); page.add(center, BorderLayout.CENTER);

        List<JsonNode> allOrders = new ArrayList<>(); java.util.Map<Long, JsonNode> details = new java.util.HashMap<>(); java.util.Set<Long> loading = new java.util.HashSet<>();
        long[] expandedId = {-1}; String[] appliedFilters = {"", "Tất cả trạng thái", "Toàn bộ", ""};
        Runnable[] renderRef = new Runnable[1]; Runnable render = renderRef[0] = () -> {
            String query = appliedFilters[0];
            String chosenStatus = appliedFilters[1];
            String chosenPeriod = appliedFilters[2];
            LocalDate from = null, to = null;
            try {
                if (!"Toàn bộ".equals(chosenPeriod)) {
                    String v = appliedFilters[3];
                    switch (chosenPeriod) {
                        case "Ngày" -> { try { from = to = LocalDate.parse(v); } catch (Exception ex) { from = to = LocalDate.parse(v, java.time.format.DateTimeFormatter.ofPattern("d/M/uuuu")); } }
                        case "Tháng" -> { YearMonth m; try { m = YearMonth.parse(v); } catch (Exception ex) { m = YearMonth.parse(v, java.time.format.DateTimeFormatter.ofPattern("M/uuuu")); } from = m.atDay(1); to = m.atEndOfMonth(); }
                        case "Năm" -> { if (!v.matches("\\d{4}")) throw new IllegalArgumentException("Năm cần nhập theo dạng YYYY."); int y = Integer.parseInt(v); from = LocalDate.of(y, 1, 1); to = LocalDate.of(y, 12, 31); }
                    }
                }
            } catch (Exception ex) { orderRows.removeAll(); JLabel invalid = new JLabel("Ngày cần nhập YYYY-MM-DD, tháng MM/YYYY hoặc năm YYYY."); invalid.setBorder(new EmptyBorder(16, 14, 16, 14)); orderRows.add(invalid); orderRows.revalidate(); orderRows.repaint(); return; }
            orderRows.removeAll();
            orderRows.add(orderGridRow(new String[]{"Mã đơn hàng", "Khách hàng", "Người xác nhận", "Ngày đặt", "Tổng tiền", "Trạng thái"}, true, null));
            int shown = 0;
            for (JsonNode row : allOrders) {
                String rowStatus = dashboardStatus(row.path("trang_thai").asText()); String receiver = row.path("ten_nguoi_nhan").asText("");
                String confirmer = row.path("ten_nhan_vien_xac_nhan").asText(""); String code = row.path("ma_don").asText("");
                if (!query.isEmpty() && !(code + " " + receiver + " " + confirmer).toLowerCase(Locale.ROOT).contains(query)) continue;
                if (!"Tất cả trạng thái".equals(chosenStatus) && !chosenStatus.equals(rowStatus)) continue;
                if (from != null) { String raw = row.path("ngay_dat").asText(""); try { LocalDate d = LocalDate.parse(raw.substring(0, Math.min(10, raw.length()))); if (d.isBefore(from) || d.isAfter(to)) continue; } catch (Exception ignored) { continue; } }
                shown++; long id = row.path("id").asLong();
                String shortCode = code.length() > 17 ? code.substring(0, 8) + "…" + code.substring(code.length() - 5) : code;
                String[] values = {shortCode, receiver.isBlank() ? "—" : receiver, confirmer.isBlank() ? "—" : confirmer, rawDate(row.path("ngay_dat").asText()), formatMoney(reportNumber(row, "tong_tien")), rowStatus};
                JPanel line = orderGridRow(values, false, code);
                java.awt.event.MouseAdapter click = new java.awt.event.MouseAdapter() { @Override public void mouseClicked(java.awt.event.MouseEvent e) { if (expandedId[0] == id) { expandedId[0] = -1; } else { expandedId[0] = id; } renderRef[0].run(); if (expandedId[0] == id && !details.containsKey(id) && loading.add(id)) fetchOrderDetail(id, details, loading, expandedId, renderRef[0]); } };
                line.addMouseListener(click); for (Component c : line.getComponents()) c.addMouseListener(click); orderRows.add(line); orderRows.add(new JSeparator());
                if (expandedId[0] == id) {
                    JPanel expanded = new JPanel(new BorderLayout()); expanded.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(228, 233, 222))); expanded.setBackground(PAGE);
                    if (details.containsKey(id)) showOrderDetail(expanded, details.get(id), () -> updateOrder(row, () -> { details.remove(id); fetchOrderDetail(id, details, loading, expandedId, renderRef[0]); })); else { JLabel loadingText = new JLabel("Đang tải chi tiết đơn hàng..."); loadingText.setBorder(new EmptyBorder(20, 22, 20, 22)); expanded.add(loadingText, BorderLayout.NORTH); }
                    orderRows.add(expanded);
                }
            }
            if (shown == 0) { JLabel empty = new JLabel(allOrders.isEmpty() ? "Chưa có đơn hàng." : "Không tìm thấy đơn phù hợp."); empty.setForeground(MUTED); empty.setBorder(new EmptyBorder(25, 16, 25, 16)); orderRows.add(empty); }
            orderRows.revalidate(); orderRows.repaint();
        };
        apply.addActionListener(e -> { appliedFilters[0] = search.getText().trim().toLowerCase(Locale.ROOT); appliedFilters[1] = (String) status.getSelectedItem(); appliedFilters[2] = (String) period.getSelectedItem(); appliedFilters[3] = date.getText().trim(); render.run(); });
        reload.addActionListener(e -> { allOrders.clear(); details.clear(); expandedId[0] = -1; hint.setText("Đang tải đơn hàng..."); orderRows.removeAll(); orderRows.add(hint); orderRows.revalidate(); new SwingWorker<List<JsonNode>, Void>() { protected List<JsonNode> doInBackground() { return api.allPages("/staff/orders"); } protected void done() { try { allOrders.addAll(get()); render.run(); } catch (Exception ex) { showError(ex); } } }.execute(); });
        content.add(page); content.revalidate(); content.repaint(); reload.doClick();
    }
    private void fetchOrderDetail(long id, java.util.Map<Long, JsonNode> details, java.util.Set<Long> loading, long[] expandedId, Runnable render) {
        new SwingWorker<JsonNode, Void>() {
            protected JsonNode doInBackground() { return api.get("/staff/orders/" + id); }
            protected void done() { loading.remove(id); try { details.put(id, get()); if (expandedId[0] == id) render.run(); } catch (Exception ex) { showError(ex); } }
        }.execute();
    }
    private static String rawDate(String value) { return value.length() > 10 ? value.substring(0, 10) : value; }
    private JPanel orderGridRow(String[] values, boolean heading, String fullCode) {
        JPanel row = new JPanel(new GridBagLayout()); row.setBackground(heading ? new Color(248, 249, 246) : Color.WHITE);
        row.setBorder(new EmptyBorder(heading ? 10 : 8, 13, heading ? 10 : 8, 13));
        double[] widths = {.17, .16, .18, .15, .15, .19};
        int[] preferredWidths = {125, 110, 125, 105, 105, 110};
        for (int i = 0; i < values.length; i++) {
            JLabel cell = new JLabel(values[i]); cell.setForeground(heading ? new Color(130, 145, 121) : INK);
            cell.setFont(cell.getFont().deriveFont(heading ? Font.BOLD : Font.PLAIN, heading ? 10.5f : 11f));
            cell.setPreferredSize(new Dimension(preferredWidths[i], heading ? 18 : 20));
            if (!heading) cell.setToolTipText(i == 0 ? fullCode : values[i]);
            GridBagConstraints c = new GridBagConstraints(); c.gridx = i; c.gridy = 0; c.weightx = widths[i]; c.fill = GridBagConstraints.HORIZONTAL;
            c.anchor = GridBagConstraints.WEST; c.insets = new Insets(0, i == 0 ? 0 : 8, 0, 8); row.add(cell, c);
        }
        row.setPreferredSize(new Dimension(780, heading ? 40 : 48)); return row;
    }
    private void updateOrder(JsonNode row, Runnable success) {
        String[] labels = {"Đang chuẩn bị", "Đang giao", "Đã giao", "Đã hủy", "Từ chối"};
        String label = (String) JOptionPane.showInputDialog(this, "Trạng thái mới:", "Xử lý đơn bán", JOptionPane.QUESTION_MESSAGE, null, labels, labels[0]);
        if (label == null) return;
        String value = switch (label) { case "Đang giao" -> "DANG_GIAO"; case "Đã giao" -> "DA_GIAO"; case "Đã hủy" -> "DA_HUY"; case "Từ chối" -> "TU_CHOI"; default -> "DANG_CHUAN_BI"; };
        String note = JOptionPane.showInputDialog(this, "Ghi chú (nếu có):", "");
        ObjectNode body = ApiClient.JSON.createObjectNode().put("status", value).put("note", note == null ? "" : note);
        if (row instanceof ObjectNode mutableRow) mutableRow.put("trang_thai", value);
        runAsync(() -> api.patch("/staff/orders/" + row.path("id").asLong() + "/status", body), success);
    }
    private void showOrderDetail(JPanel target, JsonNode order, Runnable updateAction) {
        target.removeAll(); target.setBackground(PAGE);
        JPanel wrapper = new JPanel(new BorderLayout(0, 14)); wrapper.setBackground(PAGE); wrapper.setBorder(new EmptyBorder(18, 18, 18, 18));
        JPanel heading = new JPanel(new BorderLayout()); heading.setOpaque(false);
        JLabel title = new JLabel("Đơn hàng #" + order.path("ma_don").asText(order.path("id").asText())); title.setForeground(INK); title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        JLabel date = new JLabel("Đặt ngày " + order.path("ngay_dat").asText("")); date.setForeground(MUTED); date.setBorder(new EmptyBorder(5, 0, 0, 0));
        JPanel titleBlock = new JPanel(); titleBlock.setOpaque(false); titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS)); titleBlock.add(title); titleBlock.add(date); heading.add(titleBlock, BorderLayout.WEST);
        JLabel status = new JLabel("  " + dashboardStatus(order.path("trang_thai").asText()) + "  "); status.setOpaque(true); status.setBackground(new Color(233, 241, 226)); status.setForeground(new Color(75, 119, 79)); status.setBorder(new EmptyBorder(6, 7, 6, 7));
        JButton update = new JButton("Cập nhật trạng thái"); styleAction(update); update.addActionListener(e -> updateAction.run());
        JPanel headingActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); headingActions.setOpaque(false); headingActions.add(status); headingActions.add(update); heading.add(headingActions, BorderLayout.EAST); wrapper.add(heading, BorderLayout.NORTH);

        JPanel columns = new JPanel(new BorderLayout(14, 0)); columns.setOpaque(false);
        JPanel itemsCard = dashboardListPanel("Sản phẩm trong đơn");
        String[] headers = {"Sản phẩm", "Quy cách", "Số lượng", "Đơn giá", "Thành tiền"};
        DefaultTableModel itemModel = new DefaultTableModel(headers, 0) { @Override public boolean isCellEditable(int row, int col) { return false; } };
        BigDecimal subtotal = BigDecimal.ZERO;
        for (JsonNode item : order.path("items")) {
            BigDecimal lineTotal = item.path("thanh_tien").isNumber() ? item.path("thanh_tien").decimalValue() : reportNumber(item, "don_gia").multiply(BigDecimal.valueOf(item.path("so_luong").asLong()));
            subtotal = subtotal.add(lineTotal);
            itemModel.addRow(new Object[]{item.path("ten_san_pham").asText("Sản phẩm"), item.path("ten_quy_cach").asText(""), item.path("so_luong").asText("0"), formatMoney(reportNumber(item, "don_gia")), formatMoney(lineTotal)});
        }
        JTable itemTable = new JTable(itemModel); itemTable.setRowHeight(34); itemTable.setFillsViewportHeight(true); itemTable.setShowVerticalLines(false); itemTable.setGridColor(new Color(232, 236, 226));
        itemTable.getTableHeader().setBackground(new Color(248, 249, 246)); itemTable.getTableHeader().setForeground(new Color(101, 118, 90));
        JScrollPane itemScroll = new JScrollPane(itemTable); itemScroll.setPreferredSize(new Dimension(600, 150)); itemScroll.setBorder(BorderFactory.createEmptyBorder()); itemsCard.add(itemScroll, BorderLayout.CENTER);
        JPanel sums = new JPanel(new GridBagLayout()); sums.setOpaque(false); sums.setBorder(new EmptyBorder(12, 0, 0, 0));
        addOrderTotal(sums, 0, "Tạm tính", formatMoney(subtotal), false);
        addOrderTotal(sums, 1, "Giảm giá", "− " + formatMoney(reportNumber(order, "giam_gia")), false);
        addOrderTotal(sums, 2, "Phí giao hàng", formatMoney(reportNumber(order, "phi_van_chuyen")), false);
        addOrderTotal(sums, 3, "Tổng cộng", formatMoney(reportNumber(order, "tong_tien")), true);
        itemsCard.add(sums, BorderLayout.SOUTH);

        JPanel historyCard = orderHistoryCard(order.path("history"));
        itemsCard.setAlignmentX(Component.LEFT_ALIGNMENT); itemsCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, itemsCard.getPreferredSize().height));
        historyCard.setAlignmentX(Component.LEFT_ALIGNMENT); historyCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, historyCard.getPreferredSize().height));
        JPanel leftColumn = new JPanel(); leftColumn.setOpaque(false); leftColumn.setLayout(new BoxLayout(leftColumn, BoxLayout.Y_AXIS));
        leftColumn.add(itemsCard); leftColumn.add(Box.createVerticalStrut(14)); leftColumn.add(historyCard);
        leftColumn.setAlignmentX(Component.LEFT_ALIGNMENT);
        columns.add(leftColumn, BorderLayout.CENTER);

        JPanel info = new JPanel(); info.setOpaque(false); info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setPreferredSize(new Dimension(280, 300)); info.setMinimumSize(new Dimension(250, 100));
        info.add(orderInfoCard("Thông tin nhận hàng", order.path("ten_nguoi_nhan").asText("Khách hàng"), order.path("sdt_nguoi_nhan").asText(""), order.path("dia_chi_nhan").asText("")));
        info.add(Box.createVerticalStrut(10));
        info.add(orderInfoCard("Nhân viên xác nhận", order.path("ten_nhan_vien_xac_nhan").asText("Chưa xác nhận"), order.path("ma_nhan_vien_xac_nhan").asText(""), order.path("thoi_gian_xac_nhan").asText("")));
        info.add(Box.createVerticalStrut(10));
        List<String> paymentLines = new ArrayList<>(); for (JsonNode payment : order.path("payments")) paymentLines.add(payment.path("phuong_thuc").asText("Thanh toán") + " · " + formatMoney(reportNumber(payment, "so_tien")) + " · " + dashboardStatus(payment.path("trang_thai").asText()));
        info.add(orderInfoCard("Thanh toán", paymentLines.isEmpty() ? new String[]{"Chưa có thông tin thanh toán"} : paymentLines.toArray(String[]::new)));
        info.add(Box.createVerticalStrut(10));
        columns.add(info, BorderLayout.EAST); wrapper.add(columns, BorderLayout.CENTER); target.add(wrapper, BorderLayout.CENTER);
    }
    private void addOrderTotal(JPanel panel, int row, String labelText, String valueText, boolean emphasized) {
        JLabel label = new JLabel(labelText), value = new JLabel(valueText, SwingConstants.RIGHT);
        label.setForeground(emphasized ? INK : MUTED); value.setForeground(emphasized ? INK : new Color(91, 105, 94));
        if (emphasized) { label.setFont(label.getFont().deriveFont(Font.BOLD)); value.setFont(value.getFont().deriveFont(Font.BOLD)); }
        GridBagConstraints left = new GridBagConstraints(); left.gridx = 0; left.gridy = row; left.weightx = 1; left.fill = GridBagConstraints.HORIZONTAL; left.anchor = GridBagConstraints.WEST; left.insets = new Insets(row == 3 ? 9 : 4, 0, 4, 12); panel.add(label, left);
        GridBagConstraints right = new GridBagConstraints(); right.gridx = 1; right.gridy = row; right.weightx = 0; right.anchor = GridBagConstraints.EAST; right.insets = new Insets(row == 3 ? 9 : 4, 12, 4, 0); panel.add(value, right);
    }
    private JPanel orderHistoryCard(JsonNode events) {
        JPanel card = dashboardListPanel("Lịch sử đơn hàng");
        JPanel timeline = new JPanel(); timeline.setOpaque(false); timeline.setLayout(new BoxLayout(timeline, BoxLayout.Y_AXIS));
        if (!events.isArray() || events.isEmpty()) {
            JLabel empty = new JLabel("Chưa có lịch sử trạng thái"); empty.setForeground(MUTED); timeline.add(empty);
        } else {
            for (JsonNode event : events) {
                JPanel entry = new JPanel(new BorderLayout(12, 0)); entry.setOpaque(false); entry.setBorder(new EmptyBorder(8, 0, 8, 0));
                JLabel dot = new JLabel("●"); dot.setForeground(new Color(174, 194, 137)); dot.setVerticalAlignment(SwingConstants.TOP); entry.add(dot, BorderLayout.WEST);
                JPanel detail = new JPanel(); detail.setOpaque(false); detail.setLayout(new BoxLayout(detail, BoxLayout.Y_AXIS));
                JLabel state = new JLabel(dashboardStatus(event.path("trang_thai_moi").asText())); state.setForeground(new Color(83, 105, 75)); state.setFont(state.getFont().deriveFont(Font.BOLD, 11f)); detail.add(state);
                String time = event.path("thoi_gian").asText("").replace('T', ' '); int zone = time.indexOf('+'); if (zone > 0) time = time.substring(0, zone); int fraction = time.indexOf('.'); if (fraction > 0) time = time.substring(0, fraction);
                JLabel when = new JLabel(time); when.setForeground(new Color(139, 153, 125)); when.setFont(when.getFont().deriveFont(10.5f)); when.setBorder(new EmptyBorder(4, 0, 0, 0)); detail.add(when);
                String note = event.path("ghi_chu").asText(""); if (!note.isBlank()) { JLabel noteLabel = new JLabel(note); noteLabel.setForeground(MUTED); noteLabel.setBorder(new EmptyBorder(4, 0, 0, 0)); detail.add(noteLabel); }
                entry.add(detail, BorderLayout.CENTER); entry.setAlignmentX(Component.LEFT_ALIGNMENT); timeline.add(entry);
            }
        }
        card.add(timeline, BorderLayout.CENTER); return card;
    }
    private JPanel orderInfoCard(String heading, String... lines) {
        JPanel card = dashboardListPanel(heading); JPanel text = new JPanel(); text.setOpaque(false); text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        for (String line : lines) { JTextArea label = new JTextArea(line); label.setEditable(false); label.setFocusable(false); label.setLineWrap(true); label.setWrapStyleWord(true); label.setOpaque(false); label.setForeground(new Color(91, 105, 94)); label.setFont(label.getFont().deriveFont(11f)); label.setBorder(new EmptyBorder(3, 0, 3, 0)); text.add(label); }
        card.add(text, BorderLayout.CENTER); card.setAlignmentX(Component.LEFT_ALIGNMENT); return card;
    }
    private void receiveWizard(String idText) {
        ReceiptAcceptanceDialog.open(this, api, idText, () -> { if (purchasePanel != null) purchasePanel.reload(); });
    }

    private void revenuePage() {
        content.removeAll();
        content.add(new ReportPanel(api, this::showError));
        content.revalidate(); content.repaint();
    }

    private void styleReportInput(JComponent input) {
        input.setFont(input.getFont().deriveFont(12f)); input.setForeground(INK); input.setBackground(Color.WHITE);
        input.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(218, 226, 215)), new EmptyBorder(8, 12, 8, 12)));
        input.setPreferredSize(new Dimension(input instanceof JComboBox<?> ? 170 : 430, 42));
    }
    private static String formatNumber(BigDecimal value) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")); format.setMaximumFractionDigits(2); return format.format(value);
    }
    private static BigDecimal reportNumber(JsonNode row, String key) { JsonNode value = row.path(key); return value.isNumber() ? value.decimalValue() : BigDecimal.ZERO; }
    private static String formatMoney(BigDecimal value) { return formatNumber(value) + " ₫"; }
    private void profilePage() {
        breadcrumbTitle.setText("Thông tin tài khoản"); content.removeAll();
        JLabel loading = new JLabel("Đang tải hồ sơ tài khoản..."); loading.setForeground(MUTED); content.add(loading, BorderLayout.NORTH); content.revalidate(); content.repaint();
        new SwingWorker<JsonNode, Void>() {
            protected JsonNode doInBackground() { return api.get("/staff/profile"); }
            protected void done() { try { showProfile(get()); } catch (Exception ex) { showError(ex); } }
        }.execute();
    }

    private void showProfile(JsonNode profileData) {
        content.removeAll();
        content.add(new ProfilePanel(api, profileData, this::changePasswordDialog, this::showError));
        content.revalidate(); content.repaint();
    }

    private void changePasswordDialog() {
        AdminDialog dialog = new AdminDialog(this, "Đổi mật khẩu", "Chọn mật khẩu mới cho tài khoản của bạn.");
        dialog.compactSize(560, 440);
        JPasswordField current = new JPasswordField(), next = new JPasswordField(), confirm = new JPasswordField();
        dialog.addSection(AdminUi.form("Mật khẩu hiện tại", current, "Mật khẩu mới", next)); dialog.addSection(AdminUi.field("Nhập lại mật khẩu mới", confirm)); AdminUi.input(confirm);
        dialog.save.setText("Đổi mật khẩu"); dialog.save.addActionListener(event -> {
            char[] currentChars = current.getPassword(), nextChars = next.getPassword(), confirmChars = confirm.getPassword();
            try {
            String oldPassword = new String(currentChars), newPassword = new String(nextChars);
            if (oldPassword.isBlank()) throw new IllegalArgumentException("Vui lòng nhập mật khẩu hiện tại.");
            if (newPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length < 8 || newPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) throw new IllegalArgumentException("Mật khẩu mới cần dài từ 8 đến 72 byte UTF-8.");
            if (!java.util.Arrays.equals(nextChars, confirmChars)) throw new IllegalArgumentException("Mật khẩu xác nhận chưa khớp.");
            if (oldPassword.equals(newPassword)) throw new IllegalArgumentException("Mật khẩu mới phải khác mật khẩu hiện tại.");
            ObjectNode payload = ApiClient.JSON.createObjectNode().put("oldPassword", oldPassword).put("newPassword", newPassword);
            dialog.submit(() -> api.put("/auth/password", payload), () -> {
                api.setSession(null); dispose();
                new LoginFrame(new vn.waterbus.desktop.controller.LoginController(api), api).setVisible(true);
                JOptionPane.showMessageDialog(null, "Đã đổi mật khẩu. Hãy đăng nhập lại.", "WaterBus", JOptionPane.INFORMATION_MESSAGE);
            });
            } catch (Exception ex) { dialog.feedback.setText(ex.getMessage()); }
            finally { java.util.Arrays.fill(currentChars, '\0'); java.util.Arrays.fill(nextChars, '\0'); java.util.Arrays.fill(confirmChars, '\0'); }
        }); dialog.setVisible(true);
    }

    private static final class UserInitialIcon implements Icon {
        private final String initial;
        UserInitialIcon(String initial) { this.initial = initial; }
        public int getIconWidth() { return 36; }
        public int getIconHeight() { return 36; }
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(212, 223, 183)); g.fillOval(x, y, 36, 36); g.setColor(new Color(73, 98, 61)); g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            FontMetrics metrics = g.getFontMetrics(); g.drawString(initial, x + (36 - metrics.stringWidth(initial)) / 2, y + (36 - metrics.getHeight()) / 2 + metrics.getAscent()); g.dispose();
        }
    }

    private void logout() {
        setEnabled(false); new SwingWorker<Void,Void>(){protected Void doInBackground(){api.logout();return null;}protected void done(){dispose();new LoginFrame(new vn.waterbus.desktop.controller.LoginController(api),api).setVisible(true);}}.execute();
    }
}
