/* SPDX-License-Identifier: GPL-3.0-only */
const cfg = {enabled: false, cosmetic: true, exceptions: new Set()};
let rules = new Set(), ready = false, native = null, revision = -1, total = 0, updated = 0, updating = false;
const topHosts = new Map();
let retryTimer = null, reportTimer = null;
const cosmetic = 'ins.adsbygoogle,[id^="div-gpt-ad-"],[data-google-query-id],[data-ad-client][data-ad-slot],iframe[src*="doubleclick.net/"]{display:none!important}';
function post(data) { try { if (native) native.postMessage(data); } catch (_) {} }
function report() { post({type:"status", ready, count:total, rules:rules.size, revision, updated}); }
function reportSoon(){if(reportTimer===null)reportTimer=setTimeout(()=>{reportTimer=null;report();},800);}
function connect() {
  if (native) return;
  try {
    native = browser.runtime.connectNative("lajuShield");
    native.onMessage.addListener(m => {
      if (!m) return;
      if(m.type==="update"){updateRules();return;}
      if(m.type !== "config") return;
      cfg.enabled = m.enabled === true; cfg.cosmetic = m.cosmetic === true;
      cfg.exceptions = new Set(Array.isArray(m.exceptions) ? m.exceptions.filter(x => typeof x === "string") : []);
      revision = Number.isInteger(m.revision) ? m.revision : -1;
      report();
    });
    native.onDisconnect.addListener(() => { native = null; scheduleConnect(); });
    report();
  } catch (_) { native = null; scheduleConnect(); }
}
function scheduleConnect() { if (retryTimer === null) retryTimer = setTimeout(() => { retryTimer = null; connect(); }, 1500); }
connect();
async function loadRules(){
  try {
    const r=await fetch(browser.runtime.getURL("hosts.txt"));
    if(!r.ok)throw Error("hosts");
    rules=ShieldPolicy.parseHosts(await r.text());ready=rules.size>=500;report();
  } catch(_){ready=false;report();}
  try {
    const saved=await browser.storage.local.get(["hosts","updated"]);
    if(typeof saved.hosts==="string"&&saved.hosts.length<=2000000){
      const parsed=ShieldPolicy.parseHosts(saved.hosts);
      if(parsed.size>=500){rules=parsed;ready=true;updated=Number(saved.updated)||0;report();}
    }
  }catch(_){}
}
async function updateRules(){
  if(updating){post({type:"update",ok:false,error:"Pembaruan masih berjalan"});return;}
  updating=true;
  const ctl=new AbortController();const timeout=setTimeout(()=>ctl.abort(),20000);
  try{
    const response=await fetch("https://adaway.org/hosts.txt",{credentials:"omit",redirect:"error",cache:"no-store",signal:ctl.signal});
    if(!response.ok||Number(response.headers.get("Content-Length"))>2000000)throw Error("download");
    const reader=response.body.getReader();const decoder=new TextDecoder();let size=0,text="";
    try{for(;;){const result=await reader.read();if(result.done)break;size+=result.value.byteLength;if(size>2000000){await reader.cancel();throw Error("size");}text+=decoder.decode(result.value,{stream:true});}text+=decoder.decode();}finally{reader.releaseLock();}
    const parsed=ShieldPolicy.parseHosts(text);if(parsed.size<500)throw Error("rules");
    const stamp=Date.now();await browser.storage.local.set({hosts:text,updated:stamp});
    updated=stamp;rules=parsed;ready=true;report();post({type:"update",ok:true,rules:rules.size});
  }catch(_){post({type:"update",ok:false,error:"Daftar tidak dapat diperbarui. Daftar sebelumnya tetap aktif."});}
  finally{clearTimeout(timeout);updating=false;}
}
loadRules();
browser.webRequest.onBeforeRequest.addListener(d => {
  if (d.tabId < 0) return {};
  if (d.type === "main_frame") {
    if (ready && ShieldPolicy.blockNavigation(d,rules,cfg)) {total++;reportSoon();return {cancel:true};}
    topHosts.set(d.tabId,ShieldPolicy.host(d.url));return {};
  }
  const site = topHosts.get(d.tabId) || ShieldPolicy.host(d.documentUrl || d.originUrl || "");
  if (ready && ShieldPolicy.block(d,site,rules,cfg)) { total++; reportSoon(); return {cancel:true}; }
  return {};
}, {urls:["http://*/*","https://*/*"]}, ["blocking"]);
browser.tabs.onRemoved.addListener(id=>topHosts.delete(id));
browser.runtime.onMessage.addListener((m,sender)=>{
  if (!m || m.type !== "cosmetic" || !sender.tab || sender.frameId !== 0) return;
  const site = ShieldPolicy.host(sender.url || sender.tab.url || "");
  if (cfg.enabled && cfg.cosmetic && site && !cfg.exceptions.has(site))
    return browser.tabs.insertCSS(sender.tab.id,{code:cosmetic,cssOrigin:"user",frameId:0}).catch(()=>{});
});
