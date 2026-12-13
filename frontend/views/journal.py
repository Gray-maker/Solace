"""Private journal: write, edit, delete and browse entries."""
import random

import streamlit as st

import ui


def render(client, user) -> None:
    ui.hero("📓 My Journal", "A private space. Only you can read what you write here.")
    ui.show_flash()

    _new_entry_form(client)

    ok, entries = ui.call(client.list_journal)
    if not ok:
        return
    st.subheader(f"Your entries ({len(entries)})")
    if not entries:
        st.info("No entries yet. Try one of the prompts above.")
    for e in entries:
        with st.expander(f"{e['title']}  ·  {ui.fmt_dt(e['createdAt'])}"):
            ui.show_text(e["content"])
            if e["updatedAt"] != e["createdAt"]:
                st.caption(f"Last edited {ui.fmt_dt(e['updatedAt'])}")
            _edit_controls(client, e)


def _new_entry_form(client) -> None:
    ok, prompts = ui.call(client.journal_prompts)
    prompts = prompts or []
    if "journal_prompt" not in st.session_state and prompts:
        st.session_state["journal_prompt"] = random.choice(prompts)

    if prompts:
        c1, c2 = st.columns([5, 1])
        c1.info(f"💡 **Prompt:** {st.session_state.get('journal_prompt', '')}")
        if c2.button("New prompt"):
            st.session_state["journal_prompt"] = random.choice(prompts)
            st.rerun()

    with st.form("journal_new", clear_on_submit=True):
        title = st.text_input("Title", max_chars=150)
        content = st.text_area("Your thoughts", height=200, max_chars=10000)
        saved = st.form_submit_button("Save entry", type="primary")
    if saved:
        if not title.strip() or not content.strip():
            st.error("Please add a title and some text.")
            return
        ok, _ = ui.call(client.create_journal, title.strip(), content)
        if ok:
            ui.flash_success("Entry saved.")
            st.rerun()


def _edit_controls(client, e) -> None:
    with st.popover("✏️ Edit"):
        with st.form(f"edit_{e['id']}"):
            title = st.text_input("Title", value=e["title"], max_chars=150)
            content = st.text_area("Content", value=e["content"], height=180, max_chars=10000)
            if st.form_submit_button("Save changes", type="primary"):
                ok, _ = ui.call(client.update_journal, e["id"], title.strip(), content)
                if ok:
                    ui.flash_success("Entry updated.")
                    st.rerun()
    with st.popover("🗑️ Delete"):
        st.warning("This permanently deletes the entry.")
        if st.button("Yes, delete it", key=f"del_{e['id']}"):
            ok, _ = ui.call(client.delete_journal, e["id"])
            if ok:
                ui.flash_success("Entry deleted.")
                st.rerun()
