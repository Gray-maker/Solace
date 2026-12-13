"""
MWUS Streamlit app: run with   streamlit run app.py

Streamlit re-runs this whole script on every click. Things we want to remember between runs (the login token
and the current user) are kept in st.session_state.

(We store the page modules in `views/` rather than `pages/` on purpose: Streamlit treats a folder named
`pages/` specially and would list every file in it in the sidebar, even for logged-out visitors.)
"""
import streamlit as st

import config
import ui
from api.client import ApiClient
from views import admin, auth, dashboard, journal, mood_tracker, peer_support, profile, reflection, resources

st.set_page_config(page_title=f"{config.APP_NAME} · {config.APP_TAGLINE}", page_icon="🌿", layout="wide")
ui.inject_css()

# Menu label -> function that draws the page. Admin page is added only for admins.
PAGES = {
    "🏠 Dashboard": dashboard.render,
    "😊 Mood Tracker": mood_tracker.render,
    "📓 My Journal": journal.render,
    "💭 Reflection Assistant": reflection.render,
    "🤝 Peer Support": peer_support.render,
    "📚 Wellness Resources": resources.render,
    "👤 My Profile": profile.render,
}
ADMIN_PAGE = "🛡️ Administration"


def main() -> None:
    if "token" not in st.session_state or "user" not in st.session_state:
        auth.render()
        return

    user = st.session_state["user"]
    client = ApiClient(token=st.session_state["token"])

    pages = dict(PAGES)
    if user.get("role") == "ADMIN":
        pages[ADMIN_PAGE] = admin.render

    with st.sidebar:
        st.markdown(f"## 🌿 {config.APP_NAME}")
        st.caption(config.APP_TAGLINE)
        choice = st.radio("Navigate", list(pages), key="nav", label_visibility="collapsed")
        st.divider()
        st.caption(f"Signed in as **{user['fullName']}**")
        if st.button("Log out", use_container_width=True):
            client.logout()  # tells the server to invalidate the token
            for key in list(st.session_state.keys()):
                del st.session_state[key]
            st.rerun()
        st.caption("MWUS supports wellness. It is not a medical service.")

    pages[choice](client, user)


main()
