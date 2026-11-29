# Instructions for this independent project

Read PROJECT_SPEC.md completely, then NEXT_CHAT_HANDOFF.md, docs/upstream.md,
docs/android-validation.md and docs/development-principles.md before continuing.
User instructions override old proposed details in the specification.

- Owner is ivanf197; this is independent of AndroXA. Never modify AndroXA,
  its mirrors, Actions, devices, fabrics or storage. Do not import its runtime.
- G0 is BLOCKED until target evidence proves the acceptance criteria. Until
  then, only research, documentation and minimal diagnostic tools. No Mitsubishi
  implementation, template scaffold, custom Matter stack or Android APK.
- Use original pinned Matterbridge and the official example. Do not hide a
  platform failure with network monkeypatches or platform forks.
- Do not dispatch Actions without a user instruction to run them. G0 has no
  workflow. Cheap local validation of diagnostic tools is permitted.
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
