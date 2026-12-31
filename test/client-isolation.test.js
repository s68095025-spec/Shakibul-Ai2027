const { test } = require('node:test');
const assert = require('node:assert/strict');
process.env.SUPABASE_URL = 'https://mock-project.supabase.co';
process.env.SUPABASE_PUBLISHABLE_KEY = 'test-publishable-key';
delete process.env.OWNER_TOKEN;
const core = require('../lib/core');

const ids = {
  'token-client-a-abcdefghijklmnopqrstuvwxyz': '11111111-1111-4111-8111-111111111111',
  'token-client-b-abcdefghijklmnopqrstuvwxyz': '22222222-2222-4222-8222-222222222222'
};
const profiles = Object.fromEntries(Object.values(ids).map(id => [id, { id, display_name: 'Client', preferred_language: 'bn', access_status: 'active', is_admin: false, trial_ends_at: '2099-01-01T00:00:00.000Z' }]));
const rows = new Map();
function response(data, status = 200) { return new Response(status === 204 ? null : JSON.stringify(data), { status, headers: { 'content-type': 'application/json' } }); }
async function request(token, method, url, body) {
  const req = { url, method, headers: { authorization: 'Bearer ' + token }, body };
  const res = { status: 0, headers: {}, body: '', writeHead(code, headers) { this.status = code; this.headers = headers; }, end(value) { this.body = value || ''; } };
  await core.handle(req, res);
  return { status: res.status, data: res.body ? JSON.parse(res.body) : null };
}

test('client data is isolated by verified Supabase user ID', async () => {
  const originalFetch = global.fetch;
  global.fetch = async (url0, options = {}) => {
    const url = new URL(url0);
    const token = String(options.headers?.authorization || '').replace(/^Bearer\\s+/, '');
    const userId = ids[token];
    if (url.pathname === '/auth/v1/user') return userId ? response({ id: userId, email: userId + '@example.test' }) : response({ message: 'invalid token' }, 401);
    if (url.pathname === '/rest/v1/profiles') return userId ? response([profiles[userId]]) : response([], 200);
    if (url.pathname === '/rest/v1/client_agent_state') {
      if (!userId) return response({ message: 'not authorized' }, 401);
      if (options.method === 'POST') {
        const payload = JSON.parse(options.body);
        rows.set(userId, { ...(rows.get(userId) || {}), ...payload });
        return response(null, 204);
      }
      const row = rows.get(userId);
      const col = url.searchParams.get('select');
      return response(row && Object.prototype.hasOwnProperty.call(row, col) ? [{ [col]: row[col] }] : []);
    }
    throw new Error('Unexpected mocked request: ' + url.href);
  };
  try {
    const tokenA = 'token-client-a-abcdefghijklmnopqrstuvwxyz';
    const tokenB = 'token-client-b-abcdefghijklmnopqrstuvwxyz';
    const add = await request(tokenA, 'POST', '/api/tasks', { text: 'Private task A' });
    assert.equal(add.status, 200);
    assert.equal(add.data.length, 1);
    const b = await request(tokenB, 'GET', '/api/tasks');
    assert.equal(b.status, 200);
    assert.deepEqual(b.data, []);
    const a = await request(tokenA, 'GET', '/api/tasks');
    assert.equal(a.status, 200);
    assert.equal(a.data[0].text, 'Private task A');
  } finally { global.fetch = originalFetch; }
});

test('pending clients can inspect their approval status but cannot use the agent API', async () => {
  const originalFetch = global.fetch;
  const token = 'token-client-a-abcdefghijklmnopqrstuvwxyz';
  const userId = ids[token];
  profiles[userId] = { ...profiles[userId], access_status: 'pending' };
  global.fetch = async (url0) => {
    const url = new URL(url0);
    if (url.pathname === '/auth/v1/user') return response({ id: userId, email: 'pending@example.test' });
    if (url.pathname === '/rest/v1/profiles') return response([profiles[userId]]);
    throw new Error('Unexpected mocked request: ' + url.href);
  };
  try {
    const session = await request(token, 'GET', '/api/client/session');
    assert.equal(session.status, 200);
    assert.equal(session.data.profile.access_status, 'pending');
    const denied = await request(token, 'GET', '/api/tasks');
    assert.equal(denied.status, 403);
  } finally { profiles[userId].access_status = 'active'; global.fetch = originalFetch; }
});
