// 端到端验证：用真实 Chrome 驱动 explore.html，模拟拖动和缩放，检查点位与底图瓦片是否始终对齐。
// 用法：node scripts/verify/cdp_drag_test.js [url]
const { spawn } = require('child_process');
const crypto = require('crypto');
const http = require('http');
const httpGet = (u) => new Promise((res, rej) => http.get(u, r => { let d=''; r.on('data',c=>d+=c); r.on('end',()=>res(d)); }).on('error', rej));
const sleep = ms => new Promise(r => setTimeout(r, ms));


// ---- 最小 WebSocket 客户端（Node 内置 net，无第三方包；仅为本地 CDP 服务） ----
class CdpSocket {
  constructor(url) { this.url = url; this.buf = Buffer.alloc(0); this.onmessage = null; }
  open() {
    return new Promise((resolve, reject) => {
      const net = require('net');
      const crypto = require('crypto');
      const u = new URL(this.url);
      const key = crypto.randomBytes(16).toString('base64');
      const sock = net.connect(Number(u.port), u.hostname, () => {
        sock.write(`GET ${u.pathname}${u.search} HTTP/1.1\r\nHost: ${u.host}\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: ${key}\r\nSec-WebSocket-Version: 13\r\n\r\n`);
      });
      this.sock = sock;
      sock.on('error', reject);
      let upgraded = false;
      sock.on('data', (d) => {
        this.buf = Buffer.concat([this.buf, d]);
        if (!upgraded) {
          const idx = this.buf.indexOf('\r\n\r\n');
          if (idx < 0) return;
          const head = this.buf.slice(0, idx).toString();
          if (!head.includes('101')) { reject(new Error('upgrade failed: ' + head.split('\r\n')[0])); return; }
          upgraded = true;
          this.buf = this.buf.slice(idx + 4);
          resolve();
        }
        this._drain();
      });
    });
  }
  _drain() {
    while (true) {
      if (this.buf.length < 2) return;
      const b0 = this.buf[0], b1 = this.buf[1];
      const opcode = b0 & 0x0f, masked = b1 & 0x80; let len = b1 & 0x7f, off = 2;
      if (len === 126) { if (this.buf.length < 4) return; len = this.buf.readUInt16BE(2); off = 4; }
      else if (len === 127) { if (this.buf.length < 10) return; len = Number(this.buf.readBigUInt64BE(2)); off = 10; }
      const maskLen = masked ? 4 : 0;
      if (this.buf.length < off + maskLen + len) return;
      let payload = this.buf.slice(off + maskLen, off + maskLen + len);
      if (masked) { const mask = this.buf.slice(off, off + 4); payload = Buffer.from(payload.map((c, i) => c ^ mask[i % 4])); }
      this.buf = this.buf.slice(off + maskLen + len);
      if (opcode === 0x1 && this.onmessage) this.onmessage(payload.toString('utf8'));
      else if (opcode === 0x9) this._frame(0xA, Buffer.alloc(0));
      else if (opcode === 0x8) { try { this.sock.end(); } catch (e) {} }
    }
  }
  _frame(opcode, payload) {
    const len = payload.length;
    const head = len < 126 ? Buffer.from([0x80 | opcode, 0x80 | len]) : Buffer.from([0x80 | opcode, 0x80 | 126, len >> 8, len & 255]);
    const mask = crypto.randomBytes(4);
    for (let i = 0; i < payload.length; i++) payload[i] ^= mask[i % 4];
    this.sock.write(Buffer.concat([head, mask, payload]));
  }
  send(text) { const p = Buffer.from(text, 'utf8'); this._frame(0x1, p); }
  close() { try { this._frame(0x8, Buffer.alloc(0)); this.sock.end(); } catch (e) {} }
}

const HARD_TIMEOUT = setTimeout(() => { console.error('HARD TIMEOUT'); process.exit(3); }, 90000);
(async () => {
  const URL = process.argv[2] || 'http://localhost:8080/explore.html?check=1';
  const PORT = 9333;
  const chromePath = 'C:/Program Files/Google/Chrome/Application/chrome.exe';
  const tmpProfile = 'C:/Users/wzc/AppData/Local/Temp/tour-chrome-verify';
  const proc = spawn(chromePath, ['--headless=new', '--disable-gpu', '--no-first-run', '--no-default-browser-check',
    '--remote-debugging-port=' + PORT, '--remote-allow-origins=*', '--user-data-dir=' + tmpProfile, '--window-size=1280,800', 'about:blank'], { stdio: 'ignore' });
  try {
    let targets;
    for (let i = 0; i < 60; i++) { try { targets = JSON.parse(await httpGet(`http://127.0.0.1:${PORT}/json`)); if (targets.some(t => t.type === 'page')) break; } catch (e) {} await sleep(300); }
    console.log('targets:', targets.map(t => t.type + ':' + t.url.slice(0,60)).join(' | '));
    const page = targets.find(t => t.type === 'page');
    console.log('page ws:', page && page.webSocketDebuggerUrl);
    const ws = new CdpSocket(page.webSocketDebuggerUrl);
    console.log('opening ws...');
    await ws.open();
    console.log('ws open, sending enable');
    let id = 0; const pending = new Map();
    ws.onmessage = (m) => { const msg = JSON.parse(m); if (msg.id && pending.has(msg.id)) { pending.get(msg.id)(msg); pending.delete(msg.id); } };
    const send = (method, params = {}) => new Promise(res => { const i = ++id; pending.set(i, res); ws.send(JSON.stringify({ id: i, method, params })); });
    console.log('sending Page.enable');
    await send('Page.enable');
    console.log('Page.enable ack');
    // 用 Target.createTarget 开新标签并连它的 ws（避免操作初始 about:blank 卡住）
    await send('Target.createTarget', { url: URL });
    console.log('createTarget ack');
    await sleep(1200);
    const pages = JSON.parse(await httpGet(`http://127.0.0.1:${PORT}/json`)).filter(t => t.type === 'page');
    console.log('pages now:', pages.map(t => t.url).join(' | '));
    const t2 = pages.find(t => t.url.includes('explore.html'));
    const ws2 = new CdpSocket(t2.webSocketDebuggerUrl);
    await ws2.open();
    console.log('ws2 open');
    ws2.onmessage = (m) => { const msg = JSON.parse(m); if (msg.id && pending.has(msg.id)) { pending.get(msg.id)(msg); pending.delete(msg.id); } };
    const send2 = (method, params = {}) => new Promise(res => { const i = ++id; pending.set(i, res); ws2.send(JSON.stringify({ id: i, method, params })); });
    const evalJS = async (expr) => { const r = await send2('Runtime.evaluate', { expression: expr, returnByValue: true, awaitPromise: true }); if (r.result && r.result.exceptionDetails) throw new Error(JSON.stringify(r.result.exceptionDetails)); return r.result.result.value; };
    await sleep(2500);
    console.log('evaluating state0...');
    const dbg = await evalJS(`JSON.stringify({pins:document.querySelectorAll('#pins .pin').length, tiles:document.querySelectorAll('#tilebg img').length})`);
    console.log('dbg:', dbg);
    await sleep(200);
    const state0 = await evalJS(`({s:view.s, x:view.x, y:view.y})`);
    console.log('初始状态:', JSON.stringify(state0));

    // 模拟拖动：在视口中心按下、移动 (320, 140)、抬起
    const drag = async (dx, dy) => {
      await send2('Input.dispatchMouseEvent', { type: 'mousePressed', x: 640, y: 400, button: 'left', clickCount: 1 });
      for (let k = 1; k <= 8; k++) { await send2('Input.dispatchMouseEvent', { type: 'mouseMoved', x: 640 + dx * k / 8, y: 400 + dy * k / 8, button: 'left' }); await sleep(30); }
      await send2('Input.dispatchMouseEvent', { type: 'mouseReleased', x: 640 + dx, y: 400 + dy, button: 'left', clickCount: 1 });
      await sleep(300);
    };
    const errsAfterDrag = [];
    for (const [dx, dy] of [[320, 140], [-200, 80], [-160, -220], [90, 30]]) {
      await drag(dx, dy);
      const st = await evalJS(`({x:view.x, y:view.y, s:view.s, err1:verifyAlignment(115.8812,28.6813), err2:verifyAlignment(115.9035,28.6747), err3:verifyAlignment(115.8,28.63)})`);
      errsAfterDrag.push(st);
      console.log(`拖动(${dx},${dy})后:`, JSON.stringify(st));
    }
    // 滚轮缩放后
    for (let i = 0; i < 5; i++) { await send2('Input.dispatchMouseEvent', { type: 'mouseWheel', x: 640, y: 400, deltaX: 0, deltaY: -240 }); await sleep(200); }
    const stZoom = await evalJS(`({x:view.x, y:view.y, s:view.s, err1:verifyAlignment(115.8812,28.6813), err2:verifyAlignment(115.9035,28.6747)})`);
    console.log('滚轮放大后:', JSON.stringify(stZoom));
    const box = await evalJS(`document.getElementById('alignCheck') ? document.getElementById('alignCheck').textContent : 'no-box'`);
    console.log('页面自检框:', box.replace(/\n/g, ' | '));
    ws.close();
  } finally { clearTimeout(HARD_TIMEOUT); proc.kill(); process.stdout.write(''); }
})().catch(e => { console.error('ERR', e); process.exit(1); });
