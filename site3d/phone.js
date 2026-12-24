// The pictures on the phone: loads the app's screens and paints them, for the live phone and for the flat one.
import { SEQ } from './screens/screens.js';
const pics = new Map();
const url = (lang, key, i) => `screens/${lang}/${key}${i == null ? '' : '-' + i}.webp`;
function load(u) {
  if (!pics.has(u)) {
    const im = new Image(); im.decoding = 'async'; im.src = u;
    pics.set(u, { im, ok: false, wait: im.decode().then(() => { pics.get(u).ok = true; }, () => pics.delete(u)) });
  }
  return pics.get(u).wait;
}
export const steps = (lang, key) => SEQ[lang][key]?.n || 1;
export const ready = (lang, key, i = 0) => Promise.all([load(url(lang, key)), SEQ[lang][key] && load(url(lang, key, i))]);
// the rest of a sequence, so that a finger can run through it
export const fill = (lang, key) => Promise.all(Array.from({ length: SEQ[lang][key]?.n || 0 }, (_, i) => load(url(lang, key, i))));
export function paint(c, w, h, lang, key, i = 0) {
  const a = pics.get(url(lang, key)); if (!a?.ok) return false;
  const k = w / 960, s = SEQ[lang][key];
  c.drawImage(a.im, 0, 0, w, h);
  if (s) {
    for (let d = 0; d < s.n; d++) for (const j of d ? [i - d, i + d] : [i]) {   // the nearest picture that is here
      const b = pics.get(url(lang, key, j)); if (b?.ok) { c.drawImage(b.im, s.box[0] * k, s.box[1] * k, s.box[2] * k, s.box[3] * k); return true; }
    }
  }
  return true;
}
