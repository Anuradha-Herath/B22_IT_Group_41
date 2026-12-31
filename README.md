# IS4600 — Group 41 QA Automation Framework

Automated API and UI test suite for the QA Training App (SRS v2.2) built with **Java**, **Maven**, **Cucumber (Gherkin)**, **JUnit 5**, **REST Assured**, and **Selenium WebDriver**.

## Project Structure

```text
src/test/java/
  api/        REST Assured API client classes (no assertions)
  config/     External configuration loader (config.properties + -D overrides)
  hooks/      Cucumber @Before / @After hooks (browser lifecycle, screenshots, cleanup)
  pages/      Page Object Model classes (private locators, user actions, waits, no assertions)
  runner/     JUnit 5 Platform Suite runner (RunCucumberTest)
  steps/      Cucumber step definitions (assertions via JUnit 5 only)
  support/    Per-scenario shared state via PicoContainer (TestContext)
src/test/resources/
  config.properties   Base URL, browser, headless flag, timeout, default test credentials
  features/           Declarative Gherkin feature files
```

## Prerequisites

- **Java 17+** and **Maven 3.9+** for building and running tests.
- **Java 21+** (e.g. JDK 21 or JDK 23) and **MySQL 8.x** to run `qa-training-app.jar`.
- **Google Chrome** (Selenium Manager downloads ChromeDriver automatically).

## Running the Application Under Test

From the folder containing `qa-training-app.jar` and `application.yml`:

```powershell
java -jar qa-training-app.jar
```

Verify it is up at `http://localhost:8081/api/health` (or the port configured in `application.yml`).

## Running the Tests

```powershell
# 1. Dry-run: verify all Gherkin steps map cleanly without running tests
mvn test "-Dcucumber.execution.dry-run=true"

# 2. Run all tests
mvn test

# 3. Run API or UI tests only
mvn test "-Dcucumber.filter.tags=@api"
mvn test "-Dcucumber.filter.tags=@ui"

# 4. Override config values without editing config.properties
mvn test "-Dbase.url=http://localhost:8080" "-Dheadless=true"
```

After running, open `target/cucumber.html` in a browser to view the Cucumber report and failure screenshots.

## Jenkins CI/CD

CI/CD is managed with **Jenkins** using the root `Jenkinsfile` (do **not** use GitHub Actions; GitHub is used for VCS only).

1. Start `qa-training-app.jar` locally on port `8081` (with MySQL running).
2. In Jenkins, create a **Pipeline** job → **Pipeline script from SCM** → **Git**:
   - **Repository URL:** `https://github.com/Anuradha-Herath/B22_IT_Group_41.git`
   - **Branch Specifier:** `*/main`
   - **Script Path:** `Jenkinsfile`
3. Click **Build Now**. Jenkins runs the Cucumber dry-run, executes the full API + UI suite in headless Chrome, publishes JUnit results, and archives `target/cucumber.html`.

## Team Git Workflow

- Never commit directly to `main`.
- Create one branch per task/module (e.g. `feature/category-api`, `feature/plant-pages`).
- Keep commits small with clear messages, and open a Pull Request for a teammate to review before merging into `main`.
- **Do not delete branches after merging** — keep all branches in the repository.
- Never commit `target/`, IDE files, or real secrets.
