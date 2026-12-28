---
name: build-verify
description: "Run the standard FrontEnd/client verification (npm run lint, npm run build) to sanity-check code after changes. Use whenever code is updated and needs a quick quality gate."
---

# Build & Verify (FrontEnd/client)

Use this skill to quickly validate the React/Vite frontend after making code changes.

## When to use
- After editing frontend code to confirm it still builds and lints.
- Before sharing a branch or handing off work.

## Commands (run from repo root)
1) `cd FrontEnd/client`
2) `npm run lint`
3) `npm run build`

## One-shot script (preferred)
- Run `powershell -ExecutionPolicy Bypass -File FrontEnd/.codex/skills/build-verify/scripts/run-check.ps1`
- The script:
  - Switches to `FrontEnd/client`
  - Runs `npm run lint`
  - Runs `npm run build`
  - Exits non-zero on first failure

## Notes
- Requires dependencies installed (`npm install` in `FrontEnd/client`).
- Keep outputs concise when reporting back: include failing command and key error lines.
