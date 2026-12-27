/* SPDX-License-Identifier: GPL-3.0-only */
const ShieldPolicy = (() => {
  function host(url) {
    try { const u = new URL(url); return /^https?:$/.test(u.protocol) ? u.hostname.toLowerCase().replace(/\.$/, "") : ""; }
    catch (_) { return ""; }
  }
  function domainMatch(h, list) {
    if (!h) return false;
    for (let s = h; s.includes("."); s = s.slice(s.indexOf(".") + 1)) if (list.has(s)) return true;
    return false;
  }
  function parseHosts(text) {
    const rules = new Set();
    for (const line of text.split(/\r?\n/)) {
      const m = line.match(/^\s*(?:127\.0\.0\.1|0\.0\.0\.0)\s+([a-z0-9.-]+\.[a-z]{2,})(?:\s|$)/i);
      if (m) rules.add(m[1].toLowerCase());
    }
    return rules;
  }
  function block(details, top, rules, cfg) {
    if (!cfg.enabled || !top || cfg.exceptions.has(top) || details.tabId < 0 || details.type === "main_frame") return false;
    const h = host(details.url);
    // Do not break a site deliberately opened by the user, even if its host is listed.
    if (h === top || h.endsWith("." + top) || top.endsWith("." + h)) return false;
    return domainMatch(h, rules);
  }
  function blockNavigation(details, rules, cfg) {
    // No origin URL means a browser UI or otherwise unattributed load: leave it to native policy.
    const source=host(details.originUrl || ""), target=host(details.url);
    return !!(cfg.enabled && details.tabId>=0 && details.type==="main_frame" && source && target &&
      !cfg.exceptions.has(source) && source!==target && !target.endsWith("."+source) && !source.endsWith("."+target) && domainMatch(target,rules));
  }
  function direct(raw) {
    try {
      const u = new URL(raw);
      if (u.protocol !== "https:" || u.username || u.password || raw.length > 4096) return "";
      return /\.(?:mp4|webm|mkv|mov|m4v|mp3|m4a|aac|ogg|opus|wav|flac|m3u8|pdf|zip|7z|rar|apk|docx?|xlsx?|pptx?|epub|jpg|jpeg|png|webp|gif|svg|txt|csv|tar|gz)(?:$)/i.test(u.pathname) ? u.href : "";
    } catch (_) { return ""; }
  }
  function media(raw) { const u = direct(raw); return u && /\.(?:mp4|webm|mkv|mov|m4v|mp3|m4a|aac|ogg|opus|wav|flac|m3u8)$/i.test(new URL(u).pathname); }
  return {host,domainMatch,parseHosts,block,blockNavigation,direct,media};
})();
if (typeof module !== "undefined") module.exports = ShieldPolicy;
