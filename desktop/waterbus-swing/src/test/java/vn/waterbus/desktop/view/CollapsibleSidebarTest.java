package vn.waterbus.desktop.view;

import org.junit.jupiter.api.Test;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class CollapsibleSidebarTest {
    @Test void compactModeKeepsIconsActionsSelectionAndAccessibleNames() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            CollapsibleSidebar sidebar=new CollapsibleSidebar();sidebar.setLayout(new BoxLayout(sidebar,BoxLayout.Y_AXIS));
            JLabel group=new JLabel("KHÔNG GIAN QUẢN LÝ");sidebar.add(group);sidebar.registerExpandedOnly(group);
            JButton category=new JButton("Loại sản phẩm",new AdminIcon("category"));category.setBorder(new EmptyBorder(13,28,13,20));category.setHorizontalAlignment(SwingConstants.LEFT);category.setIconTextGap(13);category.setBackground(new Color(58,89,65));category.setSelected(true);sidebar.add(category);sidebar.registerButton(category,"Loại sản phẩm");AtomicInteger clicks=new AtomicInteger();category.addActionListener(e->clicks.incrementAndGet());
            JScrollPane scroll=new JScrollPane(sidebar);sidebar.bind(scroll);sidebar.setCollapsed(true);
            assertTrue(sidebar.isCollapsed());assertTrue(scroll.isVisible());assertEquals(80,scroll.getPreferredSize().width);assertFalse(group.isVisible());assertEquals("",category.getText());assertNotNull(category.getIcon());assertEquals("Loại sản phẩm",category.getToolTipText());assertEquals("Loại sản phẩm",category.getAccessibleContext().getAccessibleName());assertTrue(category.isSelected());assertEquals(new Color(58,89,65),category.getBackground());category.doClick(0);assertEquals(1,clicks.get());
            sidebar.setCollapsed(false);assertEquals(240,scroll.getPreferredSize().width);assertEquals("Loại sản phẩm",category.getText());assertTrue(group.isVisible());assertEquals(SwingConstants.LEFT,category.getHorizontalAlignment());assertEquals(13,category.getIconTextGap());
        });
    }
    @Test void repeatedCollapseRestoresBrandAndReleasesWorkspaceWidth() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            CollapsibleSidebar sidebar=new CollapsibleSidebar();sidebar.setLayout(new BoxLayout(sidebar,BoxLayout.Y_AXIS));JPanel brand=new JPanel(new BorderLayout());JLabel logo=new JLabel(new WaterBusLogo(38));JPanel wordmark=new JPanel();wordmark.add(new JLabel("waterbus."));brand.add(logo,BorderLayout.WEST);brand.add(wordmark);sidebar.add(brand);sidebar.registerBrand(brand,logo,wordmark);
            JScrollPane scroll=new JScrollPane(sidebar);sidebar.bind(scroll);JPanel root=new JPanel(new BorderLayout());JPanel workspace=new JPanel();root.add(scroll,BorderLayout.WEST);root.add(workspace);root.setSize(1000,660);
            for(int i=0;i<10;i++){sidebar.setCollapsed(true);root.doLayout();assertEquals(80,workspace.getX());assertEquals(920,workspace.getWidth());assertEquals(1,brand.getComponentCount());assertSame(brand,logo.getParent());assertNull(wordmark.getParent());sidebar.setCollapsed(false);root.doLayout();assertEquals(240,workspace.getX());assertEquals(760,workspace.getWidth());assertEquals(2,brand.getComponentCount());assertSame(brand,wordmark.getParent());}
        });
    }
}
