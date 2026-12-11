#!/usr/bin/env python3
"""
BadmintonHub - kiểm thử luồng nghiệp vụ tại quầy (nhân viên) trên môi trường thật.

    python deploy/verify_staff_flow.py --env-file deploy/.env

Bao phủ các API mà frontend nhân viên sử dụng: đăng nhập 3 vai trò, dữ liệu danh mục, lịch sân,
vòng đời đơn (đặt cọc -> đổi lịch -> khuyến mãi -> check-in -> dịch vụ -> QR -> check-out),
hủy kèm hoàn cọc, báo cáo doanh thu, quản lý nhân viên và phân quyền theo vai trò.
Lưu ý: script tạo dữ liệu thật (2 đơn đặt sân + 1 nhân viên test bị vô hiệu hóa ngay sau đó).
"""
from __future__ import annotations

import argparse
import json
import random
import secrets
import sys
import time
import urllib.error
import urllib.request
import uuid
from datetime import datetime, timedelta, timezone
from pathlib import Path

VN_TZ = timezone(timedelta(hours=7))


class Api:
    def __init__(self, base: str, log: list):
        self.base = base.rstrip("/")
        self.log = log

    def call(self, method, path, body=None, token=None, idem=False):
        req = urllib.request.Request(self.base + path, method=method,
                                     data=None if body is None else json.dumps(body).encode())
        req.add_header("User-Agent", "BadmintonHub-staff-verify/1.0")
        req.add_header("Accept", "application/json")
        if body is not None:
            req.add_header("Content-Type", "application/json")
        if token:
            req.add_header("Authorization", "Bearer " + token)
        if idem:
            req.add_header("Idempotency-Key", str(uuid.uuid4()))
        started = time.time()
        try:
            with urllib.request.urlopen(req, timeout=40) as resp:
                status, raw = resp.status, resp.read()
        except urllib.error.HTTPError as err:
            status, raw = err.code, err.read()
        except Exception as exc:  # timeout, connection reset...
            status, raw = 0, str(exc).encode()
        try:
            payload = json.loads(raw.decode() or "null")
        except ValueError:
            payload = raw.decode(errors="replace")[:300]
        ms = int((time.time() - started) * 1000)
        msg = payload.get("message") if isinstance(payload, dict) else payload
        self.log.append(f"{datetime.now(VN_TZ):%H:%M:%S} {method} {path} -> {status} ({ms} ms) {str(msg)[:120]}")
        return status, payload, ms


def data(p):
    return p.get("data") if isinstance(p, dict) else None


def load_env(path):
    values = {}
    if path and Path(path).exists():
        for line in Path(path).read_text(encoding="utf-8").splitlines():
            if "=" in line and not line.lstrip().startswith("#"):
                k, v = line.split("=", 1)
                values[k.strip()] = v.strip()
    return values


def iso(dt):
    return dt.strftime("%Y-%m-%dT%H:%M:%S")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--api", default="https://api-badminton.quangvinh.me")
    ap.add_argument("--env-file", default=None)
    ap.add_argument("--out-dir", default=str(Path(__file__).parent / "reports"))
    args = ap.parse_args()
    env = load_env(args.env_file)

    log, rows = [], []
    api = Api(args.api, log)
    slow = []

    def check(group, name, ok, expected, actual):
        rows.append({"group": group, "name": name, "result": "PASS" if ok else "FAIL", "expected": expected, "actual": str(actual)})
        print(f"  [{'PASS' if ok else 'FAIL'}] {name}  ->  {actual}")
        return ok

    def get(path, token, name, group="Read", expect=200):
        st, body, ms = api.call("GET", path, token=token)
        if ms > 3000:
            slow.append(f"{path} {ms}ms")
        n = len(data(body)) if isinstance(data(body), list) else ("obj" if data(body) else "-")
        check(group, name, st == expect, str(expect), f"{st} ({ms} ms, {n})")
        return data(body)

    run_id = datetime.now(VN_TZ).strftime("%Y%m%d-%H%M%S")
    print(f"=== Staff flow verification {run_id} on {args.api} ===")

    # ---------------------------------------------------------------- Đăng nhập 3 vai trò
    print("\n[1] Đăng nhập nhân viên")
    tokens = {}
    for user, key in (("admin", "STAFF_ADMIN_PASSWORD"), ("manager", "STAFF_MANAGER_PASSWORD"), ("cashier", "STAFF_CASHIER_PASSWORD")):
        st, body, ms = api.call("POST", "/api/v1/auth/login", {"username": user, "password": env.get(key, "")})
        d = data(body) or {}
        tokens[user] = d.get("accessToken")
        check("Auth", f"Đăng nhập {user}", st == 200 and d.get("refreshToken"), "200 + access/refresh", f"{st} role={d.get('role')} ({ms} ms)")
        if user == "admin":
            refresh = d.get("refreshToken")
    st, body, _ = api.call("POST", "/api/v1/auth/refresh", {"refreshToken": refresh})
    check("Auth", "Refresh token nhân viên (FE tự gia hạn phiên)", st == 200 and (data(body) or {}).get("accessToken"), "200", st)
    if (data(body) or {}).get("accessToken"):
        tokens["admin"] = data(body)["accessToken"]
    admin, manager, cashier = tokens["admin"], tokens["manager"], tokens["cashier"]
    if not all(tokens.values()):
        print("Không đăng nhập được, dừng.")
        return 2

    # ---------------------------------------------------------------- Dữ liệu danh mục
    print("\n[2] Dữ liệu danh mục & màn hình quản trị")
    today = datetime.now(VN_TZ).date()
    courts = get("/api/v1/loaisans", cashier, "Danh sách sân") or []
    services = get("/api/v1/service-items", cashier, "Danh sách dịch vụ") or []
    promos = get("/api/v1/khuyenmais/available", cashier, "Khuyến mãi còn hiệu lực") or []
    customers = get("/api/v1/khachhangs", cashier, "Danh sách khách hàng") or []
    get(f"/api/v1/schedules?date={today}", cashier, "Lịch sân trong ngày")
    get(f"/api/v1/thanhtoans?date={today}", cashier, "Giao dịch thanh toán trong ngày")
    get(f"/api/v1/reports/daily-revenue?date={today}", manager, "Báo cáo doanh thu ngày (QUAN_LY)")
    get(f"/api/v1/reports/revenue-range?from={today - timedelta(days=7)}&to={today}", admin, "Báo cáo doanh thu 7 ngày (ADMIN)")
    for path, name in (("/api/v1/admin/loaisans", "Quản lý sân"), ("/api/v1/admin/service-items", "Quản lý dịch vụ"),
                       ("/api/v1/admin/khuyenmais", "Quản lý khuyến mãi"), ("/api/v1/admin/price-rules", "Quản lý khung giờ/giá"),
                       ("/api/v1/admin/nhanviens", "Quản lý nhân viên"), ("/api/v1/admin/audit-logs", "Nhật ký audit"),
                       ("/api/v1/admin/customer-accounts", "Tài khoản khách online"), ("/api/v1/admin/email-logs", "Nhật ký email")):
        get(path, admin, f"{name} (ADMIN)", group="Admin")
    check("Data", "Có dữ liệu seed (sân/dịch vụ/khách/khuyến mãi)",
          len(courts) > 0 and len(services) > 0 and len(customers) > 0 and len(promos) > 0, ">0 mỗi loại",
          f"sân={len(courts)} dịch vụ={len(services)} khách={len(customers)} KM={len(promos)}")

    # ---------------------------------------------------------------- Phân quyền theo vai trò
    print("\n[3] Phân quyền theo vai trò nhân viên")
    for path, tok, who, exp in (("/api/v1/admin/nhanviens", cashier, "THU_NGAN", 403), ("/api/v1/admin/nhanviens", manager, "QUAN_LY", 403),
                                ("/api/v1/reports/daily-revenue?date=" + str(today), cashier, "THU_NGAN", 403),
                                ("/api/v1/admin/loaisans", manager, "QUAN_LY", 200), ("/api/v1/admin/email-logs", manager, "QUAN_LY", 403)):
        st, _, _ = api.call("GET", path, token=tok)
        check("RBAC", f"{who} GET {path.split('?')[0]}", st == exp, str(exp), st)

    # ---------------------------------------------------------------- Vòng đời đơn tại quầy
    print("\n[4] Vòng đời đơn đặt sân tại quầy (State pattern)")
    active_courts = [c for c in courts if c.get("status") == "SAN_SONG"]
    customer = next((c for c in customers if c.get("status") == "ACTIVE"), None)
    service = next((s for s in services if (s.get("stockQuantity") or s.get("stock") or 0) > 0), services[0] if services else None)
    promo = next((p for p in promos if p.get("code")), None)

    def create_booking(tok, deposit):
        for _ in range(8):
            court = random.choice(active_courts)
            day = today + timedelta(days=random.randint(2, 20))
            start = datetime.combine(day, datetime.min.time()) + timedelta(hours=random.randint(6, 20), minutes=random.choice([0, 30]))
            # Cọc tối thiểu do backend tính (30% tiền sân dự tính); không đủ thì backend trả 400.
            q_st, q_body, _ = api.call("GET", f"/api/v1/lichdats/deposit-quote?loaisanId={court['id']}&startTime={iso(start)}&endTime={iso(start + timedelta(hours=1))}", token=tok)
            minimum = float((data(q_body) or {}).get("minimumDeposit") or 0) if q_st == 200 else 0
            body = {"khachhangId": customer["id"], "loaisanId": court["id"], "startTime": iso(start), "endTime": iso(start + timedelta(hours=1)),
                    "depositAmount": max(deposit, minimum), "depositPhuongThuc": "TIEN_MAT"}
            st, resp, _ = api.call("POST", "/api/v1/lichdats", body, token=tok, idem=True)
            if st == 200:
                return data(resp), court, start
        return None, None, None

    # Cọc thấp hơn mức tối thiểu phải bị backend chặn (không tin số FE tự tính)
    court0 = random.choice(active_courts)
    start0 = datetime.combine(today + timedelta(days=random.randint(2, 20)), datetime.min.time()) + timedelta(hours=random.randint(6, 20))
    q_st, q_body, _ = api.call("GET", f"/api/v1/lichdats/deposit-quote?loaisanId={court0['id']}&startTime={iso(start0)}&endTime={iso(start0 + timedelta(hours=1))}", token=cashier)
    quote = data(q_body) or {}
    check("Deposit", "Báo giá cọc tối thiểu = 30% tiền sân dự tính", q_st == 200 and quote.get("depositPercent") == 30
          and abs(float(quote.get("minimumDeposit") or 0) - round(float(quote.get("estimatedAmount") or 0) * 0.3)) <= 1,
          "200, minimumDeposit = 30% estimatedAmount", f"{q_st} {quote}")
    for low in (0, max(0, float(quote.get("minimumDeposit") or 0) - 1)):
        st, resp, _ = api.call("POST", "/api/v1/lichdats", {"khachhangId": customer["id"], "loaisanId": court0["id"], "startTime": iso(start0),
                               "endTime": iso(start0 + timedelta(hours=1)), "depositAmount": low, "depositPhuongThuc": "TIEN_MAT"}, token=cashier, idem=True)
        check("Deposit", f"Quầy tạo đơn cọc {int(low):,}đ (dưới mức tối thiểu) -> 400", st == 400, "400 VALIDATION_ERROR",
              f"{st} {(resp or {}).get('message') if isinstance(resp, dict) else ''}")

    booking, court, start = create_booking(cashier, 50000)
    check("Booking", "THU_NGAN tạo đơn có đặt cọc (>= mức tối thiểu)", booking is not None and booking.get("status") == "DA_COC", "200 DA_COC",
          f"{booking.get('lichdatCode')} {booking.get('status')}" if booking else "fail")
    if booking:
        bid = booking["lichdatId"]
        new_start = start + timedelta(days=1)
        st, body, _ = api.call("PUT", f"/api/v1/lichdats/{bid}/schedule",
                               {"loaisanId": court["id"], "startTime": iso(new_start), "endTime": iso(new_start + timedelta(hours=1))}, token=cashier)
        check("Booking", "Đổi lịch (DA_COC)", st == 200, "200", f"{st} {(body or {}).get('message') if st != 200 else ''}")
        if promo:
            st, body, _ = api.call("POST", f"/api/v1/lichdats/{bid}/khuyenmai", {"khuyenmaiCode": promo["code"]}, token=cashier)
            check("Booking", f"Áp mã khuyến mãi {promo['code']}", st == 200, "200", f"{st} giảm={(data(body) or {}).get('discountAmount')}")
        st, body, _ = api.call("POST", f"/api/v1/lichdats/{bid}/check-in", token=cashier, idem=True)
        check("State", "Check-in tại quầy DA_COC -> DANG_CHOI", st == 200 and (data(body) or {}).get("status") == "DANG_CHOI", "200 DANG_CHOI", f"{st} {(data(body) or {}).get('status')}")
        st, _, _ = api.call("PUT", f"/api/v1/lichdats/{bid}/schedule",
                            {"loaisanId": court["id"], "startTime": iso(new_start), "endTime": iso(new_start + timedelta(hours=1))}, token=cashier)
        check("State", "Không đổi lịch khi đang chơi", st == 400, "400", st)
        if service:
            st, body, _ = api.call("POST", f"/api/v1/lichdats/{bid}/service-items", {"dichVuId": service["id"], "quantity": 1, "note": "verify"}, token=cashier, idem=True)
            check("Booking", f"Thêm dịch vụ '{service.get('name')}'", st == 200, "200", f"{st} tổng DV={(data(body) or {}).get('updatedLichDatServiceAmount')}")
        st, body, _ = api.call("POST", "/api/v1/payments/intents", {"lichdatId": bid, "amount": 100000}, token=cashier, idem=True)
        intent = data(body) or {}
        check("Payment", "Tạo QR thanh toán (payment intent)", st == 200 and intent.get("qrPayload"), "200 + qrPayload", f"{st} {intent.get('status')}")
        if intent.get("id"):
            st, body, _ = api.call("GET", f"/api/v1/payments/intents/{intent['id']}", token=cashier)
            check("Payment", "Xem trạng thái QR", st == 200, "200", f"{st} {(data(body) or {}).get('status')}")
        st, body, _ = api.call("POST", f"/api/v1/lichdats/{bid}/check-out",
                               {"actualEndTime": iso(new_start + timedelta(hours=1)), "thanhtoanMethod": "TIEN_MAT"}, token=cashier, idem=True)
        d = data(body) or {}
        check("State", "Check-out DANG_CHOI -> HOAN_THANH, tính tiền", st == 200 and d.get("status") == "HOAN_THANH", "200 HOAN_THANH",
              f"{st} sân={d.get('loaisanAmount')} DV={d.get('serviceAmount')} giảm={d.get('discountAmount')} cọc={d.get('depositAmount')} còn={d.get('finalAmount')}")
        st, _, _ = api.call("POST", f"/api/v1/lichdats/{bid}/cancel", {"reason": "x"}, token=cashier)
        check("State", "Không hủy được đơn đã hoàn thành", st == 400, "400", st)
        get(f"/api/v1/lichdats/{bid}", cashier, "Chi tiết đơn sau thanh toán", group="Booking")
        txs = get(f"/api/v1/thanhtoans?lichdatId={bid}", cashier, "Giao dịch của đơn (cọc + thanh toán)", group="Payment") or []
        check("Payment", "Có giao dịch đặt cọc và thanh toán cuối", len(txs) >= 2, ">=2", len(txs))

    booking2, _, _ = create_booking(cashier, 30000)
    if booking2:
        st, body, _ = api.call("POST", f"/api/v1/lichdats/{booking2['lichdatId']}/cancel",
                               {"reason": "Khach bao huy", "refundAmount": 30000, "refundPhuongThuc": "TIEN_MAT"}, token=cashier, idem=True)
        d = data(body) or {}
        check("State", "Hủy đơn kèm hoàn cọc -> DA_HUY", st == 200 and d.get("status") == "DA_HUY", "200 DA_HUY", f"{st} hoàn={d.get('refundAmount')}")
    else:
        check("State", "Hủy đơn kèm hoàn cọc", False, "tạo đơn thứ 2", "không tạo được")

    # ---------------------------------------------------------------- Quản lý nhân viên
    print("\n[5] Quản lý nhân viên (ADMIN)")
    uname = f"verify{secrets.token_hex(3)}"
    st, weak_body, _ = api.call("POST", "/api/v1/admin/nhanviens", {"fullName": "Verify Weak", "username": uname + "w", "password": "123456", "role": "THU_NGAN", "status": "ACTIVE"}, token=admin, idem=True)
    check("Admin", "Tạo nhân viên với mật khẩu yếu bị từ chối", st == 400, "400", st)
    if st == 200 and (data(weak_body) or {}).get("id"):
        api.call("PATCH", f"/api/v1/admin/nhanviens/{data(weak_body)['id']}/status", {"status": "INACTIVE"}, token=admin)
    st, body, _ = api.call("POST", "/api/v1/admin/nhanviens", {"fullName": "Verify Staff", "username": uname, "password": "Verify-" + secrets.token_urlsafe(10) + "7a", "role": "THU_NGAN", "status": "ACTIVE"}, token=admin, idem=True)
    staff = data(body) or {}
    check("Admin", "Tạo nhân viên mới (mật khẩu đạt chuẩn)", st == 200 and staff.get("id"), "200", f"{st} {staff.get('username')}")
    if staff.get("id"):
        st, body, _ = api.call("PATCH", f"/api/v1/admin/nhanviens/{staff['id']}/status", {"status": "INACTIVE"}, token=admin)
        check("Admin", "Vô hiệu hóa nhân viên test", st == 200, "200", st)
        check("Admin", "API không trả về mật khẩu/hash", "password" not in json.dumps(staff).lower(), "không có trường password", list(staff.keys()))

    check("Perf", "Không endpoint nào chậm > 3s", not slow, "[]", slow)

    passed = sum(r["result"] == "PASS" for r in rows)
    print(f"\n=== KẾT QUẢ: {passed}/{len(rows)} PASS ===")
    out = Path(args.out_dir)
    out.mkdir(parents=True, exist_ok=True)
    md = [f"# BadmintonHub – Kiểm thử luồng nghiệp vụ tại quầy ({run_id})", "", f"- API: `{args.api}`", f"- Kết quả: **{passed}/{len(rows)} PASS**", "",
          "| # | Nhóm | Kiểm thử | Kỳ vọng | Thực tế | Kết quả |", "|---|---|---|---|---|---|"]
    md += [f"| {i} | {r['group']} | {r['name']} | {r['expected']} | {r['actual'].replace('|', '/')} | {'✅' if r['result'] == 'PASS' else '❌'} |" for i, r in enumerate(rows, 1)]
    md += ["", "## Nhật ký request", "", "```"] + log + ["```"]
    path = out / f"verify_staff_{run_id}.md"
    path.write_text("\n".join(md), encoding="utf-8")
    print(f"Báo cáo: {path}")
    return 0 if passed == len(rows) else 1


if __name__ == "__main__":
    sys.exit(main())
