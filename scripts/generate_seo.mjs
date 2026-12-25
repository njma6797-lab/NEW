#!/usr/bin/env node
/**
 * NEGM NEWS — Static SEO Generator
 * Generates standalone server-rendered article HTML pages with NewsArticle JSON-LD,
 * Open Graph tags, and auto-updated sitemap.xml + news-sitemap.xml from a JSON export.
 *
 * Usage: node scripts/generate_seo.mjs [path-to-articles.json]
 */
import fs from "node:fs";
import path from "node:path";

const SITE = "https://negmnews.duckdns.org/docs";
const inputPath = process.argv[2] || "articles-backup.json";
const docsDir = path.resolve("docs");
const outArticlesDir = path.join(docsDir, "news");

const esc = (s = "") => String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");

let articles = [];
if (fs.existsSync(inputPath)) {
  try { articles = JSON.parse(fs.readFileSync(inputPath, "utf8")); } catch {}
}

fs.mkdirSync(outArticlesDir, { recursive: true });
const urlEntries = [
  `${SITE}/`,
  `${SITE}/about.html`,
  `${SITE}/contact.html`,
  `${SITE}/editorial-policy.html`,
  `${SITE}/author.html`
];
const newsEntries = [];

for (const art of articles.slice(0, 500)) {
  const id = String(art.id || "").replace(/[^a-zA-Z0-9_-]/g, "");
  if (!id) continue;
  const pageUrl = `${SITE}/news/${id}.html`;
  const title = esc(art.title || "خبر — نجم نيوز");
  const desc = esc(art.summary || art.title || "");
  const img = esc(art.imageUrl || `${SITE}/assets/og-default.png`);
  const author = esc(art.authorName || "Mohamed negm");
  const pubDate = art.publishedAt || new Date().toISOString();
  const bodyHtml = String(art.content || art.summary || "").split(/\n+/).map((p) => `<p>${esc(p)}</p>`).join("\n");
  const jsonLd = JSON.stringify({
    "@context": "https://schema.org",
    "@type": "NewsArticle",
    headline: art.title || "",
    description: art.summary || "",
    image: art.imageUrl ? [art.imageUrl] : [],
    author: { "@type": "Person", name: art.authorName || "Mohamed negm" },
    publisher: { "@type": "Organization", name: "نجم نيوز | NEGM NEWS", url: `${SITE}/` },
    datePublished: pubDate,
    mainEntityOfPage: pageUrl
  });

  fs.writeFileSync(path.join(outArticlesDir, `${id}.html`), `<!DOCTYPE html>
<html lang="ar" dir="rtl"><head>
<meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>${title} | نجم نيوز</title>
<meta name="description" content="${desc}">
<link rel="canonical" href="${pageUrl}">
<meta property="og:type" content="article"><meta property="og:title" content="${title}">
<meta property="og:description" content="${desc}"><meta property="og:image" content="${img}">
<meta name="twitter:card" content="summary_large_image">
<script type="application/ld+json">${jsonLd}</script>
<style>body{font-family:"IBM Plex Sans Arabic",system-ui,sans-serif;max-width:820px;margin:0 auto;padding:24px;line-height:1.85;background:#fff;color:#111}img{width:100%;height:auto;border-radius:8px}h1{color:#111;border-right:4px solid #B3121F;padding-right:12px}a{color:#B3121F}</style>
</head><body>
<p><a href="../">← الرئيسية — نجم نيوز</a></p>
<h1>${title}</h1>
<p><small>الكاتب: <a href="../author.html?name=${encodeURIComponent(art.authorName || "Mohamed negm")}">${author}</a> • المصدر: ${esc(art.sourceName || "نجم نيوز")}</small></p>
${art.imageUrl ? `<img src="${img}" alt="${title}">` : ""}
<p><strong>${desc}</strong></p>
${bodyHtml}
</body></html>`, "utf8");

  urlEntries.push(pageUrl);
  newsEntries.push(`  <url><loc>${pageUrl}</loc><news:news><news:publication><news:name>نجم نيوز | NEGM NEWS</news:name><news:language>ar</news:language></news:publication><news:publication_date>${esc(pubDate)}</news:publication_date><news:title>${title}</news:title></news:news></url>`);
}

fs.writeFileSync(path.join(docsDir, "sitemap.xml"),
  `<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n${urlEntries.map((u) => `  <url><loc>${u}</loc></url>`).join("\n")}\n</urlset>\n`, "utf8");

if (newsEntries.length > 0) {
  fs.writeFileSync(path.join(docsDir, "news-sitemap.xml"),
    `<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9" xmlns:news="http://www.google.com/schemas/sitemap-news/0.9">\n${newsEntries.join("\n")}\n</urlset>\n`, "utf8");
}

console.log(`SEO generation complete: ${articles.length} articles, ${urlEntries.length} sitemap URLs.`);
