#!/usr/bin/env python3
"""Check code drift between two Identity Lite version branches.

Usage:
    python scripts/check-drift.py <stable-branch> <current-branch>

Example:
    python scripts/check-drift.py 26.3 26.4

Reports files that differ between the branches since their merge base:
  - SHARED   : changed on both sides since the merge base (review for merge)
  - ONLY-STABLE / ONLY-CURRENT : changed on one side only (possible missed
    backport; fix the direction is always current -> stable via cherry-pick)

Exit code is 0 unless files are flagged as ONLY-*. Intended for local use and
optionally as a non-blocking CI job.
"""
import subprocess
import sys

# Files that are intentionally version-specific (never need to be in sync).
VERSION_SPECIFIC_PREFIXES = (
    "PORTING-",
    "CHANGELOG.md",
)


def git(args):
    return subprocess.run(
        ["git"] + args, capture_output=True, text=True, check=True
    ).stdout


def main():
    if len(sys.argv) != 3:
        print(__doc__)
        sys.exit(2)
    stable, current = sys.argv[1], sys.argv[2]

    merge_base = git(["merge-base", stable, current]).strip()

    changed_stable = set(
        git(["diff", "--name-only", merge_base, stable]).splitlines()
    )
    changed_current = set(
        git(["diff", "--name-only", merge_base, current]).splitlines()
    )

    only_stable = changed_stable - changed_current
    only_current = changed_current - changed_stable
    shared = changed_stable & changed_current

    def is_version_specific(path):
        return any(path.startswith(p) for p in VERSION_SPECIFIC_PREFIXES)

    drift = False
    print(f"merge base: {merge_base}")
    print(f"changed on {stable}: {len(changed_stable)} file(s)")
    print(f"changed on {current}: {len(changed_current)} file(s)")
    print()

    for label, files in (("ONLY-STABLE", only_stable), ("ONLY-CURRENT", only_current)):
        for f in sorted(files):
            tag = "[version-specific]" if is_version_specific(f) else ""
            if not is_version_specific(f):
                drift = True
            print(f"  {label:12} {f} {tag}")
    for f in sorted(shared):
        print(f"  {'SHARED':12} {f}  <- review both sides")

    print()
    if drift:
        print("DRIFT DETECTED: one-sided changes may indicate missed backports.")
        print("Rule: fixes go current -> stable via cherry-pick, never the reverse.")
    else:
        print("No unexplained one-sided changes.")
    sys.exit(1 if drift else 0)


if __name__ == "__main__":
    main()
