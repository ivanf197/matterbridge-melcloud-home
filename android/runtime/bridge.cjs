// Preserve the upstream CLI, including its shutdown and registration paths.
const path = require('node:path');
const entry = path.join(__dirname, 'node_modules/matterbridge/bin/matterbridge.js');
process.argv[1] = entry;

// stdout and stderr lead to the service's reader. Logging a stream error through
// Matterbridge would write to the same broken pipe from its exception handler.
let outputLost = false;
function stopOnOutputError() {
  if (outputLost) return;
  outputLost = true;
  process.once('exit', () => { process.exitCode = 74; });
  if (process.listenerCount('SIGTERM') === 0) process.exit(74);
  // Give the upstream handler time to flush storage even if logging fails again.
  setTimeout(() => process.exit(74), 6_000).unref();
  process.kill(process.pid, 'SIGTERM');
}
process.stdout.on('error', stopOnOutputError);
process.stderr.on('error', stopOnOutputError);
process.stdin.on('data', chunk => {
  if (chunk.toString().trim() === 'stop') process.kill(process.pid, 'SIGTERM');
});
// Emit liveness from the actual Node event loop. The host consumes this line privately.
if (process.argv.includes('--bridge')) {
  setInterval(() => process.stdout.write('G0_NODE_ALIVE\n'), 30_000).unref();
}
import(require('node:url').pathToFileURL(entry).href);
