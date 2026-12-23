"""Locate Java source by its unique filename, regardless of feature package."""
from pathlib import Path

SOURCE_ROOT = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"

def java_file(filename):
    matches = list(SOURCE_ROOT.rglob(filename))
    if len(matches) != 1:
        raise AssertionError(f"Expected exactly one source {filename}; found {matches}")
    return matches[0]
