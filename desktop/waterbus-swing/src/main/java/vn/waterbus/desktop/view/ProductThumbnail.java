package vn.waterbus.desktop.view;

import com.fasterxml.jackson.databind.JsonNode;
import vn.waterbus.desktop.service.ApiClient;
import javax.swing.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.net.URI;
import java.util.*;

final class ProductThumbnail extends JComponent {
    private static final Map<String,BufferedImage> CACHE=Collections.synchronizedMap(new LinkedHashMap<>(100,0.75f,true){protected boolean removeEldestEntry(Map.Entry<String,BufferedImage> entry){return size()>100;}});
    private BufferedImage image;
    ProductThumbnail(ApiClient api,JsonNode product){setPreferredSize(new Dimension(48,48));setMinimumSize(new Dimension(48,48));setForeground(AdminUi.GREEN);String source="";for(JsonNode row:product.path("images")){source=row.path("duong_dan").asText();if(row.path("anh_chinh").asBoolean())break;}if(source.isBlank())return;String url;try{url=URI.create(api.baseUrl()+"/").resolve(source).toString();}catch(IllegalArgumentException ex){return;}image=CACHE.get(url);if(image==null)AdminUi.load(()->{var connection=URI.create(url).toURL().openConnection();connection.setConnectTimeout(3000);connection.setReadTimeout(5000);try(var in=connection.getInputStream()){byte[] data=in.readNBytes(5*1024*1024+1);if(data.length>5*1024*1024)return null;return ImageIO.read(new java.io.ByteArrayInputStream(data));}},result->{if(result!=null){image=result;CACHE.put(url,result);repaint();}},ex->{});}
    protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(new Color(241,245,231));g.fillRoundRect(0,0,getWidth(),getHeight(),12,12);if(image==null)new AdminIcon("package").paintIcon(this,g,(getWidth()-20)/2,(getHeight()-20)/2);else{double scale=Math.min((getWidth()-6.0)/image.getWidth(),(getHeight()-6.0)/image.getHeight());int width=(int)(image.getWidth()*scale),height=(int)(image.getHeight()*scale);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);g.drawImage(image,(getWidth()-width)/2,(getHeight()-height)/2,width,height,null);}g.dispose();}
}
