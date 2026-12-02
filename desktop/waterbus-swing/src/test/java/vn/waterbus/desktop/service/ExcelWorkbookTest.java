package vn.waterbus.desktop.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ExcelWorkbookTest {
    @TempDir Path directory;
    @Test void roundTripsVietnameseSpecialCharactersAndBlankCells() throws Exception {
        Path file=directory.resolve("san-pham.xlsx");List<List<String>> rows=List.of(List.of("Tên sản phẩm","Mô tả","Bao bì"),List.of("Nước & trà <đào>","","Lon"),List.of("=không phải công thức","Dấu \"nháy\" và 'đơn'","Chai"));Map<String,List<List<String>>> sheets=new LinkedHashMap<>();sheets.put("Sản phẩm",rows);sheets.put("Hướng dẫn",List.of(List.of("Không đọc sheet này")));ExcelWorkbook.write(file,sheets);assertEquals(rows,ExcelWorkbook.read(file));
    }
    @Test void rejectsUnsupportedFilesBeforeReading() {assertThrows(IllegalArgumentException.class,()->ExcelWorkbook.read(directory.resolve("old.xls")));}
    @Test void reportAmountsAreNumericExcelCells() throws Exception {Path file=directory.resolve("report.xlsx");ExcelWorkbook.write(file,Map.of("Báo cáo",List.of(List.of("Tên","Doanh thu"),List.of("Trà đào","150000.50"))),Set.of(1));try(var zip=new java.util.zip.ZipFile(file.toFile());var in=zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml"))){String xml=new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);assertTrue(xml.contains("r=\"B2\" t=\"n\"><v>150000.50</v>"));}assertEquals("150000.50",ExcelWorkbook.read(file).get(1).get(1));}
}
