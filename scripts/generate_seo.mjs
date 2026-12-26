#!/usr/bin/env node
/**
 * NEGM NEWS — Static SEO & WhatsApp/Social Open Graph Page Generator
 * Generates standalone server-rendered article HTML pages at:
 *   - docs/news/<id>.html
 *   - docs/news/<id>/index.html  (for clean /news/<id> URLs)
 * with strong NewsArticle JSON-LD, Open Graph tags (so WhatsApp/Facebook display
 * the article image, headline & summary straight from the link), and updated
 * sitemap.xml (with image sitemap tags) + news-sitemap.xml.
 *
 * Usage: node scripts/generate_seo.mjs [path-to-articles.json]
 */
import fs from "node:fs";
import path from "node:path";

const SITE = "https://negmnews.web.app";
const inputPath = process.argv[2] || "articles-backup.json";
const docsDir = path.resolve("docs");
const outArticlesDir = path.join(docsDir, "news");

const esc = (s = "") =>
  String(s)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");

let articles = [];
if (fs.existsSync(inputPath)) {
  try {
    articles = JSON.parse(fs.readFileSync(inputPath, "utf8"));
  } catch {}
}

fs.mkdirSync(outArticlesDir, { recursive: true });

const siteImagesXml = [
  { loc: `${SITE}/assets/og-banner.jpg`, title: "NEGM NEWS | نجم نيوز — بوابة الأخبار العربية والعالمية" },
  { loc: `${SITE}/assets/logo.png`, title: "شعار نجم نيوز الرسمي" },
  { loc: `${SITE}/assets/studio.jpg`, title: "استوديو البث المباشر — نجم نيوز" },
  { loc: `${SITE}/assets/n-icon.png`, title: "أيقونة نجم نيوز" }
]
  .map((img) => `    <image:image><image:loc>${esc(img.loc)}</image:loc><image:title>${esc(img.title)}</image:title></image:image>`)
  .join("\n");

const urlEntries = [
  `  <url>\n    <loc>${SITE}/</loc>\n    <changefreq>hourly</changefreq>\n    <priority>1.0</priority>\n${siteImagesXml}\n  </url>`,
  `  <url><loc>${SITE}/about.html</loc><changefreq>monthly</changefreq><priority>0.8</priority></url>`,
  `  <url><loc>${SITE}/contact.html</loc><changefreq>monthly</changefreq><priority>0.8</priority></url>`,
  `  <url><loc>${SITE}/editorial-policy.html</loc><changefreq>monthly</changefreq><priority>0.9</priority></url>`,
  `  <url><loc>${SITE}/author.html</loc><changefreq>weekly</changefreq><priority>0.7</priority></url>`
];
const newsEntries = [];

for (const art of articles.slice(0, 500)) {
  const id = String(art.id || "").replace(/[^a-zA-Z0-9_-]/g, "");
  if (!id) continue;
  const pageUrl = `${SITE}/news/${id}.html`;
  const appDeepUrl = `${SITE}/?news=${encodeURIComponent(id)}`;
  const rawTitle = String(art.title || "خبر — نجم نيوز").trim();
  const rawDesc = String(art.summary || art.content || rawTitle).replace(/\s+/g, " ").trim().slice(0, 220);
  const title = esc(rawTitle);
  const desc = esc(rawDesc);
  const img = esc(art.imageUrl || `${SITE}/assets/og-banner.jpg`);
  const author = esc(art.authorName || "Mohamed negm");
  const source = esc(art.sourceName || "نجم نيوز");
  const pubDate = art.publishedAt || new Date().toISOString();
  const bodyHtml = String(art.content || art.summary || "")
    .split(/\n+/)
    .filter(Boolean)
    .map((p) => `<p>${esc(p)}</p>`)
    .join("\n");

  const jsonLd = JSON.stringify({
    "@context": "https://schema.org",
    "@type": "NewsArticle",
    headline: rawTitle,
    description: rawDesc,
    image: [art.imageUrl || `${SITE}/assets/og-banner.jpg`],
    author: { "@type": "Person", name: art.authorName || "Mohamed negm" },
    publisher: {
      "@type": "NewsMediaOrganization",
      name: "نجم نيوز | NEGM NEWS",
      url: `${SITE}/`,
      logo: {
        "@type": "ImageObject",
        url: `${SITE}/assets/logo.png`
      }
    },
    datePublished: pubDate,
    mainEntityOfPage: pageUrl
  });

  const html = `<!DOCTYPE html>
<html lang="ar" dir="rtl"><head>
<meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>${title} | نجم نيوز</title>
<meta name="description" content="${desc}">
<meta name="robots" content="index, follow, max-image-preview:large">
<link rel="canonical" href="${pageUrl}">
<meta property="og:type" content="article">
<meta property="og:locale" content="ar_AR">
<meta property="og:site_name" content="NEGM NEWS | نجم نيوز">
<meta property="og:url" content="${pageUrl}">
<meta property="og:title" content="${title}">
<meta property="og:description" content="${desc}">
<meta property="og:image" content="${img}">
<meta property="og:image:secure_url" content="${img}">
<meta property="og:image:alt" content="${title}">
<meta name="twitter:card" content="summary_large_image">
<meta name="twitter:title" content="${title}">
<meta name="twitter:description" content="${desc}">
<meta name="twitter:image" content="${img}">
<script type="application/ld+json">${jsonLd}</script>
<style>body{font-family:"IBM Plex Sans Arabic",system-ui,sans-serif;max-width:820px;margin:0 auto;padding:24px;line-height:1.85;background:#0a1f44;color:#f8fafc}main{background:#101827;border:1px solid #263248;border-top:4px solid #c8102e;border-radius:14px;padding:24px}img{width:100%;height:auto;border-radius:10px;margin:12px 0}h1{color:#ffffff;font-size:1.7rem;line-height:1.4;margin:8px 0 12px}a{color:#ff4d6a;font-weight:700}.cta{display:inline-block;margin-top:12px;background:#c8102e;color:#fff;padding:10px 18px;border-radius:8px;text-decoration:none}</style>
</head><body>
<main>
<p><a href="${SITE}/">← الرئيسية — نجم نيوز | NEGM NEWS</a></p>
<h1>${title}</h1>
<p><small>الكاتب: <a href="${SITE}/author.html?name=${encodeURIComponent(art.authorName || "Mohamed negm")}">${author}</a> • المصدر: ${source}</small></p>
${art.imageUrl ? `<img src="${img}" alt="${title}">` : `<img src="${SITE}/assets/og-banner.jpg" alt="${title}">`}
<p><strong>${desc}</strong></p>
${bodyHtml}
<p><a class="cta" href="${appDeepUrl}">افتح الخبر داخل البوابة التفاعلية</a></p>
</main>
</body></html>`;

  fs.writeFileSync(path.join(outArticlesDir, `${id}.html`), html, "utf8");
  const cleanDir = path.join(outArticlesDir, id);
  fs.mkdirSync(cleanDir, { recursive: true });
  fs.writeFileSync(path.join(cleanDir, "index.html"), html, "utf8");

  urlEntries.push(
    `  <url>\n    <loc>${pageUrl}</loc>\n    <changefreq>daily</changefreq>\n    <priority>0.9</priority>\n    <image:image><image:loc>${img}</image:loc><image:title>${title}</image:title></image:image>\n  </url>`
  );
  newsEntries.push(
    `  <url><loc>${pageUrl}</loc><news:news><news:publication><news:name>نجم نيوز | NEGM NEWS</news:name><news:language>ar</news:language></news:publication><news:publication_date>${esc(pubDate)}</news:publication_date><news:title>${title}</news:title></news:news></url>`
  );
}

fs.writeFileSync(
  path.join(docsDir, "sitemap.xml"),
  `<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9"\n        xmlns:image="http://www.google.com/schemas/sitemap-image/1.1">\n${urlEntries.join("\n")}\n</urlset>\n`,
  "utf8"
);

if (newsEntries.length > 0) {
  fs.writeFileSync(
    path.join(docsDir, "news-sitemap.xml"),
    `<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9"\n        xmlns:news="http://www.google.com/schemas/sitemap-news/0.9">\n${newsEntries.join("\n")}\n</urlset>\n`,
    "utf8"
  );
}

console.log(`SEO generation complete for ${SITE}: ${articles.length} articles, ${urlEntries.length} sitemap URLs.`);
