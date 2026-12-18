# Gift App

**Live: [agentic-gift-app.netlify.app](https://agentic-gift-app.netlify.app/)**

An agentic gift app. It keeps each person's gift ideas and preferences in one place, rates every idea for that person, suggests where to buy it and by when, and reminds you before the date.

## What it does

- **People and occasions.** Add the people you buy for, their preferences, and the dates that matter.
- **Wish lists.** Each person keeps a wish list. Only the buyer adds, removes or checks off gifts.
- **Fit ratings.** For each gift, an AI model rates how well it matches that person's preferences as strong, partial or miss, with a one-line reason. It shows as a tag on the Person page and on My Wish List.
- **Buy plan.** The dashboard's Gifts to Buy card suggests a buy-by date (occasion date minus a shipping buffer) and links to Amazon, Walmart and Best Buy searches for the gift.
- **Reminders.** When installed to the Home Screen (it is a PWA), the app shows a notification for gifts due within three days, at most once a day per gift.
- **Responsive.** Works on phones, tablets and desktop, with light and dark themes.

The assistant never edits lists and never buys anything. It only rates, suggests and reminds.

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

Backend variables: `POSTGRES_PASSWORD`, `KEYSTORE_PASSWORD`, `JWT_ISSUER`, `FRONTEND_ORIGIN`. For the AI features, also set `GEMINI_API_KEY` (and optionally `GEMINI_MODEL`, default `gemini-2.5-flash`). Without the key the app works normally and the fit tags are simply absent. Keep the key on the backend only.

Tests:

```bash
cd frontend && npm run test:unit   # frontend
./mvnw test                        # backend
```

## Deployment

See [`docs/render-deployment.md`](docs/render-deployment.md). The frontend deploys from `frontend/` on Netlify (`netlify.toml`), the backend from `Dockerfile.render` on Render.

## Known limitations

- The free Render tier sleeps when idle, so the first request after a pause is slow.
- Reminders appear while the app is open or installed; closed-app server push is not built yet.
- Fit ratings use only the preferences you enter, not outside data about the gift. Store links are searches, not live prices.
- The AI free tier is for small tests with made-up data.

## License

MIT. See [LICENSE](LICENSE).
