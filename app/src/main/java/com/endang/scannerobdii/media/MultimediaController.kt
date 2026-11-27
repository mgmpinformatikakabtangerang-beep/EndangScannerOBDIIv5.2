package com.endang.scannerobdii.media

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import java.net.URLEncoder

class MultimediaController(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    var currentTrackUri: String? = null
        private set
    var currentTrackTitle: String = "Belum ada lagu dipilih"
        private set
    var isPlaying: Boolean = false
        private set

    fun playAudioUri(uriString: String, title: String): Boolean {
        return try {
            stopAudio()
            val mp = MediaPlayer().apply {
                setDataSource(context, Uri.parse(uriString))
                prepare()
                start()
                setOnCompletionListener {
                    this@MultimediaController.isPlaying = false
                }
            }
            mediaPlayer = mp
            currentTrackUri = uriString
            currentTrackTitle = title
            isPlaying = true
            true
        } catch (_: Exception) {
            isPlaying = false
            false
        }
    }

    fun togglePlayPause(): Boolean {
        val mp = mediaPlayer ?: return false
        return try {
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
            } else {
                mp.start()
                isPlaying = true
            }
            isPlaying
        } catch (_: Exception) {
            false
        }
    }

    fun stopAudio() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {}
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        isPlaying = false
    }

    fun buildYouTubeUrl(queryOrInput: String): String {
        val trimmed = queryOrInput.trim()
        if (trimmed.isEmpty()) return "https://m.youtube.com"
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed
        }
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        return "https://m.youtube.com/results?search_query=$encoded"
    }

    fun buildGoogleMapsUrl(destinationOrQuery: String): String {
        val trimmed = destinationOrQuery.trim()
        if (trimmed.isEmpty()) {
            return "https://www.openstreetmap.org/?mlat=-6.1783&mlon=106.6319#map=12/-6.1783/106.6319"
        }
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        return "https://www.openstreetmap.org/search?query=$encoded"
    }

    fun buildEmbeddedMapHtml(destinationOrQuery: String, reloadNonce: Int): String {
        val safeQuery = destinationOrQuery.trim().ifEmpty { "Tangerang" }
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("'", "\\'")
            .replace("<", "&lt;")

        return """
<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no" />
<style>
* { box-sizing: border-box; margin: 0; padding: 0; }
html, body {
  width: 100%;
  height: 100%;
  background: #0d1b2a;
  color: #ffffff;
  font-family: sans-serif;
  overflow: hidden;
}
#canvas {
  display: block;
  width: 100%;
  height: 100%;
  background: #102033;
}
#topBar {
  position: fixed;
  top: 8px;
  left: 8px;
  right: 8px;
  background: rgba(10, 22, 36, 0.92);
  border: 1px solid #00e5ff;
  border-radius: 8px;
  padding: 6px 10px;
  font-size: 12px;
  color: #e0f7fa;
}
#ctrl {
  position: fixed;
  right: 10px;
  bottom: 10px;
  display: flex;
  gap: 6px;
}
button {
  background: #132940;
  color: #00e5ff;
  border: 1px solid #00e5ff;
  border-radius: 6px;
  padding: 6px 12px;
  font-size: 14px;
  font-weight: bold;
}
</style>
</head>
<body data-nonce="$reloadNonce">
<canvas id="canvas"></canvas>
<div id="topBar">Peta In-App: $safeQuery</div>
<div id="ctrl">
  <button id="btnIn">+</button>
  <button id="btnOut">-</button>
  <button id="btnGps">GPS</button>
</div>
<script>
(function() {
  var canvas = document.getElementById("canvas");
  var ctx = canvas.getContext("2d");
  var topBar = document.getElementById("topBar");

  var lat = -6.1783;
  var lon = 106.6319;
  var zoom = 14;
  var title = "$safeQuery";
  var tiles = {};
  var dragging = false;
  var lastX = 0;
  var lastY = 0;

  function resize() {
    var dpr = window.devicePixelRatio || 1;
    var w = window.innerWidth || 640;
    var h = window.innerHeight || 320;
    canvas.width = Math.floor(w * dpr);
    canvas.height = Math.floor(h * dpr);
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    draw();
  }

  function lat2tile(a, z) {
    return (1 - Math.log(Math.tan(a * Math.PI / 180) + 1 / Math.cos(a * Math.PI / 180)) / Math.PI) / 2 * Math.pow(2, z);
  }

  function lon2tile(b, z) {
    return (b + 180) / 360 * Math.pow(2, z);
  }

  function tile2lat(y, z) {
    var n = Math.PI - 2 * Math.PI * y / Math.pow(2, z);
    return 180 / Math.PI * Math.atan(0.5 * (Math.exp(n) - Math.exp(-n)));
  }

  function tile2lon(x, z) {
    return x / Math.pow(2, z) * 360 - 180;
  }

  function getTile(z, x, y) {
    var key = z + "/" + x + "/" + y;
    if (tiles[key]) return tiles[key];
    var img = new Image();
    img.crossOrigin = "anonymous";
    img.onload = function() { draw(); };
    img.src = "https://tile.openstreetmap.org/" + z + "/" + x + "/" + y + ".png";
    tiles[key] = img;
    return img;
  }

  function draw() {
    var w = window.innerWidth || 640;
    var h = window.innerHeight || 320;
    ctx.fillStyle = "#102033";
    ctx.fillRect(0, 0, w, h);

    // Grid latar
    ctx.strokeStyle = "rgba(0, 229, 255, 0.12)";
    ctx.lineWidth = 1;
    for (var gx = 0; gx < w; gx += 40) {
      ctx.beginPath(); ctx.moveTo(gx, 0); ctx.lineTo(gx, h); ctx.stroke();
    }
    for (var gy = 0; gy < h; gy += 40) {
      ctx.beginPath(); ctx.moveTo(0, gy); ctx.lineTo(w, gy); ctx.stroke();
    }

    var n = Math.pow(2, zoom);
    var centerX = lon2tile(lon, zoom);
    var centerY = lat2tile(lat, zoom);
    var tileSize = 256;

    var startTileX = Math.floor(centerX - (w / 2) / tileSize);
    var endTileX = Math.floor(centerX + (w / 2) / tileSize);
    var startTileY = Math.floor(centerY - (h / 2) / tileSize);
    var endTileY = Math.floor(centerY + (h / 2) / tileSize);

    for (var tx = startTileX; tx <= endTileX; tx++) {
      for (var ty = startTileY; ty <= endTileY; ty++) {
        if (ty < 0 || ty >= n) continue;
        var wrappedX = ((tx % n) + n) % n;
        var px = Math.floor((w / 2) + (tx - centerX) * tileSize);
        var py = Math.floor((h / 2) + (ty - centerY) * tileSize);
        var img = getTile(zoom, wrappedX, ty);
        if (img.complete && img.naturalWidth > 0) {
          ctx.drawImage(img, px, py, tileSize, tileSize);
        } else {
          ctx.strokeStyle = "rgba(0,229,255,0.18)";
          ctx.strokeRect(px, py, tileSize, tileSize);
        }
      }
    }

    // Penanda tengah
    var cx = w / 2;
    var cy = h / 2;
    ctx.fillStyle = "rgba(118, 255, 3, 0.22)";
    ctx.beginPath(); ctx.arc(cx, cy, 18, 0, Math.PI * 2); ctx.fill();

    ctx.fillStyle = "#ff5252";
    ctx.beginPath(); ctx.arc(cx, cy, 7, 0, Math.PI * 2); ctx.fill();
    ctx.strokeStyle = "#ffffff";
    ctx.lineWidth = 2;
    ctx.stroke();

    // Info koordinat bawah kiri
    ctx.fillStyle = "rgba(10, 22, 36, 0.88)";
    ctx.fillRect(8, h - 34, Math.min(w - 110, 340), 26);
    ctx.fillStyle = "#76ff03";
    ctx.font = "12px sans-serif";
    ctx.fillText(title + " | " + lat.toFixed(4) + ", " + lon.toFixed(4) + " (z" + zoom + ")", 14, h - 17);
  }

  canvas.addEventListener("pointerdown", function(e) {
    dragging = true;
    lastX = e.clientX;
    lastY = e.clientY;
  });

  window.addEventListener("pointermove", function(e) {
    if (!dragging) return;
    var dx = e.clientX - lastX;
    var dy = e.clientY - lastY;
    lastX = e.clientX;
    lastY = e.clientY;
    var centerX = lon2tile(lon, zoom) - dx / 256;
    var centerY = lat2tile(lat, zoom) - dy / 256;
    var n = Math.pow(2, zoom);
    centerY = Math.max(0.1, Math.min(n - 0.1, centerY));
    lon = tile2lon(centerX, zoom);
    lat = tile2lat(centerY, zoom);
    draw();
  });

  window.addEventListener("pointerup", function() { dragging = false; });

  document.getElementById("btnIn").onclick = function() {
    zoom = Math.min(18, zoom + 1);
    draw();
  };
  document.getElementById("btnOut").onclick = function() {
    zoom = Math.max(3, zoom - 1);
    draw();
  };
  document.getElementById("btnGps").onclick = function() {
    if (navigator.geolocation) {
      topBar.innerText = "Mencari posisi GPS...";
      navigator.geolocation.getCurrentPosition(function(pos) {
        lat = pos.coords.latitude;
        lon = pos.coords.longitude;
        zoom = 15;
        title = "GPS Anda";
        topBar.innerText = "Lokasi GPS: " + lat.toFixed(4) + ", " + lon.toFixed(4);
        draw();
      }, function() {
        topBar.innerText = "GPS belum aktif — menampilkan peta: " + title;
        draw();
      });
    }
  };

  if (title && title.length > 0) {
    fetch("https://nominatim.openstreetmap.org/search?format=json&limit=1&q=" + encodeURIComponent(title))
      .then(function(r) { return r.json(); })
      .then(function(arr) {
        if (arr && arr.length > 0) {
          lat = parseFloat(arr[0].lat);
          lon = parseFloat(arr[0].lon);
          zoom = 15;
          title = arr[0].display_name.split(",")[0];
          topBar.innerText = "Lokasi: " + arr[0].display_name;
          draw();
        }
      })
      .catch(function() {});
  }

  window.addEventListener("resize", resize);
  resize();
  setTimeout(draw, 300);
})();
</script>
</body>
</html>
""".trimIndent()
    }

    fun handleSpecialScheme(rawUrl: String): Boolean {
        val lower = rawUrl.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return false
        }
        return try {
            if (lower.startsWith("intent://")) {
                val parsed = Intent.parseUri(rawUrl, Intent.URI_INTENT_SCHEME)
                val fallbackUrl = parsed.getStringExtra("browser_fallback_url")
                if (!fallbackUrl.isNullOrBlank()) {
                    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(webIntent)
                    return true
                }
                parsed.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(parsed)
                true
            } else {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }
        } catch (_: Exception) {
            true
        }
    }

    fun launchExternalMapsNavigation(destinationOrQuery: String): String {
        val trimmed = destinationOrQuery.trim()
        val navUri = if (trimmed.isEmpty()) {
            Uri.parse("https://maps.google.com/?q=Indonesia")
        } else {
            Uri.parse("google.navigation:q=${Uri.encode(trimmed)}")
        }
        val primaryIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(primaryIntent)
            "Membuka aplikasi navigasi untuk: ${if (trimmed.isEmpty()) "Peta" else trimmed}"
        } catch (_: Exception) {
            try {
                val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildGoogleMapsUrl(trimmed))).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
                "Membuka peta di browser untuk: ${if (trimmed.isEmpty()) "Peta" else trimmed}"
            } catch (_: Exception) {
                "Gagal membuka aplikasi peta eksternal. Gunakan peta bawaan di bawah."
            }
        }
    }
}
