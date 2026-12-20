# Quality Control

## Overview

ChineseReads applies automated testing to the backend (Java/Spring Boot), the frontend (Angular) and the AI microservice (Python). The goal is to verify that the core business logic, API endpoints, and UI components behave correctly. New features ship with their own tests, and the three suites — **629 tests** in total — are run by the continuous integration workflow on every pull request.

| Part | Type of test | Test classes / files | Tests |
|---|---|---:|---:|
| Backend | Unit (Mockito) | 26 | 193 |
| | Integration (H2) | 2 | 11 |
| | E2E API (RestAssured) | 15 | 77 |
| | Web layer (MockMvc) | 2 | 10 |
| | Context load | 1 | 1 |
| Frontend | Components | 37 | 236 |
| | Services, utilities and data | 12 | 70 |
| AI microservice | Unit (`unittest`) | 1 | 31 |
| **Total** | | **96** | **629** |

---

## Backend Tests

### Unit Tests (Mockito)

Located in `backend/src/test/java/com/chinesereads/backend/unit/` (26 test classes, one per service or security component).

Tests that verify the business logic of individual service classes in isolation, using Mockito to mock dependencies. Representative examples:

| Test class | Service under test | Functionalities covered |
|---|---|---|
| `UserServiceTest` | `UserService` | User creation, duplicate email validation, password encoding, role assignment |
| `TextServiceTest` | `TextService` | Text pagination, level filtering, text upload, duplicate title detection |
| `FlashcardServiceTest` | `FlashcardService` | SM-2 spaced-repetition scheduling (intervals, ease factor, due dates) |
| `StripeServiceTest` | `StripeService` | Webhook event dispatch, subscription apply/revoke, plan labelling |
| `PasswordResetServiceTest` | `PasswordResetService` | Token hashing (SHA-256 at rest), expiry, single-use semantics, anti-enumeration |
| `BlogServiceTest` | `BlogService` | Slug derivation, partial updates, jsoup sanitization safelist |
| `HallOfFameServiceTest` | `HallOfFameService` | Slug uniqueness/suffixing, badge whitelist, partial updates |
| `EmailServiceTest` | `EmailService` | Configuration gate, bilingual templates for the three email types |
| `ReviewReminderServiceTest` | `ReviewReminderService` | The four sending conditions, max-1/day idempotency, retry on failure |

Other covered services include usage quotas (text/audio/chat), rate limiters, influencer stats and settlements, activity/streaks, JWT (token provider and the request filter that drops a blocked account's session) and health checks.

### Integration Tests (H2)

Tests that verify the interaction between the service layer and the database using an in-memory H2 database. Spring Boot test profile (`application-test.properties`) configures H2 with `NON_KEYWORDS=COLLECTION,USER` to avoid SQL conflicts.

| Test class | Functionalities covered |
|---|---|
| `UserServiceIntegrationTest` | End-to-end user registration and retrieval through the real JPA layer |
| `TextServiceIntegrationTest` | Text creation, retrieval, and deletion with real database operations |

### E2E API Tests (RestAssured)

Located in `backend/src/test/java/com/chinesereads/backend/e2e/` (15 test classes). They start the full application on a random port and exercise the real HTTP request/response cycle: `TextApiTest`, `SignupApiTest`, `ProfileApiTest`, `AccountBlockApiTest` (blocking a user ends their live session), `LoginRateLimitApiTest` (login brute-force guard), `PasswordResetApiTest` (+ its rate-limit twin), `UnsubscribeApiTest`, `BlogApiTest`, `HallOfFameApiTest`, `FounderApiTest`, `InfluencerApiTest`, and one per sitemap (`SitemapApiTest`, `SitemapBlogApiTest`, `SitemapHallOfFameApiTest`).

These tests also verify authorization: that unauthenticated requests return 401, that regular users cannot access admin endpoints (403), and that authenticated admin users can perform all operations.

### Web-layer Tests (MockMvc)

Located in `backend/src/test/java/com/chinesereads/backend/web/` (2 test classes). They exercise the tutor and audio controllers with the corresponding microservice mocked, so they make no calls to the external services.

### Statistics

| Category | Count |
|---|---|
| Test classes | 46 (26 unit, 2 integration, 15 E2E, 2 web-layer, 1 context load) |
| **Total backend tests** | **292** |
| Failures | 0 |

---

## Frontend Tests

### Component Tests (Jasmine/Karma)

Located in `frontend/src/app/**/*.spec.ts` (49 spec files covering components, services, pipes and data catalogs).

Each test file verifies the logic of an Angular component in isolation. HTTP calls are replaced with Jasmine spies or `HttpTestingController`, so no backend is needed. Translations use the real dictionaries via a `translocoTesting()` helper. Representative examples:

| Spec file | Functionalities tested |
|---|---|
| `text.component.spec.ts` | Word splitting, sentence grouping, popovers, translations, save-word panel |
| `collections.component.spec.ts` | Collection loading, study/exam mode start, delete/rename modals |
| `signup.component.spec.ts` | Form validation, registration success/error flows, backend error-code translation |
| `blog-post.component.spec.ts` | Load by slug, language fallback, dynamic SEO + JSON-LD ordering, soft-404 |
| `hall-of-fame-member.component.spec.ts` | Profile rendering, `ProfilePage`/`Person` JSON-LD, soft-404 |
| `forgot-password` / `reset-password` specs | Local validation, neutral success state, invalid/expired-token state |
| `seo.config.spec.ts` / `seo.service.spec.ts` | Route → metadata resolution, noindex locks, Open Graph tag lifecycle |

### Statistics

| Metric | Value |
|---|---|
| Total specs | 306 |
| Failures | 0 |
| Spec files | 49 (37 for components, 12 for services, utilities and data) |

---

## AI Microservice Tests

Located in `ai-service/test_deepseekService.py` (Python `unittest`, 31 tests). The call to the language model is replaced with prepared responses, correct and incorrect, so no API key is needed. They verify the behaviour that protects the server from a model that returns free text: validation of the response format, the single retry, the alignment of the translations with the input sentences and the check of the language of the tutor's reply.

---

## Continuous Integration

A GitHub Actions workflow ([`.github/workflows/ci.yml`](../.github/workflows/ci.yml)) runs the three suites on every pull request to `main` and on every push to `main`, with one job per part of the system:

| Job | Environment | What it does |
|---|---|---|
| Backend | Java 21 and a MySQL container | Runs the tests with Maven |
| Frontend | Node.js 22 | Installs the dependencies and runs the tests in a headless browser |
| AI microservice | Python 3.11 | Installs the dependencies and runs the tests |

![CI run](thesis/latex/img/pantalla-ci.png)

The commands to run each suite locally are in the [Development Guide](dev-guide.md#running-tests).

## Coverage

Line coverage is **61.9 %** in the backend, measured with [JaCoCo](https://www.jacoco.org/jacoco), and **61.5 %** in the frontend, measured with the Karma coverage report.

---

## Code Metrics

Source files of the repository and all their lines, including comments and blank lines:

| Technology | Use | App files | App lines | Test files | Test lines |
|---|---|---:|---:|---:|---:|
| Java | Backend | 146 | 12,583 | 46 | 6,723 |
| TypeScript | Frontend | 83 | 10,435 | 49 | 4,509 |
| HTML | Frontend templates | 44 | 5,128 | | |
| SCSS | Frontend styles | 44 | 6,062 | | |
| Python | AI microservices | 3 | 632 | 1 | 360 |
| **Total** | | **320** | **34,840** | **96** | **11,592** |
