package vn.waterbus.desktop.view;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/** A content-sized table with real Swing controls in each row and horizontal overflow. */
final class AdminTable extends JPanel {
    private final String[] names;
    private final int[] widths;
    private final JPanel rows=AdminUi.column(), table=new JPanel(new BorderLayout());
    private final JScrollPane horizontal;
    private final JPanel heading;
    private final boolean compact;
    AdminTable(String[] names,int... widths) {
        this(false,names,widths);
    }
    AdminTable(boolean compact,String[] names,int... widths) {
        super(new BorderLayout()); this.names=names; this.widths=widths; this.compact=compact; setOpaque(false);
        JComponent[] labels=new JComponent[names.length]; for(int i=0;i<names.length;i++) { labels[i]=AdminUi.label(names[i],11,false); labels[i].setForeground(AdminUi.MUTED); }
        heading=grid(labels,true); table.setOpaque(false); if(!compact)table.add(heading,BorderLayout.NORTH); table.add(rows);
        horizontal=new JScrollPane(table,compact?JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED:JScrollPane.VERTICAL_SCROLLBAR_NEVER,JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED); if(compact)horizontal.setColumnHeaderView(heading); horizontal.setBorder(BorderFactory.createEmptyBorder()); horizontal.getViewport().setBackground(Color.WHITE); horizontal.setOpaque(false); horizontal.getHorizontalScrollBar().setUnitIncrement(25); horizontal.getVerticalScrollBar().setUnitIncrement(42); AdminUi.styleScroll(horizontal); add(horizontal);
    }
    void setRows(List<JComponent[]> values) { rows.removeAll(); for(JComponent[] cells:values) rows.add(grid(cells,false)); if(values.isEmpty()) { JLabel empty=AdminUi.label("Không có dữ liệu phù hợp",14,false); empty.setBorder(new EmptyBorder(36,24,36,24)); rows.add(empty); } resize(); }
    void addDetail(JComponent view) { rows.add(view); resize(); }
    void message(String text) { rows.removeAll(); JLabel message=AdminUi.label(text,13,false); message.setBorder(new EmptyBorder(28,24,28,24)); rows.add(message); resize(); }
    private JPanel grid(JComponent[] cells,boolean header) {
        JPanel row=new JPanel(new GridBagLayout()); row.setAlignmentX(LEFT_ALIGNMENT); row.setBackground(header?new Color(249,250,246):Color.WHITE); row.setBorder(BorderFactory.createMatteBorder(header?1:0,0,1,0,AdminUi.LINE));
        for(int i=0;i<cells.length;i++) { GridBagConstraints c=new GridBagConstraints(); c.gridx=i; c.weightx=widths[i]; c.fill=GridBagConstraints.HORIZONTAL; c.anchor=GridBagConstraints.WEST; int vertical=compact?10:header?14:18; c.insets=new Insets(vertical,i==0?(compact?12:22):10,vertical,i==cells.length-1?(compact?12:22):8); Dimension size=new Dimension(widths[i]-c.insets.left-c.insets.right,cells[i].getPreferredSize().height); cells[i].setMinimumSize(size); cells[i].setPreferredSize(size); row.add(cells[i],c); }
        return row;
    }
    private void resize() {
        int height=0,width=0; for(Component child:rows.getComponents()) { height+=child.getPreferredSize().height; width=Math.max(width,child.getPreferredSize().width); }
        rows.setPreferredSize(new Dimension(width,height)); rows.invalidate(); Dimension head=heading.getPreferredSize(); table.setPreferredSize(new Dimension(Math.max(head.width,width),(compact?0:head.height)+height)); int visibleHeight=height; if(compact){visibleHeight=0;for(int i=0;i<Math.min(5,rows.getComponentCount());i++)visibleHeight+=rows.getComponent(i).getPreferredSize().height;} horizontal.setPreferredSize(new Dimension(0,head.height+visibleHeight+(compact?10:18)));
        setMaximumSize(new Dimension(Integer.MAX_VALUE,getPreferredSize().height));
        for(Container parent=getParent();parent!=null;parent=parent.getParent()) { parent.invalidate(); if(parent.getLayout() instanceof BoxLayout box) box.invalidateLayout(parent); }
        revalidate(); repaint();
    }
}
