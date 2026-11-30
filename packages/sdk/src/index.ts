// 08.01: the third-party SDK. Generated operation map + a small fetch wrapper, so a developer can
// call the platform without hand-copying URLs. No runtime dependencies on purpose: an SDK that drags
// a dependency tree into a customer's app is an SDK they will not install.
import { operations } from './generated/operations';
import type { OperationId, OperationSpec } from './generated/operations';

export { operations };
export type { OperationId, OperationSpec };

export interface SdkConfig {
  /** Platform base URL, e.g. https://squamed.example.com (no trailing /api/v1). */
  baseURL: string;
  /** Called per request; return null to send an unauthenticated request. */
  getAccessToken?: () => string | null | Promise<string | null>;
  /** Called on a 401 so the host app can clear its session. */
  onUnauthorized?: () => void;
  /** Injectable for tests and for non-fetch runtimes. */
  fetchImpl?: typeof fetch;
}

export interface CallOptions {
  /** Values for `{placeholders}` in the operation path. */
  pathParams?: Record<string, string | number>;
  /** Appended as the query string; undefined/null values are omitted. */
  query?: Record<string, string | number | boolean | Array<string | number> | undefined | null>;
  body?: unknown;
  headers?: Record<string, string>;
}

export class ApiError extends Error {
  readonly status: number;
  readonly code?: string;
  readonly body: unknown;

  constructor(
    status: number,
    message: string,
    body: unknown,
    code?: string,
  ) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.body = body;
    this.code = code;
  }
}

export class SquamedSdk {
  private readonly config: SdkConfig;

  constructor(config: SdkConfig) {
    this.config = config;
  }

  operation(id: OperationId): OperationSpec {
    return operations[id];
  }

  /**
   * Calls an operation and returns the parsed response body. The platform wraps most responses in
   * `{ data: ... }`; this method returns that body as-is rather than guessing at the envelope.
   */
  async call<T = unknown>(id: OperationId, options: CallOptions = {}): Promise<T> {
    const spec = operations[id];
    const url = this.buildUrl(spec.path, options);
    const headers: Record<string, string> = { Accept: 'application/json', ...options.headers };
    const token = await this.config.getAccessToken?.();
    if (token) headers.Authorization = `Bearer ${token}`;
    const init: RequestInit = { method: spec.method.toUpperCase(), headers };
    if (options.body !== undefined) {
      headers['Content-Type'] = 'application/json';
      init.body = JSON.stringify(options.body);
    }

    const fetchImpl = this.config.fetchImpl ?? fetch;
    const response = await fetchImpl(url, init);
    if (response.status === 401) this.config.onUnauthorized?.();
    if (response.status === 204) return undefined as T;

    const text = await response.text();
    const parsed = text.length > 0 ? safeJson(text) : undefined;
    if (!response.ok) {
      const error = (parsed as { error?: { code?: string; message?: string } } | undefined)?.error;
      throw new ApiError(
        response.status,
        error?.message ?? `HTTP ${response.status}`,
        parsed,
        error?.code,
      );
    }
    return parsed as T;
  }

  private buildUrl(path: string, options: CallOptions): string {
    const resolved = path.replace(/\{([^}]+)\}/g, (_match, name: string) => {
      const value = options.pathParams?.[name];
      if (value === undefined) throw new Error(`MISSING_PATH_PARAM: ${name}`);
      return encodeURIComponent(String(value));
    });
    const query = new URLSearchParams();
    for (const [key, value] of Object.entries(options.query ?? {})) {
      if (value === undefined || value === null) continue;
      if (Array.isArray(value)) value.forEach((item) => query.append(key, String(item)));
      else query.append(key, String(value));
    }
    const qs = query.toString();
    return `${this.config.baseURL.replace(/\/+$/, '')}${resolved}${qs ? `?${qs}` : ''}`;
  }
}

function safeJson(text: string): unknown {
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}
