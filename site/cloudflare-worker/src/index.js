const RELEASE_SHA256 =
  "A8:43:E4:08:C4:E0:DF:17:D2:21:B5:BF:DC:26:AC:8D:49:81:F0:46:72:D5:AA:9D:2B:4A:C4:C8:83:F8:6D:43";
const PACKAGE_NAME = "com.aerouslabs.opentone";
const DOWNLOAD_URL = "https://github.com/aerouslabs-dev";
const DEFAULT_COVER =
  "https://aerouslabs-dev.github.io/s/opentone-preview.png";

const ASSET_LINKS = [
  {
    relation: ["delegate_permission/common.handle_all_urls"],
    target: {
      namespace: "android_app",
      package_name: PACKAGE_NAME,
      sha256_cert_fingerprints: [RELEASE_SHA256],
    },
  },
];

function escapeHtml(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

/**
 * Decodes and validates OpenTone song IDs such as `ytm:dQw4w9WgXcQ` or URL-encoded `ytm%3AdQw4w9WgXcQ`.
 * Returns `{ rawId, videoId }` if valid YouTube ID, or `null` when invalid.
 */
function parseSongId(rawParam) {
  if (!rawParam) return null;
  let decoded = rawParam;
  try {
    decoded = decodeURIComponent(rawParam);
  } catch {
    return null;
  }
  const clean = decoded.trim();
  const isYtm = clean.startsWith("ytm:");
  const key = isYtm ? clean.slice(4).trim() : clean;
  if (!/^[a-zA-Z0-9_-]{6,20}$/.test(key)) return null;
  return {
    rawId: isYtm ? `ytm:${key}` : key,
    videoId: key,
  };
}

function parseStartSeconds(rawParam) {
  if (!rawParam) return null;
  const n = Number(String(rawParam).trim());
  if (!Number.isFinite(n) || n <= 0) return null;
  return Math.floor(n);
}

function parseAlbumParam(rawParam) {
  if (!rawParam) return null;
  try {
    const padded = rawParam.replace(/-/g, "+").replace(/_/g, "/");
    const padLen = (4 - (padded.length % 4)) % 4;
    const bin = atob(padded + "=".repeat(padLen));
    const bytes = Uint8Array.from(bin, (c) => c.charCodeAt(0));
    const text = new TextDecoder("utf-8").decode(bytes);
    const lines = text
      .split("\n")
      .map((l) => l.trim())
      .filter(Boolean);
    if (lines.length < 2) return null;
    return {
      title: lines[0].slice(0, 60),
      count: Math.min(lines.length - 1, 25),
    };
  } catch {
    return null;
  }
}

async function fetchSongMeta(videoId) {
  const fallbackCover = `https://i.ytimg.com/vi/${videoId}/hqdefault.jpg`;
  try {
    const oembedUrl = `https://www.youtube.com/oembed?url=${encodeURIComponent(
      `https://www.youtube.com/watch?v=${videoId}`
    )}&format=json`;
    const resp = await fetch(oembedUrl, {
      cf: { cacheTtl: 86400, cacheEverything: true },
      headers: { "User-Agent": "OpenToneShareWorker/1.0" },
    });
    if (!resp.ok) {
      return {
        title: "Listen on OpenTone",
        artist: "Shared track",
        cover: fallbackCover,
      };
    }
    const data = await resp.json();
    const title = String(data?.title ?? "Listen on OpenTone").trim();
    const artist = String(data?.author_name ?? "OpenTone")
      .replace(/\s*-\s*Topic$/i, "")
      .trim();
    const cover = String(data?.thumbnail_url ?? fallbackCover).trim() || fallbackCover;
    return { title, artist, cover };
  } catch {
    return {
      title: "Listen on OpenTone",
      artist: "Shared track",
      cover: fallbackCover,
    };
  }
}

function renderHtml({ pageTitle, heading, subtitle, cover, canonicalUrl, deepLink }) {
  const eTitle = escapeHtml(pageTitle);
  const eHeading = escapeHtml(heading);
  const eSub = escapeHtml(subtitle);
  const eCover = escapeHtml(cover);
  const eUrl = escapeHtml(canonicalUrl);
  const eDeep = escapeHtml(deepLink);
  const eDownload = escapeHtml(DOWNLOAD_URL);

  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>${eTitle}</title>
  <meta property="og:type" content="music.song" />
  <meta property="og:site_name" content="OpenTone" />
  <meta property="og:title" content="${eHeading}" />
  <meta property="og:description" content="${eSub}" />
  <meta property="og:image" content="${eCover}" />
  <meta property="og:url" content="${eUrl}" />
  <meta name="twitter:card" content="summary_large_image" />
  <meta name="twitter:title" content="${eHeading}" />
  <meta name="twitter:description" content="${eSub}" />
  <meta name="twitter:image" content="${eCover}" />
  <style>
    :root { --bg:#FBF9F8; --card:#FFFFFF; --ink:#161618; --muted:#6B6D80; --coral:#FF6F61; }
    @media (prefers-color-scheme: dark) {
      :root { --bg:#0F0F11; --card:#1C1C20; --ink:#F5F5F7; --muted:#A1A3B5; }
    }
    * { box-sizing:border-box; }
    body { margin:0; min-height:100vh; display:grid; place-items:center; background:var(--bg); color:var(--ink);
      font-family:system-ui,-apple-system,Segoe UI,Roboto,sans-serif; padding:24px; }
    .card { width:100%; max-width:420px; background:var(--card); border-radius:24px; padding:24px;
      text-align:center; box-shadow:0 16px 40px rgba(0,0,0,0.12); }
    .cover { width:100%; aspect-ratio:1/1; object-fit:cover; border-radius:18px; margin-bottom:18px; background:#232329; }
    h1 { font-size:21px; margin:0 0 6px; line-height:1.25; }
    p { margin:0 0 20px; color:var(--muted); font-size:14px; line-height:1.45; }
    .btn { display:block; width:100%; padding:14px 18px; border-radius:999px; text-decoration:none;
      font-weight:700; font-size:15px; margin-bottom:10px; }
    .primary { background:var(--coral); color:#FFFFFF; }
    .secondary { color:var(--ink); border:1.5px solid rgba(107,109,128,0.35); }
    .brand { margin-top:12px; font-size:12px; color:var(--muted); }
  </style>
</head>
<body>
  <main class="card">
    <img class="cover" src="${eCover}" alt="${eHeading}" />
    <h1>${eHeading}</h1>
    <p>${eSub}</p>
    <a class="btn primary" href="${eDeep}">Open in OpenTone</a>
    <a class="btn secondary" href="${eDownload}">Download OpenTone</a>
    <div class="brand">OpenTone · An Open Audio Experience by Aerous Labs</div>
  </main>
</body>
</html>`;
}

export default {
  async fetch(request) {
    const url = new URL(request.url);
    const path = url.pathname.replace(/\/+$/, "") || "/";

    if (path === "/.well-known/assetlinks.json") {
      return new Response(JSON.stringify(ASSET_LINKS, null, 2), {
        status: 200,
        headers: {
          "content-type": "application/json; charset=utf-8",
          "cache-control": "public, max-age=3600",
        },
      });
    }

    if (path === "/s" && url.searchParams.get("health") === "1") {
      return new Response(JSON.stringify({ ok: true, service: "opentone-share" }), {
        status: 200,
        headers: {
          "content-type": "application/json; charset=utf-8",
          "cache-control": "no-store",
        },
      });
    }

    if (path === "/s" || path === "/") {
      const album = parseAlbumParam(url.searchParams.get("album"));
      if (album) {
        const deepLink = `opentone://s?album=${encodeURIComponent(url.searchParams.get("album") || "")}`;
        const html = renderHtml({
          pageTitle: `${album.title} · OpenTone`,
          heading: album.title,
          subtitle: `Shared album · ${album.count} songs on OpenTone`,
          cover: DEFAULT_COVER,
          canonicalUrl: url.toString(),
          deepLink,
        });
        return new Response(html, {
          status: 200,
          headers: { "content-type": "text/html; charset=utf-8", "cache-control": "public, max-age=300" },
        });
      }

      const parsed = parseSongId(url.searchParams.get("v"));
      if (!parsed) {
        const html = renderHtml({
          pageTitle: "OpenTone",
          heading: "OpenTone Music",
          subtitle: "Open this link in the OpenTone app to listen.",
          cover: DEFAULT_COVER,
          canonicalUrl: url.toString(),
          deepLink: "opentone://s",
        });
        return new Response(html, {
          status: 200,
          headers: { "content-type": "text/html; charset=utf-8" },
        });
      }

      const startSec = parseStartSeconds(url.searchParams.get("t"));
      const meta = await fetchSongMeta(parsed.videoId);
      const deepLink =
        `opentone://s?v=${encodeURIComponent(parsed.rawId)}` +
        (startSec ? `&t=${startSec}` : "");
      const sub = startSec ? `${meta.artist} · Starts at ${startSec}s on OpenTone` : `${meta.artist} · Listen on OpenTone`;

      const html = renderHtml({
        pageTitle: `${meta.title} — ${meta.artist} | OpenTone`,
        heading: meta.title,
        subtitle: sub,
        cover: meta.cover,
        canonicalUrl: url.toString(),
        deepLink,
      });
      return new Response(html, {
        status: 200,
        headers: {
          "content-type": "text/html; charset=utf-8",
          "cache-control": "public, max-age=600",
        },
      });
    }

    return new Response("Not found", { status: 404 });
  },
};
