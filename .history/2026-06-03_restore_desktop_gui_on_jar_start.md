# Restore Desktop GUI on Jar Start

## Summary

The user reported that after running `make Lars.jar`, launching `Lars.jar` only exposed the backend service at `127.0.0.1:8080` and did not show the desktop client window.

## Changes Made

- Inspected the jar entry point, `LarsLaunch`, and `VenusUI`.
- Found that `VenusUI` defaulted `lars.showGui` to `false`, so the Swing frame was created but hidden while the Web API server started.
- Changed `lars/venus/VenusUI.java` so the desktop GUI is visible by default.
- Kept Web-only startup available with `java -Dlars.showGui=false -jar Lars.jar`.
- Rebuilt `Lars.jar` with `make Lars.jar`.
- Updated `AGENTS.md` recent change notes.

## Validation

- `make Lars.jar` completed successfully.
- A jar launch attempt entered the GUI startup path, but this environment cannot connect to an X11 display, so the Swing window could not be visually verified here.

## Key Notes

- Normal desktop startup: `java -jar Lars.jar`.
- Web-only startup: `java -Dlars.showGui=false -jar Lars.jar`.
- The Web API still starts on `http://127.0.0.1:8080`.
