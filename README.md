# RestAssured API Test Framework

Automated API test suite for the [Practice Software Testing API](https://api.practicesoftwaretesting.com/api/documentation), built with RestAssured and TestNG.

## What Is Covered

The framework currently automates testing of the following API areas:

- Authentication (login and current user)
- Category management (CRUD operations)
- Request and response validation
- Positive and negative API scenarios
- Authentication and authorization error handling
- JSON serialization/deserialization using Jackson
- Test data generation for unique test resources

**18 automated API tests** are currently included in the suite.

## Technology Stack

- **Java 17**
- **Maven** – build and dependency management
- **RestAssured 6.x** – API testing
- **TestNG 7.x** – test runner and test grouping
- **Jackson** – JSON serialization/deserialization
- **Allure Report** – test reporting
- **GitHub Actions** – continuous integration
- **DataFaker** – test data generation

## Project Structure

```text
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
│   └── CategoryClient.java
│
├── base/
│   └── BaseTest.java
│
├── models/
│   ├── CategoryRequest.java
│   ├── CategoryResponse.java
│   ├── LoginRequest.java
│   └── LoginResponse.java
│
├── tests/
│   ├── AuthenticationTests.java
│   └── CategoriesTests.java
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
```

## Framework Design

Tests are layered so that they describe what is verified, not how a request is built:

**Test → API Client → Request Specification**

- **Request specification (`ApiSpecs`)** holds the base URI, content type, and reporting filter in one place. There is no global `RestAssured.baseURI`, avoiding shared static state.
- **API clients (`AuthClient`, `CategoryClient`)** wrap endpoints and return the raw `Response`, so every test keeps full control over its assertions.
- **Automatic reporting:** `AllureLoggingFilter` attaches the actual request and response for every call. Passwords, tokens, and Authorization/Cookie headers are masked.
- **Test cleanup:** Resources created by tests are registered for deletion and removed in an `@AfterMethod` hook, even if a test fails. Cleanup is best-effort: failures are attached to the Allure report rather than failing the test. Cleanup requests appear under *Tear Down* in Allure.
- **Unique test data:** Test data is generated with a random suffix, helping prevent collisions between tests and previous runs.
- **Test categorization:** TestNG groups organize tests into smoke, regression, and negative scenarios.

## Configuration

The API base URL is configured in `src/test/resources/config.properties`:

```properties
base.url=https://api-v4.practicesoftwaretesting.com
```

Test credentials are provided through environment variables and are not stored in the repository.

Required environment variables:

- `CUSTOMER_EMAIL`
- `CUSTOMER_PASSWORD`

For GitHub Actions, these credentials must be configured as repository secrets with the same names.

## Running Tests

Run all tests:

```bash
mvn clean test
```

Run a specific test class:

```bash
mvn test -Dtest=AuthenticationTests
mvn test -Dtest=CategoriesTests
```

### Running Tests by Group

The framework supports the following TestNG groups:

| Group | Description |
|---|---|
| `smoke` | Essential functionality checks |
| `regression` | Regression test scenarios |
| `negative` | Negative and error-handling scenarios |

Run an individual group:

```bash
mvn clean test -Dgroups=smoke
mvn clean test -Dgroups=regression
mvn clean test -Dgroups=negative
```

## Test Reporting

The project uses Allure Report for test execution visualization.

Generate and open the Allure report locally:

```bash
mvn io.qameta.allure:allure-maven:2.15.0:serve
```

The report contains:

- Test execution details
- Request and response payloads (with sensitive values masked)
- API status codes
- Execution time
- Test categorization by feature and story
- Environment information

Allure environment information is generated dynamically during test execution and includes the target API, Java version, operating system, test groups, and technology stack.

## Continuous Integration

GitHub Actions automatically runs the test suite:

- On every push to any branch
- On pull requests targeting `master`
- Manually through the GitHub Actions interface

The CI pipeline:

- Sets up Java 17 and Maven
- Uses Maven dependency caching
- Runs the automated API tests
- Supports manual selection of TestNG groups (`all`, `smoke`, `regression`, `negative`)
- Generates an Allure report
- Creates a Test Execution Summary
- Uploads the Allure report as a downloadable GitHub Actions artifact

### Test Execution Summary

After each workflow run, GitHub Actions displays a summary containing:

- Total tests
- Passed tests
- Failures
- Errors
- Skipped tests
- Total execution duration
- Individual test results, including status and duration

Workflow run names include the selected test group and branch name, making it easier to identify individual executions.

### Downloading the Allure Report

Allure reports can be downloaded from the **Artifacts** section of each GitHub Actions workflow run.

Download the `allure-report` artifact and extract the ZIP archive to view the generated report.

To serve the downloaded report locally, navigate to the extracted report directory and run:

```bash
python -m http.server 8000
```

Then open:

```text
http://localhost:8000
```

The report is available as a GitHub Actions artifact for 14 days.
