"""
Thin wrapper around the MWUS REST API.

Every Streamlit page talks to the backend ONLY through this class, so all HTTP details (URL, headers, error
handling) live in one place. The login token is added automatically as an "Authorization: Bearer ..." header.
"""
from __future__ import annotations

import requests

import config


class ApiError(Exception):
    """Raised when the backend returns an error (or cannot be reached)."""

    def __init__(self, status: int, message: str, errors: dict | None = None):
        super().__init__(message)
        self.status = status          # HTTP status; 0 means "could not connect"
        self.message = message
        self.errors = errors or {}    # field -> message, for validation errors

    def full_message(self) -> str:
        if not self.errors:
            return self.message
        details = "; ".join(f"{field}: {msg}" for field, msg in self.errors.items())
        return f"{self.message} ({details})"


class ApiClient:
    def __init__(self, base_url: str | None = None, token: str | None = None, timeout: int | None = None):
        self.base_url = (base_url or config.API_BASE_URL).rstrip("/")
        self.token = token
        self.timeout = timeout or config.REQUEST_TIMEOUT_SECONDS

    # ------------------------------------------------------------------ core
    def _request(self, method: str, path: str, *, json=None, params=None):
        headers = {}
        if self.token:
            headers["Authorization"] = f"Bearer {self.token}"
        try:
            resp = requests.request(method, self.base_url + path, json=json, params=params,
                                    headers=headers, timeout=self.timeout)
        except requests.ConnectionError:
            raise ApiError(0, f"Cannot reach the MWUS server at {self.base_url}. Is the Java backend running?")
        except requests.Timeout:
            raise ApiError(0, "The server took too long to respond. Please try again.")

        if resp.status_code >= 400:
            message, errors = "Something went wrong. Please try again.", {}
            try:
                data = resp.json()
                message = data.get("message") or message
                errors = data.get("errors") or {}
            except ValueError:
                pass
            raise ApiError(resp.status_code, message, errors)

        if resp.status_code == 204 or not resp.content:
            return None
        return resp.json()

    # ------------------------------------------------------------------ auth & profile
    def register(self, full_name, email, password, confirm_password):
        return self._request("POST", "/api/auth/register", json={
            "fullName": full_name, "email": email, "password": password, "confirmPassword": confirm_password})

    def login(self, email, password):
        return self._request("POST", "/api/auth/login", json={"email": email, "password": password})

    def logout(self):
        try:
            self._request("POST", "/api/auth/logout")
        except ApiError:
            pass  # logging out must never fail from the user's point of view

    def me(self):
        return self._request("GET", "/api/auth/me")

    def update_profile(self, full_name, anonymous_alias):
        return self._request("PUT", "/api/profile", json={"fullName": full_name, "anonymousAlias": anonymous_alias})

    def change_password(self, current, new, confirm):
        return self._request("PUT", "/api/profile/password", json={
            "currentPassword": current, "newPassword": new, "confirmPassword": confirm})

    # ------------------------------------------------------------------ moods
    def add_mood(self, mood, description, recorded_at=None):
        body = {"mood": mood, "description": description or None}
        if recorded_at is not None:
            body["recordedAt"] = recorded_at.isoformat(timespec="seconds")
        return self._request("POST", "/api/moods", json=body)

    def list_moods(self):
        return self._request("GET", "/api/moods")

    def delete_mood(self, mood_id):
        return self._request("DELETE", f"/api/moods/{mood_id}")

    # ------------------------------------------------------------------ journal
    def journal_prompts(self):
        return self._request("GET", "/api/journal/prompts")

    def list_journal(self):
        return self._request("GET", "/api/journal")

    def create_journal(self, title, content):
        return self._request("POST", "/api/journal", json={"title": title, "content": content})

    def update_journal(self, entry_id, title, content):
        return self._request("PUT", f"/api/journal/{entry_id}", json={"title": title, "content": content})

    def delete_journal(self, entry_id):
        return self._request("DELETE", f"/api/journal/{entry_id}")

    # ------------------------------------------------------------------ reflection
    def reflection_prompt(self):
        return self._request("GET", "/api/reflection/prompt")["prompt"]

    def reflect(self, text, prompt=None):
        return self._request("POST", "/api/reflection", json={"userResponse": text, "prompt": prompt})

    def reflection_history(self):
        return self._request("GET", "/api/reflection/history")

    # ------------------------------------------------------------------ peer support
    def list_posts(self):
        return self._request("GET", "/api/peer/posts")

    def get_post(self, post_id):
        return self._request("GET", f"/api/peer/posts/{post_id}")

    def create_post(self, title, content):
        return self._request("POST", "/api/peer/posts", json={"title": title, "content": content})

    def reply(self, post_id, content):
        return self._request("POST", f"/api/peer/posts/{post_id}/replies", json={"content": content})

    def report_post(self, post_id, reason):
        return self._request("POST", f"/api/peer/posts/{post_id}/report", json={"reason": reason})

    # ------------------------------------------------------------------ resources
    def list_resources(self, category=None):
        return self._request("GET", "/api/resources", params={"category": category} if category else None)

    # ------------------------------------------------------------------ admin
    def admin_stats(self):
        return self._request("GET", "/api/admin/stats")

    def admin_users(self):
        return self._request("GET", "/api/admin/users")

    def admin_set_user_status(self, user_id, status):
        return self._request("PUT", f"/api/admin/users/{user_id}/status", json={"status": status})

    def admin_create_resource(self, title, category, description, content):
        return self._request("POST", "/api/admin/resources", json={
            "title": title, "category": category, "description": description, "content": content})

    def admin_update_resource(self, resource_id, title, category, description, content):
        return self._request("PUT", f"/api/admin/resources/{resource_id}", json={
            "title": title, "category": category, "description": description, "content": content})

    def admin_delete_resource(self, resource_id):
        return self._request("DELETE", f"/api/admin/resources/{resource_id}")

    def admin_posts(self):
        return self._request("GET", "/api/admin/posts")

    def admin_set_post_status(self, post_id, status):
        return self._request("PUT", f"/api/admin/posts/{post_id}/status", json={"status": status})

    def admin_reports(self, status=None):
        return self._request("GET", "/api/admin/reports", params={"status": status} if status else None)

    def admin_resolve_report(self, report_id, action):
        return self._request("PUT", f"/api/admin/reports/{report_id}/resolve", json={"action": action})
