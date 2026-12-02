package vn.waterbus.desktop.view;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import vn.waterbus.desktop.service.ApiClient;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AdminDataTest {
    @Test void metricGridPreservesCardHeightWhenResized() throws Exception {javax.swing.SwingUtilities.invokeAndWait(()->{var body=AdminUi.body();var grid=new AdaptiveGrid(4,220,14);for(int i=0;i<4;i++)grid.add(AdminUi.metric("Doanh thu","200.000 đ","Thông tin trong kỳ","reports"));AdminUi.full(body,grid);var scroll=AdminUi.scroll(body);scroll.setSize(1100,700);layout(scroll);layout(scroll);int full=grid.getHeight();scroll.setSize(660,700);layout(scroll);layout(scroll);layout(scroll);assertTrue(grid.getHeight()>=full*2,"Two card rows must receive twice the height");for(java.awt.Component card:grid.getComponents())assertTrue(card.getHeight()>=card.getPreferredSize().height,"Metric value must remain visible");});}
    private static void layout(java.awt.Component component){if(component instanceof java.awt.Container container){container.doLayout();for(java.awt.Component child:container.getComponents())layout(child);}}
    @Test void reportPeriodsUseInclusiveCalendarBoundaries(){assertArrayEquals(new LocalDate[]{LocalDate.of(2028,2,1),LocalDate.of(2028,2,29)},ReportPanel.bounds(2,"02/2028"));assertArrayEquals(new LocalDate[]{LocalDate.of(2026,1,1),LocalDate.of(2026,12,31)},ReportPanel.bounds(3,"2026"));assertArrayEquals(new LocalDate[]{null,null},ReportPanel.bounds(0,""));assertThrows(Exception.class,()->ReportPanel.bounds(1,"31/02/2026"));assertThrows(Exception.class,()->ReportPanel.bounds(3,"1800"));}
    @Test void dashboardExcludesShippingFromSales(){JsonNode row=ApiClient.JSON.createObjectNode().put("tong_tien",230000).put("phi_van_chuyen",30000);assertEquals(new BigDecimal("200000"),DashboardPanel.sales(row));}
    @Test void choosesTheSmallestPackageRegardlessOfApiOrder(){var product=ApiClient.JSON.createObjectNode();product.putArray("packages").addObject().put("id",7).put("he_so_quy_doi",24);product.withArray("packages").addObject().put("id",8).put("he_so_quy_doi",1);assertEquals(8,ManagementPage.retail(product).path("id").asLong());}
    @Test void importResolvesNamedCategoriesAndRejectsDuplicateRows(){List<JsonNode> categories=List.of(ApiClient.JSON.createObjectNode().put("id",4).put("ten","Nước ngọt"));var rows=List.of(ProductImportDialog.HEADERS,List.of("Trà đào","WaterBus","Nuoc ngot","Lon 330ml","Lon","","Có"),List.of("Trà đào","WaterBus","Nước ngọt","Lon 330ml","Lon","","Có"));var parsed=ProductImportDialog.parse(rows,categories,List.of(),List.of());assertTrue(parsed.get(0).errors().isEmpty());assertEquals(4,parsed.get(0).product().path("categoryId").asLong());assertEquals("LON",parsed.get(0).product().path("packaging").asText());assertFalse(parsed.get(1).errors().isEmpty());}
    @Test void importRejectsUnknownCategoryAndBadPackaging(){var rows=List.of(ProductImportDialog.HEADERS,List.of("Trà đào","WaterBus","Loại lạ","Lon 330ml","Không rõ","","Có"));var parsed=ProductImportDialog.parse(rows,List.of(),List.of(),List.of());assertEquals(2,parsed.get(0).errors().size());}
}
