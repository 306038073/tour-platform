const http = require('http'), { spawn } = require('child_process');
const httpGet = (u) => new Promise((res, rej) => { http.get(u, r => { let d=''; r.on('data', c=>d+=c); r.on('end', ()=>res(d)); }).on('error', rej); });
const sleep = (ms) => new Promise(r => setTimeout(r, ms));
const { CdpSocket } = require('./cdp_socket.js');
const HARD=setTimeout(()=>{ console.error('HARD TIMEOUT'); process.exit(3); }, 110000);
(async () => {
  const BASE=process.argv[2]||'http://localhost:8080/explore.html';
  const URL=BASE+'?v='+Date.now();
  const PORT=9334, chrome='C:/Program Files/Google/Chrome/Application/chrome.exe';
  const proc=spawn(chrome,['--headless=new','--disable-gpu','--no-first-run','--no-default-browser-check','--remote-debugging-port='+PORT,'--remote-allow-origins=*','--user-data-dir=C:/Users/wzc/AppData/Local/Temp/tour-chrome-zoom','--window-size=1280,800','about:blank'],{stdio:'ignore'});
  try {
    let targets; for(let i=0;i<60;i++){ try{ targets=JSON.parse(await httpGet(`http://127.0.0.1:${PORT}/json`)); if(targets.some(t=>t.type==='page')) break; }catch(e){} await sleep(300); }
    const page=targets.find(t=>t.type==='page'); const ws=new CdpSocket(page.webSocketDebuggerUrl); await ws.open(); 
    let id=0; const pending=new Map(); ws.onmessage=(m)=>{ const msg=JSON.parse(m); if(msg.id&&pending.has(msg.id)){ pending.get(msg.id)(msg); pending.delete(msg.id); } };
    const send=(method,params={})=>new Promise(res=>{ const i=++id; pending.set(i,res); ws.send(JSON.stringify({id:i,method,params})); });
    await send('Page.enable'); await send('Target.createTarget', { url: URL }); console.log('target created');
    await sleep(1500);
    const pages = JSON.parse(await httpGet(`http://127.0.0.1:${PORT}/json`)).filter(t => t.type === 'page').filter(t => t.url.includes('explore.html'));
    const t2 = pages[0];
    if (!t2) throw new Error('no explore target');
    const ws2 = new CdpSocket(t2.webSocketDebuggerUrl); await ws2.open(); 
    let id2 = 0; const pending2 = new Map();
    ws2.onmessage = (m) => { const msg = JSON.parse(m); if (msg.id && pending2.has(msg.id)) { pending2.get(msg.id)(msg); pending2.delete(msg.id); } };
    const send2 = (method, params = {}) => new Promise(res => { const i = ++id2; pending2.set(i, res); ws2.send(JSON.stringify({ id: i, method, params })); });
    const eval2 = async (expr) => { const r = await send2('Runtime.evaluate', { expression: expr, returnByValue: true, awaitPromise: true }); if (r.result && r.result.exceptionDetails) throw new Error(JSON.stringify(r.result.exceptionDetails)); return r.result.result.value; };
    await send2('Runtime.enable');
    await sleep(5000);
    const st = await eval2(`({pins:document.querySelectorAll('#pins .pin').length, spots:cache.spots?cache.spots.length:0, s:view.s, tiles:document.querySelectorAll('#tilebg img').length, hasSearch: !!document.getElementById('searchInput')})`);
    console.log('state:', JSON.stringify(st));
    console.log('search 财经 rows:', await eval2(`(()=>{const i=document.getElementById('searchInput'); i.value='财经'; i.dispatchEvent(new Event('input')); return document.querySelectorAll('#searchDrop .sitem').length;})()`));
    console.log('drop names:', await eval2(`[...document.querySelectorAll('#searchDrop .sitem')].map(e=>e.querySelector('span').textContent).join(' | ')`));
    const loc = await eval2(`(()=>{const r=document.querySelector('#searchDrop .sitem'); r.click(); return {s:view.s, name:document.getElementById('spName').textContent, show:document.getElementById('spotCard').classList.contains('show'), vx:view.x, vy:view.y, W:window.innerWidth, H:window.innerHeight, px:(currentKey? (()=>{const p=document.querySelector('.pin[data-key="'+currentKey+'"]'); if(!p) return null; const r=p.getBoundingClientRect(); return [Math.round(r.left), Math.round(r.top)];})() : null)};})()`);
    console.log('after locate:', JSON.stringify(loc));
    await sleep(2500);
    const st2 = await eval2(`({s:view.s, tiles:document.querySelectorAll('#tilebg img').length, err:(typeof verifyAlignment==='function'?verifyAlignment(115.855101,28.744291):null)})`);
    console.log('after locate state:', JSON.stringify(st2));
    for(let i=0;i<10;i++){ await eval2(`zoomAt(window.innerWidth/2, window.innerHeight/2, 1.35)`); await sleep(220); }
    const st3 = await eval2(`({s:view.s, tiles:document.querySelectorAll('#tilebg img').length, err:(typeof verifyAlignment==='function'?verifyAlignment(115.855101,28.744291):null), lastRenderZ:(typeof lastRenderZ!=='undefined'?lastRenderZ:null), z2:(typeof pickTileZoom==='function'?pickTileZoom():null)})`);
    console.log('max zoom state:', JSON.stringify(st3));
    await eval2(`(()=>{const v=document.getElementById('viewport'); const mk=(t,x,y)=>new PointerEvent(t,{clientX:x,clientY:y,bubbles:true,pointerId:1,pointerType:'mouse',isPrimary:true}); v.dispatchEvent(mk('pointerdown',640,400)); v.dispatchEvent(mk('pointermove',760,470)); v.dispatchEvent(mk('pointerup',760,470)); return null;})()`);
    await sleep(500);
    const after = await eval2(`({x:view.x,y:view.y,s:view.s, err:(typeof verifyAlignment==='function'?verifyAlignment(115.855101,28.744291):null)})`);
    console.log('after drag high zoom:', JSON.stringify(after));
    ws2.close(); ws.close();
  } finally { clearTimeout(HARD); proc.kill(); }
})().catch(e=>{ console.error('ERR', e); process.exit(1); });
