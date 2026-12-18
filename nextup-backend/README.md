# NextUp backend

Spring Boot API for the NextUp campus court app. The React app is in the sibling `nextup-frontend` directory.

## Implemented

- Augustana email OTP sign-in and JWT-protected API routes.
- Local development OTP output; SMTP delivery when configured. The `prod` profile defaults to SMTP mode and never prints OTPs.
- Court occupancy, check-ins, queue offers, confirmations, extensions, and queue-to-check-in conversion.
- Serialized court admissions using MongoDB transactions and a versioned court document. All direct check-ins and queue changes use the same court write, so concurrent requests cannot overbook a court. MongoDB transactions require a replica set; Atlas supports this.
- Game creation, joining, leaving, and cancellation. Cancellation is retained as a status so participants can see it on their next sign-in. Game duration defaults to 90 minutes; overlap checks prevent a user from creating or joining overlapping games.
- Profile editing for a display name, year, and sport preferences.
- Court event schedule endpoint limited to events in the next seven days.
- Public `GET /api/health` liveness endpoint for deployment health checks; it returns no configuration or user detail.
- PepsiCo Rec Gym weekly hours enforced for game scheduling, check-ins, and queue offers.
- Basketball posts support full court (up to 10 players) or half court (up to 6 players); half A/B is assigned automatically.

## Still needed before a student pilot

- Configure a real SMTP provider and sender address. Do not commit credentials.
- Verify the listed court names/capacities and gym hours with facility staff, and keep scheduled-event data current.
- Add court administration and a clear way to maintain schedule data.
- Run a manual multi-account smoke test against the actual Atlas cluster and a small load test before broad release.

## Run locally

Requires JDK 17+, Maven, and a MongoDB replica set. Atlas is suitable; a standalone local MongoDB does not support the transactions used for court admission.

In Git Bash, set the database URI and a long random JWT secret (at least 32 characters; the service refuses to start without one) in the shell where the backend will run, then start Spring Boot:

```bash
export MONGODB_URI='mongodb+srv://<database-user>:<password>@<cluster-host>/nextup?retryWrites=true&w=majority'
export JWT_SECRET='<long-random-secret>'
export NEXTUP_EMAIL_MODE=console
mvn spring-boot:run
```

For local development only, set `NEXTUP_EMAIL_MODE=console` in the backend terminal before running the service; OTP codes will be printed as `[DEV ONLY]`. The safe default is SMTP. Never use console mode for a public pilot.

In a second terminal, start the frontend from `nextup-frontend` with `npm run dev`. Vite proxies `/api` requests to `http://localhost:8080`.

## SMTP settings for a deployment

Activate the production profile and configure these as deployment secrets/environment variables:

- `SPRING_PROFILES_ACTIVE=prod`
- `NEXTUP_EMAIL_MODE=smtp`
- `NEXTUP_EMAIL_FROM` (a sender address authorized by the provider)
- `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, and `SPRING_MAIL_PASSWORD`
- `SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH=true`
- `SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE=true`
- `MONGODB_URI` and `JWT_SECRET`
- `NEXTUP_CORS_ALLOWED_ORIGINS` as a comma-separated list of exact frontend origins (scheme and host, no trailing path)

For a Render deployment, use the repo-root `render.yaml` Blueprint, or create the service manually with the Docker runtime and backend root directory `nextup-backend`; the Dockerfile builds and launches the Spring Boot service using Render's `PORT`, and `/api/health` is the health-check path. Add only the production settings above in the Render service's Environment page. Do not set `NEXTUP_EMAIL_MODE=console` in production.

The Q-Test court cleanup is disabled by default. Only set `NEXTUP_CLEAN_Q_TEST_DATA=true` for a deliberate cleanup run after backing up the database; it removes the test court and all records linked to it.

Do not put credentials in `application.yml`, source control, or shared screenshots. The email service fails if SMTP mode is selected without the sender/provider configuration.

## Manual smoke test

1. Sign in as two Augustana accounts. Confirm an invalid or expired OTP is rejected and each valid OTP works once.
2. Confirm the signed-in app loads courts, games, and queue data through the `/api` proxy.
3. Create a game as account A. Join as account B, then verify a second join by B does not add another participant.
4. Try to create or join another game whose time overlaps. The backend should reject it. Try a non-overlapping time and confirm it works.
5. Cancel A's game. It should disappear from the open feed, and B should see a cancellation message after signing in again.
6. Save a profile display name as B and confirm that name appears on game participant details.
7. Set a court to capacity one. Check in A, then check in B directly. B should receive a `409` and be directed to the queue. Repeat with concurrent requests; never accept more than one active check-in or reservation.

Run `mvn clean install` to compile, run the service-level tests, and package the backend. The tests do not replace the manual two-account Atlas smoke test, especially for simultaneous check-ins.
