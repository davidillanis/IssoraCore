#!/usr/bin/env python3
"""Verify resolved consumer dependencies (not the library's build-time POM)."""
import json
import re
import sys
from pathlib import Path

MINIMUMS = {
    ("org.springframework", "spring-core"): (7, 0, 9),
    ("com.fasterxml.jackson.core", "jackson-databind"): (2, 21, 8),
    ("tools.jackson.core", "jackson-databind"): (3, 1, 8),
    ("ch.qos.logback", "logback-classic"): (1, 6, 5),
}


def artifacts(node):
    yield node
    for child in node.get("children", []):
        yield from artifacts(child)


def main():
    tree = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
    resolved = {}
    for node in artifacts(tree):
        key = (node["groupId"], node["artifactId"])
        if key in MINIMUMS:
            resolved.setdefault(key, set()).add(node["version"])

    failed = False
    for key, minimum in MINIMUMS.items():
        versions = resolved.get(key, set())
        print(f"{':'.join(key)}: {', '.join(sorted(versions)) or 'MISSING'} (minimum {'.'.join(map(str, minimum))})")
        if len(versions) != 1:
            failed = True
            continue
        version = next(iter(versions))
        # Do not mistake an unrecognized qualifier or prerelease for an approved floor.
        if not re.fullmatch(r"\d+\.\d+\.\d+", version):
            failed = True
            continue
        if tuple(map(int, version.split("."))) < minimum:
            failed = True
    return int(failed)


if __name__ == "__main__":
    sys.exit(main())
