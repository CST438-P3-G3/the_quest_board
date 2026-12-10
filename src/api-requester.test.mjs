import assert from 'node:assert/strict';
import test from 'node:test';
import { createApiRequester } from './api-requester.mjs';

function requester({ token = 'test-token', response, clearToken = async () => {} } = {}) {
  const calls = [];
  const request = createApiRequester({
    getAccessToken: async () => token,
    clearAccessToken: clearToken,
    getApiBaseUrl: () => 'https://api.example.test/',
    fetchImpl: async (url, init) => {
      calls.push({ url, init });
      return response ?? new Response('[]', { status: 200, headers: { 'Content-Type': 'application/json' } });
    },
  });
  return { request, calls };
}

test('sends organization requests with the stored bearer token', async () => {
  const { request, calls } = requester();

  await request('/organizations');

  assert.equal(calls[0].url, 'https://api.example.test/organizations');
  assert.equal(calls[0].init.headers.Authorization, 'Bearer test-token');
  assert.equal(calls[0].init.headers.Accept, 'application/json, application/problem+json');
});

test('returns an empty organization list unchanged', async () => {
  const { request } = requester();

  assert.deepEqual(await request('/organizations'), []);
});

test('sends organization creation data as authenticated JSON', async () => {
  const created = { id: 'organization-id', name: 'Quest Group', role: 'OWNER' };
  const { request, calls } = requester({
    response: new Response(JSON.stringify(created), { status: 201, headers: { 'Content-Type': 'application/json' } }),
  });

  assert.deepEqual(await request('/organizations', {
    method: 'POST',
    body: JSON.stringify({ name: 'Quest Group', description: '' }),
  }), created);
  assert.equal(calls[0].init.method, 'POST');
  assert.equal(calls[0].init.headers['Content-Type'], 'application/json');
  assert.deepEqual(JSON.parse(calls[0].init.body), { name: 'Quest Group', description: '' });
});

test('rejects requests when there is no stored token', async () => {
  const { request, calls } = requester({ token: null });

  await assert.rejects(request('/organizations'), /Please sign in again/);
  assert.equal(calls.length, 0);
});

test('clears an expired token when the API responds 401', async () => {
  let cleared = false;
  const { request } = requester({
    response: new Response(JSON.stringify({ title: 'Unauthorized' }), { status: 401 }),
    clearToken: async () => { cleared = true; },
  });

  await assert.rejects(request('/organizations'), /session expired/i);
  assert.equal(cleared, true);
});

test('returns Problem Details for invalid organization input', async () => {
  const { request } = requester({
    response: new Response(JSON.stringify({ title: 'Bad Request', detail: 'Organization name is required.' }), { status: 400 }),
  });

  await assert.rejects(request('/organizations', { method: 'POST', body: '{}' }), /Organization name is required/);
});

for (const [status, body, expected] of [
  [403, { detail: 'Forbidden by policy.' }, /Forbidden by policy/],
  [404, { title: 'Not Found' }, /Not Found/],
  [500, null, /Request failed \(500\)/],
]) {
  test(`surfaces non-401 API failure ${status}`, async () => {
    const response = body
      ? new Response(JSON.stringify(body), { status })
      : new Response('internal server error', { status });
    const { request } = requester({ response });

    await assert.rejects(request('/organizations'), expected);
  });
}
