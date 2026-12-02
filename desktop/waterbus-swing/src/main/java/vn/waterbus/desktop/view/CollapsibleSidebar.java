package vn.waterbus.desktop.view;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Collapses labels while retaining the navigation icons, actions and selection. */
final class CollapsibleSidebar extends JPanel {
    static final int EXPANDED_WIDTH=240,COMPACT_WIDTH=80;
    private record ButtonState(JButton button,String text,Border border,int alignment,int gap) {}
    private final List<ButtonState> buttons=new ArrayList<>();
    private final List<JComponent> expandedOnly=new ArrayList<>();
    private JPanel brand;
    private JComponent logo,wordmark;
    private Border brandBorder;
    private JScrollPane scroll;
    private boolean collapsed;

    void registerButton(JButton button,String accessibleName){
        buttons.add(new ButtonState(button,button.getText(),button.getBorder(),button.getHorizontalAlignment(),button.getIconTextGap()));
        button.setToolTipText(accessibleName);button.getAccessibleContext().setAccessibleName(accessibleName);
    }
    void registerExpandedOnly(JComponent component){expandedOnly.add(component);}
    void registerBrand(JPanel brand,JComponent logo,JComponent wordmark){this.brand=brand;this.logo=logo;this.wordmark=wordmark;brandBorder=brand.getBorder();}
    void bind(JScrollPane scroll){this.scroll=scroll;setCollapsed(false);}
    boolean isCollapsed(){return collapsed;}
    void setCollapsed(boolean compact){
        collapsed=compact;
        for(JComponent component:expandedOnly)component.setVisible(!compact);
        for(ButtonState state:buttons){JButton button=state.button();button.setText(compact?"":state.text());button.setHorizontalAlignment(compact?SwingConstants.CENTER:state.alignment());button.setIconTextGap(compact?0:state.gap());button.setBorder(compact?new EmptyBorder(13,8,13,8):state.border());button.setMinimumSize(new Dimension(0,button.getPreferredSize().height));}
        if(brand!=null){brand.remove(logo);brand.remove(wordmark);brand.setBorder(compact?new EmptyBorder(25,8,27,8):brandBorder);brand.add(logo,compact?BorderLayout.CENTER:BorderLayout.WEST);if(!compact)brand.add(wordmark,BorderLayout.CENTER);}
        int width=compact?COMPACT_WIDTH:EXPANDED_WIDTH;
        setPreferredSize(new Dimension(width,getLayout().preferredLayoutSize(this).height));
        if(scroll!=null){scroll.setPreferredSize(new Dimension(width,0));scroll.setVisible(true);scroll.getViewport().setViewPosition(new Point(0,0));scroll.revalidate();}
        revalidate();repaint();
    }
}
