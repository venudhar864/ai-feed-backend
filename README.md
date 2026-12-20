# AI Feed Backend

Eight independent Spring Boot applications share a plain Java module, `common-library`, which defines the service status response. This scaffold includes a status endpoint in each application. Gateway routing, persistence and feed logic are still open for implementation.

## Continuous integration

[`Backend CI`](.github/workflows/ci.yml) runs on pull requests, pushes to
`main` and manual dispatch. It builds all modules with JDK 21 and the Gradle
wrapper. Each job creates a temporary PostgreSQL 18 database, runs
`bootstrap.sql` and applies the user and post migrations as their respective
roles. Both API test suites run with `USER_DB_TEST=true` and `POST_DB_TEST=true`.

The workflow uses disposable database credentials and requires no repository
secrets. Download `test-reports` from the Actions run for HTML and XML results.
Reports expire after seven days. The workflow does not deploy any service.

## PostgreSQL setup

The user, post, follow, feed and interaction services share one PostgreSQL
database, `ai_feed_db`. Each uses a matching role and schema, replacing the
module's hyphen with an underscore. The gateway, feed generator and
notification service have no datasource.

Run `psql -U postgres -d postgres -f bootstrap.sql` from the repository root.
In pgAdmin, create `ai_feed_db` if missing, open its Query Tool as an
administrator and run only the block from `BEGIN;` through `COMMIT;`.
Reruns create missing roles and schemas and reapply service search paths.
Existing passwords and schema owners are preserved. The script revokes
public schema creation privileges from PUBLIC and creates no application tables.

Open `psql -U postgres -d ai_feed_db` and set distinct passwords interactively.

```text
\password user_service
\password post_service
\password follow_service
\password feed_service
\password interaction_service
```

Set `DB_PASSWORD` in each service's terminal to its own role's password.
Override `DB_HOST` and `DB_PORT` if PostgreSQL is outside `localhost:5432`.
The status endpoint and context tests do not check database connectivity.
To verify a login, run `psql -h localhost -U user_service -d ai_feed_db -c "SELECT current_schema();"`
and expect `user_service`.

## Run locally

Install JDK 21 and set JAVA_HOME. The included Gradle wrapper handles Gradle installation. The first build needs network access unless dependencies are cached.

```sh
./gradlew clean build
./gradlew :user-service:bootRun
```

In Windows PowerShell use `.\gradlew.bat` in place of `./gradlew`. Run each application in a separate terminal by substituting its module name. Override the default port with SERVER_PORT.

Check `curl http://localhost:8081/status` for `{"service":"user-service","status":"UP"}`. This endpoint indicates that the application responds to HTTP requests.

| Module | Default port |
| --- | ---: |
| api-gateway | 8080 |
| user-service | 8081 |
| post-service | 8082 |
| follow-service | 8083 |
| feed-service | 8084 |
| interaction-service | 8085 |
| notification-service | 8086 |
| feed-generator-service | 8087 |

Build a single executable JAR with `./gradlew :feed-service:bootJar`. Find it in `feed-service/build/libs/`. Shared build settings live in the root build.gradle. Add module-specific dependencies in each module's build.gradle.

## User tables

After bootstrap, apply the four manual migrations once to an empty
`user_service` schema. Run from the repository root in PowerShell.

```powershell
$migrations = Get-ChildItem user-service/src/main/resources/db/migration/V*.sql | Sort-Object Name
$files = foreach ($migration in $migrations) { '-f'; $migration.FullName }
psql -h localhost -U user_service -d ai_feed_db -v ON_ERROR_STOP=1 -1 @files
```

`users` reserves usernames and email addresses case-insensitively, including
for soft-deleted accounts. Each account can have one `user_profiles` row.
Write events to `user_outbox` in the same transaction as account changes.
Other services reference the account UUID without cross-schema foreign keys.

## User API

Apply the user migrations above and set `DB_PASSWORD`. For local development,
set `USER_TOKENS` to comma-separated `UUID=secret` pairs, using a distinct
secret per identity. Use the same UUID for the corresponding post author.
No private operation is available without a configured token. Replace this
development mechanism with a verified identity provider before deployment.

| Method | Path | Access and result |
| --- | --- | --- |
| POST | `/api/v1/users` | Bearer token. Creates the caller's account and returns 201 with a public profile Location. |
| GET | `/api/v1/users?limit=20&offset=0` | Public profiles, newest first. Limit 1-100, offset at least zero. |
| GET | `/api/v1/users/{id}` | Public profile by UUID. |
| GET | `/api/v1/users/me` | Bearer token. Returns the caller's account. |
| PUT | `/api/v1/users/me` | Bearer token. Replaces the account and clears omitted optional fields. |
| DELETE | `/api/v1/users/me` | Bearer token. Soft deletes the account and returns 204. |

POST and PUT require `username` (1-64 ASCII letters, digits, dots, underscores
or hyphens) and `email` (up to 254 characters). Optional fields are
`displayName` (100), `bio` (1000), and `avatarUrl` (HTTP or HTTPS, 2048).
Account responses include `profile`, `email`, `createdAt` and `updatedAt`.
Public responses contain only the profile, for example
`{"id":"00000000-0000-0000-0000-000000000001","username":"alice","displayName":"Alice","bio":null,"avatarUrl":null}`.

Start the service in PowerShell. Copy the generated token for the second terminal.

```powershell
$token = [guid]::NewGuid().ToString('N')
$env:USER_TOKENS = "$([guid]::NewGuid())=$token"
$token
.\gradlew.bat :user-service:bootRun
```

In the second terminal, create an account and read its public profile.

```powershell
$url = 'http://localhost:8081/api/v1/users'
$headers = @{ Authorization = 'Bearer ' + (Read-Host 'Temporary token') }
$body = @{ username='alice'; email='alice@example.org'; displayName='Alice' } | ConvertTo-Json
$account = Invoke-RestMethod $url -Method Post -Headers $headers -ContentType application/json -Body $body
Invoke-RestMethod "$url/$($account.profile.id)"
Invoke-RestMethod "$url/me" -Headers $headers
```

Errors use `status`, `code` and `message`. Use the code for client logic.
For example, a missing user returns
`{"status":404,"code":"USER_NOT_FOUND","message":"User not found."}`.

| HTTP | Code | Meaning |
| --- | --- | --- |
| 400 | `INVALID_REQUEST` | Invalid body, ID or pagination |
| 401 | `UNAUTHORIZED` | Missing or invalid bearer token |
| 404 | `USER_NOT_FOUND` | Missing or deleted user |
| 409 | `USER_CONFLICT` | Account ID, username or email already registered |
| 500 | `DATABASE_ERROR` | Database, outbox or transaction failure |

Each successful write stores a USER_CREATED, USER_UPDATED or USER_DELETED
event with the user UUID in the same transaction. Event delivery is separate.

Run `.\gradlew.bat :user-service:test` for the default tests. For the HTTP
lifecycle test, point the service at a migrated, isolated PostgreSQL test
database and set `USER_DB_TEST=true` before running the tests with `--rerun`.

## Post API

Apply the eight scripts in `post-service/src/main/resources/db/migration` in
version order as `post_service` on a new schema. Migrations are manual.
Set `DB_PASSWORD` as described above. For local development, set
`POST_TOKENS` to comma-separated `authorUUID=secret` pairs. Use a unique
random secret per author. Without tokens, only public reads are available.
Replace this development authentication with your identity provider before deployment.

In PowerShell, start the service with a temporary local identity.

```powershell
$token = [guid]::NewGuid().ToString('N')
$env:POST_TOKENS = "$([guid]::NewGuid())=$token"
$token # Copy this temporary value for the client
.\gradlew.bat :post-service:bootRun
```

From a second PowerShell window, create and retrieve a post.

```powershell
$url = 'http://localhost:8082/api/v1/posts'
$headers = @{ Authorization = 'Bearer ' + (Read-Host 'Temporary token') }
$body = @{
    content = 'First post'
    visibility = 'PUBLIC'
    hashtags = @('hello')
    media = @(@{ url = 'https://example.org/image.jpg'; type = 'IMAGE'; altText = 'Sunrise' })
    mentions = @('00000000-0000-0000-0000-000000000002')
    metadata = @{ source = 'web' }
} | ConvertTo-Json -Depth 5
$post = Invoke-RestMethod $url -Method Post -Headers $headers -ContentType application/json -Body $body
Invoke-RestMethod "$url/$($post.id)" -Headers $headers
```

| Method and path | Behavior |
| --- | --- |
| POST /api/v1/posts | Create a post (201). Supply text or at least one IMAGE or VIDEO URL. |
| GET /api/v1/posts | List newest first. Optional filters are authorId and hashtag (without #). Use limit (1-100, default 20) and offset (default 0). |
| GET /api/v1/posts/{id} | Retrieve one visible post. |
| PUT /api/v1/posts/{id} | Replace content and related data. Omitted collections and metadata are cleared. Omitted visibility is preserved. |
| DELETE /api/v1/posts/{id} | Soft-delete a post (204). |

Send `Authorization: Bearer <secret>` for writes and personal reads.
Only the author can edit or delete. PUBLIC is the creation default.
PRIVATE and FOLLOWERS are author-only until follower lookup exists.
Invalid inputs return 400, invalid credentials return 401, and missing,
deleted or inaccessible posts return 404. Writes enqueue outbox events
in the same transaction. Event delivery is separate.

For HTTP integration tests, point the datasource at a disposable migrated
PostgreSQL database. Set `POST_DB_TEST=true` and run
`./gradlew :post-service:test --rerun-tasks`. The tests leave rows behind.
