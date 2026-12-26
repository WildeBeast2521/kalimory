#!/usr/bin/env python3
"""Writes a release's text from CHANGELOG.md, the one source for it, and keeps published releases in step.

    python3 -I scripts/release-notes.py <version>            print the text for v<version>
    python3 -I scripts/release-notes.py <version> --new-contributors
                                                             the same, naming first-time contributors
    python3 -I scripts/release-notes.py --check-published    exit 1 if a published release differs
    python3 -I scripts/release-notes.py --sync               rewrite the published releases that differ

The text is the version's block exactly as CHANGELOG.md has it: the `## [x.y.z] - YYYY-MM-DD`
heading, its sections and its link definition, so the heading links to the comparison with the
version before it. A release with first-time contributors lists them under its sections, in the words
GitHub generates; --check-published and --sync keep that list as published. Then comes .github/release-notes-template.md's footer: how to verify the APK,
with the certificate from .github/release-certificate.sha256. A published release may also carry an
introduction written by hand above that heading and lines written below the footer; --check-published
and --sync leave both as they are.

--new-contributors and the two published modes use the gh CLI (GH_TOKEN in CI). Drafts are left alone; the release workflow
writes theirs.
"""
import json
import re
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
REPO = "WildeBeast2521/kalimory"


def contributors(body: str) -> str:
    """The "New Contributors" list in [body], or nothing."""
    found = re.search(r"^## New Contributors\n(?:\* .*(?:\n|\Z))+", body.replace("\r\n", "\n"), re.MULTILINE)
    return found.group(0).strip() if found else ""


def from_github(version: str) -> str:
    """Who contributed for the first time in [version], as GitHub words it."""
    changelog = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8")
    previous = re.search(rf"^\[{re.escape(version)}\]: \S+/compare/(v[\d.]+?)\.\.\.", changelog, re.MULTILINE)
    command = ["gh", "api", f"repos/{REPO}/releases/generate-notes", "-f", f"tag_name=v{version}", "--jq", ".body"]
    if previous:
        command += ["-f", f"previous_tag_name={previous.group(1)}"]
    return contributors(subprocess.run(command, check=True, capture_output=True, text=True).stdout)


def notes(version: str, new_contributors: str = "") -> str:
    changelog = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8")
    block = re.search(rf"^## \[{re.escape(version)}\] - \d{{4}}-\d{{2}}-\d{{2}}( \[YANKED\])?\n.*?(?=^## \[|^\[[^\]]+\]: |\Z)",
                      changelog, re.MULTILINE | re.DOTALL)
    if not block:
        sys.exit(f"release-notes: CHANGELOG.md has no dated section ## [{version}] - YYYY-MM-DD")
    body = block.group(0).strip()
    if "\n### " not in body:
        sys.exit(f"release-notes: the CHANGELOG section for {version} is empty")
    link = re.search(rf"^\[{re.escape(version)}\]: \S+$", changelog, re.MULTILINE)
    if not link:
        sys.exit(f"release-notes: CHANGELOG.md has no link for [{version}]; run scripts/changelog-links.py")
    text = (ROOT / ".github/release-notes-template.md").read_text(encoding="utf-8")
    values = {
        "CHANGELOG": "\n\n".join(part for part in (body, new_contributors, link.group(0)) if part),
        "VERSION": version,
        "CERT_SHA256": (ROOT / ".github/release-certificate.sha256").read_text(encoding="utf-8").strip(),
    }
    for key, value in values.items():
        text = text.replace("{{" + key + "}}", value)
    left = re.findall(r"\{\{[A-Z_0-9]+\}\}", text)
    if left:
        sys.exit(f"release-notes: unfilled placeholders {left}")
    if re.search(r"claude|generated with|co-authored", text, re.IGNORECASE):
        sys.exit("release-notes: the notes contain tool attribution; remove it from CHANGELOG.md")
    return text.rstrip("\n") + "\n"


def normalise(text: str) -> str:
    lines = "\n".join(line.rstrip() for line in text.replace("\r\n", "\n").strip().split("\n"))
    return re.sub(r"\n{3,}", "\n\n", lines)


def expected_body(body: str, version: str) -> str:
    """What a published release should say: CHANGELOG.md's text, with what [body] adds to it kept."""
    heading = re.search(rf"^## \[{re.escape(version)}\]", body, re.MULTILINE)
    start = heading.start() if heading else 0
    footer = re.search(r"^\*\*Verify the download:\*\*[^\r\n]*", body, re.MULTILINE)
    text = notes(version, contributors(body[start:]))
    return body[:start] + (text.rstrip("\n") + body[footer.end():] if footer else text)


def published():
    out = subprocess.run(["gh", "api", "--paginate", f"repos/{REPO}/releases?per_page=100"],
                         check=True, capture_output=True, text=True).stdout
    releases = json.loads(out.replace("][", ","))
    return [r for r in releases if not r["draft"] and re.fullmatch(r"v\d+\.\d+\.\d+", r["tag_name"])]


def drifted():
    for release in published():
        version = release["tag_name"][1:]
        body = release["body"] or ""
        expected = expected_body(body, version)
        if normalise(body) != normalise(expected):
            yield release["tag_name"], expected


def main() -> None:
    args = sys.argv[1:]
    if args == ["--check-published"]:
        stale = [tag for tag, _ in drifted()]
        if stale:
            print(f"::error::published releases differ from CHANGELOG.md: {', '.join(stale)}. "
                  "Run python3 -I scripts/release-notes.py --sync")
            sys.exit(1)
        print("every published release matches CHANGELOG.md")
    elif args == ["--sync"]:
        changed = 0
        for tag, expected in drifted():
            with tempfile.NamedTemporaryFile("w", suffix=".md", encoding="utf-8", delete=False) as f:
                f.write(expected)
            subprocess.run(["gh", "release", "edit", tag, "-R", REPO, "--notes-file", f.name], check=True,
                           capture_output=True)
            Path(f.name).unlink()
            print(f"updated {tag}")
            changed += 1
        print(f"{changed} release(s) updated" if changed else "every published release matches CHANGELOG.md")
    elif len(args) == 1 and not args[0].startswith("-"):
        sys.stdout.write(notes(args[0]))
    elif len(args) == 2 and not args[0].startswith("-") and args[1] == "--new-contributors":
        sys.stdout.write(notes(args[0], from_github(args[0])))
    else:
        sys.exit(__doc__)


if __name__ == "__main__":
    main()
