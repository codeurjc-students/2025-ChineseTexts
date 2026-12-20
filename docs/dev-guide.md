# Development Guide

## Index

- [Introduction](#introduction)
- [Technologies](#technologies)
- [Tools](#tools)
- [Architecture](#architecture)
- [SEO](#seo)
- [Internationalization (i18n)](#internationalization-i18n)
- [Payments & Premium (Stripe)](#payments--premium-stripe)
- [Quality Control](quality-control.md)
- [Development Process](#development-process)
- [Running the Application](#running-the-application)
- [Running Tests](#running-tests)
- [Deployment](#deployment)
- [Creating a Release](#creating-a-release)
- [Thesis](#thesis)

---

## Introduction

ChineseReads is a **single-page application (SPA) backed by a REST API**, with a mixed server-side architecture: a monolithic Spring Boot server that holds the business logic and three Python microservices for the AI features. The system is split into a Spring Boot backend (REST API + business logic), an Angular frontend (prerendered static pages plus a **live SSR container** for DB-backed pages), a MySQL database, three Python microservices for AI text generation, OCR image processing, and text-to-speech audio, and Caddy as the reverse proxy that ties them together.

| Aspect | Description |
|---|---|
| **Type** | SPA frontend + REST API. Mixed server-side architecture: a monolithic server and three AI microservices. Public pages rendered on the server (SSR) |
| **Technologies** | Java 21, Spring Boot 4, Angular 17, Transloco (i18n), MySQL 8, Caffeine (cache), Python 3.11, Flask, DeepSeek API, Google Cloud Vision, Google Cloud Text-to-Speech, Stripe (payments), Brevo (transactional email), Quill (blog editor), Umami (analytics) |
| **Tools** | Visual Studio Code, Git and GitHub, Maven, npm and Angular CLI, Docker and Docker Compose, Postman, draw.io, UptimeRobot |
| **Quality Control** | Backend: unit tests (JUnit + Mockito), integration tests (H2) and E2E API tests (RestAssured). Frontend: Jasmine/Karma. AI microservice: `unittest`. All run by a GitHub Actions workflow on every pull request |
| **Deployment** | Docker Compose + Caddy (HTTPS automatic via Let's Encrypt), Hetzner Cloud VM |
| **Development Process** | Iterative and incremental. Short-lived branches merged through pull requests, continuous integration with GitHub Actions, manual deployment with a script |

---

## Technologies

### Backend — Spring Boot
Java 21 + Spring Boot 4. Exposes a REST API consumed by the Angular frontend. Handles authentication via JWT stored in HttpOnly cookies, text management, dictionary word management (admin CRUD), vocabulary collections, flashcards, user management, and PREMIUM subscriptions via Stripe (see [Payments & Premium](#payments--premium-stripe)).  
Official site: https://spring.io/projects/spring-boot

### Frontend — Angular 17
Standalone components architecture with SSR (Server Side Rendering) enabled via Angular SSR (`@angular/ssr`). Communicates with the backend exclusively via HTTP. SEO is a first-class requirement (see the [SEO](#seo) section below): a reusable `SeoService` sets per-route title, meta description, canonical, Open Graph and Twitter tags on every navigation — including during SSR — so crawlers receive page-specific metadata. The UI is bilingual (English / Spanish) via [Transloco](https://jsverse.github.io/transloco/) runtime i18n, served from distinct URLs (English at the root, Spanish under `/es`) so it stays SEO-safe (see [Internationalization](#internationalization-i18n)).  
Official site: https://angular.dev

### Database — MySQL 8
Relational database storing users, texts, words, collections, and flashcards. Managed via Spring Data JPA / Hibernate.  
Official site: https://www.mysql.com

### AI Microservice — DeepSeek API
Python 3.11 + Flask microservice running on port 5001. Calls the DeepSeek API to generate Chinese texts by HSK level and topic, produce titles and descriptions, translate sentence by sentence, and suggest translations for missing dictionary words.  
Official site: https://www.deepseek.com

### OCR Microservice — Google Cloud Vision
Python 3.11 + Flask microservice running on port 5000. Uses the Google Cloud Vision `text_detection` API to extract Chinese text from uploaded images.  
Official site: https://cloud.google.com/vision

### TTS Microservice — Google Cloud Text-to-Speech
Python 3.11 + Flask microservice running on port 5002. Uses the Google Cloud Text-to-Speech API (WaveNet Mandarin voice `cmn-CN-Wavenet-A`) to synthesize natural audio for a full text, an individual word, a sentence, or a saved flashcard. The backend exposes it at `/api/tts` for **registered users only** (anonymous → `401`; see the plans table for the per-user monthly audio quotas).  
Because it is paid per character, the backend protects it on several fronts (all configurable in `application.properties`): a **length cap** (`tts.max-chars`, rejects an oversized request with `413`), a **Caffeine cache** of the synthesized audio keyed by the exact text (`tts.cache.*`, so identical words/sentences/flashcards are never re-synthesized — the biggest ongoing saving), a **per-IP rate limit** (`tts.rate-limit.per-minute`, returns `429` when exceeded; the client IP is read from `X-Forwarded-For` since the app runs behind Caddy), and a **per-user monthly quota** (`AudioUsageService`).  
Official site: https://cloud.google.com/text-to-speech

### Transactional Email — Brevo
The backend sends email through the **Brevo HTTP API** (no SMTP server to run): the welcome email at signup, an opt-in daily SRS review reminder (max one/day, one-click unsubscribe + `List-Unsubscribe` header) and the password-reset link. Credentials come from the environment (`BREVO_API_KEY`, `MAIL_FROM`) and are empty by default, so the app runs normally with email disabled. Templates are bilingual, self-contained HTML built in `EmailService`.  
Official site: https://www.brevo.com

### Web Analytics — Umami
Cookie-free, anonymous aggregated analytics (script in `index.html`). Because it sets no cookies and stores no personal data, **no cookie banner is required**.  
Official site: https://umami.is

### Blog Editor — Quill
Rich-text WYSIWYG editor (via `ngx-quill`) used only on the admin-only `/blog-editor` page, which is the repo's single lazy-loaded route so Quill never enters the initial bundle nor SSR. Post bodies are sanitized server-side with a **jsoup safelist** before storage.  
Official site: https://quilljs.com

### Payments — Stripe
Recurring subscriptions for the **PREMIUM** plan, integrated in the backend via the Stripe Java SDK (`com.stripe:stripe-java`). Payment happens on **Stripe Checkout's hosted page** (redirect flow), so the app never handles card data (no PCI scope). When Stripe confirms a payment it calls a **signature-verified webhook** (`POST /api/premium/webhook`) that sets the user's premium expiry. A **Billing Portal** session lets users manage or cancel. All Stripe credentials are injected from the environment and empty by default, so the app boots and runs normally with billing disabled. See the [Payments & Premium (Stripe)](#payments--premium-stripe) section for the full flow and configuration.  
Official site: https://stripe.com

### Reverse Proxy — Caddy
Serves the Angular static files, proxies `/api/*` requests to the Spring Boot backend, routes every **DB-backed page** (texts and listings, blog, Hall of Fame, founder — the `@ssrPages` matcher) to the live SSR container (`frontend-ssr`, with a fallback to the SPA shell if it is down), proxies the three dynamic sitemaps, and manages HTTPS certificates automatically via Let's Encrypt.  
Official site: https://caddyserver.com

### Chinese Tokenizer — Jieba
Java library integrated in the backend to segment Chinese text into individual words. Used for text breakdown and dictionary validation.  
Official site: https://github.com/huaban/jieba-analysis

---

## Tools

### Visual Studio Code
IDE for Java/Spring Boot backend development, Angular frontend development and Python microservices.  
Official site: https://code.visualstudio.com

### Docker + Docker Compose
Used to containerize all services (Caddy proxy, SSR frontend, backend, database, AI microservice, OCR microservice, TTS microservice) and orchestrate them in a single `docker-compose.yml`.  
Official site: https://www.docker.com

### GitHub
Hosts the Git repository. Every change is developed on its own branch and merged through a pull request, and GitHub Actions runs the automated tests (see [Development Process](#development-process)).  
Official site: https://github.com

### Maven, npm and Angular CLI
Maven manages the backend dependencies, compiles it, runs its tests and builds the executable file; the repository includes the Maven wrapper (`mvnw`), so it does not need to be installed. npm installs the frontend dependencies and Angular CLI builds the application, serves it during development and runs its tests.  
Official sites: https://maven.apache.org · https://www.npmjs.com · https://angular.dev/tools/cli

### Postman
Tool to send requests to the REST API manually. The repository includes a collection with one request for every operation of the API: [`docs/api/ChineseReads.postman_collection.json`](api/ChineseReads.postman_collection.json). Import it in Postman, set the `baseUrl` variable to the server address (`http://localhost:8080` by default) and run `POST /api/auth/login` first: the session is kept in cookies, which Postman stores and sends automatically.  
Official site: https://www.postman.com

### draw.io
Diagram editor used for the architecture and domain-model diagrams.  
Official site: https://www.drawio.com

### UptimeRobot
Monitoring service that periodically requests the health endpoints of the application (`/api/health`) and sends an alert when one of them stops answering correctly. There is one monitor per service, so the alert says which one has failed.  
Official site: https://uptimerobot.com

---

## Architecture

To see full details about the architecture, refer to the [Analysis](analysis.md) doc.

### Deployment Architecture

All services communicate within the same Docker network (`app-network`). Only ports 80 and 443 are exposed to the internet via Caddy.

### API Documentation

The REST API (109 operations, 20 controllers) is documented with OpenAPI:

- [API documentation (HTML)](https://raw.githack.com/codeurjc-students/2025-ChineseTexts/main/docs/api/api-docs.html)
- OpenAPI specification: [`docs/api/api-docs.yaml`](api/api-docs.yaml)

Both files are generated from the controllers and must be regenerated when the API changes:

```bash
cd backend
./mvnw -Popenapi -Dtest=OpenApiDocsGenerator test
```

The OpenAPI library is only included in the `openapi` Maven profile, so it is not part of the packaged application. To browse the documentation of a local server, start it with `./mvnw -Popenapi spring-boot:run` and open `http://localhost:8080/swagger-ui.html`.

The API is also summarized resource-by-resource in [Analysis → API Design](analysis.md#api-design).

---

## SEO

> ⚠️ **SEO is a permanent, first-class requirement.** Any new public page or content change must keep the app fully optimized for search engines. When adding a route, add its metadata to the SEO route table.

The frontend is optimized so public pages rank for queries like *"learn chinese by reading"*, *"chinese reads"*, *"chinese texts"*, *"read chinese texts"*, *"learn chinese with graded texts"* and *"chinese graded readers"*.

### How it works

| Piece | File | Purpose |
|---|---|---|
| **Server-Side Rendering** | Angular SSR (`server.ts`, `main.server.ts`) | Public pages render to full HTML so crawlers index real content. |
| **Per-route metadata** | `src/app/services/seo.service.ts` | Reusable, SSR-safe service that sets title, description, canonical, Open Graph and Twitter tags on every navigation. |
| **Route → metadata table** | `src/app/services/seo.config.ts` | One place mapping each route (incl. `/texts/:level`) to its SEO metadata. **Add new public routes here.** |
| **Dynamic text pages** | `src/app/components/text/text.component.ts` | Each `/text/:id` page sets a unique title/description from the text itself. |
| **Prerendered routes** | `prerender-routes.txt` (referenced from `angular.json` → `prerender.routesFile`) + `discoverRoutes` | Fixed-content routes are prerendered to static HTML at build time. **DB-backed routes are live-SSR'd instead**: `scripts/remove-ssr-prerender.mjs` (run by `npm run build`) deletes their prerendered snapshots so they never shadow the live render (bug fixed in PR #140). |
| **Live SSR container** | `frontend-ssr` (Node, `server.ts`) + Caddy `@ssrPages` | Renders texts and listings, blog, Hall of Fame (+ member profiles) and founder with real DB data on every request, so crawlers always see current content. |
| **Default tags + structured data** | `src/index.html` | Site-wide defaults, plus JSON-LD (`WebSite`, `EducationalOrganization`, `WebApplication`) for rich results. |
| **Crawl directives** | `src/robots.txt` | Allows public routes, disallows private/authenticated ones, points to the sitemap. |
| **Sitemaps** | `src/sitemap.xml` + `SitemapController` (backend) | The static sitemap lists the fixed public URLs; three **dynamic sitemaps** (`/sitemap-texts.xml`, `/sitemap-blog.xml`, `/sitemap-hall-of-fame.xml`) keep DB-backed pages indexable without a redeploy. All four are referenced from `robots.txt` and proxied at the site root by Caddy. |
| **PWA manifest** | `src/manifest.webmanifest` | App name, theme color and icon. |

All four static files (`robots.txt`, `sitemap.xml`, `manifest.webmanifest`, `favicon.ico`) are declared in `angular.json` → `assets`, so they are copied to the build output and served at the site root.

### Adding a new public page (checklist)

1. Add the route in `app.routes.ts` (a single `appRoutes` array is served both at the root and under the `/es` prefix, so one entry covers both languages — see [Internationalization](#internationalization-i18n)).
2. Add its metadata (title, description, `path`) to `STATIC_SEO` in `seo.config.ts` **in both `en` and `es`**. Keep titles keyword-rich and under ~60 characters where possible.
3. If it should be indexed, add its `<loc>` to `sitemap.xml` **for both the English and the `/es` URL, with `hreflang` alternates**, and add the route (and its `/es` twin) to `prerender-routes.txt`; if it is private/authenticated, set `noindex: true` and add a `Disallow` line to `robots.txt` (root and `/es`).
4. **If the page shows database data, it must live-render (SSR), never serve a prerendered snapshot** — a snapshot baked at build time (with no backend reachable) would shadow live SSR forever with a frozen empty state (the bug fixed in PR #140). For every such page: add its path (and the `/es` twin) to `@ssrPages` in `docker/Caddyfile` **and**, if the path is static (no `:param` — parameterised routes are never prerendered and are safe), to `SSR_ROUTES` in `frontend/scripts/remove-ssr-prerender.mjs`. Never ignore that script's "missing file" warning at build time, and verify the deployed page **with real data in the raw HTML** (`curl | grep`), not just with a correct title — "right title + empty list" is exactly what the frozen snapshot looks like.

---

## Internationalization (i18n)

The UI is available in **English and Spanish** (a flag switcher in the header). Only the interface chrome is translated — the DB text content already carries its own English/Spanish fields. i18n is implemented with **[Transloco](https://jsverse.github.io/transloco/)** (runtime, single build) and is designed so it never compromises SEO.

| Piece | File | Purpose |
|---|---|---|
| **Translation dictionaries** | `src/assets/i18n/en.json`, `es.json` | All UI strings, namespaced per component. Keep both files in key parity. |
| **Synchronous loader** | `src/app/transloco-loader.ts` | Statically imports both dictionaries so `setActiveLang` applies within the same tick — essential so the **prerender bakes each page in the right language**. |
| **URL scheme** | `src/app/app.routes.ts` | English at the root (`/texts`), Spanish under `/es` (`/es/texts`). A single `appRoutes` array is mounted at both, so components are never duplicated. |
| **Active language** | `src/app/app.component.ts` + `src/app/i18n/locale.util.ts` | The active language is derived **solely from the URL prefix** (never from `navigator`/`localStorage`), so server (prerender) and client always agree — no hydration mismatch. |
| **Locale-aware links** | `src/app/i18n/localize-link.pipe.ts` (`\| localizeLink`), `locale-nav.service.ts` (`LocaleNavService`) | Keep navigation within the current language for `routerLink`s and imperative `router.navigate` calls. |
| **Per-locale SEO** | `src/app/services/seo.service.ts`, `seo.config.ts` | `SeoService.update(config, lang)` emits `hreflang` alternates (`en`/`es`/`x-default`), `og:locale`, `<html lang>` and a self-referencing canonical; `seo.config.ts` is bilingual. `sitemap.xml` carries `hreflang` alternates and `/es` URLs; `prerender-routes.txt` prerenders the `/es` pages to static HTML. |

**Design choices (why):** fixed-content pages are served as **prerendered static HTML** (Caddy serves `dist/frontend/browser`), so each language must be baked into static HTML at build time — hence the synchronous loader; DB-backed pages go through the live SSR container instead (see [SEO](#seo)), which uses the same URL-derived language resolution. Transloco (runtime, one build, one Caddy mount) was chosen over Angular's compile-time `@angular/localize` (which would need one build per locale and Caddy changes). English stays at the root so existing indexed URLs never move (zero SEO regression); Spanish `/es` URLs are purely additive.

**Adding or changing a UI string:** add the key to **both** `en.json` and `es.json` (keep parity) and reference it with `{{ 'namespace.key' | transloco }}` in templates or `transloco.translate('namespace.key')` in TypeScript. In tests, add `translocoTesting()` (from `src/app/i18n/transloco-testing.ts`) to the component's `TestBed` `imports`.

---

## Payments & Premium (Stripe)

ChineseReads follows a **freemium** model: every reading/learning tool stays usable for free (within limits), and a paid **PREMIUM** plan lifts the limits on the parts that cost money — AI text generation, audio (TTS), and the AI "ask about words/context" tutor chat. Premium is sold as a **recurring subscription** (monthly / yearly) through Stripe.

### Premium status — single source of truth

A user is premium while `User.premiumUntil` (a nullable `LocalDateTime`) is in the future (`User.isPremiumActive()`). This one timestamp is the **only** source of truth — deliberately not a static role, which would not expire on its own and would drift with the stateless JWT. `premiumUntil` is set from **two** paths that share the same field:

- **Admin grant** — an admin can grant/extend/revoke premium *until a chosen date & time* from the users panel (`PATCH /api/users/{id}/premium`). Useful for demos, support and comps, and needs no Stripe.
- **Stripe** — a self-service subscription payment sets it via the webhook (below).

### Plans & limits

The concrete guard is the **text-generation quota**, tiered by plan. Free users have a small monthly quota; **premium is unlimited monthly and exempt from the global daily fuse** (they paid for "unlimited", so the shared cap must never block them, and their usage must not starve free users of it) — bounded only by a high per-user daily fair-use cap against a single abusive account. All limits live in `application.properties`.

| Limit | Free | Premium | Admin | Property |
|---|---|---|---|---|
| Own-text generations / month | 10 | unlimited | unlimited (exempt) | `usage.user.monthly-limit` |
| Own-text generations / day (fair-use cap) | — | 100 | — | `usage.premium.daily-limit` |
| Global generations / day (cost fuse) | 200 | exempt | 200 | `usage.global.daily-limit` |
| Max chars per generated text | 1500 | 1500 | 1500 | `usage.text.max-chars` |
| Audio (TTS) plays / month — words · sentences+text | registered-only · 100 · 15 | unlimited | unlimited | `usage.audio.word.monthly-limit` / `usage.audio.phrase.monthly-limit` |
| AI word-chat messages / month | registered-only · 10 | unlimited | unlimited | `usage.chat.monthly-limit` |

> Current public prices: **€6.99/month · €59.99/year** (Stripe `price_…` IDs; the UI reads the figures from the i18n dictionaries). In production `docker-compose.yml` raises the global daily fuse to **500** as campaign headroom — the table shows the application defaults.

`UsageService.reserveGeneration` (called by `POST /api/my-texts`) applies one of three lanes: **free** users spend their monthly quota **and** the global daily fuse; **premium** users spend only a per-user daily fair-use counter (no monthly limit, exempt from the global fuse); **admins** are exempt from personal quotas but still bound by the global fuse. `reserveOcr` (the OCR extract step) charges the global fuse only.

Audio (`POST /api/tts`) is **registered-only** (anonymous → 401): `AudioUsageService.reserveAudio` meters two per-user monthly buckets — single words (cheap, high quota) and sentences/full text (expensive, small quota) — with premium and admins exempt. On top of that the endpoint keeps the hard length cap, the per-IP rate limit and the text-keyed cache (`tts.*`).

The AI contextual word chat (`POST /api/chat/word`) is likewise **registered-only**: `ChatUsageService.reserveChat` meters a per-user monthly message quota (`usage.chat.monthly-limit`, free 10 / premium·admin unlimited). The controller forwards the word, its context (sentence, full text, translation, HSK level), the user's language and the running message history to the AI service's `/chatWord` route, which holds a guardrail system prompt. The reply must be in the reader's UI language (EN/ES): the route appends a language reminder to the last user turn and, if the model still answers in Chinese (more Chinese characters than Latin letters), asks for a rewrite and finally translates the reply, so a learner never receives an explanation they cannot read. The chat is stateless server-side (the history is re-sent each turn).

### How the Stripe integration works

| Piece | File | Purpose |
|---|---|---|
| **Service** | `backend/.../Service/StripeService.java` | Creates the subscription Checkout session and the Billing Portal session; verifies and applies webhook events. Credential-gated by `isConfigured()`. |
| **Controller** | `backend/.../Controller/PremiumController.java` | `POST /api/premium/checkout` and `/portal` (authenticated) return a Stripe-hosted URL to redirect to; `POST /api/premium/webhook` (public, signature-verified) receives events. |
| **Security** | `backend/.../Security/SecurityConfig.java` | The webhook is `permitAll` (Stripe is unauthenticated; verified by signature); the rest of `/api/premium/**` requires `USER`/`ADMIN`. |
| **User fields** | `backend/.../Model/User.java` | `premiumUntil`, plus `stripeCustomerId` / `stripeSubscriptionId` to reconcile webhook events. Added automatically on deploy (`ddl-auto=update`, nullable). |
| **Frontend service** | `frontend/.../services/premium.service.ts` | `checkout(plan)` / `portal()` → the app just redirects to the returned URL. |
| **Pricing page** | `frontend/.../components/premium/` | Public, bilingual, prerendered `/premium` marketing page with monthly/yearly plans (and a per-month equivalent for the annual plan). |
| **Success page** | `frontend/.../components/premium-success/` | Post-checkout `/premium/success`; refreshes the cached user so the new `premiumUntil` shows immediately. |
| **Plan awareness** | `frontend/.../services/login.service.ts` (`isPremiumActive()`), header & profile | An "upgrade / manage" link and the plan shown on the profile. |

### Payment flow

1. The user clicks **Get Premium** → `POST /api/premium/checkout {plan}` → the backend ensures a Stripe **Customer** (stored on the user), builds a **Checkout Session** (`mode=subscription`, `client_reference_id = userId`, success/cancel URLs from `app.public-url`, the plan's `price_…`) and returns its URL.
2. The frontend redirects to Stripe's hosted page; the user pays.
3. Stripe redirects to `/premium/success` **and** — the authoritative path — calls the **webhook** (`checkout.session.completed`, `customer.subscription.created/updated`). `StripeService.handleWebhook` verifies the signature, then sets `premiumUntil` from the subscription's `current_period_end` on the matching user (found by `client_reference_id`, else subscription/customer id). Renewals push `premiumUntil` forward; `customer.subscription.deleted` lets it lapse.

> **Webhook robustness:** the account's Stripe API version can be newer than the pinned SDK, so the handler parses the event from the **raw JSON** (`id`, `customer`, `subscription`, `status`, `current_period_end` are stable field names) rather than the SDK's typed deserializer. This is why `jackson-databind` is a direct backend dependency.

### Influencer promotion codes

Admins create percentage **promotion codes** from the influencer panel (backed by `/api/influencers`): the backend creates the Stripe Coupon + Promotion Code (default: first purchase only, single use per customer). Buyers type the code **on Stripe's hosted checkout** (`allow_promotion_codes` — there is no code input in the app; `/premium` tells the user so). The webhook reads `discounts[0].promotion_code` and stores it on the user for attribution, alongside the `?ref=CODE` signup attribution (kept 60 days in `localStorage`). The panel shows signups, redemptions, conversions and **commission settlements** — one ledger row (`InfluencerPayment`) per collected charge, at `influencer.payout.monthly-cents` (€2) / `yearly-cents` (€18), both configurable. Deleting an account (self-service or admin) or revoking premium also **cancels the Stripe subscription** so no further charges occur.

### Configuration

Five environment variables, injected via `docker-compose.yml` and mapped in `application.properties` (`stripe.*`, `app.public-url`) — all empty by default so the app runs with billing disabled. They live only in `docker/.env` on the server (never committed): `STRIPE_SECRET_KEY`, `STRIPE_WEBHOOK_SECRET`, `STRIPE_PRICE_MONTHLY`, `STRIPE_PRICE_YEARLY`, `APP_PUBLIC_URL`. See [Deployment → Required secret files](#deployment).

**Test vs live:** Stripe fully separates *test* (test cards, no real money) and *live*. To go live, recreate the products/prices, secret key, webhook and Customer Portal config in **live mode** and swap those four Stripe values in `docker/.env` — **the code never changes**.

---

## Development Process

ChineseReads follows an **iterative and incremental** development process: the application grew through small changes, each one merged and deployed on its own. It is guided by two ideas of the Agile Manifesto — delivering working software frequently and responding to change — and the closest methodology is XP (Extreme Programming), from which it takes small releases and automated testing. See [Methodology](methodology.md) for the phases of the project.

### Task Management
The unit of work is the **pull request**: every task is developed on its own branch and merged through a pull request whose title summarizes the change and, in most cases, includes a description. The pull requests of the repository are therefore the record of the work done.

### Git Strategy
The branching strategy follows [GitHub Flow](https://docs.github.com/get-started/using-github/github-flow):

- `main` — the only permanent branch; production is deployed from it. It only receives changes through pull requests.
- `<type>/<name>` — short-lived branch for each change, where the type is usually `feature`, `fix`, `docs` or `chore`. It is deleted after merging.
- Commit messages follow [Conventional Commits](https://www.conventionalcommits.org) (`feat:`, `fix:`, `docs:`…).

Example workflow:
```bash
git checkout -b feature/my-feature
git add .
git commit -m "feat: add my feature"
git push -u origin feature/my-feature
# Open a pull request on GitHub, wait for the CI checks, merge
git checkout main
git pull
```

### Continuous Integration
A GitHub Actions workflow ([`.github/workflows/ci.yml`](../.github/workflows/ci.yml)) runs the automated tests on every pull request to `main` and on every push to `main`. It has one job per test suite: backend (Java 21, with a temporary MySQL service), frontend (Node.js 22, headless Chrome) and AI service (Python 3.11). Deployment is manual; continuous delivery is planned as future work.

---

## Running the Application

### Prerequisites
- Java 21
- Node.js 20+
- Docker + Docker Compose
- Python 3.11 (for local microservice development)

### Clone the repository
```bash
git clone https://github.com/codeurjc-students/2025-ChineseTexts.git
cd 2025-ChineseTexts
```

### Database (local)
```bash
docker run --name chinesereads-mysql \
  -e MYSQL_ROOT_PASSWORD=password \
  -e MYSQL_DATABASE=chinesereads \
  -p 3306:3306 -d mysql:8
```

### Backend
```bash
cd backend
./mvnw spring-boot:run
```
The API will be available at `http://localhost:8080`.

### Frontend
```bash
cd frontend
npm install
ng serve
```
The app will be available at `http://localhost:4200`.

### AI Microservice
```bash
cd ai-service
python3 -m venv venv
source venv/bin/activate
pip install -r requirements.txt
# Create .env with: DEEPSEEK_API_KEY=your_key_here
python3 deepseekService.py
```
The service will be available at `http://localhost:5001`.

### OCR Microservice
```bash
cd ocr-service
python3 -m venv venv
source venv/bin/activate
pip install -r requirements.txt
# Place credentials.json from Google Cloud in this folder
export GOOGLE_APPLICATION_CREDENTIALS="./credentials.json"
python3 googleOCRService.py
```
The service will be available at `http://localhost:5000`.

### TTS Microservice
```bash
cd tts-service
python3 -m venv venv
source venv/bin/activate
pip install -r requirements.txt
# Place credentials.json in this folder (the same Google Cloud key used by the
# OCR service; the "Cloud Text-to-Speech API" must be enabled in the GCP project)
export GOOGLE_APPLICATION_CREDENTIALS="./credentials.json"
python3 ttsService.py
```
The service will be available at `http://localhost:5002`.

### Tutorial audio assets (`/learn`)

The free `/learn` tutorial (pinyin, tones, characters) does **not** call the TTS service: its audio is a set of static mp3 files committed to git under `frontend/src/assets/audio/learn/` and served by Caddy at zero per-visit cost. Each lesson's data file (`frontend/src/app/data/learn-*.ts`) references those files by name (`ma1.mp3` = pinyin without diacritics + tone digit per syllable, neutral tone = `5`).

When a lesson gains or loses an example word:

1. Add/remove the entry in `MANIFEST` in `frontend/scripts/generate-learn-audio.mjs` (the text is always hanzi so Google resolves the pronunciation itself).
2. Generate the missing files **locally** (needs the same Google Cloud key as the TTS service; the script is idempotent and skips files that already exist):
   ```bash
   cd frontend
   GOOGLE_TTS_CREDENTIALS=../tts-service/credentials.json node scripts/generate-learn-audio.mjs
   ```
3. Verify that lesson references, manifest and files on disk match exactly (no missing file, no orphan) and commit the mp3s together with the code:
   ```bash
   npm run check:learn-audio
   ```
   The check exits with code 1 and lists every mismatch. Merge only when it prints `OK`.

---

## Running Tests

### Backend tests
```bash
cd backend
./mvnw test
```
Runs unit tests (Mockito), integration tests (H2 in-memory database), E2E API tests (RestAssured against the app on a random port) and the MockMvc web-layer tests. The context-load test starts the application with its default configuration, so the local MySQL database (see [Running the Application](#database-local)) must be running.

### Frontend tests
```bash
cd frontend
npm test -- --watch=false --browsers=ChromeHeadless
```
Runs all Jasmine/Karma tests once in a headless Chrome browser. Plain `npm test` opens a Chrome window and keeps watching for changes.

### AI microservice tests
```bash
cd ai-service
source venv/bin/activate
python -m unittest
```
Runs the `unittest` suite of the AI microservice with the call to the language model mocked, so no API key is needed. The virtual environment is the one created in [Running the Application](#ai-microservice).

These are the same three suites that the continuous integration workflow runs. See [Quality Control](quality-control.md) for the figures.

---

## Deployment

### Required secret files (not committed to Git)

**`docker/.env`:**
```
DEEPSEEK_API_KEY=sk-your-deepseek-key-here

# Stripe (PREMIUM subscription). Leave unset to run without billing.
# From the Stripe dashboard (use the test keys until going live):
STRIPE_SECRET_KEY=sk_test_...
STRIPE_WEBHOOK_SECRET=whsec_...        # from the webhook endpoint you register at /api/premium/webhook
STRIPE_PRICE_MONTHLY=price_...         # recurring monthly Price ID
STRIPE_PRICE_YEARLY=price_...          # recurring yearly Price ID
APP_PUBLIC_URL=https://chinesereads.com  # origin used for Checkout return URLs
```

**`ocr-service/credentials.json`:**
```json
{
  "type": "service_account",
  "project_id": "chinesereads",
  "private_key_id": "...",
  "private_key": "-----BEGIN PRIVATE KEY-----\n...\n-----END PRIVATE KEY-----\n",
  "client_email": "chinesereads@chinesereads.iam.gserviceaccount.com",
  "client_id": "...",
  "auth_uri": "https://accounts.google.com/o/oauth2/auth",
  "token_uri": "https://oauth2.googleapis.com/token",
  "auth_provider_x509_cert_url": "https://www.googleapis.com/oauth2/v1/certs",
  "client_x509_cert_url": "...",
  "universe_domain": "googleapis.com"
}
```

**`tts-service/credentials.json`:** the same Google service-account key as the OCR service. The **Cloud Text-to-Speech API** must be enabled in the Google Cloud project (Console → APIs & Services → Enable APIs → "Cloud Text-to-Speech API").

### Deploy to the cloud VM (Hetzner Cloud)

1. Create an Ubuntu LTS server in Hetzner Cloud (production runs on an 8 GB instance in the Helsinki region).
2. Make sure ports 80 (HTTP) and 443 (HTTPS) of the server are reachable from the Internet, and port 22 (SSH) for administration.
3. Connect via SSH:
```bash
ssh root@<VM_IP>
```

4. Prepare the VM:
```bash
# Install Docker
curl -fsSL https://get.docker.com | sh

# Install Node.js 20
curl -fsSL https://deb.nodesource.com/setup_20.x | sudo -E bash -
sudo apt-get install -y nodejs

# Add user to docker group
sudo groupadd docker
sudo usermod -aG docker $USER
exit
# Reconnect via SSH

# Clone the repository
git clone https://github.com/codeurjc-students/2025-ChineseTexts.git
cd 2025-ChineseTexts/docker
chmod +x ./deploy.sh
```

5. Create the required secret files:
   - `docker/.env` with the secrets and environment overrides. The main groups (all optional — empty defaults keep the app booting with the feature disabled; see `docker-compose.yml` for the full list):
     - `DEEPSEEK_API_KEY` — AI microservice
     - `STRIPE_SECRET_KEY`, `STRIPE_WEBHOOK_SECRET`, `STRIPE_PRICE_MONTHLY`, `STRIPE_PRICE_YEARLY` — payments
     - `BREVO_API_KEY`, `MAIL_FROM`, `MAIL_FROM_NAME` — transactional email
     - `JWT_SECRET` (generate with `openssl rand -base64 48`) — stable sessions across redeploys
     - `REMINDER_*` (enabled/cron/zone), `PASSWORD_RESET_*` (token minutes, per-IP hourly limit), `LOGIN_RATE_LIMIT_*` (failed login attempts per IP / per email, window minutes)
     - `USAGE_*`, `TTS_*`, `INFLUENCER_PAYOUT_*` — quotas, cost guards and commission amounts
   - `ocr-service/credentials.json` with Google Cloud credentials
   - `tts-service/credentials.json` with the same Google Cloud credentials (Cloud Text-to-Speech API enabled)

6. Deploy:
```bash
./deploy.sh
```
The script does more than `docker compose up`: it takes a **database backup first and aborts the deploy if the backup fails**, installs an idempotent **daily backup cron (04:15, 14-day rotation)**, builds the frontend with `npm run build` (which runs `remove-ssr-prerender.mjs`), and **force-recreates the `caddy` and `frontend-ssr` containers** (their bind-mounted files change inode on rebuild — without the force-recreate they would keep serving stale content).

### Verify HTTPS certificates
```bash
# Enter the Caddy container
docker exec -it docker-caddy-1 sh
ls -R /data/caddy/certificates/acme-v02.api.letsencrypt.org-directory/
# Caddy should have generated 2 certificates: chinesereads.com and www.chinesereads.com
exit

# If certificates failed, restart Caddy
docker restart docker-caddy-1
```

### Verify SSR is working
```bash
curl https://chinesereads.com | grep "<title>"
```
If the HTML title ``<title>ChineseReads — Learn Chinese by Reading Graded HSK Texts</title>`` appears in the response, prerendering is working. **For the live-SSR pages a correct title is NOT enough** — "right title + empty list" is exactly what a frozen prerender snapshot looks like (PR #140). Verify that **real data** is in the raw HTML:
```bash
curl -s https://chinesereads.com/texts | grep -o 'href="/text/[0-9]*"' | head -3   # real links to texts
curl -s https://chinesereads.com/blog  | grep -o 'href="/blog/[a-z0-9-]*"' | head -3
```

### Verify SEO files are served
```bash
curl https://chinesereads.com/robots.txt                 # should list the 4 sitemaps and Disallow rules
curl https://chinesereads.com/sitemap.xml                # static: fixed public URLs
curl https://chinesereads.com/sitemap-texts.xml          # dynamic (backend)
curl https://chinesereads.com/sitemap-blog.xml           # dynamic (backend)
curl https://chinesereads.com/sitemap-hall-of-fame.xml   # dynamic (backend)
curl -s https://chinesereads.com/texts | grep -o '<meta name="description"[^>]*>'  # route-specific description
```

### Update the deployment after code changes
```bash
cd ~/2025-ChineseTexts
git pull
cd docker
./deploy.sh

# Clean up unused Docker images
docker image prune -f

# Check Docker disk usage
docker system df
```

---

## Creating a Release

1. Make sure all tests pass (locally and in the CI workflow).
2. Merge your branch into `main` via pull request and deploy it.
3. Create a new GitHub Release with a version tag (e.g., `v1.0.0`) on the commit that is deployed in production.
4. Add a description of the changes included in this release.

The first numbered version is [v1.0.0](https://github.com/codeurjc-students/2025-ChineseTexts/releases/tag/v1.0.0), which corresponds to the code deployed on 24 October 2026.

---

## Thesis

The bachelor's thesis (TFG) that documents this project is in [`docs/thesis`](thesis/README.md): the compiled PDF ([`memoria.pdf`](thesis/memoria.pdf), in Spanish) and its LaTeX source, with instructions to compile it.
