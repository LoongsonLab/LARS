# Repository Guidelines and History Policy

## Summary

The user asked for a repository contributor guide and then requested a persistent workflow for recording conversation summaries, code changes, and recovery context.

## User Requests

- Generate `AGENTS.md` as a concise contributor guide for this repository.
- Keep each conversation's summary in `.history/` with a suitable title.
- Record summaries of code changes, added file functionality, and key information in `AGENTS.md`.
- At the start of every new session, always ask whether to read prior session summaries first.

## Changes Made

- Added `AGENTS.md` with repository structure, build commands, coding style, testing guidance, PR guidance, and configuration notes.
- Added an `Agent-Specific Instructions` section to `AGENTS.md`.
- Created `.history/2026-06-03_repository_guidelines_and_history_policy.md` to record this conversation and the new workflow.
- Added a Codex memory note so future sessions should ask whether to read `.history/` before continuing.

## Key Notes

- This repository uses `AGENTS.md`; no separate `AGENT.md` file exists.
- `make all` is the minimum compile check.
- There is no formal JUnit test suite; assembly samples in `test/` and `test64/` are used for manual validation.
