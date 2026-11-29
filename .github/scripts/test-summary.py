import glob
import os
import xml.etree.ElementTree as ET

reports = glob.glob("target/surefire-reports/TEST-*.xml")

total = 0
failures = 0
errors = 0
skipped = 0
duration = 0.0

for report in reports:
    root = ET.parse(report).getroot()

    total += int(root.attrib.get("tests", 0))
    failures += int(root.attrib.get("failures", 0))
    errors += int(root.attrib.get("errors", 0))
    skipped += int(root.attrib.get("skipped", 0))
    duration += float(root.attrib.get("time", 0))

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

"""

if not reports:
    summary += "No Surefire XML reports were found.\\n"

print(summary)

github_summary = os.environ.get("GITHUB_STEP_SUMMARY")

if github_summary:
    with open(github_summary, "a", encoding="utf-8") as file:
        file.write(summary)
