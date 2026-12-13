"""Exercise the running stack using throwaway accounts and courses in a local/CI database."""
import hashlib
import hmac
import json
import os
import secrets
import subprocess
import sys
import time
import tempfile
from pathlib import Path
from urllib.parse import parse_qs, urlencode, urljoin, urlsplit

BASE = os.environ.get("BASE_URL", "http://localhost:3000").rstrip("/") + "/api/v1"
PASSWORD = secrets.token_urlsafe(20)
RUN = secrets.token_hex(5)


def request(method, path, *, token=None, data=None, form=None, upload=None, expected=(200,), headers_only=False):
    args = ["curl", "-sS", "--max-time", "15", "-X", method, "-w", "\n%{http_code}", BASE + path]
    if token:
        args += ["-H", "Authorization: Bearer " + token]
    if headers_only:
        args += ["-D", "-", "-o", os.devnull]
    if data is not None:
        args += ["-H", "Content-Type: application/json", "--data-binary", "@-"]
    if upload:
        args += ["-F", "file=@" + str(upload)]
    for key, value in (form or {}).items():
        args += ["--form-string", f"{key}={value}"]
    result = subprocess.run(args, input=json.dumps(data) if data is not None else None,
                            text=True, capture_output=True, check=True)
    body, status = result.stdout.rsplit("\n", 1)
    if int(status) not in expected:
        raise RuntimeError(f"{method} {path.split('?')[0]} returned {status}, expected {expected}")
    try:
        return json.loads(body)
    except ValueError:
        return body


def login(email, password):
    return request("POST", "/auth/login", data={"email": email, "password": password})["token"]


def account(role):
    email = f"{role}.{RUN}@example.com"
    request("POST", "/auth/register/" + role, data={
        "fullName": f"Kiểm thử {role}", "email": email, "password": PASSWORD, "phoneNumber": "0900000000",
    }, expected=(200, 201))
    return login(email, PASSWORD)


def check_lesson(detail, section_id, teacher, student):
    video = request("POST", detail.replace("/courses", "/videos/courses"), token=teacher,
                    form={"title": "Lời chào đầu tiên", "sectionId": section_id},
                    upload=os.environ["SMOKE_VIDEO_PATH"], expected=(201,))
    for _ in range(30):
        lesson = request("GET", detail + "/content", token=student)[0]["lessons"][0]
        if lesson["status"] == "READY":
            break
        time.sleep(1)
    else:
        raise RuntimeError("Video did not finish processing")
    web = BASE.removesuffix("/api/v1")
    playlist = web + lesson["videoUrl"]
    manifest = subprocess.check_output(["curl", "-fsS", playlist], text=True)
    segment = next(line for line in manifest.splitlines() if line.endswith(".ts"))
    subprocess.run(["curl", "-fsS", "-o", os.devnull, urljoin(playlist, segment)], check=True)
    with tempfile.TemporaryDirectory() as folder:
        sheet = Path(folder) / "luyen-tap.txt"
        sheet.write_text("Hello, my name is…", encoding="utf-8")
        request("POST", "/exercises", token=teacher, form={
            "videoId": video["id"], "title": "Luyện giới thiệu", "type": "SPEAKING",
        }, upload=sheet)
        exercises = request("GET", f"/exercises/video/{video['id']}", token=student)
        assert subprocess.check_output(["curl", "-fsS", web + exercises[0]["questionUrl"]]) == sheet.read_bytes()
    request("POST", f"/courses/progress/video/{video['id']}", token=student)
    assert request("GET", detail + "/content", token=student)[0]["lessons"][0]["completed"]


def run():
    for _ in range(90):
        try:
            request("GET", "/courses")
            admin = login(os.environ["ADMIN_EMAIL"], os.environ["ADMIN_PASSWORD"])
            break
        except (RuntimeError, subprocess.CalledProcessError):
            time.sleep(3)
    else:
        sys.exit("Gateway, catalog or admin login did not become ready.")

    teacher, student = account("teacher"), account("student")
    for price in ("0", "120000"):
        title = ("Phát âm tiếng Anh" if price == "0" else "Tiếng Anh giao tiếp") + " · " + RUN
        course = request("POST", "/courses", token=teacher, form={
            "title": title, "price": price, "description": "Luyện nghe và phát âm qua các tình huống giới thiệu bản thân.",
        })
        cid = course["id"]
        detail = f"/courses/{cid}"
        section = request("POST", detail + "/sections", token=teacher, data={"title": "Giới thiệu bản thân"})
        request("PUT", detail + "/approve", token=admin)
        assert any(item["id"] == cid for item in request("GET", "/courses"))
        assert request("GET", detail + "/syllabus")[0]["title"] == "Giới thiệu bản thân"
        if price == "0":
            for _ in range(2):
                request("POST", "/enrollments", token=student, data={"courseId": cid})
            if os.environ.get("SMOKE_VIDEO_PATH"):
                check_lesson(detail, section["id"], teacher, student)
        else:
            request("POST", "/enrollments", token=student, data={"courseId": cid}, expected=(403,))
            if not os.environ.get("SMOKE_VNPAY_KEY"):
                continue
            payment = request("GET", f"/payments/create_payment?courseId={cid}", token=student)
            fields = parse_qs(urlsplit(payment["url"]).query)
            assert fields["vnp_Amount"] == ["12000000"]
            callback = {k: fields[k][0] for k in ("vnp_TmnCode", "vnp_TxnRef", "vnp_Amount")}
            callback.update(vnp_ResponseCode="00", vnp_TransactionStatus="00")
            signed = urlencode(sorted(callback.items()))
            callback["vnp_SecureHash"] = hmac.new(os.environ["SMOKE_VNPAY_KEY"].encode(),
                                                   signed.encode(), hashlib.sha512).hexdigest()
            for _ in range(2):
                response = request("GET", "/payments/vnpay-return?" + urlencode(callback),
                                   expected=(302,), headers_only=True)
                assert "/payment-success?" in response
            history = request("GET", "/payments/history", token=admin)
            assert sum(row["transactionId"] == callback["vnp_TxnRef"] for row in history) == 1
            wallet = request("GET", "/wallet/me", token=teacher)
            assert wallet["data"]["balance"] == 72000
        assert sum(row["courseId"] == cid for row in request("GET", "/enrollments/my-courses", token=student)) == 1
        assert request("GET", detail + "/content", token=student)[0]["title"] == "Giới thiệu bản thân"
    print("OK · đăng ký, đăng nhập, duyệt khóa, đề cương và ghi danh"
          + (" · upload, HLS, đề bài và tiến độ" if os.environ.get("SMOKE_VIDEO_PATH") else "")
          + (" · callback thử ký cục bộ, ví và xử lý lặp" if os.environ.get("SMOKE_VNPAY_KEY") else ""))


if __name__ == "__main__":
    run()
