package vn.waterbus.desktop.app;

import vn.waterbus.desktop.controller.LoginController;
import vn.waterbus.desktop.service.ApiClient;
import vn.waterbus.desktop.view.LoginFrame;

import javax.swing.*;
import java.awt.*;
import java.io.InputStream;
import java.util.Properties;

public final class WaterBusDesktop {
    private WaterBusDesktop() {}
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
            Font interfaceFont = new Font("Segoe UI", Font.PLAIN, 12);
            for (String key : new String[]{"Label.font", "Button.font", "TextField.font", "TextArea.font", "PasswordField.font", "ComboBox.font", "Spinner.font", "CheckBox.font", "Table.font", "TableHeader.font"}) UIManager.put(key, interfaceFont);
            Color ink = new Color(38, 62, 51);
            Color page = new Color(246, 247, 243);
            UIManager.put("Panel.background", page);
            UIManager.put("Label.foreground", ink);
            UIManager.put("Button.background", Color.WHITE);
            UIManager.put("Button.foreground", new Color(32, 76, 59));
            UIManager.put("Button.font", new Font("Segoe UI", Font.PLAIN, 12));
            UIManager.put("TextField.background", Color.WHITE);
            UIManager.put("TextField.foreground", ink);
            UIManager.put("PasswordField.background", Color.WHITE);
            UIManager.put("PasswordField.foreground", ink);
            UIManager.put("Table.background", Color.WHITE);
            UIManager.put("Table.foreground", ink);
            UIManager.put("Table.gridColor", new Color(232, 236, 228));
            UIManager.put("Table.selectionBackground", new Color(224, 235, 207));
            UIManager.put("Table.selectionForeground", ink);
            UIManager.put("TableHeader.background", new Color(240, 243, 236));
            UIManager.put("TableHeader.foreground", new Color(101, 118, 90));
            Properties properties = new Properties();
            try (InputStream in = WaterBusDesktop.class.getResourceAsStream("/desktop.properties")) { if (in != null) properties.load(in); } catch (Exception ignored) { }
            String base = System.getenv().getOrDefault("WATERBUS_API_BASE_URL", properties.getProperty("api.baseUrl", "http://127.0.0.1:8080/api/v1"));
            ApiClient api = new ApiClient(base);
            new LoginFrame(new LoginController(api), api).setVisible(true);
        });
    }
}
