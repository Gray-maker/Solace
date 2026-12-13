"""Mood tracker: record moods, see history and patterns."""
from datetime import datetime

import pandas as pd
import streamlit as st

import config
import ui


def render(client, user) -> None:
    ui.hero("😊 Mood Tracker", "Check in with how you feel. Small notes add up to useful patterns.")
    ui.show_flash()

    codes = list(config.MOODS.keys())
    with st.form("mood_form", clear_on_submit=True):
        mood = st.radio("How are you feeling right now?", codes, horizontal=True,
                        format_func=lambda c: f"{config.MOODS[c][1]} {config.MOODS[c][0]}")
        description = st.text_area("Anything you'd like to note? (optional)", max_chars=1000)
        c1, c2 = st.columns(2)
        day = c1.date_input("Date", value=datetime.now().date())
        time_ = c2.time_input("Time", value=datetime.now().time().replace(second=0, microsecond=0))
        saved = st.form_submit_button("Save mood", type="primary")
    if saved:
        when = datetime.combine(day, time_)
        ok, _ = ui.call(client.add_mood, mood, description.strip(), when)
        if ok:
            ui.flash_success("Mood saved. Thank you for checking in. 💜")
            st.rerun()

    ok, moods = ui.call(client.list_moods)
    if not ok:
        return
    if not moods:
        st.info("Nothing recorded yet. Your history and charts will appear here.")
        return

    df = pd.DataFrame({
        "When": [datetime.fromisoformat(m["recordedAt"]) for m in moods],
        "Mood": [f"{config.MOODS[m['mood']][1]} {config.MOODS[m['mood']][0]}" for m in moods],
        "Score": [config.MOODS[m["mood"]][2] for m in moods],
        "Note": [m["description"] or "" for m in moods]}).sort_values("When")

    st.subheader("Patterns over time")
    t1, t2 = st.tabs(["Trend", "Mood counts"])
    with t1:
        st.line_chart(df, x="When", y="Score", height=260)
        st.caption("Score: 5 = very happy, 4 = happy, 3 = neutral, 2 = tired/anxious/stressed, 1 = sad/angry. "
                   "This is a simple visual aid, not a clinical measure.")
    with t2:
        st.bar_chart(df["Mood"].value_counts(), height=260)

    st.subheader("History")
    st.dataframe(df.sort_values("When", ascending=False)[["When", "Mood", "Note"]],
                 use_container_width=True, hide_index=True)

    with st.expander("Delete an entry"):
        options = {m["id"]: f"{ui.fmt_dt(m['recordedAt'])} · {config.MOODS[m['mood']][0]}" for m in moods}
        chosen = st.selectbox("Choose an entry", list(options), format_func=options.get)
        if st.button("Delete selected entry"):
            ok, _ = ui.call(client.delete_mood, chosen)
            if ok:
                ui.flash_success("Entry deleted.")
                st.rerun()
