package vn.waterbus.desktop.view;

import javax.swing.*;
import java.awt.*;

/** Summary cards reflow into fewer columns before their text becomes cramped. */
final class AdaptiveGrid extends JPanel {
    AdaptiveGrid(int maxColumns,int minWidth,int gap) {
        setOpaque(false);setAlignmentX(LEFT_ALIGNMENT);
        setLayout(new LayoutManager(){public void addLayoutComponent(String name,Component c){}public void removeLayoutComponent(Component c){}
            private int width(Container parent){for(Container p=parent.getParent();p!=null;p=p.getParent())if(p instanceof JViewport&&p.getWidth()>0)return p.getWidth();int w=parent.getWidth();for(Container p=parent.getParent();w<=0&&p!=null;p=p.getParent())w=p.getWidth();return w<=0?maxColumns*minWidth+(maxColumns-1)*gap:w;}
            private int columns(Container parent){return Math.max(1,Math.min(maxColumns,(width(parent)+gap)/(minWidth+gap)));}
            public Dimension preferredLayoutSize(Container parent){int cols=columns(parent),height=0;for(Component child:parent.getComponents())height=Math.max(height,child.getPreferredSize().height);int rows=(parent.getComponentCount()+cols-1)/cols;return new Dimension(cols*minWidth+(cols-1)*gap,rows*height+Math.max(0,rows-1)*gap);}
            public Dimension minimumLayoutSize(Container parent){return new Dimension(minWidth,preferredLayoutSize(parent).height);}
            public void layoutContainer(Container parent){int cols=columns(parent),count=parent.getComponentCount(),rows=Math.max(1,(count+cols-1)/cols),w=(parent.getWidth()-(cols-1)*gap)/cols,h=(parent.getHeight()-(rows-1)*gap)/rows;for(int i=0;i<count;i++)parent.getComponent(i).setBounds((i%cols)*(w+gap),(i/cols)*(h+gap),w,h);}
        });
    }
    @Override public Dimension getMaximumSize(){return new Dimension(Integer.MAX_VALUE,getPreferredSize().height);}
    @Override public void setBounds(int x,int y,int width,int height){boolean changed=getWidth()!=width;super.setBounds(x,y,width,height);if(changed)AdminUi.invalidateHierarchy(this);}
}
