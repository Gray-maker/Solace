"""
Streamlit integration tests using Streamlit's AppTest runner and the FakeBackend.
They check that pages render, forms send the right requests, errors are shown, and that the admin menu
is only offered to admins.
"""
import os
from datetime import datetime

import pytest
from streamlit.testing.v1 import AppTest

from api.client import ApiClient
from tests.fake_backend import FakeBackend

APP = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "app.py")


@pytest.fixture
def backend(monkeypatch):
    fake = FakeBackend()
    monkeypatch.setattr(ApiClient, "_request", lambda self, method, path, json=None, params=None:
                        fake(self, method, path, json, params))
    return fake


def new_app():
    return AppTest.from_file(APP, default_timeout=30)


def logged_in(backend, role="STUDENT"):
    backend.role = role
    at = new_app()
    at.session_state["token"] = "tok"
    at.session_state["user"] = backend.user()
    return at.run()


def test_logged_out_visitor_sees_login_not_the_app(backend):
    at = new_app().run()
    assert not at.exception
    assert [t.label for t in at.tabs] == ["Log in", "Create account"]
    assert len(at.sidebar.radio) == 0


def test_login_with_wrong_password_shows_error(backend):
    at = new_app().run()
    at.text_input[0].set_value("a@example.com")
    at.text_input[1].set_value("wrong")
    at.button[0].click().run()
    assert any("Invalid email or password." in e.value for e in at.error)
    assert "token" not in at.session_state


def test_login_success_opens_dashboard(backend):
    at = new_app().run()
    at.text_input[0].set_value("a@example.com")
    at.text_input[1].set_value("Passw0rd1")
    at.button[0].click().run()
    assert not at.exception
    assert at.session_state["token"] == "tok"
    assert at.sidebar.radio[0].value == "🏠 Dashboard"


def test_registration_requires_privacy_consent(backend):
    at = new_app().run()
    at.text_input[2].set_value("Amina")   # register form inputs follow the two login inputs
    at.button[1].click().run()
    assert any("privacy notice" in e.value for e in at.error)
    assert not any(c[1] == "/api/auth/register" for c in backend.calls)


def test_student_menu_has_no_admin_page(backend):
    at = logged_in(backend, "STUDENT")
    assert not at.exception
    assert not any("Administration" in o for o in at.sidebar.radio[0].options)
    assert len(at.sidebar.radio[0].options) == 7


def test_admin_menu_has_admin_page_and_stats_render(backend):
    at = logged_in(backend, "ADMIN")
    assert any("Administration" in o for o in at.sidebar.radio[0].options)
    at.sidebar.radio[0].set_value("🛡️ Administration").run()
    assert not at.exception
    assert {m.label for m in at.metric} >= {"Registered users", "Open reports"}


def test_student_forced_onto_admin_page_is_refused(backend):
    logged_in(backend, "STUDENT")
    # The fake mirrors the real backend: admin routes answer 403 for students.
    from api.client import ApiError
    with pytest.raises(ApiError) as e:
        ApiClient(token="tok").admin_stats()
    assert e.value.status == 403


@pytest.mark.parametrize("page", ["😊 Mood Tracker", "📓 My Journal", "💭 Reflection Assistant",
                                  "🤝 Peer Support", "📚 Wellness Resources", "👤 My Profile"])
def test_every_page_renders_without_exceptions(backend, page):
    at = logged_in(backend)
    at.sidebar.radio[0].set_value(page).run()
    assert not at.exception, at.exception


def test_mood_form_sends_selected_mood(backend):
    at = logged_in(backend)
    at.sidebar.radio[0].set_value("😊 Mood Tracker").run()
    next(r for r in at.radio if r.label.startswith("How are you feeling")).set_value("ANXIOUS")
    at.text_area[0].set_value("Big presentation tomorrow")
    at.button[0].click().run()
    sent = [c for c in backend.calls if c[0] == "POST" and c[1] == "/api/moods"]
    assert sent and sent[0][2]["mood"] == "ANXIOUS"
    assert sent[0][2]["description"] == "Big presentation tomorrow"
    datetime.fromisoformat(sent[0][2]["recordedAt"])


def test_journal_requires_title_and_content(backend):
    at = logged_in(backend)
    at.sidebar.radio[0].set_value("📓 My Journal").run()
    at.button[1].click().run()               # submit empty form (button[0] is "New prompt")
    assert any("title and some text" in e.value for e in at.error)
    assert not any(c[0] == "POST" and c[1] == "/api/journal" for c in backend.calls)


def test_peer_post_text_is_not_rendered_as_markdown_or_html(backend):
    backend.posts[0]["content"] = "![x](http://evil.example/p.png) <script>alert(1)</script>"
    at = logged_in(backend)
    at.sidebar.radio[0].set_value("🤝 Peer Support").run()
    at.button(key="open_1").click().run()
    shown = " ".join(m.value for m in at.markdown)
    assert "![x]" not in shown.replace("\\!\\[x\\]", "")
    assert "\\!\\[x\\]" in shown               # characters were escaped, so they display literally


def test_expired_session_returns_to_login(backend, monkeypatch):
    at = logged_in(backend)
    from api.client import ApiError

    def expired(self, method, path, json=None, params=None):
        raise ApiError(401, "Authentication required.")
    monkeypatch.setattr(ApiClient, "_request", expired)
    at.sidebar.radio[0].set_value("😊 Mood Tracker").run()
    assert "token" not in at.session_state
    assert [t.label for t in at.tabs] == ["Log in", "Create account"]


def test_logout_clears_session_and_calls_backend(backend):
    at = logged_in(backend)
    next(b for b in at.sidebar.button if b.label == "Log out").click().run()
    assert "token" not in at.session_state
    assert ("POST", "/api/auth/logout", None) in backend.calls
