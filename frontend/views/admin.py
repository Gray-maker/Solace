"""Administration (admins only). The BACKEND enforces this; hiding the menu item is just convenience."""
import pandas as pd
import streamlit as st

import config
import ui


def render(client, user) -> None:
    ui.hero("🛡️ Administration", "Statistics, resources, moderation and accounts. Private journals and moods are not accessible.")
    ui.show_flash()
    if user.get("role") != "ADMIN":
        st.error("You do not have permission to view this page.")
        return

    t_stats, t_res, t_mod, t_users = st.tabs(["📊 Statistics", "📚 Resources", "🚩 Moderation", "👥 Users"])
    with t_stats:
        _stats(client)
    with t_res:
        _resources(client)
    with t_mod:
        _moderation(client)
    with t_users:
        _users(client, user)


def _stats(client) -> None:
    ok, s = ui.call(client.admin_stats)
    if not ok:
        return
    c = st.columns(3)
    c[0].metric("Registered users", s["totalUsers"])
    c[1].metric("Mood entries", s["totalMoodEntries"])
    c[2].metric("Journal entries", s["totalJournalEntries"])
    c = st.columns(3)
    c[0].metric("Community posts", s["totalPosts"])
    c[1].metric("Wellness resources", s["totalResources"])
    c[2].metric("Open reports", s["openReports"])
    st.caption("Journal and mood figures are counts only. Their contents are never shown to administrators.")


def _resources(client) -> None:
    with st.expander("➕ Create a resource"):
        with st.form("res_new", clear_on_submit=True):
            title = st.text_input("Title", max_chars=150)
            category = st.selectbox("Category", list(config.CATEGORIES), format_func=config.CATEGORIES.get)
            description = st.text_area("Short description", max_chars=500, height=80)
            content = st.text_area("Content (Markdown allowed)", max_chars=10000, height=200)
            if st.form_submit_button("Create", type="primary"):
                ok, _ = ui.call(client.admin_create_resource, title.strip(), category, description.strip(), content)
                if ok:
                    ui.flash_success("Resource created.")
                    st.rerun()
    ok, resources = ui.call(client.list_resources)
    for r in resources or []:
        with st.expander(f"{r['title']}  ·  {config.CATEGORIES.get(r['category'], '')}"):
            with st.form(f"res_edit_{r['id']}"):
                title = st.text_input("Title", value=r["title"], max_chars=150)
                cats = list(config.CATEGORIES)
                category = st.selectbox("Category", cats, index=cats.index(r["category"]), format_func=config.CATEGORIES.get)
                description = st.text_area("Short description", value=r["description"], max_chars=500, height=80)
                content = st.text_area("Content", value=r["content"], max_chars=10000, height=200)
                if st.form_submit_button("Save changes", type="primary"):
                    ok, _ = ui.call(client.admin_update_resource, r["id"], title.strip(), category, description.strip(), content)
                    if ok:
                        ui.flash_success("Resource updated.")
                        st.rerun()
            with st.popover("🗑️ Delete"):
                st.warning("This permanently deletes the resource.")
                if st.button("Yes, delete", key=f"res_del_{r['id']}"):
                    ok, _ = ui.call(client.admin_delete_resource, r["id"])
                    if ok:
                        ui.flash_success("Resource deleted.")
                        st.rerun()


def _moderation(client) -> None:
    st.subheader("Open reports")
    ok, reports = ui.call(client.admin_reports, "OPEN")
    if ok and not reports:
        st.info("No open reports. 🎉")
    for r in reports or []:
        with st.container(border=True):
            st.markdown(f"**Post:** {ui.esc(r['postTitle'] or '(deleted)')}")
            ui.show_text(r["postContent"] or "")
            st.caption(f"Reason given: {r['reason']} · {ui.fmt_dt(r['createdAt'])}")
            a, b, _ = st.columns([1, 1, 3])
            if a.button("Hide post", key=f"hide_{r['id']}", type="primary"):
                if ui.call(client.admin_resolve_report, r["id"], "HIDE_POST")[0]:
                    ui.flash_success("Post hidden and report closed.")
                    st.rerun()
            if b.button("Dismiss", key=f"dismiss_{r['id']}"):
                if ui.call(client.admin_resolve_report, r["id"], "DISMISS")[0]:
                    ui.flash_success("Report dismissed.")
                    st.rerun()

    st.subheader("All posts")
    ok, posts = ui.call(client.admin_posts)
    for p in posts or []:
        with st.expander(f"[{p['status']}] {p['title']}  ·  {p['alias']}"):
            ui.show_text(p["content"])
            new_status = "HIDDEN" if p["status"] == "ACTIVE" else "ACTIVE"
            label = "Hide post" if new_status == "HIDDEN" else "Restore post"
            if st.button(label, key=f"post_{p['id']}"):
                if ui.call(client.admin_set_post_status, p["id"], new_status)[0]:
                    ui.flash_success("Post updated.")
                    st.rerun()


def _users(client, me) -> None:
    ok, users = ui.call(client.admin_users)
    if not ok:
        return
    columns = ["id", "fullName", "email", "role", "accountStatus", "createdAt"]
    st.dataframe(pd.DataFrame(users, columns=columns), use_container_width=True, hide_index=True)
    others = {u["id"]: f"{u['fullName']} ({u['email']}) · {u['accountStatus']}" for u in users if u["id"] != me["id"]}
    if not others:
        return
    chosen = st.selectbox("Select an account", list(others), format_func=others.get)
    target = next(u for u in users if u["id"] == chosen)
    new_status = "SUSPENDED" if target["accountStatus"] == "ACTIVE" else "ACTIVE"
    if st.button("Suspend account" if new_status == "SUSPENDED" else "Reactivate account"):
        if ui.call(client.admin_set_user_status, chosen, new_status)[0]:
            ui.flash_success("Account status updated.")
            st.rerun()
