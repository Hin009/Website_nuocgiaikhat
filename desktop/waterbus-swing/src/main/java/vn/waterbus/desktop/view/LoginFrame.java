package vn.waterbus.desktop.view;

import vn.waterbus.desktop.controller.LoginController;
import vn.waterbus.desktop.service.ApiClient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;

public final class LoginFrame extends JFrame {
    private static final Color GREEN = new Color(25, 60, 47);
    private static final Color PAGE = new Color(246, 247, 243);
    private final LoginController controller;
    private final ApiClient api;
    private final JTextField email = new JTextField(25);
    private final JPasswordField password = new JPasswordField(25);
    private final JButton submit = new JButton("Đăng nhập");
    private final JLabel status = new JLabel(" ");

    public LoginFrame(LoginController controller, ApiClient api) {
        super("WaterBus · Đăng nhập"); this.controller = controller; this.api = api;
        setIconImage(WaterBusLogo.image(64));
        setDefaultCloseOperation(EXIT_ON_CLOSE); setSize(440, 390); setResizable(false); setLocationRelativeTo(null);
        JPanel root = new JPanel(new BorderLayout(0, 20)); root.setBorder(new EmptyBorder(25, 34, 26, 34)); root.setBackground(PAGE);
        JPanel heading = new JPanel(); heading.setOpaque(false); heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel logo = new JLabel("waterbus.", new WaterBusLogo(42), SwingConstants.CENTER); logo.setAlignmentX(Component.CENTER_ALIGNMENT); logo.setIconTextGap(11); logo.setForeground(GREEN); logo.setFont(logo.getFont().deriveFont(Font.BOLD, 25f));
        JLabel tagline = new JLabel("TƯƠI MÁT MỖI NGÀY", SwingConstants.CENTER); tagline.setAlignmentX(Component.CENTER_ALIGNMENT); tagline.setForeground(new Color(123, 145, 96)); tagline.setFont(tagline.getFont().deriveFont(Font.BOLD, 9f));
        JLabel subtitle = new JLabel("Đăng nhập vào không gian quản lý", SwingConstants.CENTER); subtitle.setAlignmentX(Component.CENTER_ALIGNMENT); subtitle.setForeground(new Color(123, 132, 126)); subtitle.setFont(subtitle.getFont().deriveFont(12f));
        heading.add(logo); heading.add(Box.createVerticalStrut(3)); heading.add(tagline); heading.add(Box.createVerticalStrut(12)); heading.add(subtitle); root.add(heading, BorderLayout.NORTH);
        JPanel fields = new JPanel(new GridLayout(5, 1, 0, 5)); fields.setOpaque(false);
        fields.add(new JLabel("Email")); fields.add(email); fields.add(new JLabel("Mật khẩu")); fields.add(password); fields.add(status);
        status.setForeground(new Color(170, 45, 45)); root.add(fields, BorderLayout.CENTER);
        submit.addActionListener(e -> signIn()); JPanel foot = new JPanel(new BorderLayout()); foot.setOpaque(false);
        submit.setUI(new BasicButtonUI()); submit.setBackground(GREEN); submit.setForeground(Color.WHITE); submit.setOpaque(true); submit.setContentAreaFilled(true); submit.setBorderPainted(false); submit.setFocusPainted(false); submit.setBorder(new EmptyBorder(12, 14, 12, 14));
        foot.add(submit, BorderLayout.CENTER); root.add(foot, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(submit); setContentPane(root);
    }

    private void signIn() {
        submit.setEnabled(false); status.setForeground(new Color(90, 100, 115)); status.setText("Đang kết nối...");
        String user = email.getText().trim(); char[] secret = password.getPassword();
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() { controller.login(user, secret); return null; }
            @Override protected void done() {
                java.util.Arrays.fill(secret, '\0'); submit.setEnabled(true);
                try { get(); dispose(); new MainFrame(api).setVisible(true); }
                catch (Exception ex) { Throwable cause = ex.getCause() == null ? ex : ex.getCause(); status.setText(cause.getMessage()); password.setText(""); }
            }
        }.execute();
    }
}
