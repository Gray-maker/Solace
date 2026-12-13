# MWUS: Mental Wellness Upkeep System (independent rebuild)

A web-based **mental wellness support** platform for university students: mood tracking, private journaling, a
gentle reflection assistant, anonymous peer support, wellness resources and an admin area.

> **MWUS is an educational prototype. It is NOT a medical service**: it cannot diagnose or treat anything and does
> not replace a counsellor or doctor. It has **not** had a professional security review, so do not use it with real
> students' data until it has (see "Limitations").

| Layer | Technology |
|---|---|
| Backend REST API | Java 17+, Spring Boot 3.3, Spring Web, Spring Data JPA, Spring Security, BCrypt, Maven |
| Frontend | Python 3.12+, Streamlit, `requests` |
| Database | MySQL 8 (`mwus_db`) |

```
Browser ──► Streamlit (:8501) ──HTTP/JSON──► Spring Boot API (:8080) ──JPA/SQL──► MySQL (:3306)
```

Streamlit is Python, so it cannot be written in Java. Java powers the backend; Streamlit is only the user interface
and talks to the backend through REST. **All security decisions (login, roles, data ownership) are enforced in Java.**

## Folder structure

```
MWUS/
├── backend/            Spring Boot project (pom.xml, src/main/java/com/mwus/..., src/test/...)
├── frontend/           Streamlit app (app.py, config.py, api/client.py, views/, tests/)
├── database/           schema.sql, seed.sql, data_dictionary.md
├── docs/               architecture.md, database_design.md, api_documentation.md
├── .gitignore
└── README.md
```
(The Streamlit page files live in `frontend/views/`, not `pages/`, because Streamlit auto-lists anything in a folder
called `pages/` in the sidebar, even for logged-out visitors.)

## 1. Software to install (Windows)

1. **JDK 17 or newer** (e.g. Eclipse Temurin). Check: `java -version`
2. **Apache Maven 3.9+**. Check: `mvn -v` (needs `JAVA_HOME` to point at the JDK)
3. **Python 3.12+**. Check: `python --version` (tick "Add Python to PATH" in the installer)
4. **MySQL 8** (MySQL Installer or MySQL Community Server). Check: `mysql --version`
5. VS Code or IntelliJ IDEA, and internet access for the first dependency download.

## 2. Database setup

Open **PowerShell** in the project root (`MWUS`):

```powershell
# Creates database mwus_db and all tables (asks for your MySQL root password)
mysql -u root -p < database/schema.sql

# OPTIONAL: sample resources + SYNTHETIC demo data (run only once)
mysql -u root -p mwus_db < database/seed.sql
```
If `mysql` is not recognised, add `C:\Program Files\MySQL\MySQL Server 8.0\bin` to PATH, or run the same scripts in
MySQL Workbench (File → Open SQL Script → Run).

**Recommended:** create a dedicated MySQL user instead of using `root`:
```sql
CREATE USER 'mwus_app'@'localhost' IDENTIFIED BY 'choose-a-strong-password';
GRANT SELECT, INSERT, UPDATE, DELETE ON mwus_db.* TO 'mwus_app'@'localhost';
```

## 3. Configure the backend securely (no passwords in files)

Passwords are read from **environment variables**, so they never enter Git.

```powershell
cd backend
copy src\main\resources\application.properties.example src\main\resources\application.properties

$env:MWUS_DB_USER        = "mwus_app"            # or root
$env:MWUS_DB_PASSWORD    = "your-mysql-password"
$env:MWUS_ADMIN_EMAIL    = "admin@yourdomain.test"   # first administrator (created at startup)
$env:MWUS_ADMIN_PASSWORD = "choose-a-strong-admin-password"
```
`application.properties` is git-ignored. Variables set with `$env:` last only for that PowerShell window; set them
again in each new window (or add them under Windows "Environment Variables" for permanent use).

## 4. Start the system (order matters: MySQL → backend → frontend)

**① MySQL** should be running (Windows Services → "MySQL80").

**② Backend** (PowerShell window 1):
```powershell
cd backend
mvn spring-boot:run
```
Wait for `Started MwusApplication`. API: <http://localhost:8080>.

**③ Frontend** (PowerShell window 2):
```powershell
cd frontend
python -m venv venv
.\venv\Scripts\Activate.ps1
pip install -r requirements.txt
streamlit run app.py
```
The app opens at <http://localhost:8501>. (If PowerShell blocks activation:
`Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`.)

To point Streamlit at a different backend: `$env:MWUS_API_URL = "http://localhost:8080"`.

### Logging in
* **Student:** click *Create account*. Or, if you ran `seed.sql`: `synthetic.student@example.com` / `DemoPass123`
  (synthetic, for development only; never deploy it).
* **Administrator:** the email/password you put in `MWUS_ADMIN_EMAIL` / `MWUS_ADMIN_PASSWORD` (the *Administration*
  menu item appears only for admins).

## 5. Running the tests

```powershell
# Backend (uses an in-memory H2 database: your MySQL is untouched)
cd backend
mvn test

# Frontend
cd ..\frontend
pip install -r requirements-dev.txt
python -m pytest
```
* **Backend tests** (`backend/src/test`): registration, login, wrong credentials, logout/token revocation,
  suspension, role authorization, mood and journal creation/retrieval, **user data isolation**, peer posts (alias
  only), reports & moderation, resource management, invalid input, reflection-assistant safety rules.
* **Frontend tests** (`frontend/tests`): the API client against a real local HTTP server; every Streamlit page
  rendering via Streamlit's `AppTest`; login/registration flows; admin menu visibility; safe rendering of user text;
  expired-session handling. These use a fake in-memory backend, so they check the UI, not Java.

## 6. Troubleshooting

| Symptom | Likely cause / fix |
|---|---|
| `'mvn' is not recognized` | Maven not installed or not on PATH. Reopen PowerShell after installing. |
| `JAVA_HOME ... not defined correctly` | Set `JAVA_HOME` to the JDK folder (not `bin`). |
| `release version 17 not supported` | Maven is using an older JDK. Check `mvn -v` shows Java 17+. |
| `Access denied for user ...` | Wrong `MWUS_DB_USER` / `MWUS_DB_PASSWORD` (variables are per PowerShell window). |
| `Unknown database 'mwus_db'` | Run `database/schema.sql` first. |
| `Table 'mwus_db.users' doesn't exist` | Schema not loaded (or start once with `$env:MWUS_DDL_AUTO="update"` for experiments). |
| `Communications link failure` | MySQL service not running, or wrong port in `application.properties`. |
| `Port 8080 was already in use` | Stop the other program, or set `server.port=8081` and `$env:MWUS_API_URL="http://localhost:8081"`. |
| Streamlit says "Cannot reach the MWUS server" | Backend not started yet / wrong `MWUS_API_URL`. |
| Cannot log in as admin | `MWUS_ADMIN_*` variables must be set **before** starting the backend; the admin is created only if that email does not exist yet. |
| Logged out when refreshing the browser | Expected: the login lives in Streamlit's session memory (see limitations). |
| `streamlit` not recognised | Activate the venv (`.\venv\Scripts\Activate.ps1`) or run `python -m streamlit run app.py`. |

## 7. Limitations & honest status

* **Verification status of this build:** the Python frontend was run and tested (25 passing tests, plus a real
  Streamlit server boot). The **Java backend could not be compiled in the environment where this project was
  generated** (Maven Central was unreachable), so it has been syntax-checked and carefully reviewed but **not yet
  compiled or test-run**. Run `mvn test` first. If anything fails to compile, fix it from the error message, or
  paste the error into a chat to get it corrected. The SQL files were parsed with a MySQL-dialect parser but not
  run against a live MySQL.
* **Not production-ready.** No penetration test, no rate limiting or account lockout on login, no HTTPS (use a
  reverse proxy with TLS for any real deployment), no email verification or password reset.
* **Login does not survive a browser refresh** (token kept in Streamlit session memory only).
* **Anonymity is pseudonymity**: posts are linked to accounts for moderation. Moderators see the author's user id.
* The **moderation filter is a tiny placeholder** word list; replies cannot yet be reported or hidden individually.
* The **reflection assistant is keyword-based**, so it will miss nuance and can misread text. Its crisis message
  is generic: replace it with real local counselling and emergency contact details (also in the *Professional
  support* sample resource) before sharing the app.
* Gemini/external AI is **not** implemented; `ReflectionEngine` is the extension point (see `docs/architecture.md`).
* Sample resources are labelled `[Sample]` placeholders, not reviewed clinical content. All seed data is synthetic.
* The original research figures (population 50, sample 33, etc.) describe a *proposed* design. No survey
  results or findings are included or invented.
