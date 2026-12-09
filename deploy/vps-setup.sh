#!/usr/bin/env bash
# Chạy 1 lần với sudo trên VPS Ubuntu 24.04: cài Docker Engine + Compose plugin, cấu hình ufw.
#   sudo bash ~/badmintonhub/BadmintonHubBe/deploy/vps-setup.sh
set -euo pipefail

TARGET_USER="${SUDO_USER:-qvinh}"

if ! command -v docker >/dev/null 2>&1; then
  echo "==> Cài Docker Engine từ repo chính thức"
  apt-get update -y
  apt-get install -y ca-certificates curl
  install -m 0755 -d /etc/apt/keyrings
  curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
  chmod a+r /etc/apt/keyrings/docker.asc
  . /etc/os-release
  echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu ${VERSION_CODENAME} stable" \
    > /etc/apt/sources.list.d/docker.list
  apt-get update -y
  apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
fi
systemctl enable --now docker
usermod -aG docker "$TARGET_USER"

echo "==> Cấu hình ufw"
apt-get install -y ufw
ufw default deny incoming
ufw default allow outgoing
# Giữ SSH (tunnel SSH của chủ VPS kết nối tới localhost:22, mở 22 để không tự khóa mình).
ufw allow 22/tcp comment 'SSH'
# Chặn tường minh các cổng ứng dụng: chỉ cloudflared trên loopback được truy cập.
for port in 3000 8080 5432 6379; do
  ufw deny "${port}/tcp" comment 'BadmintonHub: only via Cloudflare Tunnel'
done
ufw --force enable
ufw status verbose

echo "==> Docker: $(docker --version)"
echo "==> Xong. Người dùng ${TARGET_USER} đã thuộc nhóm docker (có hiệu lực ở phiên SSH mới)."
