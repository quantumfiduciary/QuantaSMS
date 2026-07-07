package org.quanta.messages.nearby.companion

object CompanionWebPage {
    fun html(deviceName: String, token: String): String = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Quanta Companion — $deviceName</title>
<style>
  :root { --bg:#0f1419; --card:#1a2332; --text:#e7ecf3; --muted:#8b9bb4; --accent:#4f8cff; --border:#2a3548; }
  * { box-sizing:border-box; }
  body { margin:0; font-family:system-ui,sans-serif; background:var(--bg); color:var(--text); }
  header { padding:1rem 1.25rem; border-bottom:1px solid var(--border); display:flex; justify-content:space-between; align-items:center; }
  header h1 { font-size:1.1rem; margin:0; }
  header span { color:var(--muted); font-size:.85rem; }
  main { display:grid; grid-template-columns:280px 1fr; min-height:calc(100vh - 56px); }
  @media(max-width:720px){ main { grid-template-columns:1fr; } #threads { max-height:200px; overflow:auto; border-bottom:1px solid var(--border); } }
  #threads { border-right:1px solid var(--border); overflow:auto; }
  .thread { padding:.85rem 1rem; border-bottom:1px solid var(--border); cursor:pointer; }
  .thread:hover,.thread.active { background:var(--card); }
  .thread .title { font-weight:600; }
  .thread .snippet { color:var(--muted); font-size:.85rem; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
  #chat { display:flex; flex-direction:column; }
  #messages { flex:1; overflow:auto; padding:1rem; }
  .msg { max-width:75%; margin-bottom:.6rem; padding:.6rem .8rem; border-radius:12px; line-height:1.4; }
  .msg.in { background:var(--card); align-self:flex-start; }
  .msg.out { background:#234a8f; align-self:flex-end; margin-left:auto; }
  .msg .meta { font-size:.7rem; color:var(--muted); margin-top:.25rem; }
  #compose { display:flex; gap:.5rem; padding:1rem; border-top:1px solid var(--border); }
  #compose input { flex:1; background:var(--card); border:1px solid var(--border); color:var(--text); border-radius:8px; padding:.65rem .8rem; }
  button { background:var(--accent); color:#fff; border:0; border-radius:8px; padding:.65rem 1rem; cursor:pointer; }
  button:disabled { opacity:.5; cursor:not-allowed; }
  #empty { color:var(--muted); padding:2rem; text-align:center; }
  .toolbar { padding:.5rem 1rem; display:flex; gap:.5rem; border-bottom:1px solid var(--border); }
  .toolbar button { background:var(--card); font-size:.8rem; }
</style>
</head>
<body>
<header>
  <h1>Quanta Companion</h1>
  <span id="device">$deviceName</span>
</header>
<main>
  <div id="threads"></div>
  <div id="chat">
    <div class="toolbar">
      <button type="button" onclick="ringPhone()">Ring phone</button>
      <button type="button" onclick="loadThreads()">Refresh</button>
    </div>
    <div id="messages"><div id="empty">Select a conversation</div></div>
    <form id="compose" onsubmit="sendMessage(event)">
      <input id="body" placeholder="Type a message…" autocomplete="off" disabled>
      <button type="submit" id="sendBtn" disabled>Send</button>
    </form>
  </div>
</main>
<script>
const TOKEN = ${jsonString(token)};
let activeThread = null;
let activePhone = '';

function api(path, opts={}) {
  const url = path + (path.includes('?') ? '&' : '?') + 'token=' + encodeURIComponent(TOKEN);
  return fetch(url, opts).then(r => { if (!r.ok) throw new Error(r.status); return r.json(); });
}

function loadThreads() {
  api('/api/quanta/v1/sms/conversations').then(data => {
    const el = document.getElementById('threads');
    el.innerHTML = '';
    (data.conversations || []).forEach(c => {
      const d = document.createElement('div');
      d.className = 'thread' + (activeThread === c.threadId ? ' active' : '');
      d.innerHTML = '<div class="title">' + esc(c.title) + '</div><div class="snippet">' + esc(c.snippet) + '</div>';
      d.onclick = () => openThread(c);
      el.appendChild(d);
    });
  }).catch(() => { document.getElementById('threads').innerHTML = '<div id="empty">Could not load threads</div>'; });
}

function openThread(c) {
  activeThread = c.threadId;
  activePhone = c.phoneNumber;
  document.querySelectorAll('.thread').forEach(n => n.classList.remove('active'));
  document.getElementById('body').disabled = false;
  document.getElementById('sendBtn').disabled = false;
  loadMessages();
}

function loadMessages() {
  if (!activeThread) return;
  api('/api/quanta/v1/sms/conversations/' + activeThread + '/messages').then(data => {
    const box = document.getElementById('messages');
    box.innerHTML = '';
    (data.messages || []).forEach(m => {
      const d = document.createElement('div');
      d.className = 'msg ' + (m.isIncoming ? 'in' : 'out');
      d.innerHTML = esc(m.body) + '<div class="meta">' + esc(m.sender) + '</div>';
      box.appendChild(d);
    });
    box.scrollTop = box.scrollHeight;
  });
}

function sendMessage(e) {
  e.preventDefault();
  const body = document.getElementById('body');
  const text = body.value.trim();
  if (!text || !activePhone) return;
  fetch('/api/quanta/v1/sms/send?token=' + encodeURIComponent(TOKEN), {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ addresses: [activePhone], messageBody: text })
  }).then(r => r.json()).then(res => {
    if (res.success) { body.value = ''; loadMessages(); loadThreads(); }
  });
}

function ringPhone() {
  fetch('/api/quanta/v1/findmyphone?token=' + encodeURIComponent(TOKEN), { method: 'POST' });
}

function esc(s) { const d = document.createElement('div'); d.textContent = s || ''; return d.innerHTML; }

loadThreads();
setInterval(() => { if (activeThread) loadMessages(); }, 8000);
</script>
</body>
</html>
    """.trimIndent()

    private fun jsonString(s: String): String =
        "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
}
