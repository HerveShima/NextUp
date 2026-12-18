# NextUp Frontend

Responsive React + TypeScript frontend for the NextUp court coordination app.

## Run locally

Requires Node.js 20.19+ and npm. The Vite development server proxies `/api` calls to the backend at `http://localhost:8080`.

```bash
npm install
npm run dev
```

Open the local URL printed by Vite. Choose **Explore demo** for seeded sample
courts, games, and queue data with no backend, or start the Spring Boot backend
separately for real Augustana sign-in. Development OTPs are printed in the
backend terminal. The shareable demo link is the app URL plus `?demo=1`.

## Project structure

- `src/styles/tokens.css` and `typography.css`: shared visual and type scales.
- `src/api/client.ts`: typed API client for auth, courts, games, and the queue.
- `src/demo/demoApi.ts`: seeded local adapter with the same interface, used by demo mode; covered by `npm test`.
- `src/components/`: reusable cards, forms, navigation, and sport marks.
- `src/App.tsx`: Home, Courts, Games, Queue, and create-game screens.

The app stores the JWT in browser local storage for this development build. Sign out clears it.

## Test and deploy

```bash
npm test        # demo-adapter tests (Node test runner)
npm run build   # typecheck + production build into dist/
```

Set `VITE_API_BASE_URL` to the public backend origin for a deployed build
(see `.env.example`). Without it, real sign-in cannot reach an API, but demo
mode still works. `vercel.json` and `netlify.toml` in this folder configure
static hosting with the single-page-app fallback; the repo-root `render.yaml`
deploys this frontend together with the backend.
