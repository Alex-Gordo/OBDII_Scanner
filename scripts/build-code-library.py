#!/usr/bin/env python3
"""Builds the offline code library in app/src/main/assets/codes from a checkout of OBDex.

    git clone https://github.com/foerbsnavi/OBDex
    ./scripts/build-code-library.py OBDex

Needs PyYAML. Keeps the English name, description, causes, and symptoms. Leaves out repair
costs and the do-it-yourself flag, which are too general to act on, and the source links.
CodeLibrary.kt reads the result. Its line kinds: T name, D description, H/M/L cause with a
high, medium, or low likelihood, S symptom.
"""
import collections
import pathlib
import re
import sys

import yaml

LOADER = getattr(yaml, "CSafeLoader", yaml.SafeLoader)
KINDS = {"high": "H", "medium": "M", "low": "L"}


def line(kind: str, text: str) -> str:
    return f"{kind} {' '.join(text.split())}"


def entry(code: dict) -> str:
    lines = [f"#{code['code']}", line("T", code["title"]["en"]), line("D", code["description"]["en"])]
    lines += [line(KINDS[cause["likelihood"]], cause["label"]["en"]) for cause in code.get("common_causes", [])]
    lines += [line("S", symptom["en"]) for symptom in code.get("symptoms", [])]
    return "\n".join(lines)


def main() -> None:
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    groups = collections.defaultdict(list)
    seen = set()
    for path in sorted(pathlib.Path(sys.argv[1], "data", "generic").glob("*.yaml")):
        for code in yaml.load(path.read_text(encoding="utf-8"), Loader=LOADER):
            name = code["code"]
            # The name becomes part of a path.
            # Toyota uses many standard chassis and body codes for something else, so those stay out.
            if name[0] in "CB":
                continue
            if not re.fullmatch(r"[PU][0-9A-F]{4}", name) or name in seen:
                sys.exit(f"Bad or repeated code: {name!r}")
            seen.add(name)
            groups[name[:3]].append(entry(code))
    if not seen:
        sys.exit("No codes found. Is this an OBDex checkout?")
    target = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/codes"
    target.mkdir(parents=True, exist_ok=True)
    for old in target.glob("*.txt"):
        old.unlink()
    for name, entries in groups.items():
        text = "OBDex, CC0-1.0, https://github.com/foerbsnavi/OBDex\n" + "\n".join(entries) + "\n"
        (target / f"{name}.txt").write_text(text, encoding="utf-8")
    print(f"{len(seen)} codes in {len(groups)} files")


if __name__ == "__main__":
    main()
