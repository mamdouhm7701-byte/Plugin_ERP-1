import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createServer } from 'node:http';
import { createHash, randomBytes } from 'node:crypto';

process.env.ERP_MCP_TEST = '1';
const { ErpAuth, normalizeDomain } = await import('../dist/auth.js');
const { createApp } = await import('../dist/server.js');

test('tenant validation pins credentials to a Plugin ERP HTTPS tenant', () => {
  assert.equal(normalizeDomain('binfares.plugin-erp.com'), 'https://binfares.plugin-erp.com');
  for (const value of ['http://binfares.plugin-erp.com', 'https://evil.com', 'https://a.plugin-erp.com.evil.com',
    'https://user:pass@a.plugin-erp.com', 'https://a.plugin-erp.com:444', 'https://127.0.0.1']) {
    assert.throws(() => normalizeDomain(value));
  }
});

test('OAuth discovery, login, PKCE, MCP tools, refresh rotation and revoke', async t => {
  const http = createServer();
  await new Promise(resolve => http.listen(0, '127.0.0.1', resolve));
  const base = new URL(`http://127.0.0.1:${http.address().port}`);
  const calls = [];
  const worker = { call: async (action, values) => {
    calls.push({ action, values });
    return { revision: 'example', text: 'Linked ERP screen', controls: [] };
  }, close() { this.closed = true; } };
  const auth = new ErpAuth(base, () => worker);
  const { app } = createApp(base, auth);
  http.on('request', app);
  t.after(() => { auth.close(); http.close(); http.closeAllConnections(); });
  const request = (path, options = {}) => fetch(new URL(path, base), { redirect: 'manual', ...options });
  const metadata = await (await request('/.well-known/oauth-protected-resource/mcp')).json();
  assert.equal(metadata.resource, new URL('/mcp', base).href);
  assert.equal((await request('/mcp', { method: 'POST' })).status, 401);
  const client = await (await request('/register', { method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ redirect_uris: ['http://127.0.0.1:9111/callback'], token_endpoint_auth_method: 'none' }) })).json();
  assert.ok(client.client_id);
  const verifier = randomBytes(32).toString('base64url');
  const authorize = new URL('/authorize', base);
  authorize.search = new URLSearchParams({ client_id: client.client_id, redirect_uri: client.redirect_uris[0],
    response_type: 'code', code_challenge_method: 'S256', code_challenge: createHash('sha256').update(verifier).digest('base64url'),
    resource: metadata.resource, scope: 'erp:read erp:write', state: 'client-state' });
  const begin = await request(authorize);
  assert.equal(begin.status, 302);
  const cookie = begin.headers.get('set-cookie').split(';')[0];
  const connect = begin.headers.get('location');
  assert.equal((await request(connect)).status, 400);
  const formResponse = await request(connect, { headers: { Cookie: cookie } });
  assert.equal(formResponse.headers.get('referrer-policy'), 'same-origin');
  const form = await formResponse.text();
  assert.match(form, /name="password" type="password"/);
  const id = new URL(connect, base).searchParams.get('id');
  const badCsrf = await request('/connect', { method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded', Cookie: cookie, Origin: 'https://evil.com' },
    body: new URLSearchParams({ id, domain: 'binfares.plugin-erp.com', username: 'test', password: 'private-test-value' }) });
  assert.equal(badCsrf.status, 403);
  for (const origin of [undefined, 'null']) {
    const headers = { 'Content-Type': 'application/x-www-form-urlencoded', Cookie: cookie };
    if (origin !== undefined) headers.Origin = origin;
    assert.equal((await request('/connect', { method: 'POST', headers,
      body: new URLSearchParams({ id, domain: 'binfares.plugin-erp.com', username: 'test', password: 'private-test-value' }) })).status, 403);
  }
  assert.equal(calls.length, 0);
  const signedIn = await request('/connect', { method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded', Cookie: cookie, Origin: base.origin },
    body: new URLSearchParams({ id, domain: 'binfares.plugin-erp.com', username: 'test', password: 'private-test-value' }) });
  assert.equal(signedIn.status, 303);
  const callback = new URL(signedIn.headers.get('location'));
  assert.equal(callback.searchParams.get('state'), 'client-state');
  const code = callback.searchParams.get('code');
  assert.equal(calls[0].action, 'login');
  const tokenRequest = values => request('/token', { method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' }, body: new URLSearchParams(values) });
  const grant = { grant_type: 'authorization_code', client_id: client.client_id, code,
    redirect_uri: client.redirect_uris[0], resource: metadata.resource, code_verifier: verifier };
  assert.equal((await tokenRequest({ ...grant, code_verifier: 'wrong-verifier-value'.repeat(4) })).status, 400);
  const tokens = await (await tokenRequest(grant)).json();
  assert.ok(tokens.access_token);
  assert.equal((await tokenRequest(grant)).status, 400);
  const rpc = async (method, token) => request('/mcp', { method: 'POST', headers: {
    'Content-Type': 'application/json', Accept: 'application/json, text/event-stream', Authorization: `Bearer ${token}` },
    body: JSON.stringify({ jsonrpc: '2.0', id: 1, method, params: {} }) });
  const tools = await (await rpc('tools/list', tokens.access_token)).text();
  assert.match(tools, /erp_inspect/);
  assert.match(tools, /erp_click/);
  assert.doesNotMatch(tools, /private-test-value/);
  const refreshed = await (await tokenRequest({ grant_type: 'refresh_token', client_id: client.client_id,
    refresh_token: tokens.refresh_token, resource: metadata.resource })).json();
  assert.ok(refreshed.access_token);
  assert.equal((await rpc('tools/list', tokens.access_token)).status, 401);
  assert.equal((await tokenRequest({ grant_type: 'refresh_token', client_id: client.client_id,
    refresh_token: tokens.refresh_token, resource: metadata.resource })).status, 400);
  await auth.revokeToken(client, { token: refreshed.access_token });
  assert.equal(worker.closed, true);
  assert.equal((await rpc('tools/list', refreshed.access_token)).status, 401);
});
