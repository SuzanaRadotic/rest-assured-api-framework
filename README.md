# RestAssured API Test Framework

[![Rest Assured API Tests](https://github.com/SuzanaRadotic/rest-assured-api-framework/actions/workflows/maven-tests.yml/badge.svg)](https://github.com/SuzanaRadotic/rest-assured-api-framework/actions/workflows/maven-tests.yml)

Automated API test suite for the hosted Sprint 4 version (api-v4) of the [Practice Software Testing API](https://api-v4.practicesoftwaretesting.com/api/documentation), built with Java, RestAssured and TestNG.

**Live Allure report:** https://SuzanaRadotic.github.io/rest-assured-api-framework/ (latest successful run on `master`)


## What Is Covered

**40 automated API tests** across authentication, category management and favorites, including positive and negative scenarios.

| Area | Endpoint | Scenarios |
|---|---|---|
| Authentication | `POST /users/login` | Successful login; unknown user returns 401 |
| Authentication | `GET /users/me` | Authenticated request; missing token returns 401; invalid token returns 401 |
| Authentication | `POST /users/logout` | Logout and verification that the access token is invalidated |
| Authentication | `POST /users/refresh` | Refresh token and verify that the returned access token works |
| Categories | `GET /categories` | Successful retrieval; category response data validation; unknown path returns 404; unsupported `PUT` / `PATCH` methods return 405 |
| Categories | `POST /categories` | Successful creation; response data matches the request; missing name returns 422 (null and absent field); duplicate slug returns 409 |
| Categories | `PUT /categories/{id}` | Update category and verify the updated data |
| Categories | `DELETE /categories/{id}` | Successful deletion; deleted category returns 404 |
| Categories | `GET /categories/tree/{id}` | Non-existent category returns 404 |
| Categories | `GET /categories/search` | Search endpoint scenarios, including positive and negative cases |
| Favorites | `POST /favorites` | Add a product to favorites; duplicate product returns 409; missing product ID returns 422; missing token returns 401 |
| Favorites | `GET /favorites` | Retrieve the customer's favorites; missing token returns 401 |
| Favorites | `GET /favorites/{favoriteId}` | Retrieve a favorite by ID; non-existent favorite returns 404 |
| Favorites | `DELETE /favorites/{favoriteId}` | Delete a favorite and verify it no longer exists; missing token returns 401 |

## Technology Stack

- **Java 17**
- **Maven** – build and dependency management
- **RestAssured 6.x** – API testing
- **TestNG 7.x** – test runner and test grouping
- **Jackson** – JSON serialization/deserialization
- **DataFaker** – test data generation
- **Allure Report** – test reporting
- **GitHub Actions** – continuous integration, report published to GitHub Pages

## Project Structure

    .github/
    ├── scripts/
    │   └── test-summary.py
    └── workflows/
        └── maven-tests.yml

    src/test/java/
    ├── api/
    │   ├── ApiSpecs.java
    │   ├── AllureLoggingFilter.java
    │   ├── AuthClient.java
    │   ├── CategoryClient.java
    │   ├── FavoriteClient.java
    │   └── ProductClient.java
    │
    ├── base/
    │   └── BaseTest.java
    │
    ├── models/
    │   ├── CategoryRequest.java
    │   ├── CategoryResponse.java
    │   ├── FavoriteRequest.java
    │   ├── FavoriteResponse.java
    │   ├── LoginRequest.java
    │   └── LoginResponse.java
    │
    ├── tests/
    │   ├── AuthenticationTests.java
    │   ├── CategoriesTests.java
    │   └── FavoritesTests.java
    │
    └── utils/
        ├── AllureAttachments.java
        ├── AllureEnvironment.java
        ├── ConfigReader.java
        ├── TestDataGenerator.java
        └── TestGroups.java

    src/test/resources/
    ├── allure/
    │   └── categories.json
    └── config.properties

## Framework Design

Tests are layered so that they describe what is verified, not how a request is built:

**Test → API Client → Request Specification**

- **Request specification (`ApiSpecs`)** holds the base URI, content type and reporting filter in one place. There is no global `RestAssured.baseURI`, so nothing depends on shared static state.
- **API clients (`AuthClient`, `CategoryClient`, `FavoriteClient`, `ProductClient`)** wrap endpoints and return the raw `Response`, so every test keeps full control over its assertions.
- **Models** are plain data classes (DTOs) that Jackson maps to and from JSON. They are used by both tests and clients and are not a layer of their own.
- **Automatic reporting:** `AllureLoggingFilter` attaches the actual request and response of every call to the Allure report. Passwords, tokens and `Authorization` / `Cookie` headers are masked in this one place.
- **Test cleanup:** resources created by a test are registered for deletion and removed in an `@AfterMethod` hook, even if the test fails. Cleanup is best-effort: a failure is attached to the report instead of failing the test. Cleanup requests appear under *Tear Down* in Allure.
- **Unique test data:** names and slugs get a random suffix, so tests do not collide with each other or with earlier runs.
- **Test groups:** tests are tagged `smoke`, `regression` and `negative` (see `TestGroups`).
- **Dynamic Allure environment:** `AllureEnvironment` writes the target API, Java version, OS and selected groups into the report instead of hard-coded text.
- **Shared demo account handling:** Favorites tests check the customer's existing favorites and select a product that has not already been added. Product selection supports pagination, so the tests can find an available product across all product pages. Created favorites are cleaned up after each test.

### Design Decisions

- **Own Allure filter instead of an extra library.** The framework needs no additional dependency for request/response attachments, and masking of sensitive values lives in one class.
- **Negative login tests use a user that does not exist.** Repeated failed logins against the real demo account could lock it and break every other test, so a wrong-password test for that account is deliberately avoided.
- **Clients do not assert.** Whether a response is correct is the test's decision. This keeps the same clients reusable for different scenarios, including negative ones.
- **Credentials are read from the environment first,** then from a local `.env` file, and the framework fails with an explicit message if they are missing.
- **Favorites tests account for shared test data.** Since the public demo account may already have favorites from previous runs or other users, tests select products that are not currently favorited and clean up resources they create.

## Configuration

The API base URL is configured in `src/test/resources/config.properties`:

    base.url=https://api-v4.practicesoftwaretesting.com

Credentials are read from environment variables, or from a local `.env` file (ignored by Git):

- `CUSTOMER_EMAIL`
- `CUSTOMER_PASSWORD`

Example `.env`:

    CUSTOMER_EMAIL=your-email
    CUSTOMER_PASSWORD=your-password

The account used in this project is the public demo account of the Practice Software Testing application, which exists for practising test automation. Credentials are still kept out of the repository and passed as environment variables, so the framework works the same way with private accounts. For GitHub Actions they are configured as repository secrets with the same names.

## Running Tests

Run all tests:

    mvn clean test

Run a specific test class:

    mvn test -Dtest=AuthenticationTests
    mvn test -Dtest=CategoriesTests
    mvn test -Dtest=FavoritesTests

### Running Tests by Group

| Group | Description |
|---|---|
| `smoke` | Essential functionality checks |
| `regression` | The complete suite |
| `negative` | Negative and error-handling scenarios |

    mvn clean test -Dgroups=smoke
    mvn clean test -Dgroups=regression
    mvn clean test -Dgroups=negative

## Test Reporting

The project uses Allure Report. After a test run, generate and open the report locally:

    mvn io.qameta.allure:allure-maven:2.15.0:serve

The report contains:

- Test execution details and execution time
- Request and response payloads (sensitive values masked)
- Test categorization by epic, feature and story
- Failed and broken test categories
- Environment information
- Test history and trend information

The report of the latest successful run on `master` is also published online (link at the top of this file).

## Continuous Integration

GitHub Actions runs the test suite:

- on every push to any branch
- on pull requests targeting `master`
- manually, with a choice of test group (`all`, `smoke`, `regression`, `negative`)
- weekly, through a scheduled workflow run
- preserves Allure history between runs

The pipeline:

- sets up Java 17 and caches Maven dependencies
- runs the API tests (manual runs are named after the selected test group, other runs after the commit message or pull request title)
- shows a per-test results table (status and duration) in the summary of the workflow run
- generates the Allure report and uploads it as a downloadable artifact (kept for 14 days)
- publishes the report to GitHub Pages
- prevents overlapping workflow runs for the same branch or pull request

### Publishing to GitHub Pages

The report is published only when all of the following are true, so the public page always shows the complete suite from a green build:

- the run is on `master`
- all tests passed
- a manual run selected the group `all`

### Downloading the Report from a Run

Download the `allure-report` artifact from the **Artifacts** section of a workflow run and extract it. The report needs a web server, so serve the extracted folder:

    python -m http.server 8000

Then open `http://localhost:8000`.

## Scope and Roadmap

**Scope:** The suite is a focused showcase of authentication, category management and favorites, including negative scenarios, rather than the whole API. It runs against a shared public demo API, so it depends on that service's availability and runs sequentially.

**Planned improvements:**
- JSON Schema (contract) validation of responses
- Authorization checks (for example 403 for a user without the required role)
- Additional resources (products, brands) and an end-to-end purchase flow
