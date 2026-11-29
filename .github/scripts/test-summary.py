name: Rest Assured API Tests
# Manual runs are named after the selected group. For push and pull request runs the expression
# is empty, so GitHub falls back to its default: the commit message or the pull request title.
run-name: ${{ github.event_name == 'workflow_dispatch' && format('Rest Assured API Tests - {0}', inputs.test_group) || '' }}

on:
  push:
  pull_request:
    branches:
      - master
  workflow_dispatch:
    inputs:
      test_group:
        description: 'Select TestNG group to run'
        required: true
        default: 'all'
        type: choice
        options:
          - all
          - smoke
          - regression
          - negative

permissions:
  contents: read

jobs:
  test:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout repository
        uses: actions/checkout@v5

      - name: Set up Java
        uses: actions/setup-java@v5
        with:
          java-version: '17'
          distribution: 'temurin'
          cache: maven

      - name: Run tests
        run: |
          if [ "$TEST_GROUP" = "all" ]; then
            mvn -B clean test
          else
            mvn -B clean test -Dgroups="$TEST_GROUP"
          fi
        env:
          CUSTOMER_EMAIL: ${{ secrets.CUSTOMER_EMAIL }}
          CUSTOMER_PASSWORD: ${{ secrets.CUSTOMER_PASSWORD }}
          TEST_GROUP: ${{ inputs.test_group || 'all' }}

      - name: Generate Allure report
        if: always()
        run: mvn -B io.qameta.allure:allure-maven:2.15.0:report

      - name: Generate test summary
        if: always()
        run: python3 .github/scripts/test-summary.py

      - name: Upload Allure report artifact
        if: always()
        uses: actions/upload-artifact@v6
        with:
          name: allure-report
          path: target/site/allure-maven-plugin
          if-no-files-found: warn
          retention-days: 14

      # Published only from master, only after a green run, and never for a partial (smoke/negative)
      # manual run, so the public report always shows the complete suite.
      - name: Upload report for GitHub Pages
        if: success() && github.ref == 'refs/heads/master' && (github.event_name != 'workflow_dispatch' || inputs.test_group == 'all')
        uses: actions/upload-pages-artifact@v5
        with:
          path: target/site/allure-maven-plugin

  deploy:
    needs: test
    if: github.ref == 'refs/heads/master' && (github.event_name != 'workflow_dispatch' || inputs.test_group == 'all')
    runs-on: ubuntu-latest

    # Only this job gets the Pages permissions; the test job keeps read-only access
    permissions:
      pages: write
      id-token: write

    environment:
      name: github-pages
      url: ${{ steps.deployment.outputs.page_url }}

    concurrency:
      group: pages
      cancel-in-progress: false

    steps:
      - name: Deploy Allure report to GitHub Pages
        id: deployment
        uses: actions/deploy-pages@v5
