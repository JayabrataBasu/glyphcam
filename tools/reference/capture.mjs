// Screenshots the styled preview that ascii-magic.com shows any visitor for a locked style.
// Reference only: never bundle or commit the images. Do not unlock anything or read the site's code.
// Usage: node tools/reference/capture.mjs "Halftone" "Comic"   ("Ripple#2" = second tile of that name)
// With --before it saves the untouched picture of the same preview as <name>-before.png, many styles per page load.
// With --free it opens each named free style on test.png (or the picture in $PHOTO), as it starts, and saves the whole window as <name>-free.png.
// Needs: chromium on PATH, Node 22+.
import { spawn } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url)), out = join(here, 'out'), port = 9333;
const before = process.argv.includes('--before'), free = process.argv.includes('--free');
const names = process.argv.slice(2).filter((a) => !a.startsWith('--'));
if (!names.length) { console.error('give one or more style names'); process.exit(1); }
mkdirSync(out, { recursive: true });
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
// The blink settings make headless Chromium look like a desktop; without them the site serves its mobile layout.
const browser = spawn('chromium', ['--headless=new', `--remote-debugging-port=${port}`, `--user-data-dir=${join(here, '.profile')}`,
  '--window-size=1600,1000', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--no-first-run',
  '--blink-settings=primaryHoverType=2,availableHoverTypes=2,primaryPointerType=4,availablePointerTypes=4', 'about:blank'], { stdio: 'ignore' });
try {
  let page;
  for (let i = 0; i < 60 && !page; i++) {
    await sleep(500);
    try { page = (await (await fetch(`http://127.0.0.1:${port}/json`)).json()).find((t) => t.type === 'page'); } catch {}
  }
  const ws = new WebSocket(page.webSocketDebuggerUrl);
  await new Promise((r) => (ws.onopen = r));
  let id = 0; const waiting = {};
  ws.onmessage = (e) => { const m = JSON.parse(e.data); waiting[m.id]?.(m); delete waiting[m.id]; };
  const cdp = (method, params = {}) => new Promise((r) => { waiting[++id] = (m) => r(m.result); ws.send(JSON.stringify({ id, method, params })); });
  const js = async (expression) => (await cdp('Runtime.evaluate', { expression, returnByValue: true })).result.value;
  const mouse = (type, x, y) => cdp('Input.dispatchMouseEvent', { type, x, y, button: 'left', buttons: 1, clickCount: 1 });
  await cdp('DOM.enable');
  await cdp('Emulation.setDeviceMetricsOverride', { width: 1600, height: 1000, deviceScaleFactor: 1, mobile: false });

  const open = async () => {
    await cdp('Page.navigate', { url: 'https://www.ascii-magic.com/app' });
    await sleep(8000);
    const root = (await cdp('DOM.getDocument')).root.nodeId;
    const { nodeIds } = await cdp('DOM.querySelectorAll', { nodeId: root, selector: 'input[type=file]' });
    await cdp('DOM.setFileInputFiles', { nodeId: nodeIds[0], files: [process.env.PHOTO ?? join(here, 'test.png')] });
    await sleep(4000);
    await js(`document.querySelector('.crop-btn-cancel')?.click()`);
    await sleep(1000);
  };
  let fresh = false, closed = false;
  for (const arg of names) {
    const [name, nth = '1'] = arg.split('#');
    if ((!before && !free) || !fresh) await open();
    fresh = true;
    // The same style can be listed twice (featured row and category), so de-duplicate by element title and order of style.
    const found = await js(`(() => {
      const all = [...document.querySelectorAll('.ss-tile:not(.ss-tile--featured) .ss-tile__pick')]
        .filter((b) => b.title.replace(' — Pro effect', '') === ${JSON.stringify(name)});
      const b = all[${Number(nth) - 1}] ?? document.querySelector('.ss-tile__pick[title=' + ${JSON.stringify(JSON.stringify(name + ' — Pro effect'))} + ']');
      if (!b) return 0; b.click(); return all.length || 1; })()`);
    if (!found) { console.log(`${arg}: no tile with that name`); continue; }
    await sleep(free ? 3500 : 6000);
    if (free) {
      // The welcome window lies over the editor until its cross is clicked.
      if (!closed) {
        await mouse('mousePressed', 1131, 177);
        await mouse('mouseReleased', 1131, 177);
        closed = true;
        await sleep(1500);
      }
      const file = join(out, name.toLowerCase().replace(/[^a-z0-9]+/g, '-') + '-free.png');
      writeFileSync(file, Buffer.from((await cdp('Page.captureScreenshot', { format: 'png' })).data, 'base64'));
      console.log(`${arg}: ${file}`);
      continue;
    }
    const heading = await js(`document.body.innerText.match(/Unlock .* and \\d+ other effects/)?.[0] ?? null`);
    if (!heading) { fresh = false; console.log(`${arg}: no upgrade window (a free style?)`); continue; }
    // Drag the before/after divider fully left so the whole preview is styled.
    await mouse('mousePressed', 609, 500);
    const path = before ? [700, 760, 800, 809] : [500, 420, 360, 332];
    for (const x of path) await mouse('mouseMoved', x, 500);
    await mouse('mouseReleased', path.at(-1), 500);
    await sleep(1000);
    const { data } = await cdp('Page.captureScreenshot', { clip: { x: 331, y: 212, width: 479, height: 576, scale: 2 } });
    const file = join(out, `${arg.toLowerCase().replace(/[^a-z0-9]+/g, '-')}${before ? '-before' : ''}.png`);
    writeFileSync(file, Buffer.from(data, 'base64'));
    console.log(`${arg}: ${heading} (${found} tile(s)) -> ${file}`);
    if (before) {
      for (const type of ['keyDown', 'keyUp']) await cdp('Input.dispatchKeyEvent', { type, key: 'Escape', code: 'Escape', windowsVirtualKeyCode: 27 });
      await sleep(1000);
      if (await js(`/Unlock .* and \\d+ other effects/.test(document.body.innerText)`)) fresh = false;
    }
  }
  ws.close();
} finally {
  browser.kill();
}
