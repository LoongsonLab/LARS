# Makefile Clean Target Fix

## Summary

The user reported that `make clean` was invalid and wanted it to remove all compilation intermediates to keep the repository clean.

## Changes Made

- Updated `Makefile`.
- Added `.PHONY: all run clean clear`.
- Added a working `clean` target that deletes:
  - `*.class`
  - editor backup files matching `*~`
  - `.DS_Store`
- Strengthened `clean` to use `find ... -type f` and verify that the remaining `.class` count is zero.
- Kept `clear` as a compatibility alias for `clean`.
- Preserved `Lars.jar` because it is the packaged build artifact, not a compilation intermediate.
- Updated `AGENTS.md` recent change notes.

## Validation

- Ran `make clean` successfully.
- Confirmed no `.class` files remain.
- Confirmed `./lars/loongarch/instructions` has no remaining `.class` files.
- Confirmed `Lars.jar` still exists.

## Key Notes

After `make clean`, run `make all` to regenerate classes or `make Lars.jar` to rebuild the jar. Running `make Lars.jar` will compile classes again as an intermediate step.
