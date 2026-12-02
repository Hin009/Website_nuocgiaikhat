package vn.waterbus.desktop.service;

import org.w3c.dom.*;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.XMLConstants;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Small OOXML reader/writer for the application's text-only import and report sheets. */
public final class ExcelWorkbook {
    private ExcelWorkbook() {}
    public static List<List<String>> read(Path file) throws Exception {
        if(!file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".xlsx")||Files.size(file)>5*1024*1024)throw new IllegalArgumentException("Chọn file .xlsx tối đa 5 MB.");
        try(ZipFile zip=new ZipFile(file.toFile())) {
            Document workbook=xml(zip,"xl/workbook.xml");NodeList sheets=workbook.getElementsByTagNameNS("*","sheet");if(sheets.getLength()==0)throw new IllegalArgumentException("File không có sheet dữ liệu.");
            String relation=((Element)sheets.item(0)).getAttributeNS("http://schemas.openxmlformats.org/officeDocument/2006/relationships","id"),target=null;
            NodeList relationships=xml(zip,"xl/_rels/workbook.xml.rels").getElementsByTagNameNS("*","Relationship");
            for(int i=0;i<relationships.getLength();i++){Element r=(Element)relationships.item(i);if(r.getAttribute("Id").equals(relation)&&!r.getAttribute("TargetMode").equalsIgnoreCase("External"))target=r.getAttribute("Target");}
            if(target==null)throw new IllegalArgumentException("Không tìm thấy sheet đầu tiên.");
            String entry=target.startsWith("/")?target.substring(1):Path.of("xl").resolve(target).normalize().toString().replace('\\','/');if(!entry.startsWith("xl/")||entry.contains(".."))throw new IllegalArgumentException("Đường dẫn sheet không hợp lệ.");
            List<String> strings=new ArrayList<>();if(zip.getEntry("xl/sharedStrings.xml")!=null){NodeList values=xml(zip,"xl/sharedStrings.xml").getElementsByTagNameNS("*","si");for(int i=0;i<values.getLength();i++)strings.add(text((Element)values.item(i),"t"));}
            NodeList rows=xml(zip,entry).getElementsByTagNameNS("*","row");List<List<String>> result=new ArrayList<>();int previous=0;
            for(int i=0;i<rows.getLength();i++){Element row=(Element)rows.item(i);int rowNumber=Integer.parseInt(row.getAttribute("r"));if(rowNumber>10000)throw new IllegalArgumentException("Sheet có quá nhiều dòng.");while(previous<rowNumber-1){result.add(List.of());previous++;}List<String> cells=new ArrayList<>();NodeList nodes=row.getElementsByTagNameNS("*","c");
                for(int j=0;j<nodes.getLength();j++){Element cell=(Element)nodes.item(j);String coordinate=cell.getAttribute("r");int col=0;for(char ch:coordinate.toCharArray()){if(ch<'A'||ch>'Z')break;col=col*26+ch-'A'+1;}if(col<1||col>128)throw new IllegalArgumentException("Sheet có cột không được hỗ trợ.");while(cells.size()<col)cells.add("");String value=cell.getAttribute("t").equals("inlineStr")?text(cell,"t"):text(cell,"v");if(cell.getAttribute("t").equals("s")){int index=Integer.parseInt(value);if(index<0||index>=strings.size())throw new IllegalArgumentException("Ô Excel không hợp lệ.");value=strings.get(index);}if(cell.getElementsByTagNameNS("*","f").getLength()>0)throw new IllegalArgumentException("Dữ liệu nhập không dùng công thức. Dán dưới dạng giá trị trước khi nhập.");cells.set(col-1,value);}
                result.add(cells);previous=rowNumber;
            }return result;
        }
    }
    public static void write(Path file,Map<String,List<List<String>>> sheets) throws IOException {
        write(file,sheets,Set.of());
    }
    public static void write(Path file,Map<String,List<List<String>>> sheets,Set<Integer> numericColumns) throws IOException {
        try(ZipOutputStream zip=new ZipOutputStream(Files.newOutputStream(file))) {
            StringBuilder content=new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>");
            StringBuilder book=new StringBuilder("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>"),rels=new StringBuilder("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");int index=0;
            for(var sheet:sheets.entrySet()){index++;content.append("<Override PartName=\"/xl/worksheets/sheet").append(index).append(".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");book.append("<sheet name=\"").append(escape(sheet.getKey())).append("\" sheetId=\"").append(index).append("\" r:id=\"rId").append(index).append("\"/>");rels.append("<Relationship Id=\"rId").append(index).append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet").append(index).append(".xml\"/>");StringBuilder xml=new StringBuilder("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><cols><col min=\"1\" max=\"20\" width=\"26\" customWidth=\"1\"/></cols><sheetData>");int row=0;
                for(List<String> values:sheet.getValue()){row++;xml.append("<row r=\"").append(row).append("\">");for(int col=0;col<values.size();col++){String value=values.get(col);boolean numeric=row>1&&numericColumns.contains(col)&&value!=null&&value.matches("-?\\d+(\\.\\d+)?([eE][+-]?\\d+)?");xml.append("<c r=\"").append(column(col+1)).append(row);if(numeric)xml.append("\" t=\"n\"><v>").append(value).append("</v></c>");else xml.append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">").append(escape(value)).append("</t></is></c>");}xml.append("</row>");}xml.append("</sheetData></worksheet>");entry(zip,"xl/worksheets/sheet"+index+".xml",xml.toString());}
            entry(zip,"[Content_Types].xml",content.append("</Types>").toString());entry(zip,"_rels/.rels","<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");entry(zip,"xl/workbook.xml",book.append("</sheets></workbook>").toString());entry(zip,"xl/_rels/workbook.xml.rels",rels.append("</Relationships>").toString());
        }
    }
    private static Document xml(ZipFile zip,String path)throws Exception {ZipEntry entry=zip.getEntry(path);if(entry==null)throw new IllegalArgumentException("File Excel thiếu cấu trúc dữ liệu.");byte[] bytes;try(InputStream in=zip.getInputStream(entry)){bytes=in.readNBytes(20*1024*1024+1);}if(bytes.length>20*1024*1024)throw new IllegalArgumentException("Dữ liệu Excel sau giải nén quá lớn.");DocumentBuilderFactory factory=DocumentBuilderFactory.newInstance();factory.setNamespaceAware(true);factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);factory.setFeature("http://xml.org/sax/features/external-general-entities",false);factory.setFeature("http://xml.org/sax/features/external-parameter-entities",false);factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD,"");factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");return factory.newDocumentBuilder().parse(new ByteArrayInputStream(bytes));}
    private static String text(Element element,String tag){StringBuilder value=new StringBuilder();NodeList nodes=element.getElementsByTagNameNS("*",tag);for(int i=0;i<nodes.getLength();i++)value.append(nodes.item(i).getTextContent());return value.toString();}
    private static String escape(String text){return text==null?"":text.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&apos;");}
    private static void entry(ZipOutputStream zip,String name,String text)throws IOException{zip.putNextEntry(new ZipEntry(name));zip.write(text.getBytes(StandardCharsets.UTF_8));zip.closeEntry();}
    private static String column(int index){StringBuilder result=new StringBuilder();while(index>0){index--;result.insert(0,(char)('A'+index%26));index/=26;}return result.toString();}
}
