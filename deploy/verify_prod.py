#!/usr/bin/env python3
"""
BadmintonHub - kịch bản kiểm thử End-to-End (nghiệp vụ OOAD + bảo mật Web) trên môi trường thật.

Chạy:
    python deploy/verify_prod.py --env-file deploy/.env
    python deploy/verify_prod.py --api https://api-badminton.quangvinh.me --fe https://badminton.quangvinh.me

Mật khẩu ADMIN lấy từ biến môi trường ADMIN_PASSWORD hoặc STAFF_ADMIN_PASSWORD trong --env-file.
Chỉ dùng thư viện chuẩn của Python. Kết quả: bảng PASS/FAIL trên console + file Markdown/JSON trong deploy/reports/.

Nhóm [8] (khóa đăng nhập theo tài khoản + IP) cần một client có IP khác. Khi chạy trên VPS, script gọi thẳng
backend trong mạng Docker (`docker compose exec`), nên request đó có IP nội bộ thay vì IP public. Không có Docker thì
nhóm này được bỏ qua. Nhóm [9] tạo một tài khoản ADMIN tạm `verify-admin-<số>` rồi khóa nó lại (không có API xóa).
"""
from __future__ import annotations

import argparse
import base64
import json
import os
import random
import shutil
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone
from pathlib import Path

VN_TZ = timezone(timedelta(hours=7))
UA = "BadmintonHub-verify/1.0"


class Http:
    def __init__(self, base: str, log: list):
        self.base = base.rstrip("/")
        self.log = log

    def call(self, method: str, path: str, body=None, token: str | None = None, headers: dict | None = None,
             quiet: bool = False):
        url = path if path.startswith("http") else self.base + path
        data = None if body is None else json.dumps(body).encode()
        req = urllib.request.Request(url, data=data, method=method)
        req.add_header("User-Agent", UA)
        req.add_header("Accept", "application/json")
        if body is not None:
            req.add_header("Content-Type", "application/json")
        if token:
            req.add_header("Authorization", "Bearer " + token)
        for k, v in (headers or {}).items():
            req.add_header(k, v)
        started = time.time()
        try:
            with urllib.request.urlopen(req, timeout=30) as resp:
                status, raw, hdrs = resp.status, resp.read(), dict(resp.headers)
        except urllib.error.HTTPError as err:
            status, raw, hdrs = err.code, err.read(), dict(err.headers)
        elapsed = int((time.time() - started) * 1000)
        try:
            payload = json.loads(raw.decode() or "null")
        except ValueError:
            payload = raw.decode(errors="replace")[:5000]
        if not quiet:
            short = payload if isinstance(payload, str) else {k: payload.get(k) for k in ("code", "message")} if isinstance(payload, dict) else payload
            self.log.append(f"{datetime.now(VN_TZ):%H:%M:%S} {method} {url} -> {status} ({elapsed} ms) {json.dumps(short, ensure_ascii=False)[:220]}")
        return status, payload, {k.lower(): v for k, v in hdrs.items()}


class Report:
    def __init__(self):
        self.rows: list[dict] = []

    def check(self, group: str, name: str, ok: bool, expected: str, actual: str):
        self.rows.append({"group": group, "name": name, "result": "PASS" if ok else "FAIL", "expected": expected, "actual": actual})
        mark = "PASS" if ok else "FAIL"
        print(f"  [{mark}] {name}\n         expected: {expected}\n         actual:   {actual}")
        return ok


def data(payload):
    return payload.get("data") if isinstance(payload, dict) else None


def load_env(path: str | None) -> dict:
    values = {}
    if path and Path(path).exists():
        for line in Path(path).read_text(encoding="utf-8").splitlines():
            if "=" in line and not line.strip().startswith("#"):
                k, v = line.split("=", 1)
                values[k.strip()] = v.strip()
    return values


def message(payload) -> str:
    return payload.get("message") or "" if isinstance(payload, dict) else ""


def jwt_claims(token: str) -> dict:
    part = token.split(".")[1]
    return json.loads(base64.urlsafe_b64decode(part + "=" * (-len(part) % 4)))


LOCKED_MESSAGE = "Too many failed login attempts"


class DirectBackend:
    """Gọi backend thẳng trong mạng Docker trên VPS, không qua Cloudflare: request mang IP nội bộ, khác IP public."""

    def __init__(self, compose_file: Path, backend: str = "backend", nginx: str = "nginx"):
        self.compose = ["docker", "compose", "-f", str(compose_file)]
        self.backend = backend
        self.nginx = nginx

    @staticmethod
    def detect(compose_file: Path, backend: str = "backend", nginx: str = "nginx") -> "DirectBackend | None":
        if not compose_file.exists() or not shutil.which("docker"):
            return None
        backend = DirectBackend(compose_file, backend, nginx)
        return backend if backend.request("/api/v1/health", None) is not None else None

    def request(self, path: str, body) -> int | None:
        payload = json.dumps(body) if body is not None else None
        # eclipse-temurin có sẵn curl; nếu không có thì dùng wget (busybox) trong container nginx.
        curl = ["curl", "-s", "-o", "/dev/null", "-w", "%{http_code}", "-H", "Content-Type: application/json"]
        curl += ["-d", payload, f"http://localhost:8080{path}"] if payload else [f"http://localhost:8080{path}"]
        try:
            out = subprocess.run(self.compose + ["exec", "-T", self.backend] + curl, capture_output=True, text=True, timeout=60)
            if out.returncode == 0 and out.stdout.strip().isdigit():
                return int(out.stdout.strip())
            wget = ["wget", "-q", "-O", "/dev/null", "--header", "Content-Type: application/json"]
            wget += ["--post-data", payload] if payload else []
            out = subprocess.run(self.compose + ["exec", "-T", self.nginx] + wget + [f"http://{self.backend}:8080{path}"],
                                 capture_output=True, text=True, timeout=60)
        except (OSError, subprocess.SubprocessError):
            return None
        if out.returncode == 0:
            return 200
        marker = "HTTP/1.1 "
        if marker in out.stderr:
            code = out.stderr.split(marker, 1)[1][:3]
            return int(code) if code.isdigit() else None
        return None


def vn_now() -> datetime:
    return datetime.now(VN_TZ).replace(tzinfo=None, microsecond=0)


def iso(dt: datetime) -> str:
    return dt.strftime("%Y-%m-%dT%H:%M:%S")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--api", default="https://api-badminton.quangvinh.me")
    parser.add_argument("--fe", default="https://badminton.quangvinh.me")
    parser.add_argument("--origin", default="https://badminton.quangvinh.me")
    parser.add_argument("--env-file", default=None)
    parser.add_argument("--admin-user", default="admin")
    parser.add_argument("--origin-ip", default=None, help="IP public của VPS để kiểm tra không truy cập trực tiếp được")
    parser.add_argument("--out-dir", default=str(Path(__file__).parent / "reports"))
    args = parser.parse_args()

    env = load_env(args.env_file)
    admin_password = os.environ.get("ADMIN_PASSWORD") or env.get("STAFF_ADMIN_PASSWORD")
    if not admin_password:
        print("Thiếu ADMIN_PASSWORD (hoặc STAFF_ADMIN_PASSWORD trong --env-file)")
        return 2

    log: list[str] = []
    api = Http(args.api, log)
    rep = Report()
    run_id = datetime.now(VN_TZ).strftime("%Y%m%d-%H%M%S")
    suffix = f"{int(time.time())}{random.randint(100, 999)}"
    password = "Verify-" + base64.urlsafe_b64encode(os.urandom(9)).decode() + "9a"

    print(f"=== BadmintonHub E2E verification {run_id} ===\nAPI: {args.api}\nFE:  {args.fe}\n")

    # ------------------------------------------------------------------ 0. Hạ tầng
    print("[0] Hạ tầng / domain")
    st, body, hdr = api.call("GET", "/api/v1/health")
    rep.check("Infra", "API health qua Cloudflare Tunnel", st == 200, "200", f"{st}")
    rep.check("Infra", "Phản hồi đi qua Cloudflare", "cf-ray" in hdr or "localhost" in args.api,
              "header cf-ray", hdr.get("cf-ray", "(none)"))
    fe = Http(args.fe, log)
    st_fe, body_fe, hdr_fe = fe.call("GET", "/")
    rep.check("Infra", "Frontend SPA phục vụ được", st_fe == 200 and "app-root" in str(body_fe), "200 + <app-root>", f"{st_fe}")
    st_env, body_env, _ = fe.call("GET", "/env.js")
    rep.check("Infra", "Frontend cấu hình API domain riêng", st_env == 200 and args.api in str(body_env),
              f"env.js chứa {args.api}", str(body_env)[:120])

    if args.origin_ip:
        import socket
        masked_ip = args.origin_ip.split(".")[0] + ".x.x.x"
        for port in (3000, 8080, 5432, 6379):
            try:
                socket.create_connection((args.origin_ip, port), timeout=5).close()
                reachable = True
            except OSError:
                reachable = False
            log.append(f"TCP {masked_ip}:{port} -> {'OPEN' if reachable else 'blocked'}")
            rep.check("Infra", f"Truy cập trực tiếp IP VPS cổng {port} bị chặn (chỉ qua Tunnel)", not reachable, "không kết nối được", "OPEN" if reachable else "blocked")

    # ------------------------------------------------------------------ 1. Security headers & CORS
    print("\n[1] HTTP Security Headers & CORS")
    required = {
        "strict-transport-security": "max-age",
        "content-security-policy": "default-src",
        "x-frame-options": "DENY",
        "x-content-type-options": "nosniff",
        "referrer-policy": "",
    }
    for label, headers_ in (("API", hdr), ("Frontend", hdr_fe)):
        for h, must in required.items():
            val = headers_.get(h)
            rep.check("Headers", f"{label}: {h}", val is not None and must.lower() in val.lower(), f"có '{must or 'giá trị'}'", str(val))
    st, _, ch = api.call("OPTIONS", "/api/v1/customer/auth/login", headers={
        "Origin": args.origin, "Access-Control-Request-Method": "POST", "Access-Control-Request-Headers": "content-type"})
    rep.check("CORS", "Origin hợp lệ được phép", ch.get("access-control-allow-origin") == args.origin,
              f"ACAO = {args.origin}", f"{st} ACAO={ch.get('access-control-allow-origin')}")
    st, _, ch = api.call("OPTIONS", "/api/v1/customer/auth/login", headers={
        "Origin": "https://evil.example.com", "Access-Control-Request-Method": "POST"})
    rep.check("CORS", "Origin lạ bị chặn", st == 403 and not ch.get("access-control-allow-origin"),
              "403, không có ACAO", f"{st} ACAO={ch.get('access-control-allow-origin')}")

    # ------------------------------------------------------------------ 2. Authentication
    print("\n[2] Authentication: đăng ký, xác thực email, JWT")
    st, body, _ = api.call("POST", "/api/v1/auth/login", {"username": args.admin_user, "password": admin_password})
    admin_token = (data(body) or {}).get("accessToken")
    admin_id = (data(body) or {}).get("nhanvienId")
    rep.check("AuthN", "ADMIN đăng nhập (mật khẩu đã xoay vòng, không phải admin123)", st == 200 and bool(admin_token), "200 + accessToken", f"{st}")
    st, body, _ = api.call("POST", "/api/v1/auth/login", {"username": "manager", "password": "admin123"})
    rep.check("AuthN", "Mật khẩu demo mặc định admin123 không còn dùng được", st == 401, "401", f"{st}")

    users = {}
    for key in ("A", "B"):
        # Địa chỉ test chính thức của Resend: luôn "delivered", không làm hỏng uy tín domain gửi.
        email = f"delivered+verify.{key.lower()}.{suffix}@resend.dev"
        phone = "09" + "".join(random.choice("0123456789") for _ in range(8))
        st, body, _ = api.call("POST", "/api/v1/customer/auth/register",
                               {"fullName": f"Khach {key} Kiem Thu", "email": email, "phoneNumber": phone, "password": password})
        users[key] = {"email": email, "accountId": (data(body) or {}).get("accountId")}
        rep.check("AuthN", f"Đăng ký khách {key}", st == 201 and users[key]["accountId"] is not None, "201", f"{st} {email}")

    st, body, _ = api.call("POST", "/api/v1/customer/auth/register",
                           {"fullName": "<script>alert(1)</script>", "email": f"xss.{suffix}@example.com", "phoneNumber": "0912345678", "password": password})
    rep.check("XSS", "Input chứa <script> bị từ chối", st == 400, "400 VALIDATION_ERROR", f"{st} {body.get('message') if isinstance(body, dict) else ''}")
    st, body, _ = api.call("POST", "/api/v1/customer/auth/register",
                           {"fullName": "Weak Pass", "email": f"weak.{suffix}@example.com", "phoneNumber": "0912345679", "password": "12345678"})
    rep.check("AuthN", "Chính sách mật khẩu (thiếu chữ cái) bị từ chối", st == 400, "400", f"{st}")

    st, body, _ = api.call("POST", "/api/v1/customer/auth/login", {"email": users["A"]["email"], "password": password})
    rep.check("AuthN", "Chưa xác thực email -> không được đăng nhập", st == 403 and body.get("code") == "EMAIL_NOT_VERIFIED",
              "403 EMAIL_NOT_VERIFIED", f"{st} {body.get('code') if isinstance(body, dict) else body}")
    st, body, _ = api.call("GET", "/api/v1/customer/auth/verify-email?token=invalid-token-123")
    rep.check("AuthN", "Token xác thực email giả bị từ chối", st == 400, "400", f"{st}")

    time.sleep(2)  # email gửi bất đồng bộ sau commit
    st, body, _ = api.call("GET", "/api/v1/admin/email-logs?limit=50", token=admin_token)
    logs = data(body) or []
    # A và B có cùng dạng che "de***@resend.dev" -> lấy 2 log VERIFY_EMAIL mới nhất (API trả mới nhất trước).
    expect_sent = bool(env.get("RESEND_API_KEY"))
    hits = [l for l in logs if l["eventType"] == "VERIFY_EMAIL" and l["recipientMasked"] == "de***@resend.dev"][:2]
    for key, hit in zip(("B", "A"), hits + [None] * (2 - len(hits))):
        rep.check("Email", f"Observer kích hoạt email xác thực (Resend) cho {key}", hit is not None,
                  "log VERIFY_EMAIL (SENT/SKIPPED/FAILED)", f"{hit['status']} provider={hit['provider']} id={hit['providerMessageId']}" if hit else "không thấy")
        if expect_sent:
            rep.check("Email", f"Resend nhận email xác thực của {key} (có message id)",
                      hit is not None and hit["status"] == "SENT" and bool(hit["providerMessageId"]),
                      "SENT + providerMessageId", f"{hit['status']} id={hit['providerMessageId']}" if hit else "không thấy")

    for key in ("A", "B"):
        st, _, _ = api.call("POST", f"/api/v1/admin/customer-accounts/{users[key]['accountId']}/verify-email", token=admin_token)
        rep.check("AuthN", f"ADMIN xác thực thủ công tài khoản {key}", st == 200, "200", f"{st}")
        st, body, _ = api.call("POST", "/api/v1/customer/auth/login", {"email": users[key]["email"], "password": password})
        d = data(body) or {}
        users[key].update(token=d.get("accessToken"), refresh=d.get("refreshToken"))
        rep.check("AuthN", f"Khách {key} đăng nhập nhận Access + Refresh token", st == 200 and d.get("refreshToken") and d.get("role") == "CUSTOMER",
                  "200, role=CUSTOMER, expiresIn=900s", f"{st} role={d.get('role')} expiresIn={d.get('expiresIn')} refreshExpiresIn={d.get('refreshExpiresIn')}")

    token_a, token_b = users["A"]["token"], users["B"]["token"]
    header, payload_, sig = token_a.split(".")
    claims = json.loads(base64.urlsafe_b64decode(payload_ + "=" * (-len(payload_) % 4)))
    rep.check("AuthN", "JWT có iss/jti/exp, không chứa mật khẩu", claims.get("iss") == "badmintonhub" and "jti" in claims and "exp" in claims and "password" not in json.dumps(claims),
              "iss=badmintonhub, jti, exp", json.dumps({k: claims.get(k) for k in ("iss", "role", "sub_type", "typ")}))
    tampered = header + "." + base64.urlsafe_b64encode(json.dumps({**claims, "role": "ADMIN"}).encode()).decode().rstrip("=") + "." + sig
    st, _, _ = api.call("GET", "/api/v1/admin/email-logs", token=tampered)
    rep.check("AuthN", "JWT bị sửa (role=ADMIN) bị từ chối", st == 401, "401", f"{st}")
    none_alg = base64.urlsafe_b64encode(b'{"alg":"none","typ":"JWT"}').decode().rstrip("=") + "." + payload_ + "."
    st, _, _ = api.call("GET", "/api/v1/customer/bookings", token=none_alg)
    rep.check("AuthN", "JWT alg=none bị từ chối", st == 401, "401", f"{st}")

    # ------------------------------------------------------------------ 3. Nghiệp vụ + race condition
    print("\n[3] Nghiệp vụ OOAD: đặt sân, chống trùng lịch (race condition), check-in, hủy")
    st, body, _ = api.call("GET", "/api/v1/customer/courts", token=token_a)
    courts = [c for c in (data(body) or []) if c.get("status") == "SAN_SONG"]
    rep.check("Booking", "Khách xem danh sách sân", st == 200 and len(courts) > 0, "200, >0 sân SAN_SONG", f"{st} {len(courts)} sân")
    st, body, _ = api.call("GET", f"/api/v1/customer/availability?date={vn_now().date()}", token=token_a)
    slots = data(body) if isinstance(data(body), list) else []
    leaked_keys = {k for sl in slots for k in sl} - {"loaisanId", "startTime", "endTime"}
    rep.check("Privacy", "Lịch trống theo ngày không lộ thông tin người đặt", st == 200 and not leaked_keys,
              "200, chỉ loaisanId/startTime/endTime", f"{st} {len(slots)} khung, trường thừa={sorted(leaked_keys) or 'không'}")

    race_result = None
    for attempt in range(4):
        court = random.choice(courts)
        day = vn_now().date() + timedelta(days=random.randint(3, 25))
        start = datetime.combine(day, datetime.min.time()) + timedelta(hours=random.randint(6, 20), minutes=random.choice([0, 30]))
        end = start + timedelta(hours=1)
        req = {"loaisanId": court["id"], "startTime": iso(start), "endTime": iso(end)}
        barrier = threading.Barrier(6)

        def fire(tok):
            barrier.wait()
            return api.call("POST", "/api/v1/customer/bookings", req, token=tok)

        with ThreadPoolExecutor(max_workers=6) as pool:
            results = list(pool.map(fire, [token_a, token_b] * 3))
        codes = [r[0] for r in results]
        if codes.count(201) == 1:
            race_result = (court, start, end, results)
            break
        if codes.count(201) > 1:
            race_result = (court, start, end, results)
            break
    codes = [r[0] for r in race_result[3]] if race_result else []
    rep.check("Race", "6 request đồng thời (A,B) cùng sân/cùng giờ -> chỉ 1 thành công", codes.count(201) == 1 and codes.count(409) == 5,
              "1 x 201, 5 x 409 BOOKING_TIME_CONFLICT", f"{sorted(codes)} sân {race_result[0]['code'] if race_result else '?'} {iso(race_result[1]) if race_result else ''}")
    winner = next(((i, r) for i, r in enumerate(race_result[3]) if r[0] == 201), None) if race_result else None
    owner_key = "A" if winner and winner[0] % 2 == 0 else "B"
    other_key = "B" if owner_key == "A" else "A"
    booking = data(winner[1][1]) if winner else {}
    booking_id = booking.get("lichdatId")
    print(f"         -> đơn thắng thuộc khách {owner_key}: {booking.get('lichdatCode')} ({booking_id})")

    # ------------------------------------------------------------------ 3b. Cọc online
    print("\n[3b] Cọc online: giữ chỗ CHO_COC, số tiền do backend tính, mô phỏng ngân hàng xác nhận")
    owner_tok, other_tok = users[owner_key]["token"], users[other_key]["token"]
    rep.check("Deposit", "Đặt online -> CHO_COC (giữ chỗ, chờ chuyển khoản cọc)", booking.get("status") == "CHO_COC" and bool(booking.get("depositDueAt")),
              "status=CHO_COC + depositDueAt", f"{booking.get('status')} hạn={booking.get('depositDueAt')}")
    st, body, _ = api.call("GET", f"/api/v1/customer/deposit-quote?loaisanId={race_result[0]['id']}&startTime={iso(race_result[1])}&endTime={iso(race_result[2])}", token=owner_tok)
    quote = data(body) or {}
    st, body, _ = api.call("GET", f"/api/v1/customer/bookings/{booking_id}/deposit", token=owner_tok)
    dep = data(body) or {}
    rep.check("Deposit", "Số tiền cọc do backend tính (30% tiền sân), có mã QR", st == 200 and dep.get("paymentStatus") == "PENDING" and dep.get("qrPayload")
              and abs(float(dep.get("amount") or 0) - float(quote.get("minimumDeposit") or -1)) < 0.01,
              "200 PENDING, amount = minimumDeposit", f"{st} amount={dep.get('amount')} min={quote.get('minimumDeposit')} sân={quote.get('estimatedAmount')}")
    st, _, _ = api.call("GET", f"/api/v1/customer/bookings/{booking_id}/deposit", token=other_tok)
    rep.check("IDOR", f"Khách {other_key} xem mã QR cọc của {owner_key} -> bị chặn", st in (403, 404), "403/404", f"{st}")
    st, _, _ = api.call("POST", f"/api/v1/customer/bookings/{booking_id}/deposit/simulate", token=other_tok)
    rep.check("IDOR", f"Khách {other_key} xác nhận cọc thay {owner_key} -> bị chặn", st in (403, 404), "403/404", f"{st}")
    st, body, _ = api.call("POST", f"/api/v1/customer/bookings/{booking_id}/deposit/simulate", token=owner_tok)
    rep.check("Deposit", "Ngân hàng (mô phỏng) xác nhận cọc -> CHO_COC => DA_COC", st == 200 and (data(body) or {}).get("status") == "DA_COC"
              and float((data(body) or {}).get("depositAmount") or 0) > 0, "200 status=DA_COC, depositAmount>0",
              f"{st} {(data(body) or {}).get('status')} cọc={(data(body) or {}).get('depositAmount')}")
    st, _, _ = api.call("POST", f"/api/v1/customer/bookings/{booking_id}/deposit/simulate", token=owner_tok)
    rep.check("Deposit", "Xác nhận cọc lần 2 bị từ chối", st == 400, "400", f"{st}")

    # ------------------------------------------------------------------ 4. IDOR / RBAC
    print("\n[4] Authorization: RBAC & chống IDOR/BOLA")
    st, _, _ = api.call("GET", f"/api/v1/customer/bookings/{booking_id}", token=owner_tok)
    rep.check("IDOR", "Chủ đơn xem được đơn của mình", st == 200, "200", f"{st}")
    st, body, _ = api.call("GET", f"/api/v1/customer/bookings/{booking_id}", token=other_tok)
    rep.check("IDOR", f"Khách {other_key} xem đơn của {owner_key} -> bị chặn", st in (403, 404), "403/404", f"{st} {body.get('code') if isinstance(body, dict) else ''}")
    st, _, _ = api.call("POST", f"/api/v1/customer/bookings/{booking_id}/cancel", {"reason": "idor"}, token=other_tok)
    rep.check("IDOR", f"Khách {other_key} hủy đơn của {owner_key} -> bị chặn", st in (403, 404), "403/404", f"{st}")
    st, _, _ = api.call("POST", f"/api/v1/customer/bookings/{booking_id}/check-in", token=other_tok)
    rep.check("IDOR", f"Khách {other_key} check-in đơn của {owner_key} -> bị chặn", st in (403, 404), "403/404", f"{st}")
    st, body, _ = api.call("GET", "/api/v1/customer/bookings", token=other_tok)
    leaked = [b for b in (data(body) or []) if b.get("lichdatId") == booking_id]
    rep.check("IDOR", "Danh sách 'đơn của tôi' không lộ đơn người khác", st == 200 and not leaked, "không chứa đơn của người khác", f"{st} leaked={len(leaked)}")

    st, _, _ = api.call("GET", "/api/v1/admin/email-logs", token=token_a)
    rep.check("RBAC", "CUSTOMER gọi API ADMIN (email-logs) -> 403", st == 403, "403", f"{st}")
    st, _, _ = api.call("GET", "/api/v1/admin/nhanviens", token=token_a)
    rep.check("RBAC", "CUSTOMER gọi API ADMIN (nhanviens) -> 403", st == 403, "403", f"{st}")
    st, _, _ = api.call("POST", f"/api/v1/lichdats/{booking_id}/cancel", {"reason": "x"}, token=owner_tok)
    rep.check("RBAC", "CUSTOMER gọi API nhân viên (hủy lịch quầy) -> 403", st == 403, "403", f"{st}")
    st, _, _ = api.call("GET", "/api/v1/reports/daily-revenue", token=token_a)
    rep.check("RBAC", "CUSTOMER xem báo cáo doanh thu -> 403", st == 403, "403", f"{st}")
    st, _, _ = api.call("GET", "/api/v1/customer/bookings")
    rep.check("RBAC", "Không có token -> 401", st == 401, "401", f"{st}")
    st, _, _ = api.call("GET", "/api/v1/customer/bookings", token=admin_token)
    rep.check("RBAC", "Token nhân viên gọi API khách -> 403", st == 403, "403", f"{st}")

    # ------------------------------------------------------------------ 5. Check-in & hủy (State pattern)
    print("\n[5] Vòng đời đơn (State pattern): check-in tự phục vụ & hủy")
    st, body, _ = api.call("POST", f"/api/v1/customer/bookings/{booking_id}/check-in", token=owner_tok)
    rep.check("State", "Check-in ngoài khung giờ cho phép bị từ chối", st == 400, "400", f"{st} {body.get('message') if isinstance(body, dict) else ''}")

    soon = None
    for court in random.sample(courts, len(courts)):
        start = vn_now() + timedelta(minutes=10)
        st, body, _ = api.call("POST", "/api/v1/customer/bookings",
                               {"loaisanId": court["id"], "startTime": iso(start), "endTime": iso(start + timedelta(minutes=60))}, token=token_a)
        if st == 201:
            soon = data(body)
            break
    rep.check("Booking", "Khách A đặt sân bắt đầu sau 10 phút", soon is not None, "201", "ok" if soon else "không còn sân trống")
    if soon:
        st, body, _ = api.call("POST", f"/api/v1/customer/bookings/{soon['lichdatId']}/check-in", token=token_a)
        rep.check("Deposit", "Chưa cọc thì không check-in được (ChoCocState)", st == 400, "400", f"{st} {body.get('message') if isinstance(body, dict) else ''}")
        st, body, _ = api.call("POST", f"/api/v1/customer/bookings/{soon['lichdatId']}/deposit/simulate", token=token_a)
        rep.check("Deposit", "Cọc xong đơn sắp chơi -> DA_COC", st == 200 and (data(body) or {}).get("status") == "DA_COC", "200 DA_COC", f"{st} {(data(body) or {}).get('status')}")
        st, body, _ = api.call("POST", f"/api/v1/customer/bookings/{soon['lichdatId']}/check-in", token=token_a)
        rep.check("State", "Tự check-in trong khung giờ -> DA_COC => DANG_CHOI", st == 200 and (data(body) or {}).get("status") == "DANG_CHOI",
                  "200 status=DANG_CHOI", f"{st} {(data(body) or {}).get('status')}")
        st, body, _ = api.call("POST", f"/api/v1/customer/bookings/{soon['lichdatId']}/cancel", {"reason": "x"}, token=token_a)
        rep.check("State", "Không thể hủy online đơn đã check-in / sát giờ chơi (<2h)", st == 400, "400", f"{st} {body.get('message') if isinstance(body, dict) else ''}")

    st, body, _ = api.call("POST", f"/api/v1/customer/bookings/{booking_id}/cancel", {"reason": "Kiem thu huy"}, token=owner_tok)
    rep.check("State", "Chủ đơn hủy đơn (>2h trước giờ chơi) -> DA_HUY", st == 200 and (data(body) or {}).get("status") == "DA_HUY",
              "200 status=DA_HUY", f"{st} {(data(body) or {}).get('status')}")
    st, body, _ = api.call("POST", f"/api/v1/customer/bookings/{booking_id}/cancel", {"reason": "again"}, token=owner_tok)
    rep.check("State", "Hủy lần 2 bị từ chối (DaHuyState)", st == 400, "400 'already cancelled'", f"{st} {body.get('message') if isinstance(body, dict) else ''}")
    st, body, _ = api.call("POST", "/api/v1/customer/bookings",
                           {"loaisanId": race_result[0]["id"], "startTime": iso(race_result[1]), "endTime": iso(race_result[2])}, token=other_tok)
    rep.check("Booking", "Sau khi hủy, khung giờ được giải phóng cho người khác", st == 201, "201", f"{st}")
    if st == 201:
        rebooked = data(body) or {}
        st, body, _ = api.call("POST", f"/api/v1/customer/bookings/{rebooked.get('lichdatId')}/cancel", {"reason": "doi y"}, token=other_tok)
        rep.check("Deposit", "Đơn chưa cọc hủy được ngay (chưa thu tiền) -> DA_HUY", st == 200 and (data(body) or {}).get("status") == "DA_HUY",
                  "200 DA_HUY", f"{st} {(data(body) or {}).get('status')}")

    time.sleep(2)
    st, body, _ = api.call("GET", "/api/v1/admin/email-logs?limit=100", token=admin_token)
    events = {l["eventType"] for l in (data(body) or [])}
    for ev in ("BOOKING_CREATED", "BOOKING_CHECKED_IN", "BOOKING_CANCELLED"):
        rep.check("Email", f"Observer kích hoạt email {ev}", ev in events, "có log", "có" if ev in events else "không")

    # ------------------------------------------------------------------ 6. Refresh token rotation / revocation
    print("\n[6] Refresh token: rotation + phát hiện dùng lại")
    r1 = users["B"]["refresh"]
    st, body, _ = api.call("POST", "/api/v1/auth/refresh", {"refreshToken": r1})
    r2 = (data(body) or {}).get("refreshToken")
    rep.check("Token", "Refresh hợp lệ -> cặp token mới (rotation)", st == 200 and r2 and r2 != r1, "200, refreshToken mới", f"{st}")
    st, _, _ = api.call("POST", "/api/v1/auth/refresh", {"refreshToken": r1})
    rep.check("Token", "Dùng lại refresh token cũ -> 401", st == 401, "401", f"{st}")
    st, _, _ = api.call("POST", "/api/v1/auth/refresh", {"refreshToken": r2})
    rep.check("Token", "Phát hiện reuse -> thu hồi cả family (token mới cũng chết)", st == 401, "401", f"{st}")
    sid_a = jwt_claims(token_a).get("sid")
    rep.check("Token", "Access token gắn với phiên đăng nhập (claim sid)", bool(sid_a), "có claim sid", "có" if sid_a else "không có")
    st, body, _ = api.call("POST", "/api/v1/customer/auth/login", {"email": users["A"]["email"], "password": password})
    token_a_other = (data(body) or {}).get("accessToken")
    st0, _, _ = api.call("GET", "/api/v1/customer/bookings", token=token_a)
    rep.check("Token", "Trước khi logout: access token của phiên 1 dùng được", st0 == 200, "200", f"{st0}")
    st, _, _ = api.call("POST", "/api/v1/auth/logout", {"refreshToken": users["A"]["refresh"]})
    st2, _, _ = api.call("POST", "/api/v1/auth/refresh", {"refreshToken": users["A"]["refresh"]})
    rep.check("Token", "Logout thu hồi refresh token", st == 200 and st2 == 401, "logout 200, refresh 401", f"{st}/{st2}")
    st, _, _ = api.call("GET", "/api/v1/customer/bookings", token=token_a)
    rep.check("Token", "Sau logout: access token cũ (chưa hết hạn) bị từ chối ngay", st == 401, "401", f"{st}")
    st, _, _ = api.call("GET", "/api/v1/customer/bookings", token=token_a_other)
    rep.check("Token", "Logout chỉ thu hồi phiên đó: phiên khác của cùng khách vẫn dùng được", st == 200, "200", f"{st}")

    # ------------------------------------------------------------------ 7. Injection
    print("\n[7] Injection")
    st, body, _ = api.call("POST", "/api/v1/auth/login", {"username": "admin' OR '1'='1' --", "password": "x' OR '1'='1"})
    rep.check("SQLi", "SQL Injection vào đăng nhập nhân viên -> 401 (không bypass, không 500)", st == 401, "401", f"{st}")

    # ------------------------------------------------------------------ 8. Khóa đăng nhập theo (tài khoản, IP)
    print("\n[8] Khóa đăng nhập theo tài khoản + IP (kẻ tấn công không khóa được chủ tài khoản)")
    direct = DirectBackend.detect(Path(__file__).parent / "docker-compose.prod.yml")
    if direct is None:
        print("  [SKIP] Cần chạy trên VPS có Docker để có client thứ hai với IP khác")
        log.append("[8] bỏ qua: không gọi được backend trong mạng Docker")
    else:
        victim = {"email": users["B"]["email"], "password": password}

        def customer_login(body):
            # Rate limit theo IP (5 lần/phút) chặn trước khi tới bộ đếm sai mật khẩu: chờ hết cửa sổ rồi thử lại.
            for _ in range(4):
                st_, body_, h_ = api.call("POST", "/api/v1/customer/auth/login", body)
                if st_ == 429 and LOCKED_MESSAGE not in message(body_):
                    time.sleep(int(h_.get("retry-after", "60")) + 1)
                    continue
                return st_, body_
            return st_, body_

        attack = []
        for i in range(8):
            st, body = customer_login({"email": victim["email"], "password": f"Wrong-pass-{i}"})
            attack.append(st)
            if st == 429:
                break
        locked = attack[-1] == 429
        rep.check("Lockout", "IP kẻ tấn công nhập sai mật khẩu của khách B nhiều lần -> bị khóa", locked,
                  "429 'Too many failed login attempts'", f"{attack} {message(body)[:60]}")
        st = direct.request("/api/v1/customer/auth/login", victim)
        rep.check("Lockout", "Chủ tài khoản B đăng nhập từ IP khác (mạng nội bộ) -> vẫn vào được", st == 200, "200", f"{st}")
        st, body = customer_login(victim)
        rep.check("Lockout", "Từ IP kẻ tấn công, kể cả đúng mật khẩu vẫn bị khóa", st == 429 and LOCKED_MESSAGE in message(body),
                  "429 'Too many failed login attempts'", f"{st} {message(body)[:60]}")

    # ------------------------------------------------------------------ 9. Bảo vệ tài khoản ADMIN
    print("\n[9] Bảo vệ ADMIN: không tự khóa mình, không khóa / hạ quyền ADMIN cuối cùng")
    st, body, _ = api.call("PATCH", f"/api/v1/admin/nhanviens/{admin_id}/status", {"status": "ACTIVE"}, token=admin_token)
    rep.check("AdminGuard", "ADMIN đổi trạng thái tài khoản của chính mình -> bị từ chối", st == 400 and "own account" in message(body),
              "400 'own account'", f"{st} {message(body)}")
    st, body, _ = api.call("PATCH", f"/api/v1/admin/nhanviens/{admin_id}/role", {"role": "ADMIN"}, token=admin_token)
    rep.check("AdminGuard", "ADMIN đổi vai trò của chính mình -> bị từ chối", st == 400 and "own account" in message(body),
              "400 'own account'", f"{st} {message(body)}")

    temp_admin = f"verify-admin-{suffix}"
    st, body, _ = api.call("POST", "/api/v1/admin/nhanviens", {"fullName": "Verify Temp Admin", "username": temp_admin,
                                                              "password": password, "role": "ADMIN", "status": "ACTIVE"}, token=admin_token)
    temp_id = (data(body) or {}).get("id")
    rep.check("AdminGuard", "Tạo ADMIN tạm thứ hai", st in (200, 201) and bool(temp_id), "200/201", f"{st} {temp_admin}")
    st, body, _ = api.call("POST", "/api/v1/auth/login", {"username": temp_admin, "password": password})
    temp_token = (data(body) or {}).get("accessToken")
    st, body, _ = api.call("PATCH", f"/api/v1/admin/nhanviens/{temp_id}/status", {"status": "INACTIVE"}, token=admin_token)
    rep.check("AdminGuard", "Khóa một ADMIN khi vẫn còn ADMIN khác hoạt động -> được phép", st == 200 and (data(body) or {}).get("status") == "INACTIVE",
              "200 status=INACTIVE", f"{st} {(data(body) or {}).get('status')}")

    st, body, _ = api.call("GET", "/api/v1/admin/nhanviens", token=admin_token)
    active_admins = [n["username"] for n in (data(body) or []) if n.get("role") == "ADMIN" and n.get("status") == "ACTIVE"]
    if not temp_token or active_admins != [args.admin_user]:
        print(f"  [SKIP] Cần đúng 1 ADMIN đang hoạt động là '{args.admin_user}' (hiện có: {active_admins})")
        log.append(f"[9] bỏ qua kiểm thử ADMIN cuối cùng: active ADMIN = {active_admins}")
    else:
        # ADMIN tạm đã bị khóa nhưng access token còn hạn: '{admin}' giờ là ADMIN hoạt động duy nhất.
        st, body, _ = api.call("PATCH", f"/api/v1/admin/nhanviens/{admin_id}/status", {"status": "INACTIVE"}, token=temp_token)
        if st == 200:
            api.call("PATCH", f"/api/v1/admin/nhanviens/{admin_id}/status", {"status": "ACTIVE"}, token=temp_token)
        rep.check("AdminGuard", "Khóa ADMIN hoạt động cuối cùng -> bị từ chối", st == 400 and "At least one active ADMIN" in message(body),
                  "400 'At least one active ADMIN'", f"{st} {message(body)}")
        st, body, _ = api.call("PATCH", f"/api/v1/admin/nhanviens/{admin_id}/role", {"role": "QUAN_LY"}, token=temp_token)
        if st == 200:
            api.call("PATCH", f"/api/v1/admin/nhanviens/{admin_id}/role", {"role": "ADMIN"}, token=temp_token)
        rep.check("AdminGuard", "Hạ quyền ADMIN hoạt động cuối cùng -> bị từ chối", st == 400 and "At least one active ADMIN" in message(body),
                  "400 'At least one active ADMIN'", f"{st} {message(body)}")
    st, body, _ = api.call("GET", "/api/v1/admin/nhanviens", token=admin_token)
    me = next((n for n in (data(body) or []) if n.get("id") == admin_id), {})
    rep.check("AdminGuard", f"Sau kiểm thử: '{args.admin_user}' vẫn là ADMIN đang hoạt động", me.get("role") == "ADMIN" and me.get("status") == "ACTIVE",
              "ADMIN / ACTIVE", f"{me.get('role')} / {me.get('status')}")

    # ------------------------------------------------------------------ 10. Rate limiting (cuối cùng)
    print("\n[10] Rate limiting")
    codes = [api.call("POST", "/api/v1/customer/auth/login", {"email": f"nobody{i}.{suffix}@example.com", "password": "Wrong-pass-1"})[0] for i in range(8)]
    rep.check("RateLimit", "Spam đăng nhập khách (8 lần/phút) -> 429", 429 in codes, "có 429", str(codes))
    codes = [api.call("POST", "/api/v1/auth/login", {"username": "bruteforce-target", "password": f"wrong-{i}"})[0] for i in range(8)]
    rep.check("RateLimit", "Brute-force đăng nhập nhân viên -> 429", 429 in codes, "có 429", str(codes))
    st, _, h = api.call("POST", "/api/v1/auth/login", {"username": "bruteforce-target", "password": "wrong"})
    rep.check("RateLimit", "429 kèm Retry-After", st == 429 and h.get("retry-after"), "Retry-After", f"{st} Retry-After={h.get('retry-after')}")
    codes = [api.call("POST", "/api/v1/customer/auth/resend-verification", {"email": users["A"]["email"]})[0] for _ in range(6)]
    rep.check("RateLimit", "Spam API gửi lại email xác thực (Resend) -> 429", 429 in codes, "có 429", str(codes))

    # ------------------------------------------------------------------ Tổng kết
    passed = sum(1 for r in rep.rows if r["result"] == "PASS")
    total = len(rep.rows)
    print(f"\n=== KẾT QUẢ: {passed}/{total} PASS ===")
    out = Path(args.out_dir)
    out.mkdir(parents=True, exist_ok=True)
    md = [f"# BadmintonHub – Báo cáo kiểm thử E2E trên môi trường thật ({run_id})", "",
          f"- API: `{args.api}`", f"- Frontend: `{args.fe}`", f"- Kết quả: **{passed}/{total} PASS**", "",
          "| # | Nhóm | Kiểm thử | Kỳ vọng | Thực tế | Kết quả |", "|---|---|---|---|---|---|"]
    for i, r in enumerate(rep.rows, 1):
        md.append(f"| {i} | {r['group']} | {r['name']} | {r['expected']} | {r['actual'].replace('|', '/')} | {'✅' if r['result'] == 'PASS' else '❌'} {r['result']} |")
    md += ["", "## Nhật ký request (rút gọn)", "", "```"] + log + ["```", ""]
    (out / f"verify_report_{run_id}.md").write_text("\n".join(md), encoding="utf-8")
    (out / f"verify_report_{run_id}.json").write_text(json.dumps({"runId": run_id, "api": args.api, "fe": args.fe, "passed": passed, "total": total, "checks": rep.rows, "log": log}, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Báo cáo: {out / f'verify_report_{run_id}.md'}")
    return 0 if passed == total else 1


if __name__ == "__main__":
    sys.exit(main())
