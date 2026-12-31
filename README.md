# CareerPilot AI | Render release candidate

One Java 21 Docker web service serves React and the API at the same HTTPS address. Use one persistent Render PostgreSQL database in the same region. Gemini is still the external model provider. No Liquibase, platform-specific mobile build, Redis or Kubernetes is required.

## Deploy

1. Back up the existing database and verify the restore on a separate database. Start with that copy or a fresh database for the first test. Do not point the first run at live data.
2. Put the contents of this folder at the root of your GitHub checkout on a new branch. Replace the previous source folders and workflow, preserving your local .git directory. Remove the previous backend/src/main/java/com/careerpilot/AccountSchemaMigration.java if you copied files over an older checkout. Do not commit secrets, resumes or build outputs.
3. Open a pull request to main. Require a green CareerPilot release checks job. It starts disposable PostgreSQL, runs Maven tests, builds both halves of the Docker image, runs frontend API tests and checks two accounts with Chromium at three viewport sizes. No real Gemini key is needed in CI. Merge only after checks pass.
4. Create persistent Render Postgres in Singapore or retain your existing database. Create a Render Blueprint from render.yaml, or update the existing web service to use the repository root Dockerfile, main branch, health path /actuator/health and auto-deploy after CI checks pass. Disable any previous deploy hook workflow. Do not create a second web service for React.
5. Enter the following in Render Environment. Use the internal database host for same-region Render Postgres. Keep external connections TLS-verified. Do not paste a raw postgres:// URL into DB_URL.

| Name | Value |
|---|---|
| DB_URL | jdbc:postgresql://INTERNAL_HOST:5432/DATABASE_NAME |
| DB_USER | Database role |
| DB_PASSWORD | Database password |
| GEMINI_API_KEY | Private Google AI API key |
| ALLOW_SIGNUP | false for private use |
| SPRING_PROFILES_ACTIVE | prod (Docker default) |

6. Existing accounts can sign in. For an empty database, create your account before public rollout using the local profile bound to loopback with the target database credentials, or briefly enable ALLOW_SIGNUP on a restricted staging service. Enabling signup on a public URL lets anyone register. Close registration and redeploy. Keep the production cookie secure. Do not set a frontend API hostname.
7. Open the assigned HTTPS URL. Check /actuator/health returns UP. Sign in from a laptop and mobile data. Set a daily goal, save a starter bookmark and refresh the second device. Generate one interview, upload a redacted sample, ask a grounded question, confirm interview and document history, then delete the sample. Check logout and access denial from a second account. Confirm a redeploy retains data. Test an actual phone keyboard and file picker.
8. The supplied free web plan can sleep. Choose an always-on web plan if continuous availability matters. Choose durable database storage with backups. No paid services are provisioned by this archive.

## Data and recovery

Spring initializes the bundled backend/src/main/resources/schema.sql at startup, then Hibernate validates mappings. The script creates missing tables, adds ownership and request identifiers, permits null email and adds indexes. The database role needs DDL permissions. Resolve duplicate case-insensitive usernames before starting. For a restricted runtime role apply the file once with the schema owner and set SPRING_SQL_INIT_MODE=never. No automatic attribution of legacy rows occurs.

Check unassigned records using the following read-only queries. Assign each verified owner separately in a reviewed transaction on a copy first. Never assign every user's records to the first signup.

```sql
SELECT id, created_at FROM interview_history WHERE account_id IS NULL;
SELECT document_id, count(*) FROM document_embeddings WHERE account_id IS NULL GROUP BY document_id;
SELECT id, username FROM careerpilot_accounts ORDER BY id;
```

Prevent access during rollback. Restore the tested snapshot to a separate database and use a compatible tested image. Do not expose the older unscoped application to multiple accounts. Keep periodic backups and practice restoring them. Browser-local bookmarks from the prior app are not imported because their owner cannot be established. New progress syncs on sign-in, refresh and focus. Concurrent changes return 409. A saved bookmark contains a question snapshot. Chat messages remain temporary.

## Local development and checks

Use JDK 21, Maven 3.9, Node 24 and PostgreSQL. Set DB_URL, DB_USER, DB_PASSWORD and GEMINI_API_KEY as environment variables. From backend run ./mvnw spring-boot:run or mvnw.cmd spring-boot:run on Windows. From frontend run npm ci then npm run dev. Vite proxies /api to port 8080. The local profile allows registration and HTTP only for local development.

Run npm test and npm run build in frontend. Run ./mvnw clean verify in backend. RUN_DB_TESTS=true additionally starts the application context against the configured test database. checks/browser.py is for an isolated test database only. The workflow supplies its environment. Docker builds the frontend from source. Never copy node_modules between operating systems.

## Operating limits

Use one web instance. Sessions and request counters reset on restart. Rate limits are per account and operation, with a separate IP limit for login and signup. Review forwarded IP handling behind your proxy. AI calls have a bounded three-worker pool and 110 second wait. Provider cancellation and billing are independent. Configure provider quotas and check Render logs for request IDs, durations and throttling. The agent lists the newest 20 documents. Manual document selection is paginated. Search scans account vectors in bounded pages. The diagnostic Vector Lab and raw vector/embedding endpoints are disabled. Progress is capped at 1.5 MB per account. Uploads are capped at 5 MB, 20 PDF pages and 40 stored chunks. Redact private information before sending text to Gemini.

## Verification status

Local checks passed for Java parsing, ten chunking/vector checks, frontend source parsing and four API tests. Maven Central was unavailable and uploaded npm binaries were Windows-specific. The full Docker build, Spring context, SQL, browser workflow, Render and live Gemini calls need successful verification before rollout.
