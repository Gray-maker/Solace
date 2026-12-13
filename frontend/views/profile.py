"""Profile: name, alias, password, privacy information."""
import streamlit as st

import config
import ui


def render(client, user) -> None:
    ui.hero("👤 My Profile", "Manage your account details.")
    ui.show_flash()

    ok, me = ui.call(client.me)
    if not ok:
        return
    st.caption(f"Email: {me['email']} · Role: {me['role'].title()} · Member since {ui.fmt_dt(me['createdAt'])}")

    st.subheader("Details")
    with st.form("profile_form"):
        name = st.text_input("Full name", value=me["fullName"], max_chars=100)
        alias = st.text_input("Anonymous alias (shown in Peer Support)", value=me["anonymousAlias"], max_chars=30,
                              help="3-30 letters, digits, - or _. Do not use your real name.")
        if st.form_submit_button("Save changes", type="primary"):
            ok, updated = ui.call(client.update_profile, name.strip(), alias.strip())
            if ok:
                st.session_state["user"] = updated
                ui.flash_success("Profile updated. (Old posts keep the alias they were written with.)")
                st.rerun()

    st.subheader("Change password")
    with st.form("password_form", clear_on_submit=True):
        current = st.text_input("Current password", type="password")
        new = st.text_input("New password", type="password", help="At least 8 characters, with a letter and a digit.")
        confirm = st.text_input("Confirm new password", type="password")
        if st.form_submit_button("Change password"):
            ok, _ = ui.call(client.change_password, current, new, confirm)
            if ok:
                # The backend signs us out everywhere after a password change.
                for key in ("token", "user"):
                    st.session_state.pop(key, None)
                st.session_state["flash"] = "Password changed. Please log in again."
                st.rerun()

    with st.expander("Privacy notice"):
        st.markdown(config.PRIVACY_NOTICE)
