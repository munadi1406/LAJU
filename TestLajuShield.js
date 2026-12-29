/* SPDX-License-Identifier: GPL-3.0-only */
const assert = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");
const path = "src/main/assets/laju-shield/";
const policy = require("./" + path + "policy.js");
const hosts = fs.readFileSync("src/main/assets/adaway.txt","utf8");
const rules = policy.parseHosts(hosts);
assert.ok(rules.size >= 6000);
const testRules=new Set(["ads.example.net","tracker.example.org"]);
let cfg={enabled:true,exceptions:new Set()};
for(const type of ["script","image","sub_frame","xmlhttprequest","stylesheet","font","media"]) {
 assert.equal(policy.block({url:"https://sub.ads.example.net/ad",type,tabId:1},"news.example.com",testRules,cfg),true);
}
assert.equal(policy.block({url:"https://ads.example.net/",type:"main_frame",tabId:1},"news.example.com",testRules,cfg),false);
assert.equal(policy.block({url:"https://ads.example.net/ad",type:"script",tabId:1},"ads.example.net",testRules,cfg),false);
assert.equal(policy.block({url:"https://notads.example.net/a",type:"script",tabId:1},"news.example.com",testRules,cfg),false);
assert.equal(policy.block({url:"https://ads.example.net/a",type:"script",tabId:-1},"news.example.com",testRules,cfg),false);
assert.equal(policy.block({url:"https://ads.example.net/a",type:"script",tabId:1},"",testRules,cfg),false);
cfg.exceptions.add("news.example.com");
assert.equal(policy.block({url:"https://ads.example.net/a",type:"script",tabId:1},"news.example.com",testRules,cfg),false);
cfg.exceptions.clear();
assert.equal(policy.blockNavigation({url:"https://ads.example.net/ad",originUrl:"https://news.example.com/",type:"main_frame",tabId:1},testRules,cfg),true);
assert.equal(policy.blockNavigation({url:"https://ads.example.net/ad",type:"main_frame",tabId:1},testRules,cfg),false);
assert.equal(policy.blockNavigation({url:"https://ads.example.net/ad",originUrl:"https://ads.example.net/",type:"main_frame",tabId:1},testRules,cfg),false);
cfg.exceptions.add("news.example.com");
assert.equal(policy.blockNavigation({url:"https://ads.example.net/ad",originUrl:"https://news.example.com/",type:"main_frame",tabId:1},testRules,cfg),false);
cfg.exceptions.clear();cfg.enabled=false;
assert.equal(policy.block({url:"https://ads.example.net/a",type:"script",tabId:1},"news.example.com",testRules,cfg),false);
for (const url of ["blob:https://x.example/id","https://user:pw@example.com/video.mp4","http://example.com/a.pdf","https://example.com/?file=a.mp4","javascript:alert(1)"]) assert.equal(policy.direct(url),"");
assert.equal(policy.direct("https://example.com/a.pdf?access=123"),"https://example.com/a.pdf?access=123");
assert.ok(policy.media("https://example.com/film.m3u8"));
assert.equal(!!policy.media("https://example.com/file.zip"),false);

async function main(){
 const messages=[];let before,config,contentMessage,css=0,removed,stored={},failUpdate=false;
 const native={postMessage:m=>messages.push(m),onMessage:{addListener:f=>config=f},onDisconnect:{addListener:()=>{}}};
 const ctx=vm.createContext({URL,Set,Map,Number,AbortController,TextDecoder,Date,fetch:async(url)=>{
   if(url==="hosts.txt")return {ok:true,text:async()=>hosts};
   if(failUpdate)return {ok:false};
   const bytes=Buffer.from(hosts+"\n127.0.0.1 extra.test.example\n");let read=false;
   return {ok:true,headers:{get:()=>String(bytes.length)},body:{getReader:()=>({read:async()=>read?{done:true}:(read=true,{done:false,value:bytes}),releaseLock:()=>{},cancel:async()=>{}})}};
  },setTimeout,clearTimeout,browser:{
  storage:{local:{get:async()=>stored,set:async(v)=>{stored=v;}}},
  runtime:{connectNative:()=>native,getURL:x=>x,onMessage:{addListener:f=>contentMessage=f}},
  webRequest:{onBeforeRequest:{addListener:f=>before=f}},
  tabs:{onRemoved:{addListener:f=>removed=f},insertCSS:async()=>{css++}}
 }});
 vm.runInContext(fs.readFileSync(path+"policy.js","utf8"),ctx);
 vm.runInContext(fs.readFileSync(path+"background.js","utf8"),ctx);
 await new Promise(r=>setImmediate(r));
 const domain=[...rules][0], top="https://example.com/";
 before({url:top,type:"main_frame",tabId:5});
 assert.equal(before({url:"https://"+domain+"/ad.js",type:"script",tabId:5}).cancel,undefined,"before config fail open");
 config({type:"config",enabled:true,cosmetic:true,exceptions:[],revision:1});
 assert.equal(before({url:"https://"+domain+"/ad.js",type:"script",tabId:5}).cancel,true);
 assert.equal(before({url:"https://"+domain+"/pixel",type:"image",tabId:5}).cancel,true);
 await contentMessage({type:"cosmetic"},{tab:{id:5},frameId:0,url:top});
 assert.equal(css,1);
 config({type:"config",enabled:true,cosmetic:true,exceptions:["example.com"],revision:2});
 assert.equal(before({url:"https://"+domain+"/ad.js",type:"script",tabId:5}).cancel,undefined);
 await contentMessage({type:"cosmetic"},{tab:{id:5},frameId:0,url:top});
 assert.equal(css,1);
 assert.ok(messages.some(m=>m.revision===2&&m.count===2&&m.ready===true));
 removed(5);
 config({type:"update"});await new Promise(r=>setImmediate(r));
 assert.ok(messages.some(m=>m.type==="update"&&m.ok===true&&m.rules===rules.size+1));
 assert.ok(stored.hosts.includes("extra.test.example"));
 failUpdate=true;config({type:"update"});await new Promise(r=>setImmediate(r));
 assert.ok(messages.some(m=>m.type==="update"&&m.ok===false));
 assert.ok(stored.hosts.includes("extra.test.example"));
 // Content bridge: user-requested only, excludes encrypted media, rejects arbitrary commands.
 let handler;const replies=[];
 const tracks=[{label:"Indonesia",mode:"disabled"},{label:"English",mode:"showing"}];
 const vid={tagName:"VIDEO",videoHeight:720,playbackRate:1,currentTime:20,duration:120,textTracks:tracks,currentSrc:"https://example.com/video.mp4",isConnected:true,querySelectorAll:()=>[]};
 const drm={...vid,mediaKeys:{},currentSrc:"https://example.com/protected.mp4"};
 const cc=vm.createContext({URL,Set,WeakSet,Array,Number,Math,setTimeout,document:{
   addEventListener:()=>{},querySelectorAll:s=>s==="video,audio"?[vid,drm]:[{href:"https://example.com/a.pdf",textContent:"PDF"},{href:"https://example.com/home",textContent:"Home"}]
 },browser:{runtime:{sendMessage:async()=>{},connectNative:()=>({onMessage:{addListener:f=>handler=f},onDisconnect:{addListener:()=>{}},postMessage:m=>replies.push(m)})}}});
 vm.runInContext(fs.readFileSync(path+"policy.js","utf8"),cc);
 vm.runInContext(fs.readFileSync(path+"content.js","utf8"),cc);
 assert.equal(replies.length,0);
 handler({type:"scan",id:1});
 assert.equal(replies[0].files.length,2);assert.equal(replies[0].media[1].url,"");
 handler({type:"media",id:2,index:0,action:"speed",value:1.5});assert.equal(vid.playbackRate,1.5);
 handler({type:"media",id:3,index:0,action:"subtitle",value:0});assert.equal(tracks[0].mode,"showing");assert.equal(tracks[1].mode,"disabled");
 handler({type:"media",id:4,index:0,action:"seek",value:10});assert.equal(vid.currentTime,30);
 handler({type:"media",id:5,index:0,action:"speed",value:99});assert.equal(replies[4].ok,false);
 assert.equal(replies[0].media[0].video,true);
 handler({type:"media",id:7,index:0,action:"fullscreen"});assert.equal(replies.at(-1).ok,false);
 let tap,started=0,changed;
 Object.assign(cc.document,{fullscreenEnabled:true,body:{appendChild:()=>{}},createElement:()=>({style:{},addEventListener:(_,fn)=>tap=fn,remove:()=>{}}),addEventListener:(_,fn)=>changed=fn,removeEventListener:()=>{}});
 cc.clearTimeout=clearTimeout;vid.controls=false;vid.requestFullscreen=async()=>{started++;};
 handler({type:"media",id:8,index:0,action:"fullscreen"});assert.equal(replies.at(-1).ok,true);
 tap({isTrusted:false});assert.equal(started,0);tap({isTrusted:true,preventDefault(){},stopPropagation(){}});assert.equal(started,1);assert.equal(vid.controls,true);changed();assert.equal(vid.controls,false);
 vid.isConnected=false;handler({type:"media",id:6,index:0,action:"speed",value:1});assert.equal(replies[5].ok,false);
 console.log("Laju Shield: domain rules, network, exceptions, cosmetic and media bridge OK ("+rules.size+" hosts)");
}
main().catch(e=>{console.error(e);process.exitCode=1;});
