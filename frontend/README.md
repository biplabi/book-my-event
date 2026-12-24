# Book My Event: frontend

React 19, TypeScript, Vite, Tailwind CSS v4 and React Router 7.

## Setup

Requires Node.js 20.19+ or 22.12+, and the backend services running.

```bash
npm ci
npm run dev
```

The app is served at http://localhost:5173.

## Scripts

| Command | What it does |
|---|---|
| `npm run dev` | Start the dev server |
| `npm run build` | Type check and build for production |
| `npm run preview` | Serve the production build locally |
| `npm run typecheck` | Type check only |
| `npm run lint` | Lint with oxlint |
| `npm run format` | Format with Prettier |

## Configuration

The defaults work for a local setup. To change them, copy `.env.example` to `.env.local`.

The backend services have no CORS configuration, so the dev server proxies API calls:

| Path | Service | Default target |
|---|---|---|
| `/api` | user-service | `http://localhost:8081` |
| `/event-service` | event-service | `http://localhost:8082` |
| `/booking-service` | booking-service | `http://localhost:8083` |

## Project layout

| Folder | Contents |
|---|---|
| `src/app` | Router, route guards, providers |
| `src/pages` | Customer pages |
| `src/features/<feature>` | Feature modules: API calls, components, pages, schemas, types |
| `src/components/ui` | Shared UI components |
| `src/lib` | Shared utilities |
| `src/hooks` | Shared hooks |
| `src/config` | Environment and route paths |

Each page is loaded on demand, so customers never download the admin pages.
