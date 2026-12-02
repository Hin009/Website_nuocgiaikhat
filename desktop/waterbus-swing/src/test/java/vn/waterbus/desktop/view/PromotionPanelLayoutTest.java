package vn.waterbus.desktop.view;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import vn.waterbus.desktop.model.Session;
import vn.waterbus.desktop.service.ApiClient;
import javax.swing.*;
import java.awt.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class PromotionPanelLayoutTest {
    @Test void asyncRowsRemainVisibleAndFiltersWaitForApplyButton() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/management/promotion-editor", exchange -> {
            var response = ApiClient.JSON.createObjectNode(); var items = response.putArray("items");
            for (String code : List.of("WATERBUS10", "EASPORT")) items.addObject().put("id", items.size() + 1).put("ma_code", code).put("ten", "Giảm giá đặc biệt").put("trang_thai", "ACTIVE").put("loai_giam", "PERCENT").put("gia_tri_giam", 20).put("bat_dau", "2026-01-01T00:00:00+07:00").put("ket_thuc", "2026-02-01T00:00:00+07:00");
            response.put("total", 2); byte[] bytes = response.toString().getBytes(StandardCharsets.UTF_8); exchange.getResponseHeaders().set("Content-Type", "application/json"); exchange.sendResponseHeaders(200, bytes.length); try (var out = exchange.getResponseBody()) { out.write(bytes); }
        }); server.start();
        try {
            ApiClient api = new ApiClient("http://127.0.0.1:" + server.getAddress().getPort()); api.setSession(new Session("test", "preview@example.test", Set.of("QUAN_TRI_VIEN"), Set.of(), null));
            AtomicReference<PromotionPanel> reference = new AtomicReference<>(); AtomicReference<Exception> failure = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> { PromotionPanel panel = new PromotionPanel(api, failure::set); panel.setSize(1120, 650); reference.set(panel); layout(panel); });
            PromotionPanel panel = reference.get(); boolean[] loaded = {false};
            for (int i = 0; i < 150; i++) { SwingUtilities.invokeAndWait(() -> loaded[0] = label(panel, "EASPORT") != null); if (loaded[0] || failure.get() != null) break; Thread.sleep(50); }
            assertNull(failure.get()); assertTrue(loaded[0], "API rows should finish loading");
            SwingUtilities.invokeAndWait(() -> {
                layout(panel); JLabel last = label(panel, "EASPORT"); assertNotNull(last);
                for (Container parent = last.getParent(); parent != null; parent = parent.getParent()) if (parent instanceof JViewport viewport) { Rectangle bounds = SwingUtilities.convertRectangle(last.getParent(), last.getBounds(), viewport); assertTrue(bounds.y >= 0 && bounds.y + bounds.height <= viewport.getHeight(), "Second row should fit its viewport after async reload"); }
                JButton add = components(panel).stream().filter(c -> c instanceof JButton b && "Thêm mã khuyến mãi".equals(b.getText())).map(c -> (JButton)c).findFirst().orElseThrow(); assertTrue(add.getWidth() >= add.getFontMetrics(add.getFont()).stringWidth(add.getText()) + add.getIcon().getIconWidth() + add.getIconTextGap() + add.getInsets().left + add.getInsets().right, "Add button must fit both icon and full text");
                JButton apply = components(panel).stream().filter(c -> c instanceof JButton b && "Lọc".equals(b.getText())).map(c -> (JButton)c).findFirst().orElseThrow();
                JTextField search = components(panel).stream().filter(c -> c instanceof JTextField).map(c -> (JTextField)c).findFirst().orElseThrow(); search.setText("easport"); assertNotNull(label(panel, "WATERBUS10")); apply.doClick(); assertNull(label(panel, "WATERBUS10")); assertNotNull(label(panel, "EASPORT"));
                search.setText("giam gia dac biet"); assertNull(label(panel, "WATERBUS10")); apply.doClick(); assertNotNull(label(panel, "WATERBUS10")); assertNotNull(label(panel, "EASPORT"));
                JComboBox<?> status = components(panel).stream().filter(c -> c instanceof JComboBox<?>).map(c -> (JComboBox<?>)c).findFirst().orElseThrow(); status.setSelectedIndex(2); assertNotNull(label(panel, "EASPORT")); apply.doClick(); assertNotNull(label(panel, "Chưa có mã khuyến mãi phù hợp"));
                status.setSelectedIndex(0); assertNull(label(panel, "EASPORT")); apply.doClick(); layout(panel); assertNotNull(label(panel, "EASPORT"));
            });
        } finally { server.stop(0); }
    }
    private static JLabel label(Component parent, String value) { return components(parent).stream().filter(c -> c instanceof JLabel l && value.equals(l.getText())).map(c -> (JLabel)c).findFirst().orElse(null); }
    private static List<Component> components(Component root) { List<Component> result = new ArrayList<>(); result.add(root); if (root instanceof Container container) for (Component child : container.getComponents()) result.addAll(components(child)); return result; }
    private static void layout(Component root) { if (root instanceof Container container) { container.doLayout(); for (Component child : container.getComponents()) layout(child); } }
}
