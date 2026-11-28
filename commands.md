Run these from the repository root, `DevCollab/`.

**1. Rebuild the images and start the stack**
```bash
docker compose -f docker-compose.yml -f e2e/docker-compose.e2e.yml up --build -d
```
This rebuilds only what changed. To rebuild just the backend after a backend edit:
```bash
docker compose -f docker-compose.yml -f e2e/docker-compose.e2e.yml up --build -d backend
```

**2. Start from an empty database (optional)**
This stops the stack and deletes the database volume. Run step 1 again afterwards.
```bash
docker compose -f docker-compose.yml -f e2e/docker-compose.e2e.yml down -v
```

**3. Check that the backend started**
```bash
docker logs devcollab-backend 2>&1 | grep -E "Started DevCollab|APPLICATION FAILED|ERROR" | tail -5
```
You want to see `Started DevCollabApplication`. If the build fails, the compile error appears in the output of step 1.

**4. Run the tests** (from `e2e/`)
```bash
cd e2e
```
```bash
mvn test
```
```bash
mvn test -Dtest=AuthTest
```
```bash
mvn test -Dtest='AuthTest#registerDuplicateEmailDifferentCase'
```

Run a specific test case (RUN FROM ROOT)
```bash
docker compose -f docker-compose.yml -f e2e/docker-compose.e2e.yml up --build -d backend && cd e2e/ && mvn test -Dtest=AuthTest -DE2E_HEADLESS=false && cd ../
```

To run all testcases
```bash
docker compose -f docker-compose.yml -f e2e/docker-compose.e2e.yml up --build -d && cd e2e/ && mvn clean test surefire-report:report-only -Dmaven.test.failure.ignore=true -DE2E_HEADLESS=false; cd ../
```
In order: all tests, one class, one test method, and the last one opens a visible browser so you can watch.

**5. Check the results**
- Pass/fail totals appear at the end of the Maven output (`Tests run: 11, Failures: …`).
- Full reports for each test class are in `e2e/target/surefire-reports/`.
- Screenshots of failed tests are in `e2e/target/screenshots/`.

**6. Look at the database (optional)**
```bash
docker exec -it devcollab-postgres psql -U devcollab -d devcollab
```
For example, `SELECT email FROM users;` and then `\q` to quit.