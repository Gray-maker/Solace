"""Wellness resource library (read-only for students)."""
import streamlit as st

import config
import ui


def render(client, user) -> None:
    ui.hero("📚 Wellness Resources", "Educational material to support your well-being.")
    ui.show_flash()

    options = [None] + list(config.CATEGORIES)
    choice = st.selectbox("Category", options, format_func=lambda c: "All categories" if c is None else config.CATEGORIES[c])
    ok, resources = ui.call(client.list_resources, choice)
    if not ok:
        return
    if not resources:
        st.info("No resources in this category yet.")
    for r in resources:
        with st.expander(f"{r['title']}"):
            st.markdown(f"<span class='mw-pill'>{config.CATEGORIES.get(r['category'], r['category'])}</span>"
                        f"<span class='mw-muted'>Added {ui.fmt_dt(r['createdAt'])}</span>", unsafe_allow_html=True)
            ui.show_text(r["description"])
            st.divider()
            # Resource text is written by administrators (trusted), so normal Markdown is allowed here.
            st.markdown(r["content"])
    st.caption("These resources are general information, not medical advice.")
