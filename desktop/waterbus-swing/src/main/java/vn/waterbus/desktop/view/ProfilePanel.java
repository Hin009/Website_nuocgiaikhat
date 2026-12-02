package vn.waterbus.desktop.view;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import vn.waterbus.desktop.service.ApiClient;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.util.function.Consumer;

final class ProfilePanel extends JPanel {
    ProfilePanel(ApiClient api,JsonNode profile,Runnable password,Consumer<Exception> error){super(new BorderLayout());setOpaque(false);JPanel body=AdminUi.body();AdminUi.full(body,AdminUi.heading("Thông tin tài khoản",profile.path("ho_ten").asText()+" · "+(api.session().admin()?"Quản trị viên":"Nhân viên")));body.add(Box.createVerticalStrut(28));JPanel card=AdminUi.card();card.setLayout(new BorderLayout(0,20));card.setBorder(new EmptyBorder(24,26,24,26));card.add(AdminUi.lines("Thông tin cá nhân","Cập nhật thông tin liên hệ của bạn."),BorderLayout.NORTH);
        JTextField name=new JTextField(profile.path("ho_ten").asText()),email=new JTextField(api.session().email()),phone=new JTextField(profile.path("dien_thoai").asText("")),address=new JTextField(profile.path("dia_chi").asText("")),birth=new JTextField(profile.path("ngay_sinh").asText(""));email.setEditable(false);email.setBackground(new Color(241,244,237));JComboBox<String> gender=AdminUi.combo("Chưa chọn","Nam","Nữ","Khác");String previous=profile.path("gioi_tinh").asText("");gender.setSelectedIndex(previous.equalsIgnoreCase("NAM")?1:previous.equalsIgnoreCase("NU")?2:previous.isBlank()?0:3);
        JPanel fields=AdminUi.column();AdminUi.full(fields,AdminUi.form("Họ và tên",name,"Email đăng nhập",email,"Số điện thoại",phone,"Giới tính",gender,"Ngày sinh",PurchasePanel.dateInput(birth),"Địa chỉ",address));card.add(fields);JButton save=AdminUi.button("Lưu thông tin",true),change=AdminUi.action("Đổi mật khẩu","lock",password);JLabel feedback=AdminUi.label(" ",12,false);JPanel bottom=AdminUi.column();bottom.add(feedback);bottom.add(Box.createVerticalStrut(10));bottom.add(AdminUi.actions(save,change));card.add(bottom,BorderLayout.SOUTH);AdminUi.full(body,card);add(AdminUi.scroll(body));
        save.addActionListener(e->{try{if(name.getText().trim().length()<2)throw new IllegalArgumentException("Vui lòng nhập họ tên hợp lệ.");LocalDate date=PurchasePanel.parseDate(birth.getText());if(date!=null&&!date.isBefore(LocalDate.now()))throw new IllegalArgumentException("Ngày sinh phải trước hôm nay.");ObjectNode payload=ApiClient.JSON.createObjectNode().put("fullName",name.getText().trim()).put("phone",phone.getText().trim()).put("address",address.getText().trim()).put("gender",new String[]{"","NAM","NU","KHAC"}[gender.getSelectedIndex()]);if(date==null)payload.putNull("birthDate");else payload.put("birthDate",date.toString());save.setEnabled(false);feedback.setText("Đang lưu…");AdminUi.load(()->api.put("/staff/profile",payload),result->{save.setEnabled(true);feedback.setText("Đã lưu thông tin tài khoản.");},ex->{save.setEnabled(true);feedback.setText("Chưa lưu được thông tin.");error.accept(ex);});}catch(Exception ex){feedback.setText(ex.getMessage());}});
    }
}
