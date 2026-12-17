#!/usr/bin/env python3
"""Explode docs/design/mobius-security-fabric-jira-plan.md into one spec file
per story under docs/specs/EPIC-<N>-<slug>/STORY-<N.M>.md.

Mechanical transform only — doesn't rewrite content, just splits it and adds
front-matter so each story has a stable path CI/commits can reference by ID.
Re-run this whenever the source jira-plan.md changes; it overwrites the
Design/AC body from the source plan, but preserves each story's `status:`
frontmatter value and any hand-added "## Implementation notes" section at
the bottom of the file — re-exploding must never silently revert progress
that was only recorded in this repo, not back in the source plan.

Story assignment and progress reporting are tracked in JIRA, not in this
repo's frontmatter — see the 2026-08-14 removal of `assignee:` and
`scripts/progress-report.py`.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "docs" / "design" / "mobius-security-fabric-jira-plan.md"
OUT = ROOT / "docs" / "specs"

NOTES_MARKER = "<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->"
DEFAULT_STATUS = "not-started"
STATUS_RE = re.compile(r'^status:\s*"?([^"\n]+)"?\s*$', re.MULTILINE)

EPIC_RE = re.compile(r"^## Epic (\d+) — (.+?)\s*$", re.MULTILINE)
STORY_RE = re.compile(r"^### (\d+)\.(\d+) — (.+?)\s*$", re.MULTILINE)


def slugify(title):
    s = title.lower()
    s = re.sub(r"[`'\"]", "", s)
    s = re.sub(r"[^a-z0-9]+", "-", s)
    return s.strip("-")[:60]


def main():
    text = SRC.read_text()

    epics = [(m.start(), int(m.group(1)), m.group(2)) for m in EPIC_RE.finditer(text)]
    if not epics:
        print("No '## Epic N — ...' headers found — check the source format.", file=sys.stderr)
        sys.exit(1)
    epics.append((len(text), None, None))  # sentinel end

    stories_written = 0
    epic_dirs = {}

    for i in range(len(epics) - 1):
        start, epic_num, epic_title = epics[i]
        end, _, _ = epics[i + 1]
        section = text[start:end]

        epic_slug = slugify(epic_title)
        epic_dir = OUT / f"EPIC-{epic_num}-{epic_slug}"
        epic_dir.mkdir(parents=True, exist_ok=True)
        epic_dirs[epic_num] = (epic_dir, epic_title)

        story_matches = list(STORY_RE.finditer(section))
        for j, sm in enumerate(story_matches):
            s_epic, s_num, s_title = sm.group(1), sm.group(2), sm.group(3)
            body_start = sm.end()
            body_end = story_matches[j + 1].start() if j + 1 < len(story_matches) else len(section)
            body = section[body_start:body_end].strip("\n")

            story_id = f"{s_epic}.{s_num}"
            story_slug = slugify(s_title)
            out_path = epic_dir / f"STORY-{story_id}-{story_slug}.md"

            default_notes = "\n\n## Implementation notes\n\n(none yet)\n"
            notes = default_notes
            status = DEFAULT_STATUS
            if out_path.exists():
                existing = out_path.read_text()
                if NOTES_MARKER in existing:
                    notes = existing.split(NOTES_MARKER, 1)[1]
                status_match = STATUS_RE.search(existing)
                if status_match:
                    status = status_match.group(1).strip()

            content = (
                "---\n"
                f"story_id: \"{story_id}\"\n"
                f"epic: {epic_num}\n"
                f"title: \"{s_title}\"\n"
                "source: docs/design/mobius-security-fabric-jira-plan.md\n"
                f"status: {status}\n"
                "---\n\n"
                f"# STORY-{story_id} — {s_title}\n\n"
                f"{body}\n\n"
                f"{NOTES_MARKER}"
                f"{notes}"
            )
            out_path.write_text(content)
            stories_written += 1

    index_lines = ["# Story specs — generated index", "", "Regenerate with `scripts/explode-jira-plan.py`. Don't hand-edit this file.", ""]
    for epic_num in sorted(epic_dirs):
        epic_dir, epic_title = epic_dirs[epic_num]
        index_lines.append(f"## Epic {epic_num} — {epic_title}")
        index_lines.append("")
        for f in sorted(epic_dir.glob("STORY-*.md")):
            index_lines.append(f"- [{f.stem}]({epic_dir.name}/{f.name})")
        index_lines.append("")
    (OUT / "README.md").write_text("\n".join(index_lines))

    print(f"Wrote {stories_written} story files across {len(epic_dirs)} epics into {OUT}")


if __name__ == "__main__":
    main()
