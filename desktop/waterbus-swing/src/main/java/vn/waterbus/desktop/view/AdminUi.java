package vn.waterbus.desktop.view;

import com.fasterxml.jackson.databind.JsonNode;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Shared visual language for the desktop administration workspace. */
final class AdminUi {
    static final Color PAGE = new Color(246,247,243), INK = new Color(38,62,51), GREEN = new Color(32,76,59), MUTED = new Color(139,153,129), LINE = new Color(226,232,219);
    private AdminUi() {}
    static JPanel column() { return PurchasePanel.stack(); }
    static JLabel label(String text, int size, boolean bold) { return PurchasePanel.label(text,size,bold); }
    static JButton button(String text, boolean primary) { return PurchasePanel.button(text,primary); }
    static JButton filterButton(Runnable apply) {
        JButton button = button("Lọc", true);
        button.setPreferredSize(new Dimension(80, 38));
        button.addActionListener(e -> apply.run());
        return button;
    }
    static JPanel card() { JPanel card=PromotionPanel.surface();card.setAlignmentX(Component.LEFT_ALIGNMENT);return card; }
    static void full(JPanel parent, JComponent child) { PurchasePanel.addFull(parent,child); }
    static void input(JComponent field) { PurchasePanel.style(field); }
    static JPanel heading(String title, String description, JComponent... actions) {
        JPanel heading = new JPanel() { @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE,getPreferredSize().height); } }; heading.setOpaque(false);
        JPanel text = column(); text.add(label(title,26,true)); text.add(Box.createVerticalStrut(9)); text.add(note(description));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT,8,2)); buttons.setOpaque(false); for (JComponent action : actions) buttons.add(action);
        heading.setLayout(new LayoutManager() {
            public void addLayoutComponent(String name,Component child) {} public void removeLayoutComponent(Component child) {}
            private int width(Container parent) { int width=parent.getWidth();for(Container p=parent.getParent();width<=0&&p!=null;p=p.getParent())width=p.getWidth();return width<=0?Integer.MAX_VALUE:width; }
            public Dimension preferredLayoutSize(Container parent) { Insets inset=parent.getInsets();Dimension a=text.getPreferredSize(),b=buttons.getPreferredSize();boolean wrap=actions.length>0&&a.width+b.width+18>width(parent)-inset.left-inset.right;return new Dimension(wrap?Math.max(a.width,b.width):a.width+b.width+18,(wrap?a.height+b.height+12:Math.max(a.height,b.height))+inset.top+inset.bottom); }
            public Dimension minimumLayoutSize(Container parent) { return new Dimension(0,preferredLayoutSize(parent).height); }
            public void layoutContainer(Container parent) { Insets inset=parent.getInsets();int w=parent.getWidth()-inset.left-inset.right;Dimension a=text.getPreferredSize(),b=buttons.getPreferredSize();boolean wrap=actions.length>0&&a.width+b.width+18>w;text.setBounds(inset.left,inset.top,wrap?w:Math.max(0,w-b.width-18),a.height);buttons.setBounds(Math.max(inset.left,parent.getWidth()-inset.right-b.width),inset.top+(wrap?a.height+12:0),Math.min(w,b.width),b.height); }
        });heading.add(text);heading.add(buttons);return heading;
    }
    static JLabel note(String text) { JLabel label = label("<html>"+escape(text).replace("\n","<br>")+"</html>",12,false); label.setForeground(MUTED); return label; }
    static String escape(String text) { return text.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;"); }
    static JPanel lines(String main, String... details) { JPanel panel=column(); panel.add(label(main,12,true)); for (String detail:details) if (detail!=null&&!detail.isBlank()) { panel.add(Box.createVerticalStrut(7)); panel.add(note(detail)); } panel.setToolTipText(main); return panel; }
    static JLabel badge(String text, boolean positive) {
        JLabel badge=new JLabel(text) { protected void paintComponent(Graphics g) { Graphics2D canvas=(Graphics2D)g.create(); canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON); canvas.setColor(positive?new Color(234,242,225):new Color(243,238,226)); canvas.fillRoundRect(0,0,getWidth(),getHeight(),18,18); canvas.dispose(); super.paintComponent(g); } };
        badge.setForeground(positive?new Color(66,111,70):new Color(136,112,69)); badge.setFont(new Font("Segoe UI",Font.PLAIN,11)); badge.setBorder(new EmptyBorder(6,10,6,10)); return badge;
    }
    static JPanel actions(JComponent... buttons) { JPanel panel=new JPanel(new FlowLayout(FlowLayout.LEFT,6,0)); panel.setOpaque(false); for(JComponent button:buttons) panel.add(button); return panel; }
    static JButton action(String text, String icon, Runnable action) { JButton button=button(text,false); if(icon!=null) { button.setIcon(new AdminIcon(icon)); button.setIconTextGap(7); } button.addActionListener(e->action.run()); return button; }
    static JButton iconButton(String tooltip,String icon,Runnable action) { JButton button=action("",icon,action); button.setPreferredSize(new Dimension(32,32)); button.setBorder(new EmptyBorder(6,6,6,6)); button.setToolTipText(tooltip); button.getAccessibleContext().setAccessibleName(tooltip); return button; }
    static JComboBox<String> combo(String... items) { JComboBox<String> combo=new JComboBox<>(items); PromotionPanel.styleCombo(combo); return combo; }
    static JPanel field(String title,JComponent input) { JPanel panel=column(); panel.add(label(title,12,false)); panel.add(Box.createVerticalStrut(8)); full(panel,input); return panel; }
    static JPanel form(Object... pairs) { JPanel panel=new JPanel(new GridLayout(0,2,18,16)); panel.setOpaque(false); for(int i=0;i<pairs.length;i+=2) { JComponent control=(JComponent)pairs[i+1]; if(control instanceof JTextField||control instanceof JTextArea) input(control); panel.add(field(pairs[i].toString(),control)); } return panel; }
    static JPanel metric(String title,String value,String note,String icon) { JPanel card=card(); card.setLayout(new BorderLayout(12,12)); card.setBorder(new EmptyBorder(18,20,18,20)); JPanel text=column(); text.add(label(title,12,false)); text.add(Box.createVerticalStrut(14)); text.add(label(value,24,true)); text.add(Box.createVerticalStrut(8)); text.add(AdminUi.note(note)); card.add(text); JLabel symbol=new JLabel(new AdminIcon(icon)); symbol.setForeground(GREEN); symbol.setVerticalAlignment(SwingConstants.TOP); card.add(symbol,BorderLayout.EAST); return card; }
    static JScrollPane scroll(JComponent view) { JScrollPane scroll=new JScrollPane(view,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER); scroll.setBorder(BorderFactory.createEmptyBorder()); scroll.setOpaque(false); scroll.getViewport().setOpaque(false); scroll.getVerticalScrollBar().setUnitIncrement(22); styleScroll(scroll); return scroll; }
    static void styleScroll(JScrollPane scroll) { for(JScrollBar bar:new JScrollBar[]{scroll.getVerticalScrollBar(),scroll.getHorizontalScrollBar()}){bar.setUI(new javax.swing.plaf.basic.BasicScrollBarUI(){protected JButton createDecreaseButton(int orientation){return zero();}protected JButton createIncreaseButton(int orientation){return zero();}private JButton zero(){JButton b=new JButton();b.setPreferredSize(new Dimension(0,0));b.setMinimumSize(new Dimension(0,0));b.setMaximumSize(new Dimension(0,0));return b;}protected void paintTrack(Graphics g,JComponent c,Rectangle bounds){g.setColor(AdminUi.PAGE);g.fillRect(bounds.x,bounds.y,bounds.width,bounds.height);}protected void paintThumb(Graphics g,JComponent c,Rectangle bounds){if(bounds.isEmpty()||!bar.isEnabled())return;Graphics2D canvas=(Graphics2D)g.create();canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);canvas.setColor(isThumbRollover()?new Color(135,155,120):new Color(181,194,169));canvas.fillRoundRect(bounds.x+1,bounds.y+1,Math.max(2,bounds.width-2),Math.max(2,bounds.height-2),8,8);canvas.dispose();}});bar.setPreferredSize(bar.getOrientation()==JScrollBar.VERTICAL?new Dimension(9,0):new Dimension(0,9));} }
    static JPanel body() { JPanel body=new PromotionPanel.PageBody(); body.setOpaque(false); body.setLayout(new BoxLayout(body,BoxLayout.Y_AXIS)); return body; }
    static String money(JsonNode node) { return PromotionPanel.money(node); }
    static String date(String raw) { if(raw==null||raw.isBlank()||raw.equals("null")) return "Chưa ghi"; try { return LocalDate.parse(raw.substring(0,10)).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); } catch(Exception ex) { return raw; } }
    static String time(String raw) { try { return PromotionPanel.instant(raw).atZone(PromotionPanel.ZONE).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")); } catch(Exception ex) { return date(raw); } }
    static String name(List<JsonNode> rows,long id,String fallback) { return rows.stream().filter(r->r.path("id").asLong()==id).map(r->r.path("ten").asText()).findFirst().orElse(fallback); }
    static <T> void load(Callable<T> work,Consumer<T> success,Consumer<Exception> error) { new SwingWorker<T,Void>() { protected T doInBackground() throws Exception { return work.call(); } protected void done() { try { success.accept(get()); } catch(Exception ex) { error.accept(ex); } } }.execute(); }
    static void refresh(JComponent view) { view.invalidate(); if(view.getLayout() instanceof BoxLayout layout) layout.invalidateLayout(view); view.revalidate(); view.repaint(); }
    static void invalidateHierarchy(Component view){for(Container parent=view.getParent();parent!=null;parent=parent.getParent()){parent.invalidate();if(parent.getLayout() instanceof BoxLayout layout)layout.invalidateLayout(parent);if(parent instanceof JComponent component)component.revalidate();if(parent instanceof JViewport)break;}}
}
