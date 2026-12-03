const tokenPattern = /^[a-f0-9]{64}$/;
const headers = {
  'Content-Type': 'application/json; charset=utf-8',
  'Cache-Control': 'no-store',
  'Referrer-Policy': 'no-referrer',
  'X-Content-Type-Options': 'nosniff'
};
const reply = (data, status = 200) => Response.json(data, {status, headers});
const hex = bytes => Array.from(bytes, byte => byte.toString(16).padStart(2, '0')).join('');
const digest = async token => hex(new Uint8Array(
  await crypto.subtle.digest('SHA-256', new TextEncoder().encode(token))
));
const now = () => Math.floor(Date.now() / 1000);

async function trackingBody(request) {
  if (request.headers.get('Origin') !== new URL(request.url).origin ||
      request.headers.get('Content-Type')?.split(';')[0].trim().toLowerCase() !== 'application/json') {
    return reply({message: 'Same-origin JSON required'}, 403);
  }
  const reader = request.body?.getReader();
  if (!reader) return reply({message: 'Missing request body'}, 400);
  const buffer = new Uint8Array(512);
  let length = 0;
  try {
    for (;;) {
      const {value, done} = await reader.read();
      if (done) return JSON.parse(new TextDecoder().decode(buffer.subarray(0, length)));
      if (length + value.length > buffer.length) {
        await reader.cancel();
        return reply({message: 'Request too large'}, 413);
      }
      buffer.set(value, length);
      length += value.length;
    }
  } catch {
    return reply({message: 'Invalid request'}, 400);
  }
}

export async function ownerTracking(request, db) {
  const body = await trackingBody(request);
  if (body instanceof Response) return body;
  const {order_id: orderId, action} = body ?? {};
  if (typeof orderId !== 'string' || !orderId || orderId.length > 128 ||
      !['create', 'revoke'].includes(action)) {
    return reply({message: 'Invalid tracking request'}, 400);
  }
  if (action === 'revoke') {
    await db.prepare('DELETE FROM order_tracking WHERE order_id = ?').bind(orderId).run();
    return reply({ok: true});
  }
  const token = hex(crypto.getRandomValues(new Uint8Array(32)));
  const expiresAt = now() + 30 * 86400;
  const row = await db.prepare(`
    INSERT INTO order_tracking (order_id, token_hash, expires_at)
    SELECT id, ?, ? FROM orders WHERE id = ?
    ON CONFLICT(order_id) DO UPDATE SET
      token_hash = excluded.token_hash,
      expires_at = excluded.expires_at
    RETURNING order_id
  `).bind(await digest(token), expiresAt, orderId).first();
  if (!row) return reply({message: 'Sync this order before creating its tracking link'}, 404);
  const url = new URL('/track', request.url);
  url.hash = token;
  return reply({url: url.href});
}

export async function publicTracking(request, db) {
  const missing = () => reply({message: 'Tracking link is invalid or expired'}, 404);
  if (request.method !== 'POST') return reply({message: 'Method not allowed'}, 405);
  const body = await trackingBody(request);
  if (body instanceof Response) return body;
  const token = body?.token;
  if (typeof token !== 'string' || !tokenPattern.test(token)) return missing();
  if (!db) return reply({message: 'Tracking is temporarily unavailable'}, 503);
  try {
    const row = await db.prepare(`
      SELECT o.status FROM order_tracking t
      JOIN orders o ON o.id = t.order_id
      WHERE t.token_hash = ? AND t.expires_at > ?
    `).bind(await digest(token), now()).first();
    return row ? reply({status: row.status}) : missing();
  } catch {
    return reply({message: 'Tracking is temporarily unavailable'}, 503);
  }
}
