// 用本机 Edge 的 DevTools 协议给 trip.html 的「主题大卡」截图，验证卡片比例/图片加载/选中态
// 用法：node cdp_trip_shots.js [outDir]
const { spawn } = require('child_process');
const fs = require('fs'), path = require('path'), os = require('os'), http = require('http');
const outDir = process.argv[2] || path.join(__dirname, 'cdp_trip_shots');
const EDGE = process.env.EDGE || ['C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe','C:/Program Files/Microsoft/Edge/Application/msedge.exe'].find(fs.existsSync);
const PORT = 20000 + Math.floor(Math.random()*2000);
const profile = fs.mkdtempSync(path.join(os.tmpdir(), 'edge-trip-'));
const sleep = ms => new Promise(r => setTimeout(r, ms));
const getJSON = url => new Promise((res, rej) => http.get(url, r => { let d=''; r.on('data', c => d+=c); r.on('end', () => { try{res(JSON.parse(d));}catch(e){rej(e);} }); }).on('error', rej));
(async () => {
  const proc = spawn(EDGE, ['--headless=new', `--remote-debugging-port=${PORT}`, `--user-data-dir=${profile}`, '--window-size=1100,1200', '--hide-scrollbars', '--force-device-scale-factor=1', '--no-first-run', '--disable-gpu', '--no-sandbox', 'about:blank'], { stdio: 'ignore' });
  let targets;
  for (let i=0;i<80;i++){ try { targets = await getJSON(`http://127.0.0.1:${PORT}/json/list`); if (targets && targets.length) break; } catch(e){} await sleep(300); }
  if (!targets || !targets.length) { console.error('Edge DevTools 端口未就绪'); process.exit(1); }
  const page = targets.find(t => t.type === 'page');
  const ws = new WebSocket(page.webSocketDebuggerUrl); await new Promise(r => ws.addEventListener('open', r));
  let id = 0; const waiters = new Map();
  ws.addEventListener('message', ev => { const m = JSON.parse(ev.data); if (m.id && waiters.has(m.id)) { waiters.get(m.id)(m); waiters.delete(m.id); } });
  const send = (method, params={}) => new Promise(res => { const i = ++id; waiters.set(i, res); ws.send(JSON.stringify({id:i, method, params})); });
  const evalJS = async expr => { const r = await send('Runtime.evaluate', {expression: expr, awaitPromise: true, returnByValue: true}); return r.result && r.result.result ? r.result.result.value : null; };
  await send('Emulation.setDeviceMetricsOverride', {width: 1100, height: 1200, deviceScaleFactor: 1, mobile: false});
  await send('Page.enable'); await send('Runtime.enable');
  await send('Page.navigate', {url: 'http://127.0.0.1:8080/trip.html?shots=1'});
  await sleep(1200);
  await evalJS("document.querySelector('#next1').click(); 'ok'");
  await sleep(500);
  await evalJS("document.querySelectorAll('[data-pref]')[0].click(); document.querySelectorAll('[data-pref]')[1].click(); document.querySelectorAll('[data-pref]')[3].click(); 'ok'");
  await sleep(1500);
  const info = await evalJS(`(() => {
    const cards = [...document.querySelectorAll('.wishcard')];
    return JSON.stringify(cards.map(c => { const r = c.getBoundingClientRect(); const img = c.querySelector('.pic');
      return {k: c.dataset.pref, w: Math.round(r.width), h: Math.round(r.height), ratio: +(r.width/r.height).toFixed(3), natural: img.naturalWidth + 'x' + img.naturalHeight, loaded: img.complete && img.naturalWidth > 0, on: c.classList.contains('on'), src: img.currentSrc.split('/').pop()}; }));
  })()`);
  console.log(info);
  fs.mkdirSync(outDir, {recursive: true});
  async function shot(name, clip) {
    const r = await send('Page.captureScreenshot', {format: 'png', captureBeyondViewport: true, clip});
    fs.writeFileSync(path.join(outDir, name), Buffer.from(r.result.data, 'base64'));
  }
  const box = JSON.parse(await evalJS("JSON.stringify((() => { const r = document.querySelector('.stage').getBoundingClientRect(); return {x: r.x - 10, y: r.y - 10, width: r.width + 20, height: r.height + 20}; })())"));
  await evalJS('window.scrollTo(0,0); "ok"');
  await shot('step2-desktop.png', {x: Math.max(0,box.x), y: Math.max(0,box.y), width: box.width, height: Math.min(box.height, 1200 - Math.max(0,box.y)), scale: 1});
  // mobile
  await send('Emulation.setDeviceMetricsOverride', {width: 390, height: 900, deviceScaleFactor: 2, mobile: true});
  await sleep(600); await evalJS('window.scrollTo(0,0); "ok"');
  const mbox = JSON.parse(await evalJS("JSON.stringify((() => { const r = document.querySelector('.stage').getBoundingClientRect(); return {x: 0, y: Math.max(0, r.y - 6), width: 390, height: r.height + 12}; })())"));
  // capture first two rows only (viewport)
  await shot('step2-mobile.png', {x: 0, y: mbox.y, width: 390, height: Math.min(900, mbox.height), scale: 1});
  const minfo = await evalJS(`(() => { const cards=[...document.querySelectorAll('.wishcard')]; return JSON.stringify(cards.slice(0,4).map(c=>{const r=c.getBoundingClientRect(); return Math.round(r.width)+'x'+Math.round(r.height)+' r='+(r.width/r.height).toFixed(3);})); })()`);
  console.log('mobile cards:', minfo);
  ws.close(); proc.kill(); await sleep(500);
  try { fs.rmSync(profile, {recursive: true, force: true}); } catch(e){}
  process.exit(0);
})().catch(e => { console.error('ERR', e); process.exit(1); });
