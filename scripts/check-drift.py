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


def git(args, check=True):
    """Run a git command and return its stdout.

    Returns None instead of raising when check is false and git fails, so
    callers can turn expected failures (a branch that does not exist locally)
    into readable messages.
    """
    result = subprocess.run(
        ["git"] + args, capture_output=True, text=True
    )
    if result.returncode != 0:
        if check:
            raise CalledProcessError(args, result)
        return None
    return result.stdout


class CalledProcessError(RuntimeError):
    def __init__(self, args, result):
        self.args_ = args
        self.stderr = result.stderr.strip()
        super().__init__("git " + " ".join(args) + ": " + self.stderr)


def resolve_ref(ref):
    """Return the ref as-is, or its origin/<ref> counterpart if it exists.

    Version branches are usually consumed straight from origin, so a plain
    `python scripts/check-drift.py 26.3 26.4` should work without a local
    checkout of both branches.
    """
    if git(["rev-parse", "--verify", "--quiet", ref], check=False) is not None:
        return ref
    remote = f"origin/{ref}"
    if git(["rev-parse", "--verify", "--quiet", remote], check=False) is not None:
        return remote
    return None


def main():
    if len(sys.argv) != 3:
        print(__doc__)
        sys.exit(2)
    stable, current = sys.argv[1], sys.argv[2]

    refs = {}
    for name, ref in (("stable", stable), ("current", current)):
        resolved = resolve_ref(ref)
        if resolved is None:
            print(
                f"error: {name} branch '{ref}' not found locally or under "
                f"origin/. Run 'git fetch' or pass a full ref such as "
                f"origin/{ref}.",
                file=sys.stderr,
            )
            sys.exit(2)
        refs[name] = resolved
    stable, current = refs["stable"], refs["current"]
    if stable != sys.argv[1] or current != sys.argv[2]:
        print(f"resolved refs: stable={stable} current={current}")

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
