#!/usr/bin/env python3
"""Generate GitHub Release notes from CHANGELOG.md and git history."""
from __future__ import annotations

import argparse
import re
import subprocess
import sys
from pathlib import Path

HEADING_RE = re.compile(r"^##\s+v?(\d+\.\d+\.\d+)\b.*$")


def parse_changelog(text: str, version: str) -> tuple[str, str | None]:
    lines = text.splitlines()
    sections: list[tuple[str, int, int]] = []

    for idx, line in enumerate(lines):
        m = HEADING_RE.match(line.strip())
        if m:
            if sections:
                prev_ver, prev_start, _ = sections[-1]
                sections[-1] = (prev_ver, prev_start, idx)
            sections.append((m.group(1), idx + 1, len(lines)))

    for pos, (ver, start, end) in enumerate(sections):
        if ver == version:
            body = "\n".join(lines[start:end]).strip()
            if not body:
                raise ValueError(f"CHANGELOG.md section for {version} is empty")
            prev_ver = sections[pos + 1][0] if pos + 1 < len(sections) else None
            return body, prev_ver

    raise ValueError(f"No CHANGELOG.md entry found for version {version}")


def git_ref_exists(ref: str) -> bool:
    res = subprocess.run(
        ["git", "rev-parse", "--verify", "--quiet", ref],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
        check=False,
    )
    return res.returncode == 0


def commits_between(prev_tag: str, target_ref: str, skip_subject: str) -> list[tuple[str, str]]:
    if not git_ref_exists(f"refs/tags/{prev_tag}") or not git_ref_exists(target_ref):
        return []
    res = subprocess.run(
        ["git", "log", "--no-merges", "--pretty=format:%s\t%h", f"{prev_tag}..{target_ref}"],
        capture_output=True,
        text=True,
        check=False,
    )
    if res.returncode != 0:
        return []
    out: list[tuple[str, str]] = []
    for raw in res.stdout.splitlines():
        if "\t" not in raw:
            continue
        subj, short_sha = raw.rsplit("\t", 1)
        if subj.strip() == skip_subject:
            continue
        out.append((subj.strip(), short_sha.strip()))
    return out


def build_notes(version: str, repo: str, changelog_path: Path) -> str:
    if not changelog_path.is_file():
        raise FileNotFoundError(f"Changelog not found: {changelog_path}")

    body, prev_ver = parse_changelog(changelog_path.read_text(encoding="utf-8"), version)
    tag = f"v{version}"
    prev_tag = f"v{prev_ver}" if prev_ver else None

    parts = [
        f"## What's New in {tag}",
        "",
        body,
        "",
        "## Downloads & Install",
        "",
        f"- **WeeWX 5 Skin**: `sudo weectl extension install https://github.com/{repo}/releases/download/{tag}/weewx-lcars-{version}.zip` (`weewx-lcars.zip` is also attached for `/releases/latest/download/weewx-lcars.zip`).",
        f"- **Android Widget (Pixel / Android 8–15)**: Download and sideload `weewx-lcars-android-{version}.apk` (or `weewx-lcars-android.apk`).",
        "- **KDE Plasma 6 Widget (Bazzite / Linux)**: Clone or pull the repository and run `./widgets/plasma/install.sh`.",
    ]

    if prev_tag:
        target_ref = f"refs/tags/{tag}" if git_ref_exists(f"refs/tags/{tag}") else "HEAD"
        commits = commits_between(prev_tag, target_ref, skip_subject=f"chore: release {tag}")
        if commits:
            parts.extend([
                "",
                "<details>",
                f"<summary>Commits since {prev_tag} ({len(commits)})</summary>",
                "",
            ])
            for subj, sha in commits:
                parts.append(f"- {subj} (`{sha}`)")
            parts.extend(["", "</details>"])

        parts.extend([
            "",
            f"**Full Changelog**: https://github.com/{repo}/compare/{prev_tag}...{tag}",
        ])

    return "\n".join(parts) + "\n"


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate GitHub Release notes from CHANGELOG.md.")
    parser.add_argument("version", help="Release version (e.g. 0.4.0 or v0.4.0)")
    parser.add_argument("--repo", default="kc9wwh/weewx-lcars", help="GitHub owner/repo slug")
    parser.add_argument("--changelog", default="CHANGELOG.md", help="Path to CHANGELOG.md")
    args = parser.parse_args()

    version = args.version.lstrip("v").strip()
    if not re.fullmatch(r"\d+\.\d+\.\d+", version):
        print(f"Error: invalid SemVer version '{args.version}'", file=sys.stderr)
        return 1

    try:
        notes = build_notes(version, args.repo, Path(args.changelog))
    except Exception as exc:
        print(f"Error: {exc}", file=sys.stderr)
        return 1

    sys.stdout.write(notes)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
