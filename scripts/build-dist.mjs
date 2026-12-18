import fs from "node:fs";
import path from "node:path";
import vm from "node:vm";

const rootDir = process.cwd();
const wwwHtmlPath = path.join(rootDir, "www", "index.html");
const distDir = path.join(rootDir, "dist");
const distAssetsDir = path.join(distDir, "assets");
const androidAssetsDir = path.join(rootDir, "app", "src", "main", "assets");

if (!fs.existsSync(wwwHtmlPath)) {
  throw new Error(`Missing source file: ${wwwHtmlPath}`);
}

const html = fs.readFileSync(wwwHtmlPath, "utf8");

// Validate Android WebView file:///android_asset/ compatibility
const disallowedPatterns = [
  { regex: /<script[^>]+type\s*=\s*["']module["']/i, message: "ES module <script type=\"module\"> is blocked on file:///android_asset/." },
  { regex: /\bimport\s*\(/, message: "Dynamic import() is not allowed for offline Android WebView builds." },
  { regex: /\b(?:src|href|action)\s*=\s*["']\/(?!\/)/i, message: "Root-relative paths (src=\"/...\" or href=\"/...\") fail on file:///android_asset/; use ./ relative paths." }
];

for (const check of disallowedPatterns) {
  if (check.regex.test(html)) {
    throw new Error(`Build validation failed: ${check.message}`);
  }
}

// Validate inline script syntax
const scriptMatch = html.match(/<script>([\s\S]*?)<\/script>/i);
if (scriptMatch && scriptMatch[1]) {
  new vm.Script(scriptMatch[1], { filename: "www/index.html" });
}

fs.rmSync(distDir, { recursive: true, force: true });
fs.mkdirSync(distAssetsDir, { recursive: true });
fs.mkdirSync(androidAssetsDir, { recursive: true });

const distHtmlPath = path.join(distDir, "index.html");
const androidHtmlPath = path.join(androidAssetsDir, "index.html");

fs.writeFileSync(distHtmlPath, html, "utf8");
fs.writeFileSync(androidHtmlPath, html, "utf8");

const logoSrc = path.join(rootDir, "assets", "logo.png");
if (fs.existsSync(logoSrc)) {
  fs.copyFileSync(logoSrc, path.join(distAssetsDir, "logo.png"));
  fs.copyFileSync(logoSrc, path.join(androidAssetsDir, "logo.png"));
}

console.log(`Built self-contained WebView bundle -> ${path.relative(rootDir, distHtmlPath)}`);
console.log(`Synced Android assets -> ${path.relative(rootDir, androidHtmlPath)}`);
