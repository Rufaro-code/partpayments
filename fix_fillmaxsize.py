#!/usr/bin/env python3
"""
Fix white-space bloat: replace .fillMaxSize() with .fillMaxWidth()
on any Column/Row modifier chain that also has .verticalScroll().

Safe rules:
  - Only replaces fillMaxSize when verticalScroll appears within 5 lines after it
  - Skips Box() containers (Box with fillMaxSize is correct — provides infinite space)
  - Skips loading/center-alignment boxes
  - Reports every change so you can review

Run from project root:
    python3 fix_fillmaxsize.py app/src/main/java
"""

import os, re, sys

TARGET_DIR = sys.argv[1] if len(sys.argv) > 1 else "."
LOOKAHEAD  = 5   # lines to look ahead for verticalScroll

def process_file(path: str) -> int:
    with open(path, "r", encoding="utf-8") as f:
        lines = f.readlines()

    changed   = 0
    new_lines = list(lines)

    for i, line in enumerate(lines):
        # Only target lines with .fillMaxSize()
        if ".fillMaxSize()" not in line:
            continue

        # Skip Box( containers — they need fillMaxSize to give infinite height to children
        context = "".join(lines[max(0, i-2):i+1])
        if re.search(r'\bBox\s*\(', context):
            continue

        # Skip lines that are already part of a Box modifier
        if "contentAlignment" in line or "fillMaxSize(), content" in line:
            continue

        # Look ahead for verticalScroll within LOOKAHEAD lines
        lookahead_block = "".join(lines[i : min(len(lines), i + LOOKAHEAD)])
        if ".verticalScroll(" not in lookahead_block:
            continue

        # Safe to replace
        new_line = line.replace(".fillMaxSize()", ".fillMaxWidth()")
        if new_line != line:
            new_lines[i] = new_line
            changed += 1
            rel = os.path.relpath(path)
            print(f"  {rel}:{i+1}  fillMaxSize → fillMaxWidth")

    if changed:
        with open(path, "w", encoding="utf-8") as f:
            f.writelines(new_lines)

    return changed

def main():
    total_files = 0
    total_changes = 0

    for root, _, files in os.walk(TARGET_DIR):
        for fname in files:
            if not fname.endswith(".kt"):
                continue
            path = os.path.join(root, fname)
            n = process_file(path)
            if n > 0:
                total_files  += 1
                total_changes += n

    print(f"\nDone — {total_changes} replacements across {total_files} files.")
    print("Review the output above, then rebuild.")

if __name__ == "__main__":
    main()
