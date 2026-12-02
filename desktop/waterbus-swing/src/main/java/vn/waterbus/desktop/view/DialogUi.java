package vn.waterbus.desktop.view;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.View;
import java.awt.*;

/** Compact dialog chrome and sizing in the screen's logical coordinates. */
final class DialogUi {
    private DialogUi() {}

    static JPanel header(String title, String description) {
        JPanel panel = AdminUi.column();
        panel.setBorder(new EmptyBorder(18, 20, 14, 20));
        JLabel heading = note(title);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 20f));
        heading.setForeground(AdminUi.INK);
        panel.add(heading);
        if (!description.isBlank()) {
            panel.add(Box.createVerticalStrut(6));
            panel.add(note(description));
        }
        return panel;
    }

    static JLabel note(String text) { return new WrappedLabel("<html>" + AdminUi.escape(text).replace("\n", "<br>") + "</html>"); }

    static void collapseWhenBlank(JLabel label) {
        label.setVisible(!label.getText().isBlank());
        label.addPropertyChangeListener("text", e -> {
            label.setVisible(!label.getText().isBlank());
            if (label.getParent() != null) { label.getParent().revalidate(); label.getParent().repaint(); }
        });
    }

    private static final class WrappedLabel extends JLabel {
        WrappedLabel(String text) {
            super(text);
            setFont(new Font("Segoe UI", Font.PLAIN, 12));
            setForeground(AdminUi.MUTED);
            setAlignmentX(LEFT_ALIGNMENT);
            addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override public void componentResized(java.awt.event.ComponentEvent e) { revalidate(); }
            });
        }
        @Override public Dimension getPreferredSize() {
            int width = getWidth();
            for (Container p = getParent(); width <= 0 && p != null; p = p.getParent()) width = p.getWidth() - p.getInsets().left - p.getInsets().right;
            if (width <= 0) width = 520;
            if (getClientProperty(BasicHTML.propertyKey) instanceof View view) {
                view.setSize(width, 0);
                return new Dimension(width, (int)Math.ceil(view.getPreferredSpan(View.Y_AXIS)));
            }
            return super.getPreferredSize();
        }
        @Override public Dimension getMinimumSize() { return new Dimension(0, getPreferredSize().height); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    }

    static final class Shell extends JPanel {
        final JPanel body = AdminUi.body(), footer = AdminUi.actions();
        final JLabel feedback = AdminUi.label(" ", 12, false);
        final JButton save = AdminUi.button("Lưu thay đổi", true), cancel = AdminUi.button("Hủy", false);

        Shell(String title, String description) {
            super(new BorderLayout());
            setBackground(Color.WHITE);
            add(header(title, description), BorderLayout.NORTH);
            body.setOpaque(true);
            body.setBackground(Color.WHITE);
            body.setBorder(new EmptyBorder(0, 20, 12, 20));
            add(AdminUi.scroll(body));
            JPanel bottom = new JPanel(new BorderLayout(0, 8));
            bottom.setBackground(Color.WHITE);
            bottom.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, AdminUi.LINE), new EmptyBorder(10, 20, 12, 20)));
            feedback.setForeground(new Color(154, 73, 55));
            collapseWhenBlank(feedback);
            bottom.add(feedback, BorderLayout.NORTH);
            footer.setLayout(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            footer.add(cancel);
            footer.add(save);
            bottom.add(footer);
            add(bottom, BorderLayout.SOUTH);
        }

        void addSection(JComponent section) {
            if (section instanceof JLabel label && label.getText().startsWith("<html>")) {
                WrappedLabel wrapped = new WrappedLabel(label.getText());
                wrapped.setFont(label.getFont());
                wrapped.setForeground(label.getForeground());
                section = wrapped;
            }
            AdminUi.full(body, section);
            body.add(Box.createVerticalStrut(12));
        }
    }

    static void fit(JDialog dialog, int width, int maximumHeight) {
        Window owner = dialog.getOwner();
        GraphicsConfiguration config = owner == null ? dialog.getGraphicsConfiguration() : owner.getGraphicsConfiguration();
        Rectangle usable = new Rectangle(config.getBounds());
        Insets screen = Toolkit.getDefaultToolkit().getScreenInsets(config);
        usable.x += screen.left;
        usable.y += screen.top;
        usable.width -= screen.left + screen.right;
        usable.height -= screen.top + screen.bottom;
        Rectangle anchor = owner == null ? usable : owner.getBounds();
        int availableWidth = Math.min(width, Math.max(1, anchor.width - 40));
        Rectangle limit = fitBounds(usable, anchor, new Dimension(availableWidth, maximumHeight));
        if (!dialog.isDisplayable()) dialog.pack();
        dialog.setMinimumSize(new Dimension(0, 0));
        dialog.setSize(limit.getSize());
        dialog.validate();
        layout(dialog.getContentPane());
        Insets border = dialog.getInsets();
        int height = Math.max(220, dialog.getContentPane().getPreferredSize().height + border.top + border.bottom);
        Rectangle bounds = fitBounds(usable, anchor, new Dimension(limit.width, Math.min(height, maximumHeight)));
        dialog.setMinimumSize(new Dimension(Math.min(480, bounds.width), Math.min(220, bounds.height)));
        dialog.setBounds(bounds);
    }

    static Rectangle fitBounds(Rectangle usable, Rectangle owner, Dimension requested) {
        int margin = 16;
        int width = Math.min(Math.max(1, requested.width), Math.max(1, usable.width - margin * 2));
        int height = Math.min(Math.max(1, requested.height), Math.max(1, usable.height - margin * 2));
        int x = Math.max(usable.x + margin, Math.min(owner.x + (owner.width - width) / 2, usable.x + usable.width - margin - width));
        int y = Math.max(usable.y + margin, Math.min(owner.y + (owner.height - height) / 2, usable.y + usable.height - margin - height));
        return new Rectangle(x, y, width, height);
    }

    private static void layout(Container parent) {
        parent.doLayout();
        for (Component child : parent.getComponents()) if (child instanceof Container container) layout(container);
    }
}
