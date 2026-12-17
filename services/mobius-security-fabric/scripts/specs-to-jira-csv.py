#!/usr/bin/env python3
"""Regenerate docs/design/mobius-security-fabric-jira-import.csv from the
current docs/specs/ story files — the authoritative, edited source of
truth (see docs/agents/issue-tracker.md) — rather than from the original
docs/design/mobius-security-fabric-jira-plan.md, which predates every
grilling-pass edit (new Verification/API-contract sections, added tests,
depends-on-X.Y labels, and stories 1.15/1.16, which don't exist in the
old CSV at all).

Preserves what it can't safely recompute from specs alone:
- Epic rows (goal text) — unchanged from the existing CSV.
- Each existing story's Priority — carried forward by story_id lookup,
  since there's no reliable way to re-derive Priority from spec content.
  A story with no prior Priority (new stories only) gets a placeholder
  and is printed as a warning — the PM should confirm those by hand.

Story assignment is tracked in JIRA, not in this repo — there is no
Assignee column here (there was, briefly; removed 2026-08-14 along with
`assignee:` frontmatter and `scripts/progress-report.py`, since the team
is managing progress/assignment directly in JIRA rather than through a
fully-automated git-to-JIRA workflow).

Run and hand the output file to the PM as the current "what to import"
snapshot — this is generation, not sync; running it again after further
spec edits just regenerates the same file, it doesn't push to a live
JIRA project (see docs/migration/JIRA-SYNC-PLAN.md for why sync itself
is still blocked).
"""
import csv
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SPECS = ROOT / "docs" / "specs"
OLD_CSV = ROOT / "docs" / "design" / "mobius-security-fabric-jira-import.csv"
OUT_CSV = OLD_CSV  # regenerate in place

FRONTMATTER_RE = re.compile(
    r'^---\nstory_id:\s*"([^"]+)"\nepic:\s*(\d+)\ntitle:\s*"([^"]*)"\n', re.MULTILINE
)
OWNER_RE = re.compile(r"\*\*Owner:\*\*\s*(.+?)\s*·\s*\*\*Points:\*\*")
POINTS_RE = re.compile(r"\*\*Points:\*\*\s*(.+?)\s*·\s*\*\*Labels:\*\*")
LABELS_LINE_RE = re.compile(r"\*\*Labels:\*\*\s*(.+)$", re.MULTILINE)
DESIGN_RE = re.compile(r"\*\*Design:\*\*\s*(.+?)(?=\n- \*\*AC:\*\*|\Z)", re.DOTALL)
AC_RE = re.compile(r"\*\*AC:\*\*\s*(.+?)(?=\n\n|\Z)", re.DOTALL)
VERIFICATION_RE = re.compile(r"\n## Verification\n\n(.+?)(?=\n<!--|\n##|\Z)", re.DOTALL)
API_CONTRACT_RE = re.compile(r"\n## API contract\n\n(.+?)(?=\n<!--|\n##|\Z)", re.DOTALL)
LABEL_TOKEN_RE = re.compile(r"`([^`]+)`")

DEFAULT_PRIORITY = "Medium"


def clean(text):
    return re.sub(r"\s+", " ", text.replace("`", "")).strip()


def load_old_priorities():
    priorities = {}
    if not OLD_CSV.exists():
        return priorities
    with OLD_CSV.open() as f:
        for row in csv.reader(f):
            if row and row[0] == "Story" and row[2]:
                story_id = row[2].split(" ", 1)[0]
                priorities[story_id] = row[4]
    return priorities


def load_epic_titles():
    titles = {}
    if not OLD_CSV.exists():
        return titles
    with OLD_CSV.open() as f:
        for row in csv.reader(f):
            if row and row[0] == "Epic":
                m = re.search(r"epic-(\d+)", row[5])
                if m:
                    titles[int(m.group(1))] = row[1] if row[1] else row[2]
    return titles


def load_epic_rows():
    rows = []
    if not OLD_CSV.exists():
        return rows
    with OLD_CSV.open() as f:
        for row in csv.reader(f):
            if row and row[0] == "Epic":
                rows.append(row)
    return rows


def build_description(design, ac, verification, api_contract):
    parts = [f"Design: {clean(design)}"]
    if ac:
        clauses = [c.strip() for c in clean(ac).split(";") if c.strip()]
        parts.append("Acceptance Criteria:\n" + "\n".join(f"- {c}." for c in clauses))
    if verification:
        parts.append(f"Verification: {clean(verification)}")
    if api_contract:
        parts.append(f"API contract: filled per docs/standards/api-contract-template.md — see the story file for the full table, not duplicated here.")
    return "\n".join(parts)


def main():
    old_priorities = load_old_priorities()
    epic_titles = load_epic_titles()
    epic_rows = load_epic_rows()

    new_priority_warnings = []
    story_rows = []

    for epic_dir in sorted(SPECS.glob("EPIC-*")):
        for f in sorted(epic_dir.glob("STORY-*.md")):
            text = f.read_text()
            fm = FRONTMATTER_RE.search(text)
            if not fm:
                print(f"WARNING: couldn't parse frontmatter in {f}", file=sys.stderr)
                continue
            story_id, epic_num, title = fm.groups()
            epic_num = int(epic_num)

            owner_m = OWNER_RE.search(text)
            owner = owner_m.group(1).strip() if owner_m else ""
            points_m = POINTS_RE.search(text)
            points = points_m.group(1).strip() if points_m else ""
            labels_m = LABELS_LINE_RE.search(text)
            labels_raw = labels_m.group(1) if labels_m else ""
            labels = ",".join(LABEL_TOKEN_RE.findall(labels_raw))

            dm = DESIGN_RE.search(text)
            design = dm.group(1) if dm else ""
            acm = AC_RE.search(text)
            ac = acm.group(1) if acm else ""
            vm = VERIFICATION_RE.search(text)
            verification = vm.group(1) if vm else ""
            apim = API_CONTRACT_RE.search(text)
            api_contract = apim.group(1) if apim else ""

            priority = old_priorities.get(story_id)
            if priority is None:
                priority = DEFAULT_PRIORITY
                new_priority_warnings.append(story_id)

            epic_title = epic_titles.get(epic_num, epic_dir.name)
            summary = f"{story_id} {clean(title)}"
            description = build_description(design, ac, verification, api_contract)

            story_rows.append([
                "Story", epic_title, summary, description, priority,
                labels, points, owner,
            ])

    header = [
        "Issue Type", "Epic Link", "Summary", "Description", "Priority",
        "Labels", "Story Points", "Suggested Owner (role)",
    ]

    with OUT_CSV.open("w", newline="") as f:
        w = csv.writer(f)
        w.writerow(header)
        for row in epic_rows:
            w.writerow(row)
        for row in story_rows:
            w.writerow(row)

    print(f"Wrote {OUT_CSV} — {len(epic_rows)} epics, {len(story_rows)} stories.")
    if new_priority_warnings:
        print(
            f"NEEDS PM REVIEW — no prior Priority existed for: {', '.join(new_priority_warnings)} "
            f"(defaulted to {DEFAULT_PRIORITY}).",
            file=sys.stderr,
        )


if __name__ == "__main__":
    main()
