"""Shared look-and-feel helpers and small utilities used by every page."""
from __future__ import annotations

import html
import re
from datetime import datetime

import streamlit as st

from api.client import ApiError

CSS = """
<style>
  .block-container { padding-top: 2rem; max-width: 1100px; }
  h1, h2, h3 { color: #4B3F72; letter-spacing: -0.01em; }
  .mw-hero { background: linear-gradient(135deg, #6B5B95 0%, #9B8CC4 100%); color: #fff; padding: 1.5rem 1.75rem;
             border-radius: 18px; margin-bottom: 1.25rem; }
  .mw-hero h1 { color: #fff; margin: 0 0 .25rem 0; font-size: 1.9rem; }
  .mw-hero p { margin: 0; opacity: .9; }
  .mw-card { background: #fff; border: 1px solid #E7DFF3; border-radius: 16px; padding: 1rem 1.25rem;
             box-shadow: 0 2px 8px rgba(107, 91, 149, .06); margin-bottom: .9rem; }
  .mw-card h4 { margin: 0 0 .4rem 0; color: #4B3F72; font-size: 1.02rem; }
  .mw-muted { color: #7A7387; font-size: .85rem; }
  .mw-pill { display: inline-block; background: #EFE9F7; color: #4B3F72; border-radius: 999px;
             padding: .1rem .65rem; font-size: .78rem; margin-right: .35rem; }
  .mw-note { background: #FFF6E5; border-left: 4px solid #E6B450; padding: .7rem 1rem; border-radius: 8px;
             font-size: .9rem; }
  section[data-testid="stSidebar"] { border-right: 1px solid #E7DFF3; }
  div[data-testid="stMetric"] { background: #fff; border: 1px solid #E7DFF3; border-radius: 14px; padding: .7rem 1rem; }
  .stButton > button { border-radius: 10px; }
</style>
"""


def inject_css() -> None:
    st.markdown(CSS, unsafe_allow_html=True)


def hero(title: str, subtitle: str = "") -> None:
    """Large coloured banner at the top of a page. Only pass trusted text or already-escaped text."""
    st.markdown(f'<div class="mw-hero"><h1>{title}</h1><p>{subtitle}</p></div>', unsafe_allow_html=True)


def card(title: str, body_html: str) -> None:
    """A white card. title/body_html must be trusted or passed through html.escape() first."""
    st.markdown(f'<div class="mw-card"><h4>{title}</h4>{body_html}</div>', unsafe_allow_html=True)


def esc(text) -> str:
    """HTML-escape untrusted text before putting it in a card."""
    return html.escape(str(text if text is not None else ""))


_MD_SPECIAL = re.compile(r"([!-/:-@\[-`{-~])")  # any ASCII punctuation


def show_text(text: str) -> None:
    """
    Display USER-WRITTEN text safely. Plain st.markdown would let a user embed images/links in a post, which
    could be used to track other students. We escape markdown characters so the text is shown literally.
    """
    escaped = _MD_SPECIAL.sub(r"\\\1", text or "")
    st.markdown(escaped.replace("\n", "  \n"))


def fmt_dt(value: str | None) -> str:
    """'2026-12-06T10:15:30.123' -> '06 Dec 2026, 10:15'."""
    if not value:
        return ""
    try:
        return datetime.fromisoformat(value).strftime("%d %b %Y, %H:%M")
    except ValueError:
        return value


def show_api_error(err: ApiError) -> None:
    st.error(err.full_message())


def call(fn, *args, **kwargs):
    """
    Run an API call and handle errors in one place.
    Returns (True, result) on success or (False, None) after showing a friendly message.
    If the server says our login is no longer valid (401) we sign the user out.
    """
    try:
        return True, fn(*args, **kwargs)
    except ApiError as err:
        if err.status == 401:
            st.session_state.pop("token", None)
            st.session_state.pop("user", None)
            st.session_state["flash"] = "Your session has ended. Please log in again."
            st.rerun()
        show_api_error(err)
        return False, None


def flash_success(message: str) -> None:
    """Remember a message across the next rerun (st.success would vanish when the page reruns)."""
    st.session_state["flash_ok"] = message


def show_flash() -> None:
    msg = st.session_state.pop("flash_ok", None)
    if msg:
        st.success(msg)
