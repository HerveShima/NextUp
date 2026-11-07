# NextUp Frontend

Responsive React + TypeScript frontend for the NextUp court coordination app.

## Run locally

Requires Node.js 20.19+ and npm. The Vite development server proxies `/api` calls to the backend at `http://localhost:8080`.

```bash
npm install
npm run dev
```

Open the local URL printed by Vite. Start the Spring Boot backend separately. Development OTPs are printed in the backend terminal.

## Project structure

- `src/styles/tokens.css` and `typography.css`: shared visual and type scales.
- `src/api/client.ts`: typed API client for auth, courts, games, and the queue.
- `src/components/`: reusable cards, forms, navigation, and sport marks.
- `src/App.tsx`: Home, Courts, Games, Queue, and create-game screens.

The app stores the JWT in browser local storage for this development build. Sign out clears it.
