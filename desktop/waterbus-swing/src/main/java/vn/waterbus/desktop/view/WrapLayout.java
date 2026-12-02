package vn.waterbus.desktop.view;

import java.awt.*;

/** Lets filter toolbars wrap when the desktop window is narrow. */
final class WrapLayout extends FlowLayout {
    WrapLayout(int align,int horizontal,int vertical){super(align,horizontal,vertical);}
    @Override public Dimension preferredLayoutSize(Container target){return size(target,false);}
    @Override public Dimension minimumLayoutSize(Container target){return size(target,true);}
    private Dimension size(Container target,boolean minimum){synchronized(target.getTreeLock()){int width=target.getWidth();for(Container parent=target.getParent();width<=0&&parent!=null;parent=parent.getParent())width=parent.getWidth();if(width<=0)width=Integer.MAX_VALUE;Insets insets=target.getInsets();int available=Math.max(1,width-insets.left-insets.right-2*getHgap()),rowWidth=0,rowHeight=0,totalWidth=0,totalHeight=0;for(Component child:target.getComponents())if(child.isVisible()){Dimension d=minimum?child.getMinimumSize():child.getPreferredSize();if(rowWidth>0&&rowWidth+getHgap()+d.width>available){totalWidth=Math.max(totalWidth,rowWidth);totalHeight+=rowHeight+getVgap();rowWidth=0;rowHeight=0;}if(rowWidth>0)rowWidth+=getHgap();rowWidth+=d.width;rowHeight=Math.max(rowHeight,d.height);}totalWidth=Math.max(totalWidth,rowWidth);totalHeight+=rowHeight;return new Dimension(totalWidth+insets.left+insets.right+2*getHgap(),totalHeight+insets.top+insets.bottom+2*getVgap());}}
}
