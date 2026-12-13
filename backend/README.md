# MWUS backend (Spring Boot)

```powershell
copy src\main\resources\application.properties.example src\main\resources\application.properties
$env:MWUS_DB_USER="mwus_app"; $env:MWUS_DB_PASSWORD="..."
$env:MWUS_ADMIN_EMAIL="admin@yourdomain.test"; $env:MWUS_ADMIN_PASSWORD="..."
mvn spring-boot:run      # API on http://localhost:8080
mvn test                 # in-memory H2, does not touch MySQL
```

Package guide (`src/main/java/com/mwus`):

| Package | Purpose |
|---|---|
| `controller` | REST endpoints. Thin: they validate input and call a service |
| `service` | Business rules (ownership checks, moderation, the reflection engine) |
| `repository` | Spring Data JPA interfaces: SQL is generated and parameterised for you |
| `entity` | Classes mapped to database tables, plus enums (roles, moods, categories) |
| `dto` | Request/response shapes, so entities (with password hashes etc.) are never exposed |
| `security` | Token creation/revocation and the filter that authenticates each request |
| `config` | `SecurityConfig` (URL rules, BCrypt) and `DataInitializer` (first admin) |
| `exception` | Custom exceptions and the handler that turns them into clean JSON errors |

Full details: `../docs/architecture.md` and `../docs/api_documentation.md`.
