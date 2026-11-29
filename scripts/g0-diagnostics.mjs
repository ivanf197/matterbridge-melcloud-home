#!/usr/bin/env node
// G0 only: inspect the host and exercise local UDP socket operations.
// Does not read Matter storage, credentials, environment variables or MACs.
import os from 'node:os';
import dgram from 'node:dgram';
import { execFileSync } from 'node:child_process';

const full = process.argv.includes('--addresses');
const errorInfo = (error) => ({
  code: error.code ?? 'ERROR',
  syscall: error.syscall ?? error.info?.syscall ?? null,
  errno: error.errno ?? error.info?.errno ?? null,
});
const checks = [];
function record(name, status, details = {}) {
  checks.push({ name, status, ...details });
}
function property(name) {
  try { return execFileSync('/system/bin/getprop', [name], { encoding: 'utf8', timeout: 1500 }).trim(); }
  catch { return null; }
}
const report = {
  at: new Date().toISOString(),
  scope: 'LOCAL_SOCKET_PREFLIGHT_ONLY; not discovery, commissioning, CASE or G0 PASS',
  runtime: { node: process.version, platform: process.platform, arch: process.arch },
  android: Object.fromEntries([
    'ro.product.manufacturer', 'ro.product.model', 'ro.build.version.release',
    'ro.build.version.sdk', 'ro.product.cpu.abilist',
  ].map((name) => [name, property(name)])),
  interfaces: [], checks,
};
try { report.memoryMiB = { total: Math.round(os.totalmem() / 1048576), free: Math.round(os.freemem() / 1048576) }; }
catch (error) { record('memory', 'UNKNOWN', errorInfo(error)); }
let interfaces;
try {
  interfaces = os.networkInterfaces();
  report.interfaces = Object.entries(interfaces).map(([name, entries]) => ({
    name,
    addresses: (entries ?? []).map(({ family, address, scopeid, internal }) => ({
      family, internal, scopeid: scopeid ?? null,
      linkLocal: family === 'IPv6' && /^fe[89ab]/i.test(address),
      ...(full ? { address } : {}),
    })),
  }));
  record('os.networkInterfaces', 'PASS');
} catch (error) { record('os.networkInterfaces', 'FAIL', errorInfo(error)); }

// Each socket closes on success, error or deadline. No payloads are transmitted.
function socketCheck(name, type, port, membership, networkInterface) {
  return new Promise((resolve) => {
    let socket;
    let finished = false;
    const finish = (status, details = {}) => {
      if (finished) return;
      finished = true;
      clearTimeout(timer);
      try { socket?.close(); } catch { /* Socket may not have bound. */ }
      record(name, status, details);
      resolve();
    };
    const timer = setTimeout(() => finish('FAIL', { code: 'TIMEOUT' }), 2000);
    try {
      socket = dgram.createSocket({ type, reuseAddr: port === 5353 });
      socket.on('error', (error) => finish('FAIL', errorInfo(error)));
      socket.bind(port, type === 'udp4' ? '0.0.0.0' : '::', () => {
        try {
          if (membership) socket.addMembership(membership, networkInterface);
          finish('PASS');
        } catch (error) { finish('FAIL', errorInfo(error)); }
      });
    } catch (error) { finish('FAIL', errorInfo(error)); }
  });
}
await socketCheck('udp4.bind.ephemeral', 'udp4', 0);
await socketCheck('udp6.bind.ephemeral', 'udp6', 0);
await socketCheck('udp4.bind.mdns5353', 'udp4', 5353);
await socketCheck('udp6.bind.mdns5353', 'udp6', 5353);
if (interfaces) {
  for (const [name, entries] of Object.entries(interfaces)) {
    const external = (entries ?? []).filter((entry) => !entry.internal);
    const ipv4 = external.find((entry) => entry.family === 'IPv4');
    const ipv6 = external.find((entry) => entry.family === 'IPv6' && /^fe[89ab]/i.test(entry.address));
    if (ipv4) await socketCheck(`udp4.join.mdns:${name}`, 'udp4', 5353, '224.0.0.251', ipv4.address);
    if (ipv6) await socketCheck(`udp6.join.mdns:${name}`, 'udp6', 5353, 'ff02::fb', `::%${name}`);
  }
  if (!report.interfaces.some((entry) => entry.addresses.some((address) => !address.internal && address.linkLocal))) {
    record('ipv6.linkLocal', 'FAIL', { code: 'NO_VISIBLE_LINK_LOCAL' });
  } else { record('ipv6.linkLocal', 'PASS'); }
} else {
  record('multicast.perInterface', 'BLOCKED', { code: 'NO_INTERFACE_INVENTORY' });
}
report.localPreflight = checks.some((check) => check.status === 'FAIL' || check.status === 'BLOCKED') ? 'FAIL' : 'PASS';
console.log(JSON.stringify(report, null, 2));
process.exitCode = report.localPreflight === 'PASS' ? 0 : 1;
