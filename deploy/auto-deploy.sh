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
    local demo_compose="$be/deploy/docker-compose.demo.yml"
    local api="https://api-badminton.quangvinh.me"

    # Không cho hai lần chạy chồng nhau (một lần build có thể lâu hơn chu kỳ cron).
    exec 9>"/tmp/badmintonbooking-auto-deploy.lock"
    flock -n 9 || exit 0

    local changed=0
    for repo in "$be" "$fe"; do
        git -C "$repo" fetch -q origin main
        if [ "$(git -C "$repo" rev-parse HEAD)" != "$(git -C "$repo" rev-parse origin/main)" ]; then
            log "$(basename "$repo"): $(git -C "$repo" rev-parse --short HEAD) -> $(git -C "$repo" rev-parse --short origin/main)"
            clear_untracked_conflicts "$repo" "$root/untracked-conflicts"
            # --ff-only: nếu có ai sửa tay file đã được git theo dõi trên VPS thì dừng lại và ghi log, không ghi đè.
            git -C "$repo" merge -q --ff-only origin/main
            changed=1
        fi
    done

    if [ "$changed" = 0 ] && [ "${FORCE_DEPLOY:-0}" != 1 ]; then
        # Không có commit mới, nhưng stack demo có thể vừa được tạo lại (khởi động lại VPS): tmpfs mất tài khoản test.
        restore_demo_accounts "$be" "$demo_compose" 0
        exit 0
    fi

    check_staff_passwords "$be/deploy/.env"
    backup_database "$compose" "$be/deploy/.env" "$root/backups"

    log "build + khởi động lại (BE $(git -C "$be" rev-parse --short HEAD), FE $(git -C "$fe" rev-parse --short HEAD))"
    # Compose chỉ tạo lại container có image hoặc cấu hình thay đổi; Postgres, Redis, Kafka giữ nguyên.
    docker compose -f "$compose" up -d --build
    # Stack demo lỗ hổng (nếu đang bật) dùng chung image: tạo lại để chạy đúng code vừa build.
    local demo="$be/deploy/docker-compose.demo.yml"
    if [ -f "$demo" ] && [ -n "$(docker compose -f "$demo" ps -q demo-backend 2>/dev/null)" ]; then
        log "khởi động lại stack demo lỗ hổng với image mới"
        docker compose -f "$demo" up -d
        # Postgres demo chạy trên tmpfs: tài khoản test do người dùng tạo sẽ mất khi stack được tạo lại -> tạo lại.
        restore_demo_accounts "$be" "$demo" 150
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

# StaffCredentialHardening khóa (INACTIVE) tài khoản nào còn mật khẩu mặc định mà không có STAFF_*_PASSWORD (>= 12 ký tự).
# Cảnh báo trước khi build để không bất ngờ "mất" manager/cashier sau mỗi lần deploy.
check_staff_passwords() {
    local env_file="$1" name value
    for name in STAFF_ADMIN_PASSWORD STAFF_MANAGER_PASSWORD STAFF_CASHIER_PASSWORD; do
        value="$(grep -E "^${name}=" "$env_file" 2>/dev/null | head -1 | cut -d= -f2- | tr -d '"'"'" || true)"
        if [ "${#value}" -lt 12 ]; then
            log "CẢNH BÁO: $name trong $env_file trống hoặc < 12 ký tự -> tài khoản tương ứng sẽ bị khóa khi backend khởi động"
        fi
    done
}

# Sao lưu Postgres trước mỗi lần deploy (giữ 14 bản gần nhất). Lỗi sao lưu chỉ ghi log, không chặn deploy.
backup_database() {
    local compose="$1" env_file="$2" dir="$3" db_user db_name file
    db_user="$(grep -E '^POSTGRES_USER=' "$env_file" | head -1 | cut -d= -f2- | tr -d '"'"'" || true)"
    db_name="$(grep -E '^POSTGRES_DB=' "$env_file" | head -1 | cut -d= -f2- | tr -d '"'"'" || true)"
    if [ -z "$db_user" ] || [ -z "$db_name" ]; then
        log "bỏ qua sao lưu: không đọc được POSTGRES_USER/POSTGRES_DB trong $env_file"
        return 0
    fi
    # Bản sao lưu chứa hash mật khẩu của production: chỉ chủ tài khoản đọc được.
    (umask 077 && mkdir -p "$dir") && chmod 700 "$dir"
    file="$dir/pre-deploy-$(date +%Y%m%d-%H%M%S).sql.gz"
    if (umask 077 && docker compose -f "$compose" exec -T postgres pg_dump -U "$db_user" "$db_name" | gzip > "$file") && [ -s "$file" ]; then
        log "đã sao lưu DB -> $file"
        ls -1t "$dir"/pre-deploy-*.sql.gz 2>/dev/null | tail -n +15 | xargs -r rm -f --
    else
        rm -f -- "$file"
        log "CẢNH BÁO: sao lưu DB thất bại, vẫn tiếp tục deploy"
    fi
}

# Chỉ stack DEMO (tmpfs, dữ liệu giả, mật khẩu công khai). Không đọc và không ghi gì vào production.
# Gọi thẳng demo-nginx trên loopback nên không cần service token Cloudflare Access. Lỗi chỉ ghi log, không chặn deploy.
restore_demo_accounts() {
    local be="$1" demo="$2" wait_seconds="$3" waited=0 status=000
    [ -n "$(docker compose -f "$demo" ps -q demo-backend 2>/dev/null)" ] || return 0
    while :; do
        status=$(curl -s -o /dev/null -w '%{http_code}' --max-time 5 "http://127.0.0.1:3001/api/v1/health" || true)
        [ "$status" = 200 ] && break
        [ "$waited" -ge "$wait_seconds" ] && return 0
        sleep 5
        waited=$((waited + 5))
    done
    python3 "$be/deploy/restore_test_accounts.py" --api http://127.0.0.1:3001 2>&1 \
        | grep -E 'đã đăng ký|đã tạo|bật lại|xác thực email|LỖI|Từ chối|Không' \
        | while IFS= read -r line; do log "demo: $line"; done || true
}

# File sinh ra trên VPS (ví dụ báo cáo của verify_prod.py / attack_demo.py trong deploy/reports) chưa được git theo dõi,
# nhưng sau đó lại được commit lên GitHub với cùng đường dẫn -> git merge từ chối ghi đè và auto deploy kẹt mãi.
# Trước khi merge: file nào giống hệt bản trong commit mới thì xóa (không mất gì);
# file nào khác thì chuyển sang thư mục riêng để giữ lại, không bao giờ xóa dữ liệu khác nhau.
clear_untracked_conflicts() {
    local repo="$1" backup_root="$2"
    local path incoming
    while IFS= read -r -d '' path; do
        [ -e "$repo/$path" ] || continue
        # Chỉ xử lý file chưa được theo dõi; file đã theo dõi mà bị sửa tay thì để --ff-only báo lỗi như cũ.
        git -C "$repo" ls-files --error-unmatch -- "$path" >/dev/null 2>&1 && continue
        incoming="$(mktemp)"
        git -C "$repo" show "origin/main:$path" > "$incoming"
        if cmp -s "$incoming" "$repo/$path"; then
            rm -f -- "$repo/$path"
            log "$(basename "$repo"): xóa $path (giống hệt bản trong commit mới)"
        else
            local backup="$backup_root/$(basename "$repo")/$(date +%Y%m%d-%H%M%S)"
            mkdir -p "$backup/$(dirname "$path")"
            mv -- "$repo/$path" "$backup/$path"
            log "$(basename "$repo"): $path khác bản trong commit mới, đã chuyển sang $backup/$path"
        fi
        rm -f -- "$incoming"
    done < <(git -C "$repo" diff -z --name-only --diff-filter=A HEAD origin/main)
}

log() {
    echo "$(date '+%Y-%m-%d %H:%M:%S') [auto-deploy] $*"
}

# Gọi main ở dòng cuối: bash đọc hết hàm trước khi chạy, nên git pull đổi chính file này giữa chừng cũng không sao.
main "$@"
exit
