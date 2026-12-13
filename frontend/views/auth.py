"""Login / registration screen (shown to visitors who are not logged in)."""
import streamlit as st

import config
import ui
from api.client import ApiClient, ApiError


def render() -> None:
    ui.hero(f"🌿 {config.APP_NAME}", f"{config.APP_TAGLINE}: a calm space to check in with yourself.")

    if flash := st.session_state.pop("flash", None):
        st.info(flash)
    ui.show_flash()

    left, right = st.columns([3, 2], gap="large")
    with left:
        tab_login, tab_register = st.tabs(["Log in", "Create account"])
        with tab_login:
            _login_form()
        with tab_register:
            _register_form()
    with right:
        ui.card("What is MWUS?",
                "<p>A wellness-support tool for university students: track your mood, keep a private journal, "
                "reflect with a gentle assistant, read self-help resources and connect with peers anonymously.</p>"
                "<p class='mw-muted'>It is <b>not</b> a medical service and cannot diagnose or treat anything.</p>")
        with st.expander("Privacy notice"):
            st.markdown(config.PRIVACY_NOTICE)
        st.markdown(f"<div class='mw-note'>{config.CRISIS_NOTE}</div>", unsafe_allow_html=True)


def _login_form() -> None:
    with st.form("login_form"):
        email = st.text_input("Email")
        password = st.text_input("Password", type="password")
        submitted = st.form_submit_button("Log in", type="primary", use_container_width=True)
    if not submitted:
        return
    if not email or not password:
        st.error("Please enter your email and password.")
        return
    try:
        data = ApiClient().login(email.strip(), password)
    except ApiError as err:
        ui.show_api_error(err)
        return
    st.session_state["token"] = data["token"]
    st.session_state["user"] = data["user"]
    st.rerun()


def _register_form() -> None:
    with st.form("register_form"):
        name = st.text_input("Full name")
        email = st.text_input("Email address")
        password = st.text_input("Password", type="password", help="At least 8 characters, with a letter and a digit.")
        confirm = st.text_input("Confirm password", type="password")
        consent = st.checkbox("I have read the privacy notice and understand MWUS is not a medical service.")
        submitted = st.form_submit_button("Create account", type="primary", use_container_width=True)
    if not submitted:
        return
    if not consent:
        st.error("Please confirm that you have read the privacy notice.")
        return
    try:
        ApiClient().register(name.strip(), email.strip(), password, confirm)
    except ApiError as err:
        ui.show_api_error(err)
        return
    st.success("Account created! You can now log in from the **Log in** tab.")
