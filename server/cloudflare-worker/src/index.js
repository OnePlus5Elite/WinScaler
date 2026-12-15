const ID_RE = /^[A-Za-z0-9._-]{6,80}$/;
const MAX_BODY_BYTES = 12 * 1024 * 1024;
const MAX_IMAGE_BYTES = 3 * 1024 * 1024;
const MAX_TOTAL_IMAGE_BYTES = 8 * 1024 * 1024;
const MAX_IMAGES = 3;

const PAGE_HTML = `<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>WinScaler · performance tests</title>
<style>
:root{--bg:#0a0d12;--panel:#121722;--edge:#1f2837;--text:#e8edf6;--dim:#93a1b8;--accent:#39d98a;--accent2:#3aa0ff;--warn:#ffb03a}
*{box-sizing:border-box}
body{margin:0;background:radial-gradient(1200px 600px at 20% -10%,#16233a 0,var(--bg) 60%);color:var(--text);font:16px/1.5 system-ui,-apple-system,Segoe UI,Roboto,sans-serif}
header{padding:28px 22px 10px;max-width:1180px;margin:0 auto}
header a{color:var(--accent2);text-decoration:none;font-weight:600}
h1{margin:10px 0 4px;font-size:clamp(24px,4vw,34px);letter-spacing:-.02em}
header p{margin:0;color:var(--dim)}
main{max-width:1180px;margin:0 auto;padding:18px 22px 60px;display:grid;gap:18px}
.card{background:linear-gradient(180deg,#141b28,#10151f);border:1px solid var(--edge);border-radius:20px;padding:20px;box-shadow:0 18px 40px rgba(0,0,0,.35)}
.card h2{margin:0;font-size:22px}
.sub{color:var(--dim);font-size:14px;margin:2px 0 16px}
.stats{display:grid;grid-template-columns:repeat(auto-fit,minmax(110px,1fr));gap:10px;margin-bottom:16px}
.stat{background:#0d131d;border:1px solid var(--edge);border-radius:14px;padding:10px 12px}
.stat b{display:block;font-size:22px;letter-spacing:-.02em}
.stat span{color:var(--dim);font-size:12px;text-transform:uppercase;letter-spacing:.06em}
.fps b{color:var(--accent)}
.shots{display:grid;grid-template-columns:repeat(auto-fit,minmax(220px,1fr));gap:10px}
.shots a{display:block;border-radius:14px;overflow:hidden;border:1px solid var(--edge);background:#0b1018}
.shots img{display:block;width:100%;height:auto}
.meta{margin-top:14px;color:var(--dim);font-size:13px;display:flex;flex-wrap:wrap;gap:6px 16px}
.meta a{color:var(--accent2)}
.empty{color:var(--dim);text-align:center;padding:60px 0}
</style>
</head>
<body>
<header>
<a href="index.html">← WinScaler</a>
<h1>Performance tests</h1>
<p>Nine minutes of a running game: average FPS, 1% low, GPU / CPU load, RAM and clocks.</p>
</header>
<main id="list"><p class="empty">Loading…</p></main>
<script>
function esc(v){return String(v==null?'':v).replace(/[&<>"']/g,function(c){return {'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c];});}
function num(v,d){var x=Number(v);return isFinite(x)?x.toFixed(d==null?0:d):'—';}
function stat(label,value,cls){return '<div class="stat '+(cls||'')+'"><b>'+value+'</b><span>'+esc(label)+'</span></div>';}
function card(t){
  var shots=(t.screenshots||[]).map(function(src,i){return '<a href="'+esc(src)+'" target="_blank" rel="noopener"><img loading="lazy" src="'+esc(src)+'" alt="screenshot '+(i+1)+'"></a>';}).join('');
  var id=esc(t.id);
  var date=t.fecha?esc(t.fecha):'';
  var json='datos/tests/'+encodeURIComponent(t.id)+'.json';
  return '<article class="card" id="'+id+'">'
    +'<h2>'+esc(t.game||t.juego||'Game')+'</h2>'
    +'<div class="sub">'+esc(t.device||'')+(date?' · '+date:'')+'</div>'
    +'<div class="stats">'
    +stat('FPS avg',num(t.fps_avg,0),'fps')
    +stat('1% low',num(t.fps_low1,0))
    +stat('0.1% low',num(t.fps_low01,0))
    +stat('GPU load',num(t.gpu_percent,0)+'%')
    +stat('CPU load',num(t.cpu_percent,0)+'%')
    +stat('RAM',num(t.ram_used_mb,0)+' MB')
    +stat('CPU clock',num(t.cpu_clock_mhz,0)+' MHz')
    +stat('GPU clock',num(t.gpu_clock_mhz,0)+' MHz')
    +stat('CPU temp',num(t.cpu_temp_max_c,0)+' °C','warm')
    +stat('GPU temp',num(t.gpu_temp_max_c,0)+' °C','warm')
    +'</div>'
    +(shots?'<div class="shots">'+shots+'</div>':'')
    +'<div class="meta"><span>'+esc(t.soc||'')+'</span><span>'+esc(t.gpu||'')+'</span><span>'+esc(t.resolution||'')+'</span><span>'+esc(t.driver||'')+'</span><span>'+esc(t.wine||'')+'</span><span>WinScaler '+esc(t.app_version||'')+'</span><a href="'+esc(json)+'" target="_blank" rel="noopener">JSON</a></div>'
    +'</article>';
}
fetch('datos/tests/index.json',{cache:'no-store'})
  .then(function(r){if(!r.ok)throw new Error('HTTP '+r.status);return r.json();})
  .then(function(data){
    var tests=(data.tests||[]).slice().sort(function(a,b){return (b.created||0)-(a.created||0);});
    var list=document.getElementById('list');
    if(!tests.length){list.innerHTML='<p class="empty">No tests published yet.</p>';return;}
    list.innerHTML=tests.map(card).join('');
    if(location.hash){var el=document.getElementById(location.hash.slice(1));if(el)el.scrollIntoView();}
  })
  .catch(function(e){document.getElementById('list').innerHTML='<p class="empty">Could not load the tests: '+esc(e.message)+'</p>';});
</script>
</body>
</html>`;

class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

function corsHeaders(env) {
  return {
    'Access-Control-Allow-Origin': env.ALLOWED_ORIGIN || '*',
    'Access-Control-Allow-Methods': 'POST, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type',
    'Access-Control-Max-Age': '86400',
    'X-Content-Type-Options': 'nosniff',
  };
}

function json(value, status, headers) {
  return new Response(JSON.stringify(value), {
    status,
    headers: { ...headers, 'Content-Type': 'application/json; charset=utf-8' },
  });
}

function toBase64(bytes) {
  let binary = '';
  const chunk = 0x8000;
  for (let i = 0; i < bytes.length; i += chunk) {
    binary += String.fromCharCode.apply(null, bytes.subarray(i, i + chunk));
  }
  return btoa(binary);
}

function decodeBase64(value) {
  const text = value.replace(/\s+/g, '');
  if (!text || text.length % 4 !== 0 || !/^[A-Za-z0-9+/]+={0,2}$/.test(text)) {
    throw new HttpError(400, 'invalid screenshot encoding');
  }
  const binary = atob(text);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  return bytes;
}

function publicBase(env) {
  if (env.PUBLIC_BASE) return env.PUBLIC_BASE.endsWith('/') ? env.PUBLIC_BASE : `${env.PUBLIC_BASE}/`;
  const [owner, name] = env.GITHUB_REPO.split('/');
  if (name && name.toLowerCase() === `${owner.toLowerCase()}.github.io`) return `https://${owner}.github.io/`;
  return `https://${owner}.github.io/${name}/`;
}

async function checkRateLimit(request, ctx) {
  if (typeof caches === 'undefined' || !caches.default) return;
  const ip = request.headers.get('CF-Connecting-IP');
  if (!ip) return;
  const window = Math.floor(Date.now() / 60000);
  const key = new Request(`https://rate.local/${encodeURIComponent(ip)}/${window}`);
  if (await caches.default.match(key)) throw new HttpError(429, 'too many requests, try again in a minute');
  const put = caches.default.put(key, new Response('1', { headers: { 'Cache-Control': 'max-age=60' } }));
  if (ctx && ctx.waitUntil) ctx.waitUntil(put);
  else await put;
}

async function getFile(env, path) {
  const res = await fetch(
    `https://api.github.com/repos/${env.GITHUB_REPO}/contents/${path}?ref=${env.GITHUB_BRANCH || 'main'}`,
    {
      headers: {
        Authorization: `Bearer ${env.GITHUB_TOKEN}`,
        Accept: 'application/vnd.github.raw+json',
        'X-GitHub-Api-Version': '2022-11-28',
        'User-Agent': 'WinScaler-Worker',
      },
    },
  );
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`read ${path}: HTTP ${res.status}`);
  return await res.text();
}

async function gh(env, path, init = {}) {
  const res = await fetch(`https://api.github.com/repos/${env.GITHUB_REPO}${path}`, {
    method: init.method || 'GET',
    body: init.body,
    headers: {
      Authorization: `Bearer ${env.GITHUB_TOKEN}`,
      Accept: 'application/vnd.github+json',
      'X-GitHub-Api-Version': '2022-11-28',
      'User-Agent': 'WinScaler-Worker',
      ...(init.body ? { 'Content-Type': 'application/json' } : {}),
      ...(init.headers || {}),
    },
  });
  const text = await res.text();
  if (!res.ok) throw new Error(`GitHub ${init.method || 'GET'} ${path}: ${res.status} ${text.slice(0, 300)}`);
  return text ? JSON.parse(text) : null;
}

async function commitFiles(env, files, message) {
  const branch = env.GITHUB_BRANCH || 'main';
  for (let attempt = 0; attempt < 3; attempt++) {
    const ref = await gh(env, `/git/ref/heads/${branch}`);
    const headSha = ref.object.sha;
    const head = await gh(env, `/git/commits/${headSha}`);
    const blobs = [];
    for (const file of files) {
      const bytes = typeof file.content === 'string' ? new TextEncoder().encode(file.content) : file.content;
      const blob = await gh(env, '/git/blobs', {
        method: 'POST',
        body: JSON.stringify({ content: toBase64(bytes), encoding: 'base64' }),
      });
      blobs.push({ path: file.path, mode: '100644', type: 'blob', sha: blob.sha });
    }
    const tree = await gh(env, '/git/trees', {
      method: 'POST',
      body: JSON.stringify({ base_tree: head.tree.sha, tree: blobs }),
    });
    const commit = await gh(env, '/git/commits', {
      method: 'POST',
      body: JSON.stringify({ message, tree: tree.sha, parents: [headSha] }),
    });
    try {
      await gh(env, `/git/refs/heads/${branch}`, {
        method: 'PATCH',
        body: JSON.stringify({ sha: commit.sha, force: false }),
      });
      return commit.sha;
    } catch (error) {
      if (attempt === 2) throw error;
    }
  }
  throw new Error('could not update the branch');
}

function validateAccountId(value) {
  if (value === undefined || value === null || value === '') return '';
  if (typeof value !== 'string') throw new HttpError(400, 'invalid account_id');
  const normalized = value.trim().toLowerCase();
  if (!normalized) return '';
  if (!/^[A-Za-z0-9._-]{3,64}$/.test(normalized)) throw new HttpError(400, 'invalid account_id');
  return normalized;
}

function validateReport(report, id) {
  if (!report || typeof report !== 'object' || Array.isArray(report)) throw new HttpError(400, 'invalid report');
  if (report.kind !== 'winscaler_perf_test') throw new HttpError(400, 'invalid report kind');
  if (report.id !== id) throw new HttpError(400, 'report id mismatch');

  const now = Date.now();
  const created = Number(report.created);
  report.created = Number.isFinite(created) && created > now - 7 * 86400000 && created < now + 3600000 ? created : now;
  report.account_id = validateAccountId(report.account_id);

  const fields = [
    'game', 'exe', 'container', 'device', 'soc', 'gpu', 'android', 'driver', 'renderer',
    'resolution', 'wine', 'app_version', 'juego', 'titulo', 'genero', 'hardware', 'resolucion',
    'preset', 'descripcion', 'notas', 'autor', 'emulador', 'emuladorVersion', 'fecha',
  ];
  for (const key of fields) {
    if (typeof report[key] === 'string') report[key] = report[key].slice(0, 2000);
  }

  if (Array.isArray(report.fps_series)) {
    report.fps_series = report.fps_series.slice(0, 2000).map((v) => (Number.isFinite(Number(v)) ? Number(v) : 0));
  } else {
    report.fps_series = [];
  }

  if (Array.isArray(report.etiquetas)) {
    report.etiquetas = report.etiquetas
      .slice(0, 20)
      .filter((v) => typeof v === 'string')
      .map((v) => v.slice(0, 50));
  } else {
    report.etiquetas = [];
  }

  report.autor = 'WinScaler';
  report.emulador = 'WinScaler';
  report.tipo = 'test';
  if (!report.fecha) report.fecha = new Date(report.created).toISOString().slice(0, 19);
}

function indexEntry(report) {
  const entry = {
    id: report.id,
    created: report.created,
    fecha: report.fecha,
    game: report.game || report.juego || '',
    juego: report.juego || report.game || '',
    titulo: report.titulo || report.game || report.juego || '',
    device: report.device || '',
    soc: report.soc || '',
    gpu: report.gpu || '',
    resolution: report.resolution || '',
    driver: report.driver || '',
    wine: report.wine || '',
    app_version: report.app_version || '',
    fps_avg: report.fps_avg,
    fps_low1: report.fps_low1,
    fps_low01: report.fps_low01,
    cpu_percent: report.cpu_percent,
    gpu_percent: report.gpu_percent,
    ram_used_mb: report.ram_used_mb,
    cpu_clock_mhz: report.cpu_clock_mhz,
    gpu_clock_mhz: report.gpu_clock_mhz,
    cpu_temp_max_c: report.cpu_temp_max_c,
    gpu_temp_max_c: report.gpu_temp_max_c,
    screenshots: Array.isArray(report.screenshots) ? report.screenshots : [],
    imagen: report.imagen || '',
  };
  if (report.account_id) entry.account_id = report.account_id;
  return entry;
}

async function buildIndex(env, report) {
  const raw = await getFile(env, 'datos/tests/index.json');
  let tests = [];
  if (raw) {
    try {
      const parsed = JSON.parse(raw);
      if (parsed && Array.isArray(parsed.tests)) tests = parsed.tests;
    } catch {}
  }
  const max = Math.max(1, Math.min(500, parseInt(env.MAX_INDEX || '200', 10) || 200));
  const entry = indexEntry(report);
  return {
    tests: [entry, ...tests.filter((t) => t && t.id !== report.id)].slice(0, max),
    updated: Date.now(),
  };
}

async function handlePublish(request, env, ctx) {
  await checkRateLimit(request, ctx);

  const raw = await request.text();
  if (raw.length > MAX_BODY_BYTES) throw new HttpError(413, 'payload too large');

  let body;
  try {
    body = JSON.parse(raw);
  } catch {
    throw new HttpError(400, 'invalid JSON');
  }

  const id = body && body.id;
  if (typeof id !== 'string' || !ID_RE.test(id)) throw new HttpError(400, 'invalid id');

  const report = body.report;
  validateReport(report, id);

  const shots = body.screenshots;
  if (!Array.isArray(shots) || shots.length > MAX_IMAGES) throw new HttpError(400, 'expected 0-3 screenshots');

  const images = [];
  let total = 0;
  for (const shot of shots) {
    if (typeof shot !== 'string') throw new HttpError(400, 'invalid screenshot');
    const bytes = decodeBase64(shot);
    if (bytes.length > MAX_IMAGE_BYTES) throw new HttpError(413, 'screenshot too large');
    if (bytes.length < 4 || bytes[0] !== 0xff || bytes[1] !== 0xd8 || bytes[2] !== 0xff) {
      throw new HttpError(400, 'screenshot is not a JPEG');
    }
    total += bytes.length;
    if (total > MAX_TOTAL_IMAGE_BYTES) throw new HttpError(413, 'screenshots too large');
    images.push(bytes);
  }

  const base = publicBase(env);
  const imageUrls = images.map((_, index) => `${base}imagenes/tests/${id}/${index + 1}.jpg`);
  report.screenshots = imageUrls;
  report.imagen = imageUrls[0] || '';
  report.published = Date.now();

  const index = await buildIndex(env, report);
  const files = images.map((bytes, index) => ({ path: `imagenes/tests/${id}/${index + 1}.jpg`, content: bytes }));
  files.push({ path: `datos/tests/${id}.json`, content: JSON.stringify(report, null, 2) });
  files.push({ path: 'datos/tests/index.json', content: JSON.stringify(index, null, 2) });

  const page = await getFile(env, 'tests.html');
  if (page === null) files.push({ path: 'tests.html', content: PAGE_HTML });

  await commitFiles(env, files, `perf test ${id}`);
  return { ok: true, url: `${base}tests.html#${id}`, images: imageUrls };
}

export default {
  async fetch(request, env, ctx) {
    const cors = corsHeaders(env);
    if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: cors });
    if (request.method === 'GET') return json({ ok: true, service: 'winscaler-tests' }, 200, cors);
    if (request.method !== 'POST') return json({ ok: false, error: 'method not allowed' }, 405, cors);

    const type = request.headers.get('Content-Type') || '';
    if (!type.includes('application/json')) return json({ ok: false, error: 'expected application/json' }, 415, cors);

    try {
      const result = await handlePublish(request, env, ctx);
      return json(result, 200, cors);
    } catch (error) {
      const status = error instanceof HttpError ? error.status : 500;
      if (status >= 500) console.error(error);
      return json({ ok: false, error: error.message || 'internal error' }, status, cors);
    }
  },
};
