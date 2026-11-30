#!/usr/bin/env bash
set -euo pipefail
# Keep G0_ROOT identical on every start; it owns the test fabric identity.
g0_root="${G0_ROOT:-$HOME/matterbridge-g0}"
g0_cli="$g0_root/packages/node_modules/matterbridge/bin/matterbridge.js"
if [[ ! -f "$g0_cli" ]]; then
  printf '%s\n' 'Matterbridge is not installed. This developer-only smoke wrapper expects an existing local npm install.' >&2
  exit 2
fi
exec node "$g0_cli" --homedir "$g0_root/runtime" --nosudo "$@"
