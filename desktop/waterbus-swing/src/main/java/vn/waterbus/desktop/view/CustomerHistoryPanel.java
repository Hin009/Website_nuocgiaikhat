package vn.waterbus.desktop.view;

import com.fasterxml.jackson.databind.JsonNode;
import vn.waterbus.desktop.service.ApiClient;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Contact information stays visible while the bounded order list scrolls. */
final class CustomerHistoryPanel extends JPanel {
    private final long customerId;
    private final Consumer<String> copyCode;
    private final AdminTable orders = new AdminTable(true,
        new String[]{"Mã đơn hàng", "Ngày đặt", "Tổng tiền", "Trạng thái"}, 210, 110, 115, 135);
    private final JLabel count = AdminUi.label("Lịch sử mua hàng", 13, true);
    private final JLabel notice = AdminUi.label("Chọn mã đơn để sao chép mã đầy đủ.", 11, false);
    private final JButton retry = AdminUi.button("Thử lại", false);

    CustomerHistoryPanel(JsonNode customer, Consumer<String> copyCode) {
        super(new BorderLayout(0, 12));
        this.customerId = customer.path("id").asLong();
        this.copyCode = copyCode;
        setOpaque(false);

        JPanel contact = AdminUi.card();
        contact.setLayout(new BorderLayout(0, 8));
        contact.setBorder(new EmptyBorder(12, 14, 12, 14));
        JPanel identifiers = new JPanel(new GridLayout(1, 2, 16, 0));
        identifiers.setOpaque(false);
        identifiers.add(contactValue(customer.path("email").asText(), "Chưa có email"));
        identifiers.add(contactValue(customer.path("dien_thoai").asText(), "Chưa có số điện thoại"));
        contact.add(identifiers, BorderLayout.NORTH);
        String address = customer.path("dia_chi").asText("");
        JTextArea location = new JTextArea(address.isBlank() ? "Chưa có địa chỉ" : address, 2, 0);
        location.setEditable(false);
        location.setLineWrap(true);
        location.setWrapStyleWord(true);
        location.setOpaque(false);
        location.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        location.setForeground(AdminUi.MUTED);
        location.setBorder(BorderFactory.createEmptyBorder());
        contact.add(location);
        add(contact, BorderLayout.NORTH);

        JPanel history = AdminUi.column();
        AdminUi.full(history, count);
        history.add(Box.createVerticalStrut(8));
        AdminUi.full(history, orders);
        history.add(Box.createVerticalStrut(8));
        notice.setForeground(AdminUi.MUTED);
        AdminUi.full(history, notice);
        retry.setVisible(false);
        history.add(retry);
        add(history);
        orders.message("Đang tải lịch sử đơn hàng…");
    }

    void load(ApiClient api, Runnable resized) {
        retry.setVisible(false);
        orders.message("Đang tải lịch sử đơn hàng…");
        for (var listener : retry.getActionListeners()) retry.removeActionListener(listener);
        retry.addActionListener(e -> load(api, resized));
        AdminUi.load(() -> api.allPages("/staff/customers/" + customerId + "/orders"), rows -> {
            setOrders(rows);
            resized.run();
        }, ex -> {
            orders.message("Không tải được lịch sử đơn hàng.");
            retry.setVisible(true);
            notice.setText("Bấm Thử lại để tải lại lịch sử.");
            AdminUi.refresh(this);
            resized.run();
        });
    }

    void setOrders(List<JsonNode> source) {
        List<JComponent[]> cells = new ArrayList<>();
        for (JsonNode row : source) {
            String code = row.path("ma_don").asText("");
            JButton codeButton = new JButton(shortCode(code));
            codeButton.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            codeButton.setForeground(AdminUi.GREEN);
            codeButton.setHorizontalAlignment(SwingConstants.LEFT);
            codeButton.setBorder(BorderFactory.createEmptyBorder());
            codeButton.setContentAreaFilled(false);
            codeButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            codeButton.setToolTipText("Sao chép mã: " + code);
            codeButton.getAccessibleContext().setAccessibleName("Sao chép mã đơn " + code);
            codeButton.setEnabled(!code.isBlank());
            codeButton.addActionListener(e -> {
                try { copyCode.accept(code); notice.setText("Đã sao chép mã đơn."); }
                catch (IllegalStateException | SecurityException ex) { notice.setText("Chưa sao chép được. Bấm mã đơn để thử lại."); }
            });
            String state = row.path("trang_thai").asText();
            cells.add(new JComponent[]{codeButton, AdminUi.label(AdminUi.date(row.path("ngay_dat").asText()), 12, false),
                AdminUi.label(AdminUi.money(row.path("tong_tien")), 12, true),
                AdminUi.badge(orderState(state), List.of("DA_GIAO", "HOAN_TAT").contains(state))});
        }
        orders.setRows(cells);
        count.setText("Lịch sử mua hàng · " + source.size() + " đơn");
        notice.setText(source.isEmpty() ? "Khách hàng chưa có đơn hàng." : "Chọn mã đơn để sao chép mã đầy đủ.");
        AdminUi.refresh(this);
    }

    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

    static String shortCode(String value) {
        if (value.isBlank()) return "Chưa có mã";
        return value.length() <= 23 ? value : value.substring(0, 12) + "…" + value.substring(value.length() - 7);
    }

    private static String orderState(String state) {
        return switch (state) {
            case "CHO_DUYET", "CHO_XAC_NHAN" -> "Chờ xác nhận";
            case "DANG_CHUAN_BI" -> "Đang chuẩn bị";
            case "DANG_GIAO" -> "Đang giao";
            case "DA_GIAO" -> "Đã giao";
            case "HOAN_TAT" -> "Hoàn tất";
            case "DA_HUY" -> "Đã hủy";
            case "TU_CHOI" -> "Từ chối";
            default -> state.isBlank() ? "Chưa cập nhật" : state;
        };
    }

    private static JTextField contactValue(String value, String fallback) {
        JTextField field = new JTextField(value.isBlank() ? fallback : value);
        field.setEditable(false);
        field.setBorder(BorderFactory.createEmptyBorder());
        field.setOpaque(false);
        field.setForeground(AdminUi.INK);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        field.setToolTipText(field.getText());
        return field;
    }
}
