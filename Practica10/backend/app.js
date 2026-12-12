import express from 'express';
import crypto from 'node:crypto';
import { readFileSync } from 'node:fs';

const ROLE_LEVEL = { guest: 0, member: 1 };
const USERS = {
  alumno: { password: 'alumno123', role: 'member' },
  invitado: { password: 'invitado123', role: 'guest' },
};
const TOKEN_TTL = 60 * 60 * 1000;
const SESSION_TTL = 15 * 60 * 1000;
const ID_RE = /^[A-Za-z0-9_-]{3,32}$/;

const rnd = (n = 16) => crypto.randomBytes(n).toString('hex');
const safeEq = (a, b) => {
  const x = Buffer.from(String(a ?? ''));
  const y = Buffer.from(String(b ?? ''));
  return x.length === y.length && crypto.timingSafeEqual(x, y);
};

export function createApp({ now = () => Date.now(), contentPath = new URL('./data/content.json', import.meta.url) } = {}) {
  const contents = JSON.parse(readFileSync(contentPath, 'utf8'));
  const tokens = new Map();
  const sessions = new Map();
  const app = express();
  app.use(express.json({ limit: '4kb' }));

  const sweep = () => {
    const t = now();
    for (const [k, v] of tokens) if (v.exp < t) tokens.delete(k);
    for (const [k, v] of sessions) if (v.exp < t) sessions.delete(k);
  };

  const auth = (req, res, next) => {
    sweep();
    const h = req.get('authorization') ?? '';
    const user = tokens.get(h.startsWith('Bearer ') ? h.slice(7) : '');
    if (!user) return res.status(401).json({ error: 'unauthorized' });
    req.user = user;
    next();
  };

  const canSee = (user, c) => ROLE_LEVEL[user.role] >= ROLE_LEVEL[c.requiredRole ?? 'guest'];
  const validId = (id) => ID_RE.test(String(id));

  app.post('/auth/login', (req, res) => {
    const { username, password } = req.body ?? {};
    const u = USERS[username];
    if (!u || !safeEq(u.password, password)) return res.status(401).json({ error: 'bad_credentials' });
    const token = rnd(24);
    tokens.set(token, { username, role: u.role, exp: now() + TOKEN_TTL });
    res.json({ token, role: u.role, username });
  });

  app.get('/content', auth, (req, res) => res.json(contents.filter((c) => canSee(req.user, c))));

  app.get('/content/:id', auth, (req, res) => {
    if (!validId(req.params.id)) return res.status(404).json({ error: 'not_found' });
    const c = contents.find((x) => x.id === req.params.id);
    if (!c) return res.status(404).json({ error: 'not_found' });
    if (!canSee(req.user, c)) return res.status(403).json({ error: 'forbidden' });
    res.json(c);
  });

  app.post('/sessions', (_req, res) => {
    sweep();
    const s = {
      id: rnd(6), tvToken: rnd(16), pairToken: rnd(16),
      owner: null, lastSeq: 0, version: 0, content: null, exp: now() + SESSION_TTL,
    };
    sessions.set(s.id, s);
    res.status(201).json({ sessionId: s.id, pairToken: s.pairToken, tvToken: s.tvToken, expiresAt: s.exp });
  });

  const getSession = (req, res) => {
    sweep();
    const s = sessions.get(req.params.id);
    if (!s) { res.status(404).json({ error: 'session_not_found' }); return null; }
    return s;
  };

  app.post('/sessions/:id/pair', auth, (req, res) => {
    const s = getSession(req, res);
    if (!s) return;
    if (!s.pairToken || !safeEq(s.pairToken, req.body?.pairToken)) return res.status(403).json({ error: 'invalid_pair_token' });
    s.owner = req.user.username;
    s.pairToken = null;
    s.version += 1;
    res.json({ ok: true });
  });

  app.post('/sessions/:id/select', auth, (req, res) => {
    const s = getSession(req, res);
    if (!s) return;
    if (s.owner !== req.user.username) return res.status(403).json({ error: 'not_paired' });
    const { contentId, seq } = req.body ?? {};
    if (!Number.isSafeInteger(seq)) return res.status(400).json({ error: 'bad_seq' });
    if (seq <= s.lastSeq) return res.status(409).json({ error: 'stale' });
    if (!validId(contentId)) return res.status(404).json({ error: 'not_found' });
    const c = contents.find((x) => x.id === contentId);
    if (!c) return res.status(404).json({ error: 'not_found' });
    if (!canSee(req.user, c)) return res.status(403).json({ error: 'forbidden' });
    s.lastSeq = seq;
    if (s.content?.id !== c.id) { s.content = c; s.version += 1; }
    res.json({ version: s.version });
  });

  app.get('/sessions/:id/state', (req, res) => {
    const s = getSession(req, res);
    if (!s) return;
    if (!safeEq(s.tvToken, req.get('x-tv-token'))) return res.status(401).json({ error: 'unauthorized' });
    res.json({ version: s.version, paired: s.owner !== null, content: s.content, by: s.owner });
  });

  return app;
}
