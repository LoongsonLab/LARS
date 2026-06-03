# Repository Guidelines

## Project Structure & Module Organization

This repository contains LARS, a LoongArch assembler and runtime simulator. Java source lives under `lars/`, with major modules in `lars/assembler/`, `lars/loongarch/`, `lars/simulator/`, `lars/tools/`, `lars/venus/`, and `lars/web/`. `Lars.java` is the desktop launcher; `lars/web/ApiServer.java` provides the HTTP API.

The static web frontend is in `front_end/`: `index.html`, `styles.css`, `js/`, and `images/`. Shared resources and configuration files are at the repository root, including `PseudoOps.txt`, `Config.properties`, `Syscall.properties`, and datapath XML files. Documentation is in `docs/` and `help/`. Assembly samples are in `test/` and `test64/`.

## Build, Test, and Development Commands

- `make all`: compile all `*.java` files with `javac -Xlint:unchecked -Xlint:deprecation`.
- `make Lars.jar`: compile and package `Lars.jar`.
- `make run`: run the packaged simulator with `java -jar Lars.jar`.
- `java -jar Lars.jar`: run the existing checked-in jar.

There is no npm or Gradle workflow for the frontend; open `front_end/index.html` directly or serve it with a simple local static server when testing browser behavior.

## Coding Style & Naming Conventions

Use Java package structure that matches directory layout. Keep class names in `PascalCase`, methods and fields in `camelCase`, and constants in `UPPER_SNAKE_CASE` where applicable. Existing code mixes legacy MARS style with newer 4-space indentation; prefer 4 spaces for new Java and JavaScript. Keep frontend modules focused by feature, following names such as `api.js`, `actions.js`, and `registers.js`.

When changing instruction behavior, update the relevant LoongArch instruction, hardware, assembler, and resource definitions together.

## Testing Guidelines

No formal JUnit suite is present. Use `make all` as the minimum compile check. Validate simulator changes manually with focused assembly programs from `test/` and `test64/`, for example `test64/add.d.asm` or `test/branch/beq.asm`. Add new `.asm` samples near related cases when adding instructions, syscalls, exceptions, or 64-bit support.

## Commit & Pull Request Guidelines

Git history is not available in this workspace, so use clear, imperative subjects such as `Add 64-bit load test` or `Fix web register snapshot`. Keep each commit scoped to one behavior or module.

Pull requests should include a concise description, touched areas, compile result (`make all`), manual test cases run, and screenshots or short recordings for GUI/frontend changes. Link issues when available and call out changes to public APIs, instruction encodings, or root configuration files.

## Security & Configuration Tips

Do not commit secrets in `.env`. Treat root property files and XML datapath files as simulator configuration; review changes carefully because they affect packaging and runtime behavior.

## Agent-Specific Instructions

For each conversation, create or update a concise Markdown summary in `.history/` with a descriptive title, the user's request, files changed, and important decisions. When code or repository behavior changes, update this `AGENTS.md` with the relevant summary and key usage notes. At the start of every new session, ask whether to read `.history/` first to restore prior context before making changes.

## Recent Change Notes

- 2026-06-03: `lars/loongarch/instructions/InstructionSet.java` was expanded and corrected against `龙芯架构参考手册卷一.pdf` for base integer instructions through `CPUCFG`, including boundary-check memory, LL/SC, AM* atomic memory, CRC, barriers, and timer/config instructions. `lars/ProgramStatement.java` now treats `ONE_R_I21_TYPE` labels as PC-relative branches and splits 21-bit offsets as low 16 bits plus high 5 bits for `beqz/bnez`.
- 2026-06-03: `lars/venus/VenusUI.java` now shows the desktop Swing GUI by default while still starting the Web API server on `127.0.0.1:8080`. Use `java -Dlars.showGui=false -jar Lars.jar` only when a Web-only startup is desired.
- 2026-06-03: `Makefile` now has a working `make clean` target that removes Java `.class` files and common temporary files while keeping `Lars.jar`, then verifies the remaining `.class` count is zero; `make clear` remains as a compatibility alias for `clean`.
