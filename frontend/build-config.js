// Generates assets/js/env.js during Vercel deployment from API_BASE_URL env var.
const fs = require('fs');
const path = require('path');

const apiBaseUrl = process.env.API_BASE_URL || '';
const outPath = path.join(__dirname, 'assets', 'js', 'env.js');

const content = `// Auto-generated at build time from environment variables\nwindow.__CAMPUSCONNECT_ENV__ = ${JSON.stringify(
  { API_BASE_URL: apiBaseUrl },
  null,
  2
)};\n`;

fs.mkdirSync(path.dirname(outPath), { recursive: true });
fs.writeFileSync(outPath, content, 'utf8');
console.log('Generated assets/js/env.js with API_BASE_URL=' + (apiBaseUrl || '(not set)'));
