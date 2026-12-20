# Follow-up

## Development Progress

The phases are the ones described in [Methodology](methodology.md).

| Phase | Dates | Description | Status |
|---|---|---|---|
| Phase 1 | June – August 2025 | Definition of the functionalities with a [prototype](https://github.com/josevictorgarcia/chinesetexts) | ✅ Complete |
| Phase 2 | February 2026 | Set-up of the technologies and the development tools | ✅ Complete |
| Phase 3 | February – April 2026 | Base of the application: user accounts, text library by level, reader, collections and flashcards, AI and OCR microservices, first automated tests. First deployment to production, in April | ✅ Complete |
| Phase 4 | July 2026 | Preparation of the launch: audio, private texts, Spanish interface, Premium plan, AI tutor, spaced repetition, level test, SSR, backups, learn-to-read tutorial, blog and Hall of Fame. Promotion started at the end of the month | ✅ Complete |
| Phase 5 | August – October 2026 | Application with real users: improvements based on its use, login hardening and security refresh of the base images. [Version 1.0.0](https://github.com/codeurjc-students/2025-ChineseTexts/releases/tag/v1.0.0) | ✅ Complete |
| Phase 6 | November – December 2026 | Thesis ([`docs/thesis`](thesis/README.md)) | ✅ Complete |
| Phase 7 | After the thesis | Preparation of the defence | 📋 Planned |

## Recently added (July 2026)

- **PREMIUM subscription plan (Stripe).** Self-service monthly (€6.99) / yearly (€59.99) checkout on Stripe's hosted page (redirect flow, no card data on our servers), signature-verified webhooks that set a time-boxed premium expiry (`premiumUntil`), a Billing Portal to manage/cancel, and a public bilingual, prerendered `/premium` pricing page. Free users have a small monthly generation quota (10) plus a global daily cost fuse; **premium is unlimited monthly and exempt from that fuse** (bounded only by a high daily fair-use cap). See the [Payments & Premium](dev-guide.md#payments--premium-stripe) section.
- **Admin user management + premium grant.** Admins can search users and block/unblock, delete, or edit them, and **grant/revoke premium until a chosen date & time** — all from the users panel. Admins are exempt from the monthly generation quota.
- **Terms of Use + GDPR consent.** A Terms of Use page plus a required consent checkbox at signup, with the acceptance timestamp stored as proof (`termsAcceptedAt`).
- **Bilingual interface (English / Spanish).** The whole UI is now translatable via Transloco, with a working flag switcher in the header. English is served at the root and Spanish under `/es`, keeping SEO intact (per-locale `hreflang`, prerendered `/es` pages, bilingual sitemap). See the [Internationalization](dev-guide.md#internationalization-i18n) section of the Development Guide.
- **Registered-only audio with tiered quotas.** Audio (`/api/tts`, paid Google TTS) now requires a free account — anonymous visitors are prompted to sign up to listen. Free users get a per-user monthly quota split by play type (single words vs sentences/full text, which cost very differently); premium and admins get unlimited audio. On top of that the endpoint keeps the earlier cost protection: a length cap (413), a Caffeine cache keyed by the exact text, and a per-IP rate limit (429) — all configurable.
- **Private-text count in the admin user detail.** The admin user-detail page now shows how many private texts a user has created, alongside the existing collections and flashcards stats.
- **AI contextual word chat.** In both readers, clicking a word opens a guardrailed AI tutor chat about that word in context (its sentence, the full text, the translation, the HSK level and the user's language). Registered-only (paid DeepSeek per message): free users get 10 messages/month shown as a dwindling counter, premium and admins are unlimited. The conversation is ephemeral (re-sent each turn).
- **In-context selling.** Free-vs-Premium pricing cards on the home page, a monthly generation usage meter on the My Tools page, and upgrade nudges at every limit wall.

## Recently added (late July 2026)

- **Streaks + personal statistics.** A reading log feeds daily streaks (current/best) and a personal stats page; flashcards now use real **SM-2 spaced repetition** with due-card scheduling.
- **HSK level test + `/learn` tutorial.** A free 12-question level test and a learn-to-read hub (pinyin, tones, characters) with static mp3 audio — fully prerendered, the project's main pure-SEO asset.
- **Transactional email (Brevo API).** Welcome email at signup, an opt-in daily SRS review reminder (max one/day, one-click unsubscribe + `List-Unsubscribe` header) and the password-reset email. No SMTP server to run.
- **Blog.** Admin-authored bilingual posts with a Quill rich-text editor (lazy-loaded, admin-only), server-side jsoup sanitization, covers/drafts, `BlogPosting` JSON-LD and a dynamic sitemap — posts are indexable without a redeploy.
- **Hall of Fame + influencer campaign tooling.** Public showcase of collaborators (badges, socials, discount codes) with per-member profile pages (`/hall-of-fame/:slug`, `ProfilePage`/`Person` JSON-LD, own dynamic sitemap); Stripe promotion codes created from an admin panel with conversion attribution and commission settlements.
- **Live SSR for every DB-backed page (PR #140/#141).** Texts and listings, blog, Hall of Fame and founder are rendered live by the `frontend-ssr` container; a build script removes their prerendered snapshots, which used to shadow live SSR with frozen empty states.
- **Self-service password reset.** `/forgot-password` + `/reset-password`: emailed single-use token (SHA-256-hashed at rest), 60-minute expiry, anti-enumeration responses, per-IP rate limit.
- **Cookie-free analytics.** Google Analytics and the cookie banner were removed; Umami (anonymous aggregates) is the only analytics.
- **Legal pages refreshed.** The Privacy Policy now covers the full data inventory, legal bases, international transfers and the current email set; Terms describe the real feature set and payment conditions.

## Recently added (September 2026)

- **Account security hardening.** Blocking a user from the admin panel now ends their live session on the next request (the JWT filter checks the flag and expires both cookies). The login has a brute-force guard: only failed attempts count, per client IP and per email, and at the cap it answers 429 until the window expires, even with the right password (limits configurable via `LOGIN_RATE_LIMIT_*`). New passwords must be at least 8 characters, enforced server-side on signup, change and reset; existing accounts are not affected.
- **Show/hide password button.** Every password field (login, signup, profile and reset) gets an accessible eye button that reveals what was typed — the modern replacement for a "repeat your password" field. The welcome email now tells recipients how to remove an account they did not create.

## Recently added (final phase)

- **Continuous integration.** A GitHub Actions workflow runs the backend, frontend and AI-service tests on every pull request to `main` and on every push to `main`.
- **API documentation.** The REST API (109 operations) is documented with OpenAPI, and the repository includes a Postman collection with one request per operation (see the [Development Guide](dev-guide.md#api-documentation)).
- **Thesis.** The bachelor's thesis and its LaTeX source are in [`docs/thesis`](thesis/README.md), and a [demo video](https://youtu.be/cX0qyS_PWp0) shows the application in use.

## Known Limitations

- The SSR prerender during build runs without a backend, so DB-backed pages would be baked as empty snapshots; `npm run build` therefore removes those snapshots (`frontend/scripts/remove-ssr-prerender.mjs`) so they never shadow the live SSR (bug fixed in PR #140). "fetch failed" warnings in the build log are expected and harmless.
- The AI microservice uses the DeepSeek API which may have rate limits or latency depending on usage.
- OCR quality depends on image resolution and clarity.
- The text-to-speech microservice requires the **Cloud Text-to-Speech API** to be enabled in the Google Cloud project; audio uses the WaveNet Mandarin voice.

## Future Work

**Functional improvements**

- Simplify the first steps of a new user even further, up to saving their first word.
- Automate the growth of the text catalogue with the AI text generation the application already includes.
- Add local payment methods, the request users have made most often.
- Offer tools for teachers and academies, such as generating exercises or PDF documents for their students.

**Technical improvements**

- A pre-production environment identical to the real one, created with infrastructure as code, to test each change before deploying it.
- Automatic deployment from the CI workflow, with versioned images published to a registry, which would also allow a quick return to the previous version.
- Updating without interrupting the service, starting the new version before removing the old one.
- Off-site copy of the database backups.
- Better traceability of what happens in the application.
- A written protocol for incidents and for the checks after each deployment.
- Integration tests between the server and the microservices, and end-to-end tests of the full interface in a browser.
- A container orchestrator such as Kubernetes, only if usage grew to the point of needing several machines.

**Other pending items**

- Angular 17 → 20 upgrade (clears most remaining `npm audit` advisories and allows declaring the rendering mode of each route).
- Admin: reset another user's password (largely superseded by the self-service reset).
- Contact page (Terms of Use and Privacy Policy already implemented).
