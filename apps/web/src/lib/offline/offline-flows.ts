/**
 * H3.2: the offline write surface. Only three flows may be queued and replayed - the medication round
 * (MAR), clinical notes, and the queue call - because each has a server-side idempotency key and a
 * clinical owner who can reconcile a duplicate. Everything else stays online-only on purpose.
 */

import { registerOfflineWriteRule } from './write-whitelist';

export const OFFLINE_READ_PATHS: RegExp[] = [
  /^\/queue\/board$/,
  /^\/nursing\/mar(\?.*)?$/,
  /^\/encounters\/[^/]+\/notes$/,
  /^\/patients(\?.*)?$/,
];

export function registerOfflineFlows(): void {
  registerOfflineWriteRule({ method: 'POST', pathPattern: /^\/nursing\/mar\/[^/]+\/(administer|omit)$/ });
  registerOfflineWriteRule({ method: 'POST', pathPattern: /^\/encounters\/[^/]+\/notes$/ });
  registerOfflineWriteRule({ method: 'POST', pathPattern: /^\/encounters\/notes\/[^/]+\/sign$/ });
  registerOfflineWriteRule({ method: 'PATCH', pathPattern: /^\/queue\/entries\/[^/]+\/[^/]+\/(call|start|complete)$/ });
  registerOfflineWriteRule({ method: 'POST', pathPattern: /^\/queue\/entries\/call-next$/ });
}
