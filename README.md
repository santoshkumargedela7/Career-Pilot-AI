# CareerPilot personal cloud edition

Keep this folder separate from the two local projects. The Docker build compiles the UI, places it in Spring Boot and runs Maven tests before packaging. Use the root Dockerfile for this edition. The earlier standalone backend startup and Swagger instructions no longer apply.

1. Push the contents of this folder to your empty private GitHub repo. Dockerfile, render.yaml, frontend and backend belong at the repository root. Never upload .env files, credentials or resumes.
2. Create a Neon Free project near Singapore. Choose Connect and select the direct connection. From the connection details use the host, database, role and password separately. Start with a fresh database. Hibernate creates the tables. No pgvector extension is required.
3. Open https://dashboard.render.com/ and choose New → Blueprint. Connect only the intended private repo. Check the service is Free, review limits and leave paid upgrades off. Enter these values only in Render's secret fields.

| Variable | Value |
| --- | --- |
| DB_URL | jdbc:postgresql://YOUR_HOST/YOUR_DATABASE?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory |
| DB_USER | Neon role name |
| DB_PASSWORD | Neon password |
| GEMINI_API_KEY | Your own key from an unbilled Gemini project |
| OTP_MAIL_PROVIDER | Set to `resend` for Render Free; use `smtp` on a host that permits SMTP |
| RESEND_API_KEY | Resend API key (required when OTP_MAIL_PROVIDER is `resend`) |
| RESEND_FROM | Verified sender, e.g. `CareerPilot <otp@your-verified-domain.com>` |
| SMTP_HOST | SMTP hostname when using `OTP_MAIL_PROVIDER=smtp` |
| SMTP_PORT | SMTP port when using SMTP, normally `587` |
| SMTP_USERNAME | SMTP account username |
| SMTP_PASSWORD | SMTP account/app password |

Render Free blocks outbound SMTP ports 25, 465, and 587. Use Resend's HTTPS API instead by setting `OTP_MAIL_PROVIDER=resend`, `RESEND_API_KEY`, and `RESEND_FROM`. Verify your sender domain with Resend first.

4. Deploy and open the assigned HTTPS URL. Create an account and verify its email. After an idle period the free service may take time to start and require a fresh login. Never expose the Vite dev server publicly.
5. Verify in a private window that /api/v1/interviews/history requires login. Generate a sample interview on your laptop, then log in on your phone over mobile data and find it in My interviews. Sign out and check access again.

History and uploaded chunks live in Neon. Your old local database remains untouched. Bookmarks and progress are browser-local and can remain on the device after sign-out. Use personal devices. The cloud build omits the offline worker to avoid caching authenticated pages. Only upload redacted documents. Text may be sent to Gemini. Keep a database backup. Check usage limits periodically. For a failed build share the first error with secrets removed.
