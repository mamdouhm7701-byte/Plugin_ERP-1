import { randomBytes, timingSafeEqual } from 'node:crypto';
import type { Response } from 'express';
import type { OAuthServerProvider, AuthorizationParams } from '@modelcontextprotocol/sdk/server/auth/provider.js';
import type { OAuthClientInformationFull, OAuthTokens, OAuthTokenRevocationRequest } from '@modelcontextprotocol/sdk/shared/auth.js';
import type { AuthInfo } from '@modelcontextprotocol/sdk/server/auth/types.js';
import { InvalidGrantError, InvalidTokenError, InvalidRequestError } from '@modelcontextprotocol/sdk/server/auth/errors.js';
import { Worker, WorkerError } from './worker.js';
import { existsSync, readFileSync, writeFileSync, renameSync, mkdirSync } from 'node:fs';
import { dirname } from 'node:path';

const secret = () => randomBytes(32).toString('base64url');
const now = () => Math.floor(Date.now() / 1000);
type Pending = { client: OAuthClientInformationFull; params: AuthorizationParams; expires: number; csrf: string };
type Code = Pending & { worker: Worker };
type Grant = { clientId: string; scopes: string[]; worker: Worker; expires: number; accessExpires: number; access: string; refresh: string };

export function normalizeDomain(domain: string): string {
  const url = new URL(domain.includes('://') ? domain : `https://${domain}`);
  if (url.protocol !== 'https:' || !/^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.plugin-erp\.com$/i.test(url.hostname)
      || url.username || url.password || url.port || url.search || !['', '/', '/#/login'].includes(url.pathname)) {
    throw new Error('اكتب دومين الشركة على plugin-erp.com');
  }
  return url.origin;
}

function validRedirect(value: string) {
  const url = new URL(value);
  return !url.hash && !url.username && !url.password && (
    (url.protocol === 'https:' && url.hostname === 'chatgpt.com'
      && (url.pathname === '/connector_platform_oauth_redirect' || url.pathname.startsWith('/connector/oauth/')))
    || (url.protocol === 'http:' && ['localhost', '127.0.0.1', '[::1]'].includes(url.hostname))
  );
}

export class ErpAuth implements OAuthServerProvider {
  private clients = new Map<string, OAuthClientInformationFull>();
  readonly pending = new Map<string, Pending>();
  private codes = new Map<string, Code>();
  private grants = new Set<Grant>();
  private cleanup: ReturnType<typeof setInterval>;
  readonly clientsStore = {
    getClient: (id: string) => this.clients.get(id),
    registerClient: (client: Omit<OAuthClientInformationFull, 'client_id' | 'client_id_issued_at'>) => {
      if (!client.redirect_uris.length || !client.redirect_uris.every(validRedirect)) throw new InvalidRequestError('Unsupported redirect URI');
      if (this.clients.size >= 1000) throw new InvalidRequestError('Registration capacity reached');
      const registered = { ...client, client_secret: undefined, token_endpoint_auth_method: 'none' as const,
        client_id: secret(), client_id_issued_at: now() };
      this.clients.set(registered.client_id, registered);
      if (this.clientsFile) {
        mkdirSync(dirname(this.clientsFile), { recursive: true });
        writeFileSync(this.clientsFile + '.tmp', JSON.stringify([...this.clients.values()]), { mode: 0o600 });
        renameSync(this.clientsFile + '.tmp', this.clientsFile);
      }
      return registered;
    },
  };

  constructor(readonly base: URL, private createWorker = () => new Worker(), private clientsFile?: string) {
    if (clientsFile && existsSync(clientsFile)) {
      const clients = JSON.parse(readFileSync(clientsFile, 'utf8')) as OAuthClientInformationFull[];
      for (const client of clients) this.clients.set(client.client_id, client);
    }
    this.cleanup = setInterval(() => this.expire(), 30_000);
    this.cleanup.unref();
  }

  async authorize(client: OAuthClientInformationFull, params: AuthorizationParams, res: Response) {
    if (params.resource?.href !== new URL('/mcp', this.base).href) throw new InvalidRequestError('The MCP resource is required');
    if (params.scopes?.some(scope => !['erp:read', 'erp:write'].includes(scope))) throw new InvalidRequestError('Unsupported scope');
    if (this.pending.size >= 100) throw new InvalidRequestError('Connection capacity reached');
    const id = secret();
    const csrf = secret();
    this.pending.set(id, { client, params, csrf, expires: now() + 300 });
    res.cookie('erp_connect', csrf, { httpOnly: true, secure: this.base.protocol === 'https:', sameSite: 'lax', maxAge: 300_000, path: '/connect' });
    res.redirect(`/connect?id=${id}`);
  }

  getPending(id: string, cookie: string | undefined): Pending {
    const pending = this.pending.get(id);
    const actual = Buffer.from(cookie ?? '');
    const expected = Buffer.from(pending?.csrf ?? '');
    if (!pending || pending.expires <= now() || actual.length !== expected.length || !timingSafeEqual(actual, expected))
      throw new InvalidRequestError('Connection expired. Start linking again.');
    return pending;
  }

  async connect(id: string, cookie: string | undefined, domain: string, username: string, password: string) {
    const pending = this.getPending(id, cookie);
    this.pending.delete(id); // Consume before awaiting to prevent duplicate submissions.
    if (this.grants.size + this.codes.size >= 10) throw new InvalidRequestError('Active account capacity reached');
    const worker = this.createWorker();
    try {
      await worker.call('login', { domain: normalizeDomain(domain), username, password });
      const code = secret();
      this.codes.set(code, { ...pending, worker, expires: now() + 60 });
      const redirect = new URL(pending.params.redirectUri);
      redirect.searchParams.set('code', code);
      if (pending.params.state) redirect.searchParams.set('state', pending.params.state);
      return redirect.href;
    } catch (error) {
      worker.close();
      if (error instanceof WorkerError) {
        const stage = /^[a-z_]+$/.test(error.stage) ? error.stage : 'connection';
        const failure = /^[A-Za-z]+$/.test(error.failureClass) ? error.failureClass : 'Error';
        throw new InvalidRequestError(`تعذر إكمال الربط (${stage}/${failure}). ابدأ الربط مجددًا بعد معالجة السبب.`);
      }
      throw new InvalidRequestError('تعذر تسجيل الدخول. راجع الدومين والحساب ثم ابدأ الربط مجددًا.');
    }
  }

  async challengeForAuthorizationCode(client: OAuthClientInformationFull, code: string) {
    return this.getCode(client, code).params.codeChallenge;
  }

  private getCode(client: OAuthClientInformationFull, code: string) {
    const record = this.codes.get(code);
    if (!record || record.client.client_id !== client.client_id || record.expires <= now()) throw new InvalidGrantError('Invalid code');
    return record;
  }

  async exchangeAuthorizationCode(client: OAuthClientInformationFull, code: string, _verifier?: string, redirectUri?: string, resource?: URL): Promise<OAuthTokens> {
    const record = this.getCode(client, code);
    if (redirectUri !== record.params.redirectUri || resource?.href !== record.params.resource?.href) throw new InvalidGrantError('Grant mismatch');
    this.codes.delete(code);
    const grant: Grant = { clientId: client.client_id, worker: record.worker, scopes: record.params.scopes ?? ['erp:read'],
      expires: now() + 8 * 3600, accessExpires: 0, access: '', refresh: '' };
    this.grants.add(grant);
    return this.rotate(grant);
  }

  private rotate(grant: Grant): OAuthTokens {
    grant.access = secret();
    grant.refresh = secret();
    grant.accessExpires = Math.min(now() + 3600, grant.expires);
    return { token_type: 'Bearer', access_token: grant.access, refresh_token: grant.refresh,
      expires_in: grant.accessExpires - now(), scope: grant.scopes.join(' ') };
  }

  async exchangeRefreshToken(client: OAuthClientInformationFull, token: string, scopes?: string[], resource?: URL) {
    const grant = [...this.grants].find(value => value.refresh === token && value.clientId === client.client_id && value.expires > now());
    if (!grant || resource?.href !== new URL('/mcp', this.base).href || scopes?.some(scope => !grant.scopes.includes(scope))) throw new InvalidGrantError('Invalid refresh grant');
    if (scopes) grant.scopes = scopes;
    return this.rotate(grant);
  }

  async verifyAccessToken(token: string): Promise<AuthInfo> {
    const grant = [...this.grants].find(value => value.access === token && value.accessExpires > now() && value.expires > now());
    if (!grant) throw new InvalidTokenError('Reconnect your ERP account');
    return { token, clientId: grant.clientId, scopes: grant.scopes, expiresAt: grant.accessExpires,
      resource: new URL('/mcp', this.base), extra: { worker: grant.worker } };
  }

  async revokeToken(client: OAuthClientInformationFull, request: OAuthTokenRevocationRequest) {
    for (const grant of this.grants) if (grant.clientId === client.client_id && [grant.access, grant.refresh].includes(request.token)) {
      grant.worker.close(); this.grants.delete(grant);
    }
  }

  private expire() {
    for (const [id, pending] of this.pending) if (pending.expires <= now()) this.pending.delete(id);
    for (const [id, code] of this.codes) if (code.expires <= now()) { code.worker.close(); this.codes.delete(id); }
    for (const grant of this.grants) if (grant.expires <= now()) { grant.worker.close(); this.grants.delete(grant); }
  }

  close() {
    clearInterval(this.cleanup);
    for (const code of this.codes.values()) code.worker.close();
    for (const grant of this.grants) grant.worker.close();
    this.codes.clear(); this.grants.clear(); this.pending.clear();
  }
}
