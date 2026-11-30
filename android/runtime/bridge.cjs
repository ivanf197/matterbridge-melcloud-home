// Preserve the upstream CLI, including its shutdown and registration paths.
const path = require('node:path');
const entry = path.join(__dirname, 'node_modules/matterbridge/bin/matterbridge.js');
process.argv[1] = entry;
process.stdin.on('data', chunk => {
  if (chunk.toString().trim() === 'stop') process.kill(process.pid, 'SIGTERM');
});
// Emit liveness from the actual Node event loop. The host consumes this line privately.
if (process.argv.includes('--bridge')) {
  setInterval(() => process.stdout.write('G0_NODE_ALIVE\n'), 30_000).unref();
}
import(require('node:url').pathToFileURL(entry).href);
