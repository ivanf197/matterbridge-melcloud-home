// Preserve the upstream CLI, including its shutdown and registration paths.
const path = require('node:path');
const entry = path.join(__dirname, 'node_modules/matterbridge/bin/matterbridge.js');
process.argv[1] = entry;
process.stdin.on('data', chunk => {
  if (chunk.toString().trim() === 'stop') process.kill(process.pid, 'SIGTERM');
});
import(require('node:url').pathToFileURL(entry).href);
