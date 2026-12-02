package vn.waterbus.desktop.view;

import javax.swing.*;
import java.awt.*;

final class FilterBar extends JPanel {
    FilterBar(int alignment,int horizontal,int vertical){super(new WrapLayout(alignment,horizontal,vertical));setOpaque(false);setAlignmentX(LEFT_ALIGNMENT);}
    @Override public Dimension getMaximumSize(){return new Dimension(Integer.MAX_VALUE,getPreferredSize().height);}
    @Override public void setBounds(int x,int y,int width,int height){boolean changed=getWidth()!=width;super.setBounds(x,y,width,height);if(changed)AdminUi.invalidateHierarchy(this);}
}
