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
    return {id:i, video:v.tagName==="VIDEO", title:(v.tagName==="VIDEO"?"Video":"Audio")+" "+(i+1)+(v.videoHeight?" • "+v.videoHeight+"p":""),speed:v.playbackRate,tracks, url:source(v)};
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
  async function readIcon(channel) {
    // Only a fixed, same-origin icon, requested by a foreground normal tab.
    const controller=new AbortController();
    const timeout=setTimeout(()=>controller.abort(),3500);
    try {
      const url=new URL("/favicon.ico",location.origin);
      if(url.protocol!=="https:")return;
      const res=await fetch(url.href,{credentials:"omit",redirect:"error",referrerPolicy:"no-referrer",signal:controller.signal});
      if(!res.ok||!res.body||Number(res.headers.get("content-length"))>131072)return;
      const reader=res.body.getReader(),parts=[];let length=0;
      while(true){
        const {value,done}=await reader.read();if(done)break;
        length+=value.byteLength;if(length>131072){await reader.cancel();return;}parts.push(value);
      }
      const image=await createImageBitmap(new Blob(parts,{type:res.headers.get("content-type")||"image/x-icon"}),{resizeWidth:48,resizeHeight:48});
      const canvas=document.createElement("canvas");canvas.width=canvas.height=48;
      try {canvas.getContext("2d").drawImage(image,0,0,48,48);} finally {image.close();}
      const png=canvas.toDataURL("image/png").split(",")[1];
      if(channel===port&&png&&png.length<=20000)channel.postMessage({type:"siteIcon",png});
    } catch (_) {} finally {clearTimeout(timeout);controller.abort();}
  }
  // Native menu events are not DOM user activation. Request fullscreen only on a real tap.
  let cancelPrompt=null;
  function promptFullscreen(v) {
    if(v.tagName!=="VIDEO"||!document.fullscreenEnabled||typeof v.requestFullscreen!=="function"||!document.body)return false;
    if(cancelPrompt)cancelPrompt();
    const button=document.createElement("button");
    button.type="button";button.textContent="Ketuk untuk layar penuh";
    button.style.cssText="all:initial;position:fixed;top:50%;left:50%;transform:translate(-50%,-50%);z-index:2147483647;background:#103ec4;color:white;font:600 16px sans-serif;padding:16px 20px;border-radius:18px;text-align:center;cursor:pointer";
    const remove=()=>{clearTimeout(timer);button.remove();cancelPrompt=null;};
    const timer=setTimeout(remove,9000);cancelPrompt=remove;
    button.addEventListener("click",e=>{
      if(!e.isTrusted)return;
      e.preventDefault();e.stopPropagation();remove();
      if(!v.isConnected)return;
      const controls=v.controls;v.controls=true;
      const restore=()=>{document.removeEventListener("fullscreenchange",change);v.controls=controls;};
      const change=()=>{if(document.fullscreenElement!==v)restore();};
      document.addEventListener("fullscreenchange",change);
      const fail=()=>{restore();try{port.postMessage({type:"fullscreenFailed"});}catch(_){}};
      try{v.requestFullscreen().catch(fail);}catch(_){fail();}
    });
    document.body.appendChild(button);return true;
  }
  function handle(m) {
    if(m&&m.type==="readIcon"){readIcon(port).catch(()=>{});return;}
    if (!m || !Number.isInteger(m.id)) return;
    let response={type:"reply",id:m.id,ok:false};
    try {
      if (m.type==="scan") Object.assign(response,scan(),{ok:true});
      if (m.type==="media") {
        const v=lastScan[m.index]; if (!v || !v.isConnected) throw Error("missing");
        if(m.action==="fullscreen"){if(!promptFullscreen(v))throw Error("unsupported");}
        else if (m.action==="speed" && [.5,.75,1,1.25,1.5,1.75,2].includes(m.value)) v.playbackRate=m.value;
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
