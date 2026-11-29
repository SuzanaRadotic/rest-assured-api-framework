import glob
import os
import xml.etree.ElementTree as ET

reports = glob.glob("target/surefire-reports/TEST-*.xml")

total = 0
failures = 0
errors = 0
skipped = 0
duration = 0.0
test_details = []

for report in reports:
    root = ET.parse(report).getroot()

    total += int(root.attrib.get("tests", 0))
    failures += int(root.attrib.get("failures", 0))
    errors += int(root.attrib.get("errors", 0))
    skipped += int(root.attrib.get("skipped", 0))
    duration += float(root.attrib.get("time", 0))

    for test in root.iter("testcase"):
        classname = test.attrib.get("classname", "")
        name = test.attrib.get("name", "Unknown test")
        test_duration = float(test.attrib.get("time", 0))

        if test.find("failure") is not None:
            status = "FAILED"
        elif test.find("error") is not None:
            status = "ERROR"
        elif test.find("skipped") is not None:
            status = "SKIPPED"
        else:
            status = "PASSED"

        full_name = f"{classname}.{name}" if classname else name
        full_name = full_name.replace("|", "\\|")

        test_details.append(
            (full_name, status, test_duration)
        )

passed = total - failures - errors - skipped

summary = f"""## Test Execution Summary

| Metric | Result |
|---|---:|
| Total tests | {total} |
| Passed | {passed} |
| Failures | {failures} |
| Errors | {errors} |
| Skipped | {skipped} |
| Duration | {duration:.2f} seconds |

## Individual Test Results

| Test | Status | Duration |
|---|---|---:|
"""

for name, status, test_duration in test_details:
    summary += (
        f"| {name} | {status} | {test_duration:.2f}s |\n"
    )

if not reports:
    summary += "\nNo Surefire XML reports were found.\n"

print(summary)

github_summary = os.environ.get("GITHUB_STEP_SUMMARY")

if github_summary:
    with open(github_summary, "a", encoding="utf-8") as file:
        file.write(summary)
