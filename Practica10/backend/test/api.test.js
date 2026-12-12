import test from 'node:test';
import assert from 'node:assert/strict';
import { createApp } from '../app.js';

let clock = 1_000_000;
const server = createApp({ now: () => clock }).listen(0);
const base = `http://127.0.0.1:${server.address().port}`;
test.after(() => server.close());

const call = async (path, { method = 'GET', body, token, headers = {} } = {}) => {
  const r = await fetch(base + path, {
    method,
    headers: { 'content-type': 'application/json', ...(token ? { authorization: `Bearer ${token}` } : {}), ...headers },
    body: body ? JSON.stringify(body) : undefined,
  });
  return { status: r.status, json: await r.json().catch(() => null) };
};
const login = async (u, p) => (await call('/auth/login', { method: 'POST', body: { username: u, password: p } })).json;

test('login rejects bad credentials', async () => {
  const r = await call('/auth/login', { method: 'POST', body: { username: 'alumno', password: 'x' } });
  assert.equal(r.status, 401);
});

test('content requires auth, role and valid id', async () => {
  assert.equal((await call('/content/duck')).status, 401);
  const guest = await login('invitado', 'invitado123');
  assert.equal((await call('/content/cesiumman', { token: guest.token })).status, 403);
  assert.equal((await call('/content/nope', { token: guest.token })).status, 404);
  assert.equal((await call('/content/..%2Fetc', { token: guest.token })).status, 404);
  assert.equal((await call('/content/duck', { token: guest.token })).status, 200);
  const member = await login('alumno', 'alumno123');
  assert.equal((await call('/content/cesiumman', { token: member.token })).status, 200);
});

test('pairing, selection, stale and duplicate handling', async () => {
  const user = await login('alumno', 'alumno123');
  const other = await login('invitado', 'invitado123');
  const s = (await call('/sessions', { method: 'POST' })).json;
  const state = () => call(`/sessions/${s.sessionId}/state`, { headers: { 'x-tv-token': s.tvToken } });

  assert.equal((await call(`/sessions/${s.sessionId}/state`, { headers: { 'x-tv-token': 'bad' } })).status, 401);
  assert.equal((await call(`/sessions/${s.sessionId}/pair`, { method: 'POST', token: user.token, body: { pairToken: 'bad' } })).status, 403);
  assert.equal((await call(`/sessions/${s.sessionId}/pair`, { method: 'POST', token: user.token, body: { pairToken: s.pairToken } })).status, 200);
  assert.equal((await call(`/sessions/${s.sessionId}/pair`, { method: 'POST', token: other.token, body: { pairToken: s.pairToken } })).status, 403);
  assert.equal((await call(`/sessions/${s.sessionId}/select`, { method: 'POST', token: other.token, body: { contentId: 'duck', seq: 1 } })).status, 403);

  const sel = (contentId, seq) => call(`/sessions/${s.sessionId}/select`, { method: 'POST', token: user.token, body: { contentId, seq } });
  assert.equal((await sel('duck', 10)).status, 200);
  const v1 = (await state()).json.version;
  assert.equal((await sel('duck', 11)).status, 200);
  assert.equal((await state()).json.version, v1);
  assert.equal((await sel('box', 5)).status, 409);
  assert.equal((await sel('box', 12)).status, 200);
  assert.equal((await state()).json.content.id, 'box');
});

test('sessions expire', async () => {
  const s = (await call('/sessions', { method: 'POST' })).json;
  clock += 16 * 60 * 1000;
  const r = await call(`/sessions/${s.sessionId}/state`, { headers: { 'x-tv-token': s.tvToken } });
  assert.equal(r.status, 404);
});
