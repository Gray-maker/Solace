"""Dashboard: a friendly overview with shortcuts to every module."""
from datetime import datetime

import pandas as pd
import streamlit as st

import config
import ui


def _go(page: str):
    """Button callback: jump to another page. (Callbacks may change the sidebar choice safely.)"""
    st.session_state["nav"] = page


def render(client, user) -> None:
    first_name = user["fullName"].split()[0] if user["fullName"] else "there"
    ui.hero(f"Welcome, {ui.esc(first_name)} 👋", datetime.now().strftime("%A, %d %B %Y"))
    ui.show_flash()

    ok_m, moods = ui.call(client.list_moods)
    ok_j, journal = ui.call(client.list_journal)
    ok_r, resources = ui.call(client.list_resources)
    ok_p, posts = ui.call(client.list_posts)
    moods, journal, resources, posts = moods or [], journal or [], resources or [], posts or []

    # ----- headline numbers
    week_ago = datetime.now() - pd.Timedelta(days=7)
    recent = [m for m in moods if datetime.fromisoformat(m["recordedAt"]) >= week_ago]
    c1, c2, c3 = st.columns(3)
    c1.metric("Mood check-ins (7 days)", len(recent))
    if moods:
        label, emoji, _ = config.MOODS[moods[0]["mood"]]
        c2.metric("Latest mood", f"{emoji} {label}")
    else:
        c2.metric("Latest mood", "None yet")
    c3.metric("Journal entries", len(journal))

    left, right = st.columns(2, gap="large")
    with left:
        st.subheader("😊 Mood summary")
        if moods:
            df = pd.DataFrame({
                "When": [datetime.fromisoformat(m["recordedAt"]) for m in moods],
                "Mood score": [config.MOODS[m["mood"]][2] for m in moods]}).sort_values("When").tail(14)
            st.line_chart(df, x="When", y="Mood score", height=200)
            st.caption("Rough score: 5 = very happy … 1 = sad/angry. A simple trend line, not a clinical measure.")
        else:
            st.info("No mood entries yet. Record your first one!")
        st.button("Record a mood", on_click=_go, args=("😊 Mood Tracker",), key="d_mood")

        st.subheader("📓 Recent journal activity")
        if journal:
            for j in journal[:3]:
                ui.card(ui.esc(j["title"]), f"<span class='mw-muted'>{ui.fmt_dt(j['createdAt'])}</span>")
        else:
            st.info("Your journal is empty. Writing a few lines can help.")
        st.button("Open my journal", on_click=_go, args=("📓 My Journal",), key="d_journal")

    with right:
        st.subheader("📚 Wellness resources")
        for r in resources[:3]:
            ui.card(ui.esc(r["title"]),
                    f"<span class='mw-pill'>{config.CATEGORIES.get(r['category'], r['category'])}</span>"
                    f"<p class='mw-muted'>{ui.esc(r['description'])}</p>")
        if not resources:
            st.info("No resources available yet.")
        st.button("Browse resources", on_click=_go, args=("📚 Wellness Resources",), key="d_res")

        st.subheader("🤝 Recent community discussions")
        for p in posts[:3]:
            ui.card(ui.esc(p["title"]),
                    f"<span class='mw-muted'>by {ui.esc(p['alias'])} · {p['replyCount']} replies</span>")
        if not posts:
            st.info("No discussions yet. Be the first to start one.")
        st.button("Visit Peer Support", on_click=_go, args=("🤝 Peer Support",), key="d_peer")

    st.divider()
    st.button("💭 Talk it through with the Reflection Assistant", on_click=_go, args=("💭 Reflection Assistant",), key="d_refl")
