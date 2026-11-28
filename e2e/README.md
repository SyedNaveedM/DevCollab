# DevCollab E2E Tests

End-to-end tests for DevCollab, written with [Playwright](https://playwright.dev). They drive the real app in a browser, call its REST API, and check the PostgreSQL database directly.

## Requirements

- Docker with Compose v2.24 or newer
- Node.js 20+

## Setup

```bash
cd e2e
npm install
npx playwright install chromium
```

## Start the app

The tests run against the Docker stack. `docker-compose.e2e.yml` is layered on top of the app's own `docker-compose.yml` without changing it:

- PostgreSQL is published on **55432**, so it doesn't clash with a local PostgreSQL on 5432.
- The backend is given the compose database credentials directly.

```bash
npm run stack:up     # build and start on http://localhost:3000
npm run stack:down   # stop and wipe the database
```

## Run the tests

```bash
npm test                          # all tests
npx playwright test tests/auth.spec.ts
npx playwright test --grep @smoke
npm run report                    # open the HTML report
```

Results are also written to `test-results/results.json` and `test-results/junit.xml`.

## Configuration

| Variable | Default |
|---|---|
| `E2E_BASE_URL` | `http://localhost:3000` |
| `E2E_DB_HOST` / `E2E_DB_PORT` | `localhost` / `55432` |
| `E2E_DB_USER` / `E2E_DB_PASSWORD` / `E2E_DB_NAME` | `devcollab` / `devcollab123` / `devcollab` |

## Layout

```
fixtures/   shared fixtures: api client, db helper, fresh user, logged-in page
utils/      test data generators
tests/      one spec file per testing type, or a folder when a type needs several files
```

Each test registers its own users through the API, so tests don't depend on seed data or on each other.
