package com.winlator.cmod.bench

import android.util.Base64
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Publishes a finished [PerfReport] to the WinScaler website repository through the GitHub
 * Contents API (a fine-grained token with "Contents: Read and write" on that repository).
 *
 * One test writes:
 *  - `imagenes/tests/<id>/1.jpg` … `3.jpg` — the screenshots,
 *  - `datos/tests/<id>.json` — the full report (native fields + the website's catalog field names),
 *  - `datos/tests/index.json` — newest first, the list `tests.html` renders,
 *  - `tests.html` — the viewer page, created on the first publish and left alone afterwards.
 *
 * Everything is blocking: call it from a background thread.
 */
object SitePublisher {
    private const val API = "https://api.github.com"
    private const val BRANCH = "main"
    private const val INDEX_PATH = "datos/tests/index.json"
    private const val PAGE_PATH = "tests.html"
    private const val MAX_INDEX = 200
    private const val USER_AGENT = "WinScaler"

    data class PublishResult(
        val ok: Boolean,
        val url: String?,
        val images: List<String>,
        val error: String? = null,
    )

    private val jsonType = "application/json".toMediaType()

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    fun publish(report: PerfReport, shots: List<File>, token: String, repo: String): PublishResult {
        if (token.isBlank()) return PublishResult(false, null, emptyList(), "no GitHub token")
        val ownerRepo = repo.trim().ifBlank { PerfTestRunner.DEFAULT_REPO }
        if (!ownerRepo.matches(Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")))
            return PublishResult(false, null, emptyList(), "invalid repository: $ownerRepo")

        val api = Api(token, ownerRepo)
        val base = pagesBase(ownerRepo)
        val imageUrls = ArrayList<String>()

        try {
            shots.forEachIndexed { index, file ->
                val path = "imagenes/tests/${report.id}/${index + 1}.jpg"
                api.putBytes(path, file.readBytes(), "perf test ${report.id}: screenshot ${index + 1}")
                imageUrls += base + path
            }

            val testJson = report.toJson(imageUrls)
            api.putText("datos/tests/${report.id}.json", testJson.toString(2), "perf test ${report.id}")

            val index = api.read(INDEX_PATH)
            val root = if (index != null && index.text.isNotBlank()) {
                runCatching { JSONObject(index.text) }.getOrElse { JSONObject() }
            } else JSONObject()
            val tests = root.optJSONArray("tests") ?: JSONArray()
            val updated = JSONArray()
            updated.put(testJson)
            for (i in 0 until tests.length()) {
                val entry = tests.optJSONObject(i) ?: continue
                if (entry.optString("id") == report.id) continue
                if (updated.length() >= MAX_INDEX) break
                updated.put(entry)
            }
            root.put("tests", updated)
            root.put("updated", System.currentTimeMillis())
            api.putText(INDEX_PATH, root.toString(2), "perf test ${report.id}: update the index", index?.sha)

            if (api.read(PAGE_PATH) == null) {
                api.putText(PAGE_PATH, PAGE_HTML, "performance tests page")
            }

            val url = base + PAGE_PATH + "#" + report.id
            return PublishResult(true, url, imageUrls)
        } catch (t: Throwable) {
            return PublishResult(false, null, imageUrls, t.message ?: t.javaClass.simpleName)
        }
    }

    private fun pagesBase(repo: String): String {
        val owner = repo.substringBefore('/')
        val name = repo.substringAfter('/', "")
        return if (name.equals("$owner.github.io", ignoreCase = true)) "https://$owner.github.io/"
        else "https://$owner.github.io/$name/"
    }

    private class FileRef(val sha: String, val text: String)

    private class Api(private val token: String, private val repo: String) {
        private val contents = "$API/repos/$repo/contents/"

        private fun request(method: String, path: String, body: okhttp3.RequestBody?): okhttp3.Response {
            val builder = Request.Builder()
                .url(contents + path)
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", USER_AGENT)
            when (method) {
                "GET" -> builder.get()
                "PUT" -> builder.put(body ?: "{}".toRequestBody(jsonType))
                "DELETE" -> builder.delete()
                else -> builder.method(method, body)
            }
            return http.newCall(builder.build()).execute()
        }

        fun read(path: String): FileRef? {
            request("GET", path, null).use { response ->
                if (response.code == 404) return null
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw IOException("GET $path: ${response.code} ${trim(body)}")
                val obj = JSONObject(body)
                val sha = obj.optString("sha")
                val content = obj.optString("content")
                val text = if (content.isNotBlank()) {
                    String(Base64.decode(content, Base64.DEFAULT), Charsets.UTF_8)
                } else {
                    val raw = obj.optString("download_url")
                    if (raw.isBlank()) "" else getRaw(raw)
                }
                return FileRef(sha, text)
            }
        }

        private fun getRaw(url: String): String {
            val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("GET $url: ${response.code}")
                return response.body?.string().orEmpty()
            }
        }

        fun putText(path: String, text: String, message: String, sha: String? = null) {
            putBytes(path, text.toByteArray(Charsets.UTF_8), message, sha)
        }

        fun putBytes(path: String, bytes: ByteArray, message: String, sha: String? = null) {
            val existing = sha ?: read(path)?.sha
            val payload = JSONObject().apply {
                put("message", message)
                put("content", Base64.encodeToString(bytes, Base64.NO_WRAP))
                put("branch", BRANCH)
                if (!existing.isNullOrBlank()) put("sha", existing)
            }
            request("PUT", path, payload.toString().toRequestBody(jsonType)).use { response ->
                if (!response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    throw IOException("PUT $path: ${response.code} ${trim(body)}")
                }
            }
        }

        private fun trim(text: String): String =
            if (text.length <= 300) text else text.substring(0, 300) + "…"
    }

    /** The static viewer: it reads the index and draws a card per test. Created on first publish. */
    private val PAGE_HTML = """
<!doctype html>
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
<p>Three minutes of a running game: average FPS, 1% low, GPU / CPU load, RAM and clocks.</p>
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
</html>
""".trimIndent()
}
