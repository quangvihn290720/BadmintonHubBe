# Chờ SSH vào VPS (có thể mất vài phút nếu VPS đang chậm) rồi in thông tin chẩn đoán lỗi 504.
$cmd = @'
echo "== uptime"; uptime
echo "== io pressure"; cat /proc/pressure/io
echo "== memory"; free -m
echo "== disk"; df -h /
cd ~/badmintonhub/BadmintonHubBe/deploy
echo "== containers"; timeout 60 docker compose -f docker-compose.prod.yml ps
echo "== backend log"; timeout 60 docker compose -f docker-compose.prod.yml logs --tail 40 backend
echo "== postgres log"; timeout 60 docker compose -f docker-compose.prod.yml logs --tail 15 postgres
echo "== biggest container logs"; ls -laS /var/lib/docker/containers/*/*-json.log 2>/dev/null | head -5
echo "== DONE"
'@
ssh -o ConnectTimeout=600 -o ServerAliveInterval=30 -o ServerAliveCountMax=40 qvinh-vps $cmd
