"""Tests for ApiClient against a real (tiny) local HTTP server, so actual HTTP requests are made."""
import json
import threading
from http.server import BaseHTTPRequestHandler, HTTPServer

import pytest

from api.client import ApiClient, ApiError


class Handler(BaseHTTPRequestHandler):
    seen_auth = []

    def _send(self, status, body=None):
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        data = json.dumps(body).encode() if body is not None else b""
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_POST(self):
        length = int(self.headers.get("Content-Length", 0))
        body = json.loads(self.rfile.read(length) or b"{}")
        if self.path == "/api/auth/login":
            if body["password"] == "Passw0rd1":
                return self._send(200, {"token": "abc", "user": {"fullName": "A"}})
            return self._send(401, {"status": 401, "message": "Invalid email or password."})
        if self.path == "/api/auth/register":
            return self._send(400, {"status": 400, "message": "Please correct the highlighted fields.",
                                    "errors": {"email": "Enter a valid email address"}})
        if self.path == "/api/auth/logout":
            return self._send(204)
        self._send(404, {"message": "nope"})

    def do_GET(self):
        Handler.seen_auth.append(self.headers.get("Authorization"))
        if self.path == "/api/moods":
            return self._send(200, [])
        if self.path == "/api/crash":
            self.send_response(500); self.send_header("Content-Length", "9"); self.end_headers()
            self.wfile.write(b"not json!")
            return
        self._send(404, {"message": "nope"})

    def log_message(self, *args):
        pass


@pytest.fixture(scope="module")
def server_url():
    server = HTTPServer(("127.0.0.1", 0), Handler)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    yield f"http://127.0.0.1:{server.server_port}"
    server.shutdown()


def test_login_success(server_url):
    assert ApiClient(server_url).login("a@example.com", "Passw0rd1")["token"] == "abc"


def test_wrong_credentials_raise_friendly_error(server_url):
    with pytest.raises(ApiError) as e:
        ApiClient(server_url).login("a@example.com", "bad")
    assert e.value.status == 401
    assert e.value.message == "Invalid email or password."


def test_validation_errors_are_exposed(server_url):
    with pytest.raises(ApiError) as e:
        ApiClient(server_url).register("A", "bad", "x", "x")
    assert e.value.errors["email"] == "Enter a valid email address"
    assert "email:" in e.value.full_message()


def test_token_is_sent_as_bearer_header(server_url):
    Handler.seen_auth.clear()
    ApiClient(server_url, token="secret-token").list_moods()
    assert Handler.seen_auth == ["Bearer secret-token"]


def test_non_json_error_body_does_not_crash(server_url):
    with pytest.raises(ApiError) as e:
        ApiClient(server_url)._request("GET", "/api/crash")
    assert e.value.status == 500
    assert "Something went wrong" in e.value.message


def test_logout_never_raises(server_url):
    ApiClient(server_url, token="t").logout()
    ApiClient("http://127.0.0.1:1", token="t").logout()   # unreachable server: still silent


def test_unreachable_backend_gives_helpful_message():
    with pytest.raises(ApiError) as e:
        ApiClient("http://127.0.0.1:1").login("a", "b")
    assert e.value.status == 0
    assert "Is the Java backend running" in e.value.message
