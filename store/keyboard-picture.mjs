#!/usr/bin/env node
// The store picture of the snippet keyboard, 1080 x 1920, in the frame of the other pictures of the `play` branch.
//   PLAYWRIGHT=<playwright-core folder> node store/keyboard-picture.mjs <folder of pics-<language>/board.png> <out>
// The screens come from the pictures run (Pictures#board); the line above the phone is the app's own (board_title).
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url)), [pics, out] = process.argv.slice(2);
const { chromium } = await import(pathToFileURL(path.join(process.env.PLAYWRIGHT ?? `${process.env.HOME}/.founden-tools/node_modules/playwright-core`, 'index.mjs')).href);
// Our language: where Android keeps its words, and the store's own codes for it.
const PLACES = {
  en: ['', 'en-US', 'en-GB', 'en-CA', 'en-AU'], de: ['de', 'de-DE'], fr: ['fr', 'fr-FR', 'fr-CA'], es: ['es', 'es-ES', 'es-419', 'es-US'], it: ['it', 'it-IT'], nl: ['nl', 'nl-NL'],
  'pt-BR': ['pt-rBR', 'pt-BR'], 'pt-PT': ['pt-rPT', 'pt-PT'], ar: ['ar', 'ar'], he: ['iw', 'iw-IL'], cs: ['cs', 'cs-CZ'], da: ['da', 'da-DK'], el: ['el', 'el-GR'], fi: ['fi', 'fi-FI'], hu: ['hu', 'hu-HU'],
  id: ['in', 'id'], ja: ['ja', 'ja-JP'], ko: ['ko', 'ko-KR'], nb: ['nb', 'no-NO'], pl: ['pl', 'pl-PL'], ro: ['ro', 'ro'], ru: ['ru', 'ru-RU'], sv: ['sv', 'sv-SE'], th: ['th', 'th'], tr: ['tr', 'tr-TR'],
  uk: ['uk', 'uk'], vi: ['vi', 'vi'], 'zh-CN': ['zh-rCN', 'zh-CN'], 'zh-TW': ['zh-rTW', 'zh-TW'],
};
const line = (dir) => fs.readFileSync(path.join(here, '../app/src/main/res', dir ? `values-${dir}` : 'values', 'strings.xml'), 'utf8').match(/name="board_title">(.*?)</)[1].replaceAll("\\'", "'");
const html = (lang, words, screen) => `<!doctype html><html lang="${lang}" dir="${['ar', 'he'].includes(lang) ? 'rtl' : 'ltr'}"><meta charset="utf-8"><style>
body{margin:0;width:1080px;height:1920px;background:#faebe8;overflow:hidden;position:relative;font-family:"Avenir Next","Hiragino Sans","PingFang SC","Apple SD Gothic Neo",Thonburi,"Geeza Pro","Arial Hebrew",sans-serif}
h1{position:absolute;inset:0 60px auto;height:350px;margin:0;display:flex;align-items:center;justify-content:center;text-align:center;font-size:80px;line-height:1.1;font-weight:700;letter-spacing:-.02em;color:#1b1716;text-wrap:balance}
h1:lang(ar),h1:lang(he),h1:lang(th),h1:lang(ja),h1:lang(ko),h1:lang(zh-CN),h1:lang(zh-TW){letter-spacing:0;line-height:1.2;font-size:76px}
h1:lang(el),h1:lang(he),h1:lang(ru),h1:lang(uk),h1:lang(vi){font-family:"Avenir Next World",system-ui,sans-serif;font-size:76px;font-weight:700}
h1:lang(zh-CN){font-family:"PingFang SC",sans-serif}
h1:lang(zh-TW){font-family:"PingFang TC",sans-serif}
h1:lang(ja),h1:lang(zh-CN),h1:lang(zh-TW){word-break:auto-phrase}
div{position:absolute;top:350px;left:50%;transform:translateX(-50%);border:14px solid #1b1716;border-radius:62px;overflow:hidden;box-shadow:0 24px 60px rgba(120,40,25,.14);height:1492px}
img{display:block;height:1492px;border-radius:48px}
p{position:absolute;inset:0 0 auto;height:76px;margin:0;padding:0 44px;box-sizing:border-box;display:flex;align-items:center;gap:8px;background:#fff;font:500 23px/1 Roboto,system-ui;color:#5c5c60}
p b{font-weight:500;margin-inline-end:auto}
</style><h1>${words}</h1><div><img src="${screen}"><p><b>9:41</b><svg width="30" height="24" viewBox="0 0 30 24"><path fill="#5c5c60" d="M15 22 1 6.5a20 20 0 0 1 28 0z"/></svg><svg width="15" height="24" viewBox="0 0 15 24"><path fill="#5c5c60" d="M5 0h5v2.5h3.5A1.5 1.5 0 0 1 15 4v18.500a1.500 1.500 0 0 1-1.500 1.500h-12A1.500 1.500 0 0 1 0 22.500V4a1.500 1.500 0 0 1 1.500-1.500H5z"/></svg></p></div>`;
const browser = await chromium.launch({ executablePath: '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome', headless: true });
const todo = Object.keys(PLACES).filter((l) => fs.existsSync(path.join(pics, `pics-${l}`, 'board.png')));
await Promise.all([0, 1, 2].map(async () => {
  const page = await browser.newPage({ viewport: { width: 1080, height: 1920 } });
  for (let l; (l = todo.shift());) {
    const [dir, ...codes] = PLACES[l];
    await page.setContent(html(l, line(dir), `data:image/png;base64,${fs.readFileSync(path.join(pics, `pics-${l}`, 'board.png')).toString('base64')}`));
    await page.evaluate(() => Promise.all([document.fonts.ready, document.images[0].decode()]));
    if (await page.evaluate(() => { const r = document.createRange(); r.selectNodeContents(document.querySelector('h1')); const b = r.getBoundingClientRect(); return b.height > 270 || b.width > 965; })) console.log('! too long:', l);
    const shot = await page.screenshot({ type: 'jpeg', quality: 90 });
    for (const c of codes) { fs.mkdirSync(path.join(out, c), { recursive: true }); fs.writeFileSync(path.join(out, c, 'keyboard.jpg'), shot); }
  }
}));
await browser.close();
console.log(fs.readdirSync(out).length, 'store languages');
