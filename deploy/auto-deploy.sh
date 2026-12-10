#!/usr/bin/env bash
# Tự deploy kiểu "pull" cho VPS: cron gọi script này vài phút một lần.
# Nếu nhánh main của BE hoặc FE trên GitHub có commit mới, script kéo code về rồi build lại các container.
# Không cần mở SSH cho GitHub, cũng không cần lưu secret nào trên GitHub.
#
# Cài một lần trên VPS (crontab -e):
#   */5 * * * * $HOME/badmintonhub/BadmintonHubBe/deploy/auto-deploy.sh >> $HOME/badmintonhub/auto-deploy.log 2>&1
#
# Biến môi trường (không bắt buộc):
#   BADMINTON_ROOT       thư mục chứa BadmintonHubBe và BadmintonHubFe (mặc định ~/badmintonhub)
#   VERIFY_AFTER_DEPLOY  =1 để chạy deploy/verify_prod.py sau mỗi lần deploy (tạo dữ liệu test và gửi email test)
#   FORCE_DEPLOY         =1 để build lại dù không có commit mới
set -euo pipefail

main() {
    local root="${BADMINTON_ROOT:-$HOME/badmintonhub}"
    local be="$root/BadmintonHubBe"
    local fe="$root/BadmintonHubFe"
    local compose="$be/deploy/docker-compose.prod.yml"
    local api="https://api-badminton.quangvinh.me"

    # Không cho hai lần chạy chồng nhau (một lần build có thể lâu hơn chu kỳ cron).
    exec 9>"/tmp/badmintonbooking-auto-deploy.lock"
    flock -n 9 || exit 0

    local changed=0
    for repo in "$be" "$fe"; do
        git -C "$repo" fetch -q origin main
        if [ "$(git -C "$repo" rev-parse HEAD)" != "$(git -C "$repo" rev-parse origin/main)" ]; then
            log "$(basename "$repo"): $(git -C "$repo" rev-parse --short HEAD) -> $(git -C "$repo" rev-parse --short origin/main)"
            # --ff-only: nếu có ai sửa tay file trên VPS thì dừng lại và ghi log, không ghi đè.
            git -C "$repo" merge -q --ff-only origin/main
            changed=1
        fi
    done

    if [ "$changed" = 0 ] && [ "${FORCE_DEPLOY:-0}" != 1 ]; then
        exit 0
    fi

    log "build + khởi động lại (BE $(git -C "$be" rev-parse --short HEAD), FE $(git -C "$fe" rev-parse --short HEAD))"
    # Compose chỉ tạo lại container có image hoặc cấu hình thay đổi; Postgres, Redis, Kafka giữ nguyên.
    docker compose -f "$compose" up -d --build
    # Stack demo lỗ hổng (nếu đang bật) dùng chung image: tạo lại để chạy đúng code vừa build.
    local demo="$be/deploy/docker-compose.demo.yml"
    if [ -f "$demo" ] && [ -n "$(docker compose -f "$demo" ps -q demo-backend 2>/dev/null)" ]; then
        log "khởi động lại stack demo lỗ hổng với image mới"
        docker compose -f "$demo" up -d
    fi
    docker image prune -f >/dev/null

    local status=000
    for _ in $(seq 1 30); do
        status=$(curl -s -o /dev/null -w '%{http_code}' --max-time 10 "$api/api/v1/health" || true)
        [ "$status" = 200 ] && break
        sleep 10
    done
    if [ "$status" != 200 ]; then
        log "LỖI: API không trả 200 sau 5 phút (status=$status). Xem: docker compose -f $compose logs --tail 100 backend"
        exit 1
    fi
    log "deploy xong, API health 200"

    if [ "${VERIFY_AFTER_DEPLOY:-0}" = 1 ]; then
        (cd "$be" && python3 deploy/verify_prod.py --env-file deploy/.env | tail -3) || log "verify_prod.py có mục FAIL"
    fi
}

log() {
    echo "$(date '+%Y-%m-%d %H:%M:%S') [auto-deploy] $*"
}

# Gọi main ở dòng cuối: bash đọc hết hàm trước khi chạy, nên git pull đổi chính file này giữa chừng cũng không sao.
main "$@"
exit
