package vn.waterbus.desktop.view;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import vn.waterbus.desktop.service.ApiClient;
import javax.swing.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class DialogLayoutTest {
    @Test void dialogFitsSmallAndSecondaryScreensWithoutIncreasingScale() {
        for (Rectangle usable : List.of(new Rectangle(0, 0, 854, 440), new Rectangle(-1280, 30, 1280, 690))) {
            Rectangle bounds = DialogUi.fitBounds(usable, new Rectangle(-300, -200, 1920, 1080), new Dimension(640, 620));
            assertTrue(usable.contains(bounds), "The full dialog must stay within the available screen");
            assertTrue(bounds.width <= 640);
            assertTrue(bounds.height <= 620);
        }
        Rectangle small = DialogUi.fitBounds(new Rectangle(0, 0, 1920, 1040), new Rectangle(100, 80, 1000, 700), new Dimension(560, 310));
        assertEquals(new Dimension(560, 310), small.getSize(), "Short forms must keep their compact size");
    }

    @Test void longEditorKeepsActionsVisibleAndValuesWhenResized() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            DialogUi.Shell shell = new DialogUi.Shell("Chỉnh sửa sản phẩm", "Kiểm tra thông tin trước khi lưu.");
            JTextField name = new JTextField("Trà đào");
            AdminUi.input(name);
            shell.addSection(AdminUi.field("Tên sản phẩm", name));
            for (int i = 0; i < 10; i++) shell.addSection(AdminUi.form("Thông tin " + i, new JTextField("Giá trị"), "Quy cách " + i, new JTextField("Chai")));
            shell.addSection(DialogUi.note("Thông tin ghi chú dài cần xuống dòng theo chiều rộng cửa sổ để có thể đọc đầy đủ khi chỉnh sửa sản phẩm."));
            shell.setSize(640, 500);
            layout(shell);
            assertFalse(shell.feedback.isVisible(), "Blank feedback must not reserve footer space");
            JScrollPane scroll = (JScrollPane)((BorderLayout)shell.getLayout()).getLayoutComponent(BorderLayout.CENTER);
            assertTrue(scroll.getVerticalScrollBar().isVisible());
            assertTrue(scroll.getViewport().getHeight() > 200);
            Rectangle save = SwingUtilities.convertRectangle(shell.save.getParent(), shell.save.getBounds(), shell);
            assertTrue(new Rectangle(0, 0, 640, 500).contains(save));
            shell.feedback.setText("Vui lòng kiểm tra số lượng.");
            shell.setSize(540, 380);
            layout(shell);
            assertTrue(shell.feedback.isVisible());
            assertEquals("Trà đào", name.getText());
            save = SwingUtilities.convertRectangle(shell.save.getParent(), shell.save.getBounds(), shell);
            assertTrue(new Rectangle(0, 0, 540, 380).contains(save));
            snapshot(shell, "compact-editor");
        });
    }

    @Test void customerHistoryBoundsRowsPinsHeadingAndCopiesFullCodes() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JsonNode customer = ApiClient.JSON.createObjectNode().put("id", 1).put("email", "khach@example.test")
                .put("dien_thoai", "0901234567").put("dia_chi", "123 Đường Nguyễn Huệ, Thành phố Hồ Chí Minh");
            AtomicReference<String> copied = new AtomicReference<>();
            CustomerHistoryPanel panel = new CustomerHistoryPanel(customer, copied::set);
            List<JsonNode> orders = new ArrayList<>();
            for (int i = 0; i < 20; i++) orders.add(ApiClient.JSON.createObjectNode().put("ma_don", "DH-e5833b34-f891-43e6-b36b-ab87e230000" + i)
                .put("ngay_dat", "2026-12-01").put("tong_tien", 50000).put("trang_thai", i % 2 == 0 ? "DA_GIAO" : "DA_HUY"));
            panel.setOrders(orders);
            DialogUi.Shell shell = new DialogUi.Shell("Nguyễn Minh An", "Thông tin liên hệ và lịch sử mua sắm.");
            shell.save.setVisible(false);
            shell.cancel.setText("Đóng");
            shell.addSection(panel);
            shell.setSize(640, 600);
            layout(shell);
            AdminTable table = components(panel).stream().filter(c -> c instanceof AdminTable).map(c -> (AdminTable)c).findFirst().orElseThrow();
            JScrollPane scroll = components(table).stream().filter(c -> c instanceof JScrollPane).map(c -> (JScrollPane)c).findFirst().orElseThrow();
            assertTrue(table.getPreferredSize().height < 400, "A long history must not expand the whole dialog");
            assertTrue(scroll.getVerticalScrollBar().isVisible());
            assertNotNull(scroll.getColumnHeader());
            assertTrue(scroll.getColumnHeader().getHeight() > 20);
            assertFalse(scroll.getHorizontalScrollBar().isVisible(), "Four columns should fit the compact history dialog");
            JScrollPane outer = (JScrollPane)((BorderLayout)shell.getLayout()).getLayoutComponent(BorderLayout.CENTER);
            assertFalse(outer.getVerticalScrollBar().isVisible(), "Only the order list should scroll in a normally sized history dialog");
            JButton first = components(table).stream().filter(c -> c instanceof JButton b && b.getToolTipText() != null && b.getToolTipText().startsWith("Sao chép mã:"))
                .map(c -> (JButton)c).findFirst().orElseThrow();
            assertTrue(first.getText().length() < orders.get(0).path("ma_don").asText().length());
            first.doClick();
            assertEquals(orders.get(0).path("ma_don").asText(), copied.get());
            scroll.getVerticalScrollBar().setValue(160);
            layout(shell);
            assertEquals(0, scroll.getColumnHeader().getViewPosition().y);
            assertTrue(panel.getMaximumSize().height >= panel.getPreferredSize().height, "Async rows must not retain the loading placeholder height");
            scroll.getVerticalScrollBar().setValue(0);
            layout(shell);
            snapshot(shell, "customer-history");
            panel.setOrders(List.of());
            layout(shell);
            assertFalse(components(table).contains(first));
            assertTrue(components(panel).stream().anyMatch(c -> c instanceof JLabel l && "Khách hàng chưa có đơn hàng.".equals(l.getText())));
        });
    }

    private static void layout(Container container) {
        for (int pass = 0; pass < 3; pass++) layoutOnce(container);
    }
    private static void layoutOnce(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) if (child instanceof Container parent) layoutOnce(parent);
    }
    private static List<Component> components(Component root) {
        List<Component> result = new ArrayList<>();
        result.add(root);
        if (root instanceof Container parent) for (Component child : parent.getComponents()) result.addAll(components(child));
        return result;
    }
    private static void snapshot(JComponent panel, String name) {
        if (!Boolean.getBoolean("waterbus.preview")) return;
        try {
            Path directory = Path.of("desktop/waterbus-swing/target/dialog-preview");
            Files.createDirectories(directory);
            BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            panel.printAll(graphics);
            graphics.dispose();
            ImageIO.write(image, "png", directory.resolve(name + ".png").toFile());
        } catch (Exception ex) { throw new RuntimeException(ex); }
    }
}
