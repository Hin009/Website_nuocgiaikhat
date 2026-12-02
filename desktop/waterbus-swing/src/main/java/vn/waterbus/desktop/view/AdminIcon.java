package vn.waterbus.desktop.view;

import javax.swing.*;
import java.awt.*;

/** Small vector icons, independent of installed symbol fonts. */
final class AdminIcon implements Icon {
    private final String name;
    AdminIcon(String name) { this.name=name; }
    public int getIconWidth() { return 20; }
    public int getIconHeight() { return 20; }
    public void paintIcon(Component c,Graphics graphics,int x,int y) {
        Graphics2D g=(Graphics2D)graphics.create(); g.translate(x,y); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON); g.setColor(c.getForeground()); g.setStroke(new BasicStroke(1.6f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        switch(name) {
            case "dashboard" -> { g.drawRoundRect(2,2,6,7,2,2); g.drawRoundRect(12,2,6,4,2,2); g.drawRoundRect(2,13,6,5,2,2); g.drawRoundRect(12,10,6,8,2,2); }
            case "package" -> { g.drawPolygon(new int[]{3,10,17,17,10,3},new int[]{5,2,5,14,18,14},6); g.drawLine(3,5,10,9); g.drawLine(17,5,10,9); g.drawLine(10,9,10,18); g.drawLine(7,4,14,7); }
            case "category" -> { g.drawPolygon(new int[]{10,6,14},new int[]{2,8,8},3); g.drawOval(2,12,6,6); g.drawRoundRect(12,12,6,6,1,1); }
            case "supplier" -> { g.drawRoundRect(4,2,11,16,2,2); g.drawLine(1,18,19,18); for(int i=5;i<14;i+=4) { g.drawLine(7,i,9,i); g.drawLine(11,i,12,i); } }
            case "promotion" -> { g.drawPolygon(new int[]{5,10,15,18,15,10,5,2},new int[]{3,1,3,9,16,19,16,9},8); g.drawLine(7,13,13,7); g.drawOval(6,6,2,2); g.drawOval(12,12,2,2); }
            case "orders" -> { g.drawRoundRect(2,5,16,13,2,2); g.drawLine(2,9,18,9); g.drawArc(6,5,8,8,180,180); }
            case "truck" -> { g.drawRect(1,4,11,11); g.drawPolygon(new int[]{12,16,19,19,12},new int[]{8,8,12,15,15},5); g.drawOval(4,14,4,4); g.drawOval(14,14,4,4); }
            case "users", "account" -> { g.drawOval(6,2,7,7); g.drawArc(3,11,14,14,0,180); g.drawArc(13,3,6,6,260,230); g.drawArc(13,11,7,12,0,90); }
            case "reports" -> { g.drawLine(2,18,18,18); g.drawLine(2,18,2,3); g.drawLine(6,16,6,11); g.drawLine(11,16,11,7); g.drawLine(16,16,16,3); }
            case "edit" -> { g.drawPolygon(new int[]{3,12,17,8,2},new int[]{12,3,8,17,18},5); g.drawLine(11,4,16,9); }
            case "delete" -> { g.drawLine(3,5,17,5); g.drawLine(7,2,13,2); g.drawRoundRect(5,5,10,13,2,2); g.drawLine(8,8,8,15); g.drawLine(12,8,12,15); }
            case "lock" -> { g.drawRoundRect(4,8,12,10,2,2); g.drawArc(6,1,8,12,0,180); g.drawLine(10,12,10,15); }
            case "eye" -> { g.drawOval(2,5,16,10); g.drawOval(7,7,6,6); }
            case "plus" -> { g.drawLine(10,3,10,17); g.drawLine(3,10,17,10); }
            case "sidebar-collapse", "sidebar-expand" -> { g.drawRoundRect(2,2,16,16,2,2); g.drawLine(7,2,7,18); if(name.equals("sidebar-collapse")){g.drawLine(14,6,10,10);g.drawLine(10,10,14,14);}else{g.drawLine(11,6,15,10);g.drawLine(15,10,11,14);} }
            case "logout" -> { g.drawLine(9,3,3,3); g.drawLine(3,3,3,17); g.drawLine(3,17,9,17); g.drawLine(8,10,18,10); g.drawLine(14,6,18,10); g.drawLine(18,10,14,14); }
            default -> { g.drawRoundRect(3,3,14,14,3,3); g.drawLine(7,7,13,7); g.drawLine(7,11,13,11); }
        }
        g.dispose();
    }
}
