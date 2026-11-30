// Preserve the upstream CLI, including its shutdown and registration paths.
const path = require('node:path');
const entry = path.join(__dirname, 'node_modules/matterbridge/bin/matterbridge.js');
process.argv[1] = entry;

// stdout and stderr lead to the service's reader. Logging a stream error through
// Matterbridge would write to the same broken pipe from its exception handler.
let outputLost = false;
function stopOnOutputError(stream, error) {
  if (outputLost) return;
  outputLost = true;
  // The stream that failed cannot carry the diagnostic back to Android.
  const marker = process.env.BRIDGE_OUTPUT_ERROR_FILE;
  if (marker) {
    try {
      require('node:fs').writeFileSync(marker,
        new Date().toISOString() + ' ' + stream + ' ' + (error.code === 'EPIPE' ? 'EPIPE' : 'OTHER'));
    } catch { /* Continue shutdown if the cache directory is unavailable. */ }
  }
  process.once('exit', () => { process.exitCode = 74; });
  if (process.listenerCount('SIGTERM') === 0) process.exit(74);
  // Give the upstream handler time to flush storage even if logging fails again.
  setTimeout(() => process.exit(74), 6_000).unref();
  process.kill(process.pid, 'SIGTERM');
}
process.stdout.on('error', error => stopOnOutputError('stdout', error));
process.stderr.on('error', error => stopOnOutputError('stderr', error));
process.stdin.on('data', chunk => {
  if (chunk.toString().trim() === 'stop') process.kill(process.pid, 'SIGTERM');
});
// Emit liveness from the actual Node event loop. The host consumes this line privately.
if (process.argv.includes('--bridge')) {
  setInterval(() => process.stdout.write('G0_NODE_ALIVE\n'), 30_000).unref();
}
import(require('node:url').pathToFileURL(entry).href);
