"""Anonymous peer support: read, post, reply and report."""
import re

import streamlit as st

import config
import ui


def _open(post_id):
    st.session_state["open_post"] = post_id


def _back():
    st.session_state.pop("open_post", None)


def render(client, user) -> None:
    ui.hero("🤝 Peer Support", "Share and support each other. You appear only under your anonymous alias.")
    ui.show_flash()

    with st.expander("Community guidelines & how anonymity works", expanded=False):
        st.markdown(config.COMMUNITY_GUIDELINES)
        st.markdown(
            f"Your alias is **{ui.esc(user['anonymousAlias'])}** (change it in *My Profile*). Other students never see "
            "your name or email. Your account is still linked to your posts so moderators can handle abuse: this is "
            "*pseudonymity*, not complete anonymity.")
    st.markdown(f"<div class='mw-note'>{config.CRISIS_NOTE}</div>", unsafe_allow_html=True)
    st.write("")

    if "open_post" in st.session_state:
        _thread(client, st.session_state["open_post"])
        return
    _list(client)


def _list(client) -> None:
    with st.expander("✍️ Start a new discussion"):
        with st.form("new_post", clear_on_submit=True):
            title = st.text_input("Title", max_chars=150)
            content = st.text_area("What would you like to share or ask?", max_chars=5000, height=140)
            if st.form_submit_button("Post anonymously", type="primary"):
                if not title.strip() or not content.strip():
                    st.error("Please add a title and some text.")
                else:
                    ok, _ = ui.call(client.create_post, title.strip(), content.strip())
                    if ok:
                        ui.flash_success("Your post is live.")
                        st.rerun()

    ok, posts = ui.call(client.list_posts)
    if not ok:
        return
    if not posts:
        st.info("No discussions yet. Be the first to start one.")
    for p in posts:
        with st.container(border=True):
            st.markdown(f"#### {_plain(p['title'])}")
            st.caption(f"{p['alias']} · {ui.fmt_dt(p['createdAt'])} · {p['replyCount']} replies"
                       + ("  · (you)" if p["mine"] else ""))
            st.button("Open thread", key=f"open_{p['id']}", on_click=_open, args=(p["id"],))


def _plain(text: str) -> str:
    """Escape markdown so a title cannot inject links/images."""
    return re.sub(r"([!-/:-@\[-`{-~])", r"\\\1", text)


def _thread(client, post_id) -> None:
    st.button("← Back to discussions", on_click=_back)
    ok, post = ui.call(client.get_post, post_id)
    if not ok:
        _back()
        return
    st.markdown(f"### {_plain(post['title'])}")
    st.caption(f"{post['alias']} · {ui.fmt_dt(post['createdAt'])}")
    ui.show_text(post["content"])
    st.divider()

    st.markdown(f"**Replies ({len(post['replies'])})**")
    for r in post["replies"]:
        with st.chat_message("user"):
            st.caption(f"{r['alias']}{' (you)' if r['mine'] else ''} · {ui.fmt_dt(r['createdAt'])}")
            ui.show_text(r["content"])

    with st.form(f"reply_{post_id}", clear_on_submit=True):
        text = st.text_area("Write a supportive reply", max_chars=2000, height=100)
        if st.form_submit_button("Reply", type="primary"):
            if not text.strip():
                st.error("Reply cannot be empty.")
            else:
                ok, _ = ui.call(client.reply, post_id, text.strip())
                if ok:
                    ui.flash_success("Reply posted.")
                    st.rerun()

    if not post["mine"]:
        with st.popover("🚩 Report this post"):
            reason = st.text_input("Why are you reporting it?", max_chars=500, key=f"reason_{post_id}")
            if st.button("Send report", key=f"report_{post_id}"):
                ok, _ = ui.call(client.report_post, post_id, reason.strip())
                if ok:
                    st.success("Thank you. A moderator will review it.")
