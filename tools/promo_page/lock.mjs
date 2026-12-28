// Encrypts a built downloads page for the website: node tools/promo_page/lock.mjs <page folder> <key file>. See README.md.
// The key file is made if it does not exist; keep it out of this public repo. AES-256-GCM: nonce, tag, data.
import { createCipheriv, createHmac, randomBytes } from 'node:crypto'
import { existsSync, mkdirSync, readFileSync, readdirSync, rmSync, writeFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { join } from 'node:path'

const [from, keyFile] = process.argv.slice(2), to = fileURLToPath(new URL('../../site3d/promo-locked/', import.meta.url))
if (!from || !keyFile) throw new Error('usage: lock.mjs <page folder> <key file>')
if (!existsSync(keyFile)) writeFileSync(keyFile, randomBytes(32).toString('hex') + '\n', { mode: 0o600 })
const key = Buffer.from(readFileSync(keyFile, 'utf8').trim(), 'hex')
if (key.length !== 32) throw new Error('the key must be 64 hex characters')

rmSync(to, { recursive: true, force: true }); mkdirSync(to)
const put = (name, data) => {   // the nonce comes from the content, so an unchanged file stays unchanged in git
  const nonce = createHmac('sha256', key).update(name + '\0').update(data).digest().subarray(0, 12)
  const c = createCipheriv('aes-256-gcm', key, nonce).setAAD(Buffer.from(name)), body = Buffer.concat([c.update(data), c.final()])
  writeFileSync(join(to, name + '.enc'), Buffer.concat([nonce, c.getAuthTag(), body]))
}
const large = readdirSync(join(from, 'large'))
const mail = '<a href="mailto:mail@hahostudio.id">mail@hahostudio.id</a></p>'
const page = readFileSync(join(from, 'index.html'), 'utf8').replaceAll('data-big="large/', 'data-big="/promo/large/').replace('<meta name="viewport"', '<meta name="robots" content="noindex,nofollow"><meta name="viewport"')
  .replace(mail, mail.replace('</p>', '<a href="/promo/logout">Sign out</a></p>'))
if (!page.includes('/promo/logout')) throw new Error('no place for Sign out')
if (page.split('/promo/large/').length - 1 !== large.length) throw new Error('large pictures and links do not match')
if (Buffer.byteLength(page) > 4.4e6) throw new Error('Vercel sends at most 4.5 MB')
put('index.html', Buffer.from(page)); for (const f of large) put(f, readFileSync(join(from, 'large', f)))
console.log('ok', large.length + 1, 'files')
