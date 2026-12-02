package vn.waterbus.desktop.view;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.Callable;

/** Content-sized editor with a fixed action bar and scrollable fields. */
final class AdminDialog extends JDialog {
    final JPanel body, footer;
    final JLabel feedback;
    final JButton save, cancel;
    private final DialogUi.Shell shell;
    private int preferredWidth=640, maximumHeight=620;
    private boolean resizePending;
    AdminDialog(Window owner,String title,String description) {
        super(owner,title,ModalityType.APPLICATION_MODAL);
        shell=new DialogUi.Shell(title,description);body=shell.body;footer=shell.footer;feedback=shell.feedback;save=shell.save;cancel=shell.cancel;
        setContentPane(shell);setIconImage(WaterBusLogo.image(32));
        cancel.addActionListener(e->dispose());setDefaultCloseOperation(DISPOSE_ON_CLOSE);getRootPane().registerKeyboardAction(e->{if(cancel.isEnabled())dispose();},KeyStroke.getKeyStroke("ESCAPE"),JComponent.WHEN_IN_FOCUSED_WINDOW);
    }
    void compactSize(int width,int heightLimit) { preferredWidth=width;maximumHeight=heightLimit; }
    void fitToContent() { DialogUi.fit(this,preferredWidth,maximumHeight); }
    @Override public void setVisible(boolean visible) { if(visible){fitToContent();getRootPane().setDefaultButton(save.isVisible()?null:cancel);}super.setVisible(visible); }
    void addSection(JComponent section) {
        shell.addSection(section);
        if(!resizePending){resizePending=true;SwingUtilities.invokeLater(()->{resizePending=false;if(isShowing())fitToContent();});}
    }
    void submit(Callable<?> request,Runnable success) { save.setEnabled(false); cancel.setEnabled(false); setDefaultCloseOperation(DO_NOTHING_ON_CLOSE); feedback.setText("Đang lưu…"); AdminUi.load(request,result->{dispose();success.run();},ex->{ feedback.setText("<html>"+AdminUi.escape(cause(ex).getMessage())+"</html>"); save.setEnabled(true);cancel.setEnabled(true);setDefaultCloseOperation(DISPOSE_ON_CLOSE); }); }
    static Throwable cause(Exception ex) { return ex.getCause()==null?ex:ex.getCause(); }
}
