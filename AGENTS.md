# Instructions for this independent project

Read PROJECT_SPEC.md completely, then NEXT_CHAT_HANDOFF.md, docs/upstream.md,
docs/G0-ANDROID.md, docs/android-validation.md and docs/development-principles.md before continuing.
User instructions override old proposed details in the specification.

- Owner is ivanf197; this is independent of AndroXA. Never modify AndroXA,
  its mirrors, Actions, devices, fabrics or storage. Do not import its runtime.
- G0 is BLOCKED until target evidence proves the acceptance criteria. Until
  then, work on the standalone Android APK hosting original Matterbridge and its
  official example. The owner superseded the Termux deployment on 2026-11-30.
  No Mitsubishi implementation, plugin template or replacement Matter stack.
- Use original pinned Matterbridge and the official example. Do not hide a
  platform failure with network monkeypatches or platform forks.
- Do not dispatch Actions without a user instruction to run them. Run APK builds on GitHub with the Android G0 APK workflow and its granular caches.
- Reuse artifacts only from matching semantic inputs. Never equate cache hits,
  package installation or compile success with runtime test success.
- Apply the diagnostic and cumulative testing principles in development-principles.md.
- Before git writes, verify owner/repo/ref, inspect status and the remote head.
  Preserve concurrent edits; never force-push or rewrite history. Use a single
  coherent checkpoint and report its SHA/tree after a successful push.
- No publication, pairing reset, real cloud credentials in chat/artifacts, or
  live HVAC control without the relevant explicit authorization.
- Distinguish VERIFIED, PROPOSED, UNKNOWN and BLOCKED. Record command, version,
  environment, result and limits. An exit code of zero is insufficient: original
  Matterbridge 3.11.5 returned zero after a startup error in the restricted host.
- Keep handoff documentation current so a new chat can resume with a short prompt.

Upstream template agent rules describe that upstream repository; its maintainer's
personal git authorization procedure is not copied into this project. Follow
this project's user instructions and verified build scripts when a template is
adopted after G0.
