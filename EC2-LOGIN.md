# Gmail login verification on EC2

The root Dockerfile builds both React and Java 21. Use one application instance behind an HTTPS reverse proxy. Keep PostgreSQL private and persistent. Sessions live in the JVM so restarts cancel pending codes and sign users out.

## Before rollout

1. Back up PostgreSQL. Test on a restored copy. The existing schema initializer adds login_otp. Audit email addresses on careerpilot_accounts before switching over. For a legacy account without an address, independently confirm ownership and run a parameterized update as administrator. Example for psql in a private terminal

    \prompt 'Account name ' account
    \prompt 'Confirmed address ' address
    UPDATE careerpilot_accounts SET email=lower(trim(:'address')) WHERE username=:'account' AND (email IS NULL OR trim(email)='');

   Confirm one row changed. Never let a caller choose a new destination during login. For an empty database use signup on restricted staging with a valid email, then disable signup.
2. Enable two-step verification on a dedicated eligible Google account. Create an app password at https://myaccount.google.com/apppasswords and remove display spaces. Allow outbound SMTP TCP 587 to smtp.gmail.com. No inbound SMTP rule is needed.
3. Supply the following variables at runtime via a secrets manager or a root-owned mode 600 file /etc/careerpilot.env outside the checkout. Replace all placeholders. Keep secrets out of the image and browser.

    SPRING_PROFILES_ACTIVE=prod
    DB_URL=jdbc:postgresql://PRIVATE_DB_HOST:5432/careerpilot?sslmode=verify-full
    DB_USER=APP_ROLE
    DB_PASSWORD=REPLACE
    GEMINI_API_KEY=REPLACE
    GMAIL_USERNAME=YOUR_SENDER_ADDRESS
    GMAIL_APP_PASSWORD=REPLACE
    ALLOW_SIGNUP=false

   For verify-full configure a trusted PostgreSQL CA and matching hostname. Configure HTTPS before testing secure cookies. The reverse proxy must overwrite forwarded headers.
4. After CI succeeds, from the repository root on the Docker host

    docker build -t careerpilot:otp .
    sudo docker run -d --name careerpilot --restart unless-stopped --env-file /etc/careerpilot.env -p 127.0.0.1:8080:8080 careerpilot:otp
    curl -fsS http://127.0.0.1:8080/actuator/health

5. Use the HTTPS site to test a real login. Check inbox and spam. The health endpoint does not test SMTP. A 503 may indicate missing credentials or blocked SMTP. Never log codes or credentials. Keep the same browser session and CSRF token flow. To resend, return to sign in after 60 seconds. Five sends per account per hour, five guesses per code, five-minute expiry. A new code replaces the previous one.
6. Keep the site private if authentication fails. Fix credentials or connectivity and redeploy. Older builds allow password-only login, so do not expose an old build as a fallback.
