import { DialogContent } from '@/components/ui/dialog';
import ChangePasswordForm from './ChangePasswordForm';
import './account-security.css';

export default function ChangePasswordDialog({ management = false, onClose }) {
  return (
    <DialogContent
      title="Đổi mật khẩu"
      description="Nhập mật khẩu hiện tại và mật khẩu mới. Sau khi đổi thành công, bạn sẽ cần đăng nhập lại trên các thiết bị."
      className={'password-change-dialog' + (management ? '' : ' customer-dialog')}
    >
      <ChangePasswordForm management={management} onCancel={onClose} />
    </DialogContent>
  );
}
