"""Reflection assistant: gentle, rule-based reflective responses."""
import streamlit as st

import config
import ui


def render(client, user) -> None:
    ui.hero("💭 Reflection Assistant", "Write what's on your mind and get a gentle reflective question back.")
    ui.show_flash()
    st.markdown(
        "<div class='mw-note'>This is a simple, rule-based tool running on this server. It does <b>not</b> diagnose, "
        "give medical advice, or replace a counsellor. Your text is <b>not</b> sent to any external AI service.</div>",
        unsafe_allow_html=True)
    st.write("")

    if "reflection_prompt" not in st.session_state:
        ok, prompt = ui.call(client.reflection_prompt)
        st.session_state["reflection_prompt"] = prompt if ok else "What is on your mind today?"

    c1, c2 = st.columns([5, 1])
    c1.info(f"💡 **Prompt:** {st.session_state['reflection_prompt']}")
    if c2.button("New prompt"):
        ok, prompt = ui.call(client.reflection_prompt)
        if ok:
            st.session_state["reflection_prompt"] = prompt
        st.rerun()

    with st.form("reflection_form"):
        text = st.text_area("Your reflection", height=160, max_chars=5000)
        sent = st.form_submit_button("Reflect with me", type="primary")
    if sent:
        if not text.strip():
            st.error("Please write something first.")
        else:
            ok, result = ui.call(client.reflect, text.strip(), st.session_state["reflection_prompt"])
            if ok:
                st.session_state["last_reflection"] = result

    result = st.session_state.get("last_reflection")
    if result:
        if result["supportAlert"]:
            st.warning(result["assistantResponse"])
            st.info(config.CRISIS_NOTE)
        else:
            with st.chat_message("assistant"):
                st.write(result["assistantResponse"])
        if result.get("suggestedCategory"):
            st.caption(f"Suggested resources: {config.CATEGORIES.get(result['suggestedCategory'], '')}")

    with st.expander("Past reflections"):
        ok, history = ui.call(client.reflection_history)
        if ok and not history:
            st.write("Nothing here yet.")
        for h in history or []:
            st.markdown(f"**{ui.fmt_dt(h['createdAt'])}**")
            ui.show_text(f"You: {h['userResponse']}")
            ui.show_text(f"Assistant: {h['assistantResponse']}")
            st.divider()
