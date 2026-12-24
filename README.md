# Gift App

**Live: [agentic-gift-app.netlify.app](https://agentic-gift-app.netlify.app/)**

An agentic gift app. It keeps each person's gift ideas, preferences and dates in one place, then uses AI to judge how well each idea fits that person and tells you where to buy it and by when.

The problem it solves: gift ideas end up scattered across notes and links, it is hard to remember what was already bought and for whom, and dates sneak up.

## What it does

- **People and occasions.** Add the people you buy for, their preferences, and the dates that matter.
- **Gift lists and purchase status.** See every gift you plan to buy, who it is for, the days left, and whether it is purchased.
- **My Wish List.** Keep your own wish list and preferences.
- **AI fit ratings.** On a person's page, each gift is tagged **Strong fit**, **Partial fit** or **Miss** against their preferences, with a one-line reason.
- **Buy plan.** The dashboard's Gifts to Buy card shows how long you have to order and links to Amazon, Walmart and Best Buy searches for the gift.
- **Reminders.** A toggle turns on notifications for gifts that need ordering within three days, at most once a day per gift. The app is an installable PWA.
- **Responsive.** Works on phones, tablets and desktop, with light and dark themes.

## How the agent works

| Step | What happens | Uses AI? |
|---|---|---|
| Read | Takes the recipient's first name, saved preferences, and each gift's name, type and price | No |
| Rate | A Gemini model returns a fit rating and a reason of at most 14 words for every gift, as schema-constrained JSON | Yes |
| Plan | Sets the order-by date to the occasion date minus a 7-day shipping buffer and builds store search links | No, deterministic on purpose |
| Remind | Notifies you about gifts due within three days | No |

Guardrails:

- **Advisory only.** The assistant never edits a list and never buys anything.
- **Minimal data.** No email address or last name is sent to the AI provider.
- **Server-side key.** The browser never sees the API key.
- **Fails quietly.** If the AI is unavailable, the app works as normal without the fit tags.
- **Cached.** Unchanged gifts and preferences are not re-rated while the server stays up.

## Stack

| Layer | Technology |
|---|---|
| Frontend | Vite, IBM Carbon Web Components (Lit), plain JavaScript, installable PWA |
| Backend | Open Liberty, MicroProfile, JAX-RS (Jakarta EE 11), Java 21, Maven |
| Database | PostgreSQL (Neon) |
| AI | Google Gemini API, called only from the backend (`GeminiClient`), so the provider can be swapped |
| Hosting | Netlify (frontend, proxies `/api`), Render (backend, Docker) |

Authentication uses a JWT in an HttpOnly, SameSite=Strict cookie, so the frontend proxies `/api` on its own origin.

## Run it locally

Prerequisites: Java 21, Node 22+, a PostgreSQL database.

```bash
# Backend
./mvnw liberty:dev

# Frontend
cd frontend
npm install
cp .env.example .env
npm run dev
```

Backend variables: `POSTGRES_PASSWORD`, `KEYSTORE_PASSWORD`, `JWT_ISSUER`, `FRONTEND_ORIGIN`. For the AI features, also set `GEMINI_API_KEY` (and optionally `GEMINI_MODEL`, default `gemini-3.5-flash-lite`). Without the key the app works normally and the fit tags are simply absent. Keep the key on the backend only.

Tests:

```bash
cd frontend && npm run test:unit   # frontend
./mvnw test                        # backend
```

## Deployment

See [`docs/render-deployment.md`](docs/render-deployment.md). The frontend deploys from `frontend/` on Netlify (`netlify.toml`), the backend from `Dockerfile.render` on Render.

## Known limitations

- The free Render tier sleeps when idle, so the first request after a pause is slow.
- Reminders are checked when you open the dashboard; closed-app server push is not built yet.
- Fit ratings use only the preferences you enter, not outside data about the gift. Store links are searches, not live prices.
- The AI free tier is for small tests with made-up data.

## License

MIT. See [LICENSE](LICENSE).
