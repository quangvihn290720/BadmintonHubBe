#!/usr/bin/env python3
"""
BadmintonHub - khôi phục tài khoản test trên stack DEMO (demo-badminton.quangvinh.me). Không bao giờ chạm production.

    python3 deploy/restore_test_accounts.py                          # trên VPS, gọi thẳng 127.0.0.1:3001 (không qua Cloudflare)
    python3 deploy/restore_test_accounts.py --api https://demo-badminton.quangvinh.me --env-file deploy/.env

Vì sao cần: Postgres của stack demo chạy trên tmpfs nên mỗi lần stack demo được tạo lại (auto deploy, khởi động lại VPS)
là dữ liệu mới. Seed chỉ tạo lại admin/manager/cashier (mật khẩu công khai admin123) và 3 khách mẫu không có tài khoản
đăng nhập; các tài khoản khách đăng ký thêm thì mất. Script này tạo lại chúng. Chạy lại bao nhiêu lần cũng không trùng.

Việc script làm (đăng nhập ADMIN của demo):
  1. Nhân viên có sẵn từ seed (manager, cashier) bị INACTIVE thì bật lại; nhân viên test (STAFF) thì tạo nếu chưa có.
  2. Khách test: đăng ký nếu chưa có, rồi ADMIN xác thực email thủ công (demo không gửi email) để đăng nhập được ngay.

An toàn: script từ chối chạy nếu địa chỉ API không phải localhost hoặc tên miền bắt đầu bằng "demo-", và không đọc bất kỳ
mật khẩu production nào. Mật khẩu demo là dữ liệu giả, chỉ dùng cho stack demo.

Biến tùy chọn (--env-file hoặc biến môi trường):
    DEMO_ADMIN_PASSWORD       mặc định admin123 (mật khẩu seed của demo)
    DEMO_CUSTOMER_PASSWORD    mật khẩu chung cho mọi khách test và nhân viên test, mặc định Demo12345
    CF_ACCESS_CLIENT_ID, CF_ACCESS_CLIENT_SECRET  chỉ cần khi gọi qua https://demo-badminton... (Cloudflare Access)

Chỉ dùng thư viện chuẩn của Python. Mã thoát: 0 = xong, 1 = còn mục lỗi, 2 = không vào được demo.
"""
from __future__ import annotations

import argparse
import json
import os
import sys
import urllib.error
import urllib.request
from pathlib import Path
from urllib.parse import urlparse

DEMO_STAFF = ["manager", "cashier"]

# Nhân viên test thêm: (tên đăng nhập, họ tên, vai trò)
STAFF = [
    ("quanly1", "Quan Ly Demo", "QUAN_LY"),
    ("thungan1", "Thu Ngan Mot", "THU_NGAN"),
    ("thungan2", "Thu Ngan Hai", "THU_NGAN"),
]

# Demo không có Resend và không gửi email thật, nên dùng tên miền giả.
# Giữ tối đa 10 khách: API đăng ký giới hạn 10 lần / 15 phút / IP. Nhiều hơn thì phần dư phải chờ lần chạy sau.
CUSTOMERS = [
    ("khach.test1@demo.local", "Khach Test Mot", "0900000001"),
    ("khach.test2@demo.local", "Khach Test Hai", "0900000002"),
    ("khach.test3@demo.local", "Khach Test Ba", "0900000003"),
    ("khach1@example.com", "Nguyen Van An", "0901000001"),
    ("khach2@example.com", "Tran Thi Binh", "0901000002"),
    ("khach3@example.com", "Le Hoang Cuong", "0901000003"),
    ("khach4@example.com", "Pham Thi Dung", "0901000004"),
    ("khach5@example.com", "Vo Minh Duc", "0901000005"),
    ("khach6@example.com", "Dang Thi Giang", "0901000006"),
    ("khach7@example.com", "Bui Quoc Huy", "0901000007"),
]


def load_env(path):
    values = {}
    if path and Path(path).exists():
        for line in Path(path).read_text(encoding="utf-8").splitlines():
            if "=" in line and not line.lstrip().startswith("#"):
                key, value = line.split("=", 1)
                values[key.strip()] = value.strip().strip('"').strip("'")
    return values


def is_demo_target(url):
    host = (urlparse(url).hostname or "").lower()
    return host in ("127.0.0.1", "localhost", "::1") or host.startswith("demo-")


class Api:
    def __init__(self, base, extra_headers):
        self.base = base.rstrip("/")
        self.extra_headers = extra_headers

    def call(self, method, path, body=None, token=None):
        request = urllib.request.Request(self.base + path, method=method,
                                         data=None if body is None else json.dumps(body).encode())
        request.add_header("User-Agent", "BadmintonHub-restore-demo-accounts/1.0")
        request.add_header("Accept", "application/json")
        for name, value in self.extra_headers.items():
            request.add_header(name, value)
        if body is not None:
            request.add_header("Content-Type", "application/json")
        if token:
            request.add_header("Authorization", "Bearer " + token)
        try:
            with urllib.request.urlopen(request, timeout=40) as response:
                status, raw = response.status, response.read()
        except urllib.error.HTTPError as error:
            status, raw = error.code, error.read()
        except Exception as exc:  # timeout, connection reset...
            return 0, str(exc)
        try:
            return status, json.loads(raw.decode() or "null")
        except ValueError:
            return status, raw.decode(errors="replace")[:300]


def payload(body):
    return body.get("data") if isinstance(body, dict) else None


def message(body):
    return (body.get("message") if isinstance(body, dict) else str(body)) or ""


def restore_staff(api, token, password):
    print("\n[1] Nhân viên demo")
    status, body = api.call("GET", "/api/v1/admin/nhanviens", token=token)
    if status != 200:
        print(f"  Không đọc được danh sách nhân viên ({status} {message(body)})")
        return 1
    existing = {row["username"]: row for row in payload(body) or []}
    failures = 0
    for username, full_name, role in STAFF:
        if username in existing:
            continue
        status, body = api.call("POST", "/api/v1/admin/nhanviens", token=token, body={
            "fullName": full_name, "username": username, "password": password, "role": role, "status": "ACTIVE"})
        ok = status in (200, 201)
        print(f"  {username} ({role}): {'đã tạo' if ok else f'tạo LỖI {status} {message(body)}'}")
        if ok:
            existing[username] = {"status": "ACTIVE"}
        else:
            failures += 1
    for username in DEMO_STAFF + [row[0] for row in STAFF if row[0] in existing]:
        row = existing.get(username)
        if row is None:
            print(f"  {username}: không có trong DB demo (seed tắt?). Khởi động lại stack demo để seed tạo lại")
            failures += 1
        elif row["status"] != "ACTIVE":
            status, body = api.call("PATCH", f"/api/v1/admin/nhanviens/{row['id']}/status", token=token,
                                    body={"status": "ACTIVE"})
            ok = status == 200
            print(f"  {username}: đang {row['status']} -> bật lại ACTIVE -> {'OK' if ok else f'LỖI {status} {message(body)}'}")
            failures += 0 if ok else 1
        else:
            print(f"  {username}: ACTIVE")
    return failures


def restore_customers(api, token, password):
    print("\n[2] Khách test")
    status, body = api.call("GET", "/api/v1/admin/customer-accounts", token=token)
    if status != 200:
        print(f"  Không đọc được danh sách khách ({status} {message(body)})")
        return 1
    existing = {row["email"].lower(): row for row in payload(body) or []}
    failures = 0
    for email, full_name, phone in CUSTOMERS:
        row = existing.get(email.lower())
        if row is None:
            status, body = api.call("POST", "/api/v1/customer/auth/register", body={
                "fullName": full_name, "email": email, "phoneNumber": phone, "password": password})
            if status != 201:
                print(f"  {email}: đăng ký LỖI {status} {message(body)}")
                failures += 1
                continue
            account_id = (payload(body) or {}).get("accountId")
            print(f"  {email}: đã đăng ký")
        else:
            account_id = row["accountId"]
            if row["emailVerified"] and row["status"] == "ACTIVE":
                print(f"  {email}: đã có, đã xác thực")
                continue
            print(f"  {email}: đã có nhưng chưa xác thực hoặc bị khóa ({row['status']})")
        status, body = api.call("POST", f"/api/v1/admin/customer-accounts/{account_id}/verify-email", token=token)
        ok = status == 200
        print(f"  {email}: xác thực email -> {'OK' if ok else f'LỖI {status} {message(body)}'}")
        failures += 0 if ok else 1
    return failures


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--api", default="http://127.0.0.1:3001",
                        help="địa chỉ stack demo; mặc định là demo-nginx trên loopback của VPS")
    parser.add_argument("--env-file", default=None)
    parser.add_argument("--admin-user", default="admin")
    args = parser.parse_args()

    if not is_demo_target(args.api):
        print(f"Từ chối: {args.api} không phải stack demo (chỉ nhận localhost hoặc tên miền bắt đầu bằng 'demo-').")
        return 2

    env = load_env(args.env_file)
    get = lambda key, default="": os.environ.get(key) or env.get(key) or default  # noqa: E731
    headers = {}
    if get("CF_ACCESS_CLIENT_ID") and get("CF_ACCESS_CLIENT_SECRET"):
        headers = {"CF-Access-Client-Id": get("CF_ACCESS_CLIENT_ID"),
                   "CF-Access-Client-Secret": get("CF_ACCESS_CLIENT_SECRET")}

    api = Api(args.api, headers)
    status, body = api.call("POST", "/api/v1/auth/login",
                            {"username": args.admin_user, "password": get("DEMO_ADMIN_PASSWORD", "admin123")})
    token = (payload(body) or {}).get("accessToken") if status == 200 else None
    if not token:
        print(f"Không đăng nhập được ADMIN demo '{args.admin_user}' qua {args.api} ({status} {message(body)}).")
        print("Stack demo đã bật chưa? (docker compose -f deploy/docker-compose.demo.yml ps)")
        return 2

    password = get("DEMO_CUSTOMER_PASSWORD", "Demo12345")
    failures = restore_staff(api, token, password) + restore_customers(api, token, password)
    print("\nXong." if not failures else f"\nXong, còn {failures} mục lỗi (xem ở trên).")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
