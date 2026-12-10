#!/usr/bin/env node
// Wraps the demo hostnames in Cloudflare Access so only invited hospitals get in.
//
//   node scripts/demo-access.mjs --emails a@hospital.com,b@hospital.com          # apply
//   node scripts/demo-access.mjs --emails ... --dry-run                          # show the calls only
//   node scripts/demo-access.mjs --list                                          # show the current app
//
// The demo is deliberately open until you run this: an allow-list would block the link you send to a
// hospital that is not on it yet.

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, arg, i, all) => {
    if (arg.startsWith('--')) acc.push([arg.slice(2), all[i + 1]?.startsWith('--') ? 'true' : all[i + 1] ?? 'true']);
    return acc;
  }, []),
);

const TOKEN = process.env.CLOUDFLARE_API_TOKEN;
const ACCOUNT = process.env.CLOUDFLARE_ACCOUNT_ID ?? '4e15812ef9050c3973a906ff4dbc386a';
const ZONE = process.env.CLOUDFLARE_ZONE_ID ?? 'd6ac919d80a67cb4bb47b63aee69e2c9';
const ZONE_NAME = process.env.CLOUDFLARE_ZONE_NAME ?? 'opraiz.com';
const HOSTS = ['squamed-2.opraiz.com', 'www.squamed-2.opraiz.com'];
const APP_NAME = 'SQUAMED demo';

if (!TOKEN) {
  console.error('set CLOUDFLARE_API_TOKEN');
  process.exit(1);
}

async function api(method, path, body) {
  const response = await fetch(`https://api.cloudflare.com/client/v4${path}`, {
    method,
    headers: { Authorization: `Bearer ${TOKEN}`, 'Content-Type': 'application/json' },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await response.text();
  let json = null;
  try {
    json = JSON.parse(text);
  } catch {
    /* not json */
  }
  if (!response.ok || json?.success === false) {
    throw new Error(`${method} ${path} -> ${response.status} ${text.slice(0, 200)}`);
  }
  return json.result;
}

async function main() {
  const existing = await api('GET', `/accounts/${ACCOUNT}/access/apps?per_page=100`);
  const app = (existing ?? []).find((item) => item.name === APP_NAME);
  console.log(app ? `existing app ${app.id} (${app.domain})` : 'no access app yet');

  if (args.list === 'true') {
    if (app) console.log(JSON.stringify(app, null, 2));
    return;
  }

  const emails = (args.emails ?? '')
    .split(',')
    .map((email) => email.trim())
    .filter(Boolean);
  if (emails.length === 0) {
    console.error('pass --emails a@hospital.com,b@hospital.com');
    process.exit(1);
  }

  const plan = [
    app ? `reuse app ${app.id}` : `POST /accounts/${ACCOUNT}/access/apps (${APP_NAME}, ${HOSTS.join(' + ')})`,
    `PUT  /accounts/${ACCOUNT}/access/apps/<id>/policies (allow ${emails.length} emails)`,
    'done: every other visitor gets the Access login page',
  ];
  console.log(plan.join('\n'));

  if (args['dry-run'] === 'true') {
    console.log('dry run: nothing was changed');
    return;
  }

  let application = app;
  if (!application) {
    application = await api('POST', `/accounts/${ACCOUNT}/access/apps`, {
      name: APP_NAME,
      domain: HOSTS[0],
      type: 'self_hosted',
      session_duration: '24h',
      allowed_idps: [],
      auto_redirect_to_identity: false,
    });
    console.log(`created app ${application.id}`);
  }

  const policy = await api('POST', `/accounts/${ACCOUNT}/access/apps/${application.id}/policies`, {
    name: 'Invited hospitals',
    decision: 'allow',
    include: emails.map((email) => ({ email: { email } })),
  });
  console.log(`created policy ${policy.id} for ${emails.length} emails`);
  console.log('Access is on. Add a hospital by re-running with the full email list.');
  console.log(`zone ${ZONE_NAME} (${ZONE}) unchanged`);
}

main().catch((error) => {
  console.error('access setup failed:', error.message);
  process.exit(1);
});
