#!/usr/bin/env python3
"""
BadmintonHub - khôi phục tài khoản test trên môi trường thật (chạy lại bao nhiêu lần cũng được, không tạo trùng).

    python3 deploy/restore_test_accounts.py --env-file deploy/.env

Việc script làm (qua API, đăng nhập bằng ADMIN):
  1. Nhân viên manager, cashier: chưa có thì tạo, đang INACTIVE thì bật lại ACTIVE.
     Mật khẩu lấy từ STAFF_MANAGER_PASSWORD / STAFF_CASHIER_PASSWORD (>= 12 ký tự), cùng biến backend đang dùng.
     Tài khoản đã tồn tại và ACTIVE thì giữ nguyên mật khẩu (không có API đổi mật khẩu).
  2. Khách test: đăng ký (nếu chưa có) rồi ADMIN xác thực email thủ công để đăng nhập được ngay.
     Mật khẩu lấy từ TEST_CUSTOMER_PASSWORD (>= 8 ký tự, có chữ và số).

Biến trong --env-file (hoặc biến môi trường):
    STAFF_ADMIN_PASSWORD      bắt buộc: mật khẩu ADMIN để đăng nhập
    STAFF_MANAGER_PASSWORD    mật khẩu manager (bỏ trống thì bỏ qua manager)
    STAFF_CASHIER_PASSWORD    mật khẩu cashier (bỏ trống thì bỏ qua cashier)
    TEST_CUSTOMER_PASSWORD    mật khẩu chung cho các khách test (bỏ trống thì bỏ qua khách)

Chỉ dùng thư viện chuẩn của Python. Không in mật khẩu ra màn hình.
"""
from __future__ import annotations

import argparse
import json
import os
import sys
import urllib.error
import urllib.request
from pathlib import Path

STAFF = [
    # username, họ tên, vai trò, tên biến chứa mật khẩu
    ("manager", "Demo Manager", "QUAN_LY", "STAFF_MANAGER_PASSWORD"),
    ("cashier", "Demo Cashier", "THU_NGAN", "STAFF_CASHIER_PASSWORD"),
]

# @resend.dev: Resend nhận gửi tới các địa chỉ này nên email xác thực không bị trả về (bounce).
CUSTOMERS = [
    ("delivered+test.khach1@resend.dev", "Khach Test Mot", "0900000001"),
    ("delivered+test.khach2@resend.dev", "Khach Test Hai", "0900000002"),
    ("delivered+test.khach3@resend.dev", "Khach Test Ba", "0900000003"),
]


def load_env(path):
    values = {}
    if path and Path(path).exists():
        for line in Path(path).read_text(encoding="utf-8").splitlines():
            if "=" in line and not line.lstrip().startswith("#"):
                key, value = line.split("=", 1)
                values[key.strip()] = value.strip().strip('"').strip("'")
    return values


class Api:
    def __init__(self, base):
        self.base = base.rstrip("/")

    def call(self, method, path, body=None, token=None):
        request = urllib.request.Request(self.base + path, method=method,
                                         data=None if body is None else json.dumps(body).encode())
        request.add_header("User-Agent", "BadmintonHub-restore-accounts/1.0")
        request.add_header("Accept", "application/json")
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


def restore_staff(api, token, get):
    print("\n[1] Nhân viên")
    status, body = api.call("GET", "/api/v1/admin/nhanviens", token=token)
    if status != 200:
        print(f"  Không đọc được danh sách nhân viên ({status} {message(body)})")
        return 1
    existing = {row["username"]: row for row in payload(body) or []}
    failures = 0
    for username, full_name, role, env_name in STAFF:
        password = get(env_name)
        row = existing.get(username)
        if row is None:
            if not password or len(password) < 12:
                print(f"  {username}: chưa có, nhưng {env_name} trống hoặc ngắn hơn 12 ký tự -> bỏ qua")
                failures += 1
                continue
            status, body = api.call("POST", "/api/v1/admin/nhanviens", token=token, body={
                "fullName": full_name, "username": username, "password": password, "role": role, "status": "ACTIVE"})
            ok = status in (200, 201)
            print(f"  {username}: tạo mới -> {'OK' if ok else f'LỖI {status} {message(body)}'}")
            failures += 0 if ok else 1
        elif row["status"] != "ACTIVE":
            status, body = api.call("PATCH", f"/api/v1/admin/nhanviens/{row['id']}/status", token=token,
                                    body={"status": "ACTIVE"})
            ok = status == 200
            print(f"  {username}: đang {row['status']} -> bật lại ACTIVE -> {'OK' if ok else f'LỖI {status} {message(body)}'}")
            failures += 0 if ok else 1
        else:
            print(f"  {username}: đã có và ACTIVE, giữ nguyên")
    return failures


def restore_customers(api, token, get):
    print("\n[2] Khách test")
    password = get("TEST_CUSTOMER_PASSWORD")
    if not password:
        print("  TEST_CUSTOMER_PASSWORD trống -> bỏ qua khách test")
        return 0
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
                print(f"  {email}: đã có, đã xác thực, giữ nguyên")
                continue
            print(f"  {email}: đã có nhưng chưa xác thực / bị khóa ({row['status']})")
        status, body = api.call("POST", f"/api/v1/admin/customer-accounts/{account_id}/verify-email", token=token)
        ok = status == 200
        print(f"  {email}: xác thực email -> {'OK' if ok else f'LỖI {status} {message(body)}'}")
        failures += 0 if ok else 1
    return failures


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--api", default="https://api-badminton.quangvinh.me")
    parser.add_argument("--env-file", default=None)
    parser.add_argument("--admin-user", default="admin")
    args = parser.parse_args()

    env = load_env(args.env_file)
    get = lambda key: os.environ.get(key) or env.get(key) or ""  # noqa: E731
    admin_password = get("ADMIN_PASSWORD") or get("STAFF_ADMIN_PASSWORD")
    if not admin_password:
        print("Thiếu STAFF_ADMIN_PASSWORD (trong --env-file hoặc biến môi trường)")
        return 2

    api = Api(args.api)
    status, body = api.call("POST", "/api/v1/auth/login", {"username": args.admin_user, "password": admin_password})
    token = (payload(body) or {}).get("accessToken") if status == 200 else None
    if not token:
        print(f"Không đăng nhập được ADMIN '{args.admin_user}' ({status} {message(body)}).")
        print("Nếu admin cũng bị INACTIVE: đặt STAFF_ADMIN_PASSWORD (>= 12 ký tự) trong deploy/.env rồi chạy "
              "'docker compose -f deploy/docker-compose.prod.yml up -d backend' để hardening bật lại.")
        return 2

    failures = restore_staff(api, token, get) + restore_customers(api, token, get)
    print("\nXong." if not failures else f"\nXong, còn {failures} mục lỗi (xem ở trên).")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
