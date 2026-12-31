const crypto = require('crypto');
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

module.exports = { CdpSocket };
