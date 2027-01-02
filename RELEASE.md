# CareerPilot delivery

1. Build runs npm ci, Vite and Java compilation on pull requests and main.
2. CI tests the backend against disposable PostgreSQL, runs Node tests, generates a commit-tagged Docker image, starts it with Mailpit and runs browser tests. The image is local to the runner.
3. Render watches main with autoDeployTrigger set to checksPass. Render builds the checked commit from the same Dockerfile. The GitHub handoff is not proof of a live deployment. Check the commit and health in Render. Do not add a second deploy hook.

## Account operations

Production allows verified public signup by default. Set PUBLIC_SIGNUP=false and redeploy to pause it. Old SIGNUP_ALLOWED_EMAIL and ALLOW_SIGNUP flags have no effect on this release. Existing accounts without emails need a verified address linked by the administrator. Never assign an address on the basis of a username alone.

Registration, sign-in and recovery codes last five minutes, with a 60 second wait, five guesses and five sends per address per purpose per hour. Recovery responses are deliberately generic. Keep the same browser tab for each flow. Resetting the password invalidates previous login sessions on their next API request. The name field is optional in storage for legacy users.

## Practice Lab

Use Jobs for private applications, follow-up dates and calendar exports. Progress uses completed interviews among the 50 latest. The Java 8 tab previews limited stream operations locally and exports a Java source file. Dictation depends on browser support and microphone permission. No external compiler credentials are required.
