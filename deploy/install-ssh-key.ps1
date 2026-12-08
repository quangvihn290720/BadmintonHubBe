# Cài public key deploy (~/.ssh/badminton_vps.pub) lên VPS qua Cloudflare Access.
# Bước 1: trình duyệt mở trang đăng nhập Cloudflare Access -> đăng nhập.
# Bước 2: terminal hỏi mật khẩu SSH -> tự gõ mật khẩu.
$pub = (Get-Content "$HOME\.ssh\badminton_vps.pub" -Raw).Trim()
ssh -o PreferredAuthentications=keyboard-interactive,password -o PubkeyAuthentication=no qvinh-vps "mkdir -p ~/.ssh && chmod 700 ~/.ssh && grep -qxF '$pub' ~/.ssh/authorized_keys 2>/dev/null || echo '$pub' >> ~/.ssh/authorized_keys; chmod 600 ~/.ssh/authorized_keys && echo KEY_OK"
