#!/usr/bin/env node
// H3.1 verification: a Hindi and a Tamil voice command parse to the same intent as English, the
// spoken reply comes back in that language, the high-risk gate still holds in Hindi, and the
// assistant answers a Hindi question in Hindi.
//
//   node scripts/verify-h3-voice.mjs
//   node scripts/verify-h3-voice.mjs --api https://api.squamed-2.opraiz.com/api/v1

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, arg, i, all) => {
    if (arg.startsWith('--')) acc.push([arg.slice(2), all[i + 1]?.startsWith('--') ? 'true' : all[i + 1] ?? 'true']);
    return acc;
  }, []),
);

const API = (args.api ?? 'https://api.squamed-2.opraiz.com/api/v1').replace(/\/$/, '');
const results = [];

async function call(token, method, path, body) {
  const response = await fetch(`${API}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
    signal: AbortSignal.timeout(180_000),
  });
  const json = await response.json().catch(() => null);
  if (!response.ok) throw new Error(`${method} ${path} -> ${json?.error?.message ?? `HTTP ${response.status}`}`);
  return json?.data;
}

async function login(username, password = 'Demo@12345') {
  return (await call(null, 'POST', '/auth/login', { username, password })).accessToken;
}

function check(name, ok, detail) {
  results.push({ name, ok, detail });
  console.log(`  ${ok ? 'ok  ' : 'FAIL'} ${name}${detail ? ` — ${detail}` : ''}`);
}

const devanagari = /[\u0900-\u097F]/;
const tamil = /[\u0B80-\u0BFF]/;

async function main() {
  console.log(`H3.1 multilingual voice against ${API}`);
  const doctor = await login('doctor@demo.squamed.local');

  // Hindi navigation
  const hindi = await call(doctor, 'POST', '/ai/voice/commands', { transcript: 'वार्ड खोलो', locale: 'hi' });
  check(
    'Hindi command navigates',
    hindi.intent === 'navigate' && hindi.target === 'ipd',
    `${hindi.intent} -> ${hindi.target ?? '-'} | ${hindi.response}`,
  );
  check('Hindi reply is in Devanagari', devanagari.test(String(hindi.response ?? '')), String(hindi.response ?? '').slice(0, 60));

  // Tamil navigation
  const tamilCommand = await call(doctor, 'POST', '/ai/voice/commands', { transcript: 'வார்டு திற', locale: 'ta' });
  check(
    'Tamil command navigates',
    tamilCommand.intent === 'navigate' && tamilCommand.target === 'ipd',
    `${tamilCommand.intent} -> ${tamilCommand.target ?? '-'} | ${tamilCommand.response}`,
  );
  check('Tamil reply is in Tamil', tamil.test(String(tamilCommand.response ?? '')), String(tamilCommand.response ?? '').slice(0, 60));

  // The high-risk gate is language-independent
  const risky = await call(doctor, 'POST', '/ai/voice/commands', { transcript: 'दवा दो', locale: 'hi' });
  check(
    'high-risk Hindi command still needs the approval UI',
    risky.intent === 'high_risk_action' && risky.voiceApprovalAllowed === false,
    `${risky.intent} voiceApproval=${risky.voiceApprovalAllowed}`,
  );

  // The assistant answers in Hindi
  const reply = await call(doctor, 'POST', '/ai/chat', {
    locale: 'hi',
    messages: [{ role: 'user', content: 'वार्ड में कितने मरीज़ भर्ती हैं?' }],
  });
  check('Hindi chat answers', Boolean(reply?.reply), String(reply?.reply ?? '').slice(0, 70));
  check('Hindi chat reply is in Devanagari', devanagari.test(String(reply?.reply ?? '')), String(reply?.reply ?? '').slice(0, 70));

  const failed = results.filter((r) => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} checks passed`);
  if (failed.length > 0) process.exitCode = 1;
}

main().catch((error) => {
  console.error(`verify aborted: ${error.message}`);
  process.exitCode = 1;
});
