# DevCollab E2E Tests

End-to-end tests for DevCollab, written in Java with [Playwright for Java](https://playwright.dev/java/) and JUnit 5. They drive the real app in a browser, call its REST API, and check the PostgreSQL database directly.

## Requirements

- Java 17+ and Maven
- Docker with Compose v2.24 or newer

## Setup

Download the dependencies and the Chromium browser:

```bash
cd e2e
mvn test-compile exec:java -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.classpathScope=test -Dexec.args="install chromium"
```

## Start the app

The tests run against the Docker stack. `docker-compose.e2e.yml` is layered on top of the app's own `docker-compose.yml` without changing it:

- PostgreSQL is published on **55432**, so it doesn't clash with a local PostgreSQL on 5432.
- The backend is given the database credentials directly: `E2E_DB_USER` / `E2E_DB_PASSWORD` if set, otherwise the compose defaults. Set them in the shell before both `docker compose` and `mvn test` if your local `docker-compose.yml` uses a different login.

```bash
# from the repository root
docker compose -f docker-compose.yml -f e2e/docker-compose.e2e.yml up --build -d   # start on http://localhost:3000
docker compose -f docker-compose.yml -f e2e/docker-compose.e2e.yml down -v         # stop and wipe the database
```

## Run the tests

```bash
mvn test                                  # all tests
mvn test -Dtest=AuthTest                  # one test class
mvn test -Dtest='AuthTest#loginWithValidCredentials'
mvn test -DE2E_HEADLESS=false             # watch the browser
```

Results are written to `target/surefire-reports/`. Failing tests save a full-page screenshot to `target/screenshots/`.

## Other browsers and phones

The same tests run on every target. Install the extra engines once:

```bash
mvn test-compile exec:java -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.classpathScope=test -Dexec.args="install firefox webkit"
```

```bash
mvn test -DE2E_BROWSER=firefox            # Gecko (Firefox)
mvn test -DE2E_BROWSER=webkit             # WebKit (Safari)
mvn test -DE2E_DEVICE=pixel5              # Pixel 5 screen, touch and user agent, on Chromium
mvn test -DE2E_DEVICE=iphone12            # iPhone 12 screen, touch and user agent, on WebKit
```

A device sets its own engine, so `E2E_BROWSER` is ignored when `E2E_DEVICE` is set. `MobileLayoutTest` only runs with a device and is skipped on desktop runs.

## Configuration

Set as `-D` options or environment variables.

| Variable | Default |
|---|---|
| `E2E_BASE_URL` | `http://localhost:3000` |
| `E2E_BROWSER` | `chromium` (also `firefox`, `webkit`) |
| `E2E_DEVICE` | none (desktop); `pixel5` or `iphone12` |
| `E2E_HEADLESS` | `true` |
| `E2E_DB_HOST` / `E2E_DB_PORT` | `localhost` / `55432` |
| `E2E_DB_USER` / `E2E_DB_PASSWORD` / `E2E_DB_NAME` | `devcollab` / `devcollab123` / `devcollab` |

## Layout

```
src/test/java/com/devcollab/e2e/
  support/    BaseTest (browser, API and DB per test class), Api, Db, Config, Device, TestData, TestUser
  pages/      page objects for the app's screens
  tests/      one test class per testing type, or a package when a type needs several classes
```

Each test registers its own users through the API, so tests don't depend on seed data or on each other.
