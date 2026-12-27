/* SPDX-License-Identifier: GPL-3.0-only */
(() => {
  browser.runtime.sendMessage({type:"cosmetic"}).catch(()=>{});
  let port = null, timer = null, lastScan = [];
  const encrypted = new WeakSet();
  document.addEventListener("encrypted",e=>encrypted.add(e.target),true);
  function videos() { return Array.from(document.querySelectorAll("video,audio")).slice(0,12); }
  function source(v) { return v.mediaKeys || encrypted.has(v) ? "" : (ShieldPolicy.media(v.currentSrc || v.src) ? ShieldPolicy.direct(v.currentSrc || v.src) : ""); }
  function description(v,i) {
    const tracks = Array.from(v.textTracks || []).slice(0,24).map((t,j)=>({id:j,label:String(t.label||t.language||("Track "+(j+1))).slice(0,80),mode:t.mode}));
    return {id:i, title:(v.tagName==="VIDEO"?"Video":"Audio")+" "+(i+1)+(v.videoHeight?" • "+v.videoHeight+"p":""),speed:v.playbackRate,tracks, url:source(v)};
  }
  function scan() {
    const files = [], seen = new Set();
    function add(raw, name) {
      const url = ShieldPolicy.direct(raw);
      if (!url || seen.has(url) || files.length>=30) return;
      seen.add(url); files.push({url, name:String(name||new URL(url).pathname.split("/").pop()||"File").trim().slice(0,120),media:!!ShieldPolicy.media(url)});
    }
    const list = videos(); lastScan=list;
    for(const v of list) {
      if (v.mediaKeys || encrypted.has(v)) continue;
      add(source(v),"");
      for(const child of Array.from(v.querySelectorAll("source[src]")).slice(0,10)) {
        if(ShieldPolicy.media(child.src))add(child.src,child.getAttribute("label")||child.getAttribute("data-quality")||"");
      }
    }
    for(const a of Array.from(document.querySelectorAll("a[href]")).slice(0,1000)) add(a.href,a.textContent);
    return {files,media:list.map(description)};
  }
  function handle(m) {
    if (!m || !Number.isInteger(m.id)) return;
    let response={type:"reply",id:m.id,ok:false};
    try {
      if (m.type==="scan") Object.assign(response,scan(),{ok:true});
      if (m.type==="media") {
        const v=lastScan[m.index]; if (!v || !v.isConnected) throw Error("missing");
        if (m.action==="speed" && [.5,.75,1,1.25,1.5,1.75,2].includes(m.value)) v.playbackRate=m.value;
        else if (m.action==="seek" && [-10,10].includes(m.value) && Number.isFinite(v.duration)) v.currentTime=Math.max(0,Math.min(v.duration,v.currentTime+m.value));
        else if (m.action==="subtitle" && Number.isInteger(m.value) && m.value>=-1 && m.value<v.textTracks.length) Array.from(v.textTracks).forEach((t,i)=>{t.mode=i===m.value?"showing":"disabled";});
        else throw Error("invalid");
        response.ok=true;
      }
    } catch (_) {}
    try { port.postMessage(response); } catch (_) {}
  }
  function connect() {
    if (port) return;
    try {
      port=browser.runtime.connectNative("lajuPage");
      port.onMessage.addListener(handle);
      port.onDisconnect.addListener(()=>{port=null;schedule();});
    } catch (_) { port=null;schedule(); }
  }
  function schedule(){if(timer===null)timer=setTimeout(()=>{timer=null;connect();},1800);}
  connect();
})();
