# NextUp

[![CI](https://github.com/HerveShima/NextUp/actions/workflows/ci.yml/badge.svg)](https://github.com/HerveShima/NextUp/actions/workflows/ci.yml)

**Find your people. Find your game.**

NextUp is a court-booking and coordination app for Augustana College students.
It answers the three questions that usually take a group chat and a walk across
campus: *Is a court open? Is anyone playing? Can I get in line if it is full?*

Students sign in with an Augustana email code, see live court occupancy, check
in, join a fair queue when a court is full, and post or join pickup games with
a comfort level that matches how they actually want to play.

![NextUp home screen in demo mode](docs/screenshots/home-desktop.png)

## Try the demo

No account, backend, or email is needed to look around:

**Live demo:** https://nextup-augustana.netlify.app/?demo=1

1. Open the live demo, or start the frontend locally (see [Run locally](#run-locally)).
2. Choose **Explore demo** on the sign-in screen, or add `?demo=1` to the URL.

Demo mode uses clearly labeled sample courts, games, and a queue place stored
only in your browser. You can join and leave games, post a game, check in to a
court, confirm or extend a queue offer, and edit the sample profile. Use
**Reset demo** to start over and **Exit demo** to return to real sign-in.
Nothing in demo mode is live campus data.

| Courts | Games board |
| --- | --- |
| ![Courts screen with open, full, and in-session courts](docs/screenshots/courts-desktop.png) | ![Games board with live and upcoming pickup games](docs/screenshots/games-desktop.png) |

<p align="center">
  <img src="docs/screenshots/home-mobile.png" alt="NextUp home screen on a phone" width="320" />
</p>

## What it does

- **Augustana-only sign-in.** A 6-digit email code (OTP) and a JWT session keep
  the board to the campus community. Codes expire in 10 minutes.
- **Live courts.** Each PepsiCo Rec Gym court shows checked-in players, open
  spots, gym hours, and scheduled sessions before you lace up.
- **Check-in without overbooking.** Direct check-ins and queue admissions share
  one serialized court write inside a MongoDB transaction, so concurrent
  requests cannot admit more players than a court holds.
- **A fair court queue.** When a court is full, join the line. When a spot
  opens you get an offer to confirm, a short arrival window, one five-minute
  extension, and a check-in when you arrive. No strikes for leaving.
- **Pickup games board.** Post full- or half-court basketball games with total
  players, duration, comfort level, and a beginner-friendly flag. Join, leave,
  or cancel; overlapping games are rejected, and participants see a cancellation
  notice on their next sign-in.
- **Player profile.** Display name, year, and sport preferences with comfort
  levels. Your school email stays private.
- **Demo mode.** A seeded local adapter with the same interface as the real API
  client, so the deployed frontend and screenshots work without secrets.

## How it works

```text
React + TypeScript (Vite)          Spring Boot API              MongoDB Atlas
┌───────────────────────┐  HTTPS   ┌──────────────────────┐     ┌──────────────┐
│ Home · Courts · Games │ ───────▶ │ OTP + JWT auth       │ ──▶ │ courts       │
│ Queue · Create ·      │   /api   │ courts / check-ins   │     │ checkins     │
│ Profile               │          │ queue offers         │     │ queue_entries│
│                       │          │ games / profile      │     │ game_posts   │
│ Demo adapter (local)  │          │ gym hours + catalog  │     │ users        │
└───────────────────────┘          └──────────────────────┘     └──────────────┘
```

- `nextup-frontend/` — React 19 + TypeScript + Vite. Screens live in
  `src/App.tsx`, reusable cards and forms in `src/components/`, the typed API
  client in `src/api/client.ts`, and the seeded demo adapter in
  `src/demo/demoApi.ts`.
- `nextup-backend/` — Spring Boot 3.2.5 on Java 17. Controllers, services,
  MongoDB repositories, JWT/OTP security, the PepsiCo court catalog, and gym
  hours enforcement. See [`nextup-backend/README.md`](nextup-backend/README.md)
  for API and operations detail.
- `render.yaml` — Render Blueprint for the backend Docker service and the
  frontend static site.
- `.github/workflows/ci.yml` — frontend tests/build and backend Maven tests on
  every push to `main` and every pull request.

## Run locally

### Frontend only (demo mode)

Requires Node.js 20.19+ (or 22.12+) and npm.

```bash
cd nextup-frontend
npm install
npm run dev
```

Open the local URL Vite prints and choose **Explore demo**.

### Full stack (real sign-in)

Requires JDK 17+, Maven, and a MongoDB **replica set** (MongoDB Atlas works; a
standalone local MongoDB cannot run the transactions used for court admission).

```bash
# Terminal 1: backend
cd nextup-backend
export MONGODB_URI='mongodb+srv://<database-user>:<password>@<cluster-host>/nextup?retryWrites=true&w=majority'
export JWT_SECRET='<a long random value, at least 32 characters>'
export NEXTUP_EMAIL_MODE=console   # local only: OTP codes print in this terminal
mvn spring-boot:run

# Terminal 2: frontend (Vite proxies /api to http://localhost:8080)
cd nextup-frontend
npm install
npm run dev
```

Sign in with an `@augustana.edu` address and enter the code printed by the
backend. Never use console email mode outside local development; the `prod`
profile refuses it.

## Configuration

Real values belong in your shell or deployment dashboard, never in git.
Templates: [`nextup-backend/.env.example`](nextup-backend/.env.example) and
[`nextup-frontend/.env.example`](nextup-frontend/.env.example).

| Variable | Where | Purpose |
| --- | --- | --- |
| `MONGODB_URI` | Backend | Atlas replica-set connection string |
| `JWT_SECRET` | Backend | Signs sessions; long random value, 32+ characters |
| `SPRING_PROFILES_ACTIVE=prod` | Backend | Production profile (SMTP email, no local fallbacks) |
| `NEXTUP_EMAIL_MODE` | Backend | `console` for local dev only, `smtp` in production |
| `NEXTUP_EMAIL_FROM` | Backend | Sender address authorized by the SMTP provider |
| `SPRING_MAIL_HOST` / `PORT` / `USERNAME` / `PASSWORD` | Backend | SMTP provider settings |
| `NEXTUP_CORS_ALLOWED_ORIGINS` | Backend | Exact frontend origin(s), comma-separated, no trailing path |
| `VITE_API_BASE_URL` | Frontend build | Public backend origin; empty uses the Vite dev proxy |

## Deploy

The repo is deployment-ready; the remaining steps need the project owner's
accounts and secrets.

### Option A: Render Blueprint (frontend + backend)

1. In Render, choose **New → Blueprint** and connect this repository.
   [`render.yaml`](render.yaml) creates `nextup-backend` (Docker, health check
   at `/api/health`) and `nextup-frontend` (static site).
2. Fill in the prompted `sync: false` values: Atlas `MONGODB_URI`, a generated
   `JWT_SECRET`, SMTP settings and sender, and the frontend origin for
   `NEXTUP_CORS_ALLOWED_ORIGINS` once Render shows it.
3. Set the frontend's `VITE_API_BASE_URL` to the backend's public origin and
   redeploy the frontend so the value is baked into the build.

Until `VITE_API_BASE_URL` is set, the deployed frontend still works in demo
mode, which is a safe way to share the design before the pilot backend is live.

### Option B: Vercel or Netlify frontend

Import the repo with the root/base directory set to `nextup-frontend`.
[`vercel.json`](nextup-frontend/vercel.json) and
[`netlify.toml`](nextup-frontend/netlify.toml) already set the build command,
output directory, and single-page-app fallback. Add `VITE_API_BASE_URL` in the
host's environment settings, and add that frontend origin to the backend's
`NEXTUP_CORS_ALLOWED_ORIGINS`.

## Test

```bash
cd nextup-frontend && npm test && npm run build   # demo-adapter tests + typecheck/build
cd nextup-backend && mvn test                      # service tests (JDK 17 + Maven)
```

CI runs both suites. The backend tests do not replace a manual two-account
smoke test against the real Atlas cluster, especially for simultaneous
check-ins; the checklist is in
[`nextup-backend/README.md`](nextup-backend/README.md#manual-smoke-test).

## Status and honest limits

NextUp is a working campus prototype, not yet a student pilot:

- Court names, capacities, gym hours, and scheduled-event data still need
  verification with PepsiCo Rec Gym staff, plus a simple way for staff to keep
  schedule data current.
- A real SMTP provider and sender must be configured before students can sign
  in outside local development.
- The frontend stores the JWT in browser local storage for this build; sign-out
  clears it. Demo data is stored separately and labeled in the interface.
- Queue updates are pull-based: the queue screen refreshes while it is open
  rather than pushing notifications.
- A multi-account smoke test and a small load test against Atlas are still
  needed before a broad release.

## Project structure

```text
.
├── nextup-frontend/   React + TypeScript app (demo mode included)
├── nextup-backend/    Spring Boot API (OTP, courts, queue, games)
├── docs/screenshots/  Demo-mode screenshots used above
├── render.yaml        Render Blueprint for both services
└── .github/workflows/ CI for frontend and backend
```
