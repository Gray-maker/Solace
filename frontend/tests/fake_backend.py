"""
An in-memory stand-in for the Java backend, used so the Streamlit pages can be tested without MySQL or Java.
It replaces ApiClient._request and mimics the JSON shapes of the real API. It does NOT test the real backend:
that is what the Maven tests in backend/src/test are for.
"""
from api.client import ApiError

NOW = "2026-12-06T10:00:00"


class FakeBackend:
    def __init__(self, role="STUDENT"):
        self.role = role
        self.calls = []            # (method, path, json) tuples, so tests can check what the UI sent
        self.moods = []
        self.journal = []
        self.users = {"a@example.com": "Passw0rd1"}
        self.posts = [{"id": 1, "alias": "Kind-Heron-0002", "title": "Exam week tips", "content": "Share **your** tips",
                       "createdAt": NOW, "replyCount": 0, "mine": False, "replies": []}]

    def user(self):
        return {"id": 1, "fullName": "Amina Wanjiru", "email": "a@example.com", "role": self.role,
                "accountStatus": "ACTIVE", "anonymousAlias": "Calm-Otter-1234", "createdAt": NOW}

    def __call__(self, client, method, path, json=None, params=None):
        self.calls.append((method, path, json))
        if path == "/api/auth/login":
            if self.users.get(json["email"]) != json["password"]:
                raise ApiError(401, "Invalid email or password.")
            return {"token": "tok", "expiresAt": NOW, "user": self.user()}
        if path == "/api/auth/register":
            if json["password"] != json["confirmPassword"]:
                raise ApiError(400, "Password and confirmation do not match.")
            return self.user()
        if path == "/api/auth/logout":
            return None
        if path in ("/api/auth/me", "/api/profile"):
            return self.user()
        if path == "/api/moods" and method == "POST":
            m = {"id": len(self.moods) + 1, "mood": json["mood"], "description": json["description"],
                 "recordedAt": json.get("recordedAt", NOW)}
            self.moods.insert(0, m)
            return m
        if path == "/api/moods":
            return self.moods
        if path == "/api/journal/prompts":
            return ["What is one thing you are grateful for?"]
        if path == "/api/journal" and method == "POST":
            j = {"id": len(self.journal) + 1, "title": json["title"], "content": json["content"],
                 "createdAt": NOW, "updatedAt": NOW}
            self.journal.insert(0, j)
            return j
        if path == "/api/journal":
            return self.journal
        if path == "/api/reflection/prompt":
            return {"prompt": "What challenged you today?"}
        if path == "/api/reflection/history":
            return []
        if path == "/api/reflection":
            return {"id": 1, "prompt": json["prompt"], "userResponse": json["userResponse"],
                    "assistantResponse": "It sounds like a lot. What is one small step you could take?",
                    "supportAlert": False, "suggestedCategory": "STRESS_MANAGEMENT", "createdAt": NOW}
        if path == "/api/peer/posts" and method == "GET":
            return self.posts
        if path == "/api/peer/posts" and method == "POST":
            return {"id": 2}
        if path.startswith("/api/peer/posts/"):
            return self.posts[0]
        if path == "/api/resources":
            return [{"id": 1, "title": "[Sample] Sleep", "category": "SLEEP_HABITS", "description": "d",
                     "content": "Keep a routine.", "createdAt": NOW, "updatedAt": NOW}]
        if path == "/api/admin/stats":
            if self.role != "ADMIN":
                raise ApiError(403, "You do not have permission to do that.")
            return {"totalUsers": 3, "totalMoodEntries": 10, "totalJournalEntries": 4, "totalPosts": 2,
                    "totalResources": 7, "openReports": 1}
        if path.startswith("/api/admin/"):
            if self.role != "ADMIN":
                raise ApiError(403, "You do not have permission to do that.")
            return []
        raise AssertionError(f"FakeBackend: unexpected call {method} {path}")
