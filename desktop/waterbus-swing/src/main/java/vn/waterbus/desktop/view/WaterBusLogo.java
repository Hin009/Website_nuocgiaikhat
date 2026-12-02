package vn.waterbus.desktop.view;

import javax.swing.Icon;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Small vector logo matching the web app's w-and-leaf mark. */
final class WaterBusLogo implements Icon {
    private static final Color GREEN = new Color(25, 60, 47);
    private static final Color MINT = new Color(222, 242, 159);
    private final int size;

    WaterBusLogo(int size) { this.size = size; }
    @Override public int getIconWidth() { return size; }
    @Override public int getIconHeight() { return size; }

    @Override public void paintIcon(java.awt.Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(GREEN);
        g.fillRoundRect(x, y, size, size, size / 3, size / 3);
        int fontSize = Math.max(20, size * 66 / 100);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fontSize));
        g.setColor(MINT);
        FontMetrics metrics = g.getFontMetrics();
        String mark = "w";
        int markX = x + (size - metrics.stringWidth(mark)) / 2 - size / 18;
        int markY = y + (size - metrics.getHeight()) / 2 + metrics.getAscent() - size / 14;
        g.drawString(mark, markX, markY);
        int leafX = x + size * 57 / 100;
        int leafY = y + size * 12 / 100;
        g.rotate(-0.48, leafX + size * 12 / 100.0, leafY + size * 7 / 100.0);
        g.fillOval(leafX, leafY, size * 25 / 100, size * 13 / 100);
        g.setColor(new Color(25, 60, 47, 170));
        g.drawLine(leafX + size / 20, leafY + size / 15, leafX + size / 4, leafY + size / 10);
        g.dispose();
    }

    static BufferedImage image(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        new WaterBusLogo(size).paintIcon(null, g, 0, 0);
        g.dispose();
        return image;
    }
}
