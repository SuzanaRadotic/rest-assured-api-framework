#!/usr/bin/env python3
"""Writes a readable test summary for the GitHub Actions run page.

Reads the Surefire XML reports, prints a Markdown summary and (when running in GitHub Actions)
appends it to the job summary. Tests are grouped by class, names are turned into plain sentences
and failures are listed first.
"""
import glob
import html
import os
import re
import xml.etree.ElementTree as ET

REPORTS = "target/surefire-reports/TEST-*.xml"

# Expand all class sections up to this many tests; larger runs show only failing classes open.
OPEN_ALL_LIMIT = 30

ACRONYMS = {"api", "http", "json", "url", "jwt", "id", "put", "patch"}
ICONS = {"passed": "✅", "failed": "❌", "skipped": "⏭️"}


def humanize(method_name: str) -> str:
    """shouldReturn401WhenGettingCurrentUserWithoutToken
    -> Should return 401 when getting current user without token"""
    words = re.sub(
        r"(?<=[a-z])(?=[A-Z])|(?<=[A-Za-z])(?=\d)|(?<=\d)(?=[A-Za-z])", " ", method_name
    ).split()
    words = [w.upper() if w.lower() in ACRONYMS else w.lower() for w in words]
    sentence = " ".join(words)
    return sentence[:1].upper() + sentence[1:]


def cell(text: str, limit: int = 200) -> str:
    text = " ".join(text.split())
    if len(text) > limit:
        text = text[: limit - 1] + "…"
    return html.escape(text).replace("|", "&#124;")  # keeps <401> and | from breaking the table


def read_results():
    results = []  # (class, method, status, seconds, detail)
    for path in sorted(glob.glob(REPORTS)):
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError:
            continue
        for case in root.iter("testcase"):
            status, detail = "passed", ""
            for tag, label in (("failure", "failed"), ("error", "failed"), ("skipped", "skipped")):
                node = case.find(tag)
                if node is not None:
                    status = label
                    detail = (node.get("message") or node.text or "").strip()
                    break
            results.append((
                (case.get("classname") or "").split(".")[-1],
                case.get("name") or "",
                status,
                float(case.get("time") or 0),
                detail,
            ))
    return results


def build_summary(results) -> str:
    lines = ["## Test Execution Summary", ""]

    if not results:
        lines.append("No Surefire XML reports were found. The build may have failed before the tests ran.")
        return "\n".join(lines) + "\n"

    total = len(results)
    passed = sum(r[2] == "passed" for r in results)
    failed = sum(r[2] == "failed" for r in results)
    skipped = sum(r[2] == "skipped" for r in results)
    duration = sum(r[3] for r in results)

    if failed:
        verdict = f"❌ {failed} of {total} tests failed"
    elif skipped:
        verdict = f"⚠️ All executed tests passed, {skipped} skipped"
    else:
        verdict = f"✅ All {total} tests passed"

    lines += [
        f"**{verdict}**",
        "",
        "| Total | Passed | Failed | Skipped | Duration |",
        "|---:|---:|---:|---:|---:|",
        f"| {total} | {passed} | {failed} | {skipped} | {duration:.1f}s |",
        "",
    ]

    problems = [r for r in results if r[2] != "passed"]
    if problems:
        lines += ["### Needs attention", "", "| | Test | Details |", "|---|---|---|"]
        for cls, method, status, _, detail in problems:
            lines.append(
                f"| {ICONS[status]} | **{cls}**<br>{cell(humanize(method))} | {cell(detail, 300) or '-'} |"
            )
        lines.append("")

    lines += ["### Results by class", ""]
    by_class = {}
    for r in results:
        by_class.setdefault(r[0], []).append(r)

    for cls in sorted(by_class):
        rows = by_class[cls]
        ok = sum(r[2] == "passed" for r in rows)
        has_problem = ok != len(rows)
        icon = "❌" if any(r[2] == "failed" for r in rows) else ("⚠️" if has_problem else "✅")
        open_attr = " open" if (total <= OPEN_ALL_LIMIT or has_problem) else ""

        lines += [
            f"<details{open_attr}>",
            f"<summary><b>{icon} {html.escape(cls)}</b> &nbsp;·&nbsp; {ok}/{len(rows)} passed</summary>",
            "",
            "| | Test | Time |",
            "|---|---|---:|",
        ]
        for _, method, status, seconds, _ in sorted(rows, key=lambda r: (r[2] == "passed", r[1])):
            lines.append(f"| {ICONS[status]} | {cell(humanize(method))} | {seconds:.2f}s |")
        lines += ["", "</details>", ""]

    return "\n".join(lines)


def main():
    summary = build_summary(read_results())
    print(summary)

    github_summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if github_summary:
        with open(github_summary, "a", encoding="utf-8") as file:
            file.write(summary)


if __name__ == "__main__":
    main()