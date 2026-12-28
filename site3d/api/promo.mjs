// The promo downloads page at /promo, behind one shared password. Its files are in ../promo-locked, encrypted by
// tools/promo_page/lock.mjs, because this repository is public. Set in Vercel, never here: PROMO_PASSWORD (12+ characters)
// and PROMO_KEY (from lock.mjs). A new password signs everyone out.
import { createDecipheriv, createHmac, timingSafeEqual } from 'node:crypto'
import { readFile } from 'node:fs/promises'
import { join } from 'node:path'

const DAYS = 30, COOKIE = 'promo'
const PRIVATE = { 'Cache-Control': 'private, no-store', 'X-Robots-Tag': 'noindex, nofollow' }
const mac = (key, text) => createHmac('sha256', key).update(text).digest()
const setup = () => {
  const password = process.env.PROMO_PASSWORD || '', key = (process.env.PROMO_KEY || '').trim()
  return password.length >= 12 && /^[0-9a-f]{64}$/.test(key) ? { password, key: Buffer.from(key, 'hex') } : null
}
const sign = (s, until) => mac(mac(s.key, `session:${s.password}`), String(until)).toString('hex')
const same = (s, a, b) => timingSafeEqual(mac(s.key, a), mac(s.key, b))   // equal lengths, so the time tells nothing

function signedIn(request, s) {
  const m = (request.headers.get('cookie') || '').match(/(?:^|;\s*)promo=(\d{1,15})\.([0-9a-f]{64})(?:;|$)/)
  return !!m && Number(m[1]) > Date.now() && same(s, m[2], sign(s, m[1]))
}
async function open(name, s) {
  const b = await readFile(join(process.cwd(), 'promo-locked', `${name}.enc`))
  const d = createDecipheriv('aes-256-gcm', s.key, b.subarray(0, 12)).setAAD(Buffer.from(name)).setAuthTag(b.subarray(12, 28))
  return Buffer.concat([d.update(b.subarray(28)), d.final()])
}
const html = (body, status = 200, headers = {}) => new Response(body, { status, headers: { 'Content-Type': 'text/html; charset=utf-8', ...PRIVATE, ...headers } })

const page = (title, body) => `<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta name="robots" content="noindex,nofollow">
<title>${title}</title><link rel="icon" href="/mark.svg">
<style>
@font-face{font-family:"Plus Jakarta Sans";src:url(/fonts/plus-jakarta-sans.woff2) format("woff2");font-weight:200 800;font-display:swap}
:root{color-scheme:light dark;--bg:light-dark(#d3e6e4,#143331);--ink:light-dark(#12211f,#eaf3f1);--field:light-dark(#fff,#0c1716);--edge:light-dark(#4a5a57,#a9bbb7);--btn:light-dark(#175e5b,#8fd3cd);--on:light-dark(#fff,#0c1716);--bad:light-dark(#8f2414,#ffb09c)}
*{box-sizing:border-box;min-width:0}body{margin:0;min-height:100svh;display:grid;align-content:center;justify-content:center;grid-template-columns:minmax(0,400px);padding:32px 20px;background:var(--bg);color:var(--ink);font:16px/1.5 "Plus Jakarta Sans",system-ui,sans-serif}
.home{display:inline-flex;align-items:center;min-height:44px;margin-bottom:12px;color:inherit;font-weight:600;text-underline-offset:5px}
h1{margin:0 0 24px;font-size:clamp(32px,8vw,44px);line-height:1.05;letter-spacing:-.03em}p{margin:0}
form{display:grid;gap:8px}label{font-weight:700}.field{display:flex;gap:8px}
input{flex:1;min-height:48px;padding:10px 14px;border:1px solid var(--edge);border-radius:12px;background:var(--field);color:inherit;font:inherit}input[aria-invalid]{border:2px solid var(--bad)}
button{min-height:48px;padding:8px 20px;border:2px solid var(--btn);border-radius:24px;background:var(--btn);color:var(--on);font:inherit;font-weight:700;cursor:pointer}#show{background:none;color:var(--btn)}
form>button{margin-top:12px}button:hover{text-decoration:underline}:focus-visible{outline:3px solid var(--btn);outline-offset:3px}.bad{color:var(--bad);font-weight:600}
</style></head><body><main><a class="home" href="/">Adwam website</a><h1>Promo downloads</h1>${body}</main></body></html>`

const gate = wrong => page(wrong ? 'Wrong password, Adwam promo downloads' : 'Adwam promo downloads', `<form method="post" action="/promo">
<label for="pw">Password</label>
<div class="field"><input id="pw" name="password" type="password" autocomplete="current-password" autocapitalize="none" spellcheck="false" maxlength="200" required autofocus${wrong ? ' aria-invalid="true" aria-describedby="bad"' : ''}><button type="button" id="show" aria-label="Show password" hidden>Show</button></div>
${wrong ? '<p class="bad" id="bad" role="alert">That password is not right. Check it and try again.</p>' : ''}
<button>Open downloads</button></form>
<script>{const b=document.getElementById('show'),i=document.getElementById('pw');b.hidden=false;b.onclick=()=>{const s=i.type==='password';i.type=s?'text':'password';b.textContent=s?'Hide':'Show';b.setAttribute('aria-label',s?'Hide password':'Show password')}}</script>`)
const notReady = () => html(page('Adwam promo downloads', '<p>This page is not set up yet. It needs its password and key in Vercel, then a new deployment.</p>'), 503)

export async function GET(request) {
  const s = setup(); if (!s) return notReady()
  const url = new URL(request.url, 'https://adwam.hahostudio.id'), file = url.searchParams.get('file') || url.pathname.match(/^\/promo\/large\/(.+)$/)?.[1]
  if (!signedIn(request, s)) return file ? new Response('Password needed', { status: 401, headers: PRIVATE }) : html(gate(false), 200)
  if (!file) return html(await open('index.html', s))
  if (!/^[a-z0-9-]+\.webp$/.test(file)) return new Response('Not found', { status: 404, headers: PRIVATE })
  try { return new Response(await open(file, s), { headers: { ...PRIVATE, 'Content-Type': 'image/webp', 'Cache-Control': 'private, max-age=86400' } }) }
  catch (e) { if (e.code !== 'ENOENT') throw e; return new Response('Not found', { status: 404, headers: PRIVATE }) }
}

export async function POST(request) {
  const s = setup(); if (!s) return notReady()
  let given = ''
  try { given = String((await request.formData()).get('password') ?? '') } catch { /* not a form: a wrong password */ }
  if (!same(s, given, s.password)) { await new Promise(r => setTimeout(r, 800)); return html(gate(true), 401) }
  const until = Date.now() + DAYS * 864e5
  return new Response(null, { status: 303, headers: { ...PRIVATE, Location: '/promo', 'Set-Cookie': `${COOKIE}=${until}.${sign(s, until)}; Path=/promo; Max-Age=${DAYS * 86400}; HttpOnly; Secure; SameSite=Lax` } })
}
