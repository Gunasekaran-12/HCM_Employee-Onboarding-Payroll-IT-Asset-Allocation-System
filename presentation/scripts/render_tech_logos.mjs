import { chromium } from '../../hcm-frontend/node_modules/playwright/index.mjs';
import fs from 'node:fs';
import path from 'node:path';

const OUT = path.resolve('d:/WEB PROJECTS/HCM/presentation/assets/logos');
fs.mkdirSync(OUT, { recursive: true });

const LOGOS = {
  react: `<svg viewBox="0 0 64 64" xmlns="http://www.w3.org/2000/svg"><circle cx="32" cy="32" r="5.5" fill="#61DAFB"/><g fill="none" stroke="#61DAFB" stroke-width="2.8"><ellipse cx="32" cy="32" rx="26" ry="10"/><ellipse cx="32" cy="32" rx="26" ry="10" transform="rotate(60 32 32)"/><ellipse cx="32" cy="32" rx="26" ry="10" transform="rotate(120 32 32)"/></g></svg>`,
  typescript: `<svg viewBox="0 0 64 64" xmlns="http://www.w3.org/2000/svg"><rect x="4" y="4" width="56" height="56" rx="8" fill="#3178C6"/><text x="34" y="49" font-family="Arial,sans-serif" font-weight="900" font-size="30" fill="#FFFFFF" text-anchor="middle">TS</text></svg>`,
  tailwind: `<svg viewBox="0 0 64 64" xmlns="http://www.w3.org/2000/svg"><path d="M32 14c-8.5 0-13.8 4.3-16 12.8 3.2-4.3 6.9-5.9 11.2-4.8 2.4.6 4.2 2.4 6.1 4.3C36.5 29.6 40.2 33 48 33c8.5 0 13.8-4.3 16-12.8-3.2 4.3-6.9 5.9-11.2 4.8-2.4-.6-4.2-2.4-6.1-4.3C43.5 17.4 39.8 14 32 14zM16 33c-8.5 0-13.8 4.3-16 12.8 3.2-4.3 6.9-5.9 11.2-4.8 2.4.6 4.2 2.4 6.1 4.3C20.5 48.6 24.2 52 32 52c8.5 0 13.8-4.3 16-12.8-3.2 4.3-6.9 5.9-11.2 4.8-2.4-.6-4.2-2.4-6.1-4.3C27.5 36.4 23.8 33 16 33z" fill="#38BDF8"/></svg>`,
  java: `<svg viewBox="0 0 64 64" xmlns="http://www.w3.org/2000/svg"><path d="M24 44s-4 2.3 2.8 3.1c8.3.9 12.5.8 21.7-.9 0 0 2.4 1.5 5.8 2.8-20.5 8.8-46.4-.5-30.3-5zM21.5 37s-4.5 3.3 2.4 4c8.9.9 16 1 28.2-1.3 0 0 1.7 1.7 4.3 2.6-24.9 7.3-52.6.6-34.9-5.3z" fill="#5382A1"/><path d="M36 27c5 5.8-1.3 11-1.3 11s12.7-6.5 6.9-14.7c-5.4-7.6-9.5-11.4 12.9-24.4 0 .1-35.2 8.8-18.5 28.1z" fill="#E76F00"/><path d="M26 52.5c7.8 2 19.7 1.8 26.2-.5 0 0-1.6 1.3-3.9 2.2-7.8 2.8-22.8 3.1-30.4.8 0 0 1.6 1.1 8.1-2.5z" fill="#5382A1"/></svg>`,
  springboot: `<svg viewBox="0 0 64 64" xmlns="http://www.w3.org/2000/svg"><polygon points="32,4 58,18 58,46 32,60 6,46 6,18" fill="#6DB33F"/><path d="M32 16v14M22 22a14 14 0 1 0 20 0" fill="none" stroke="#FFFFFF" stroke-width="4.5" stroke-linecap="round"/></svg>`,
  security: `<svg viewBox="0 0 64 64" xmlns="http://www.w3.org/2000/svg"><path d="M32 5L10 14v17c0 14.3 9.4 27.6 22 31 12.6-3.4 22-16.7 22-31V14L32 5z" fill="#10B981"/><path d="M23 32l6 6 12-13" fill="none" stroke="#FFFFFF" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/></svg>`,
  mysql: `<svg viewBox="0 0 64 64" xmlns="http://www.w3.org/2000/svg"><ellipse cx="32" cy="16" rx="22" ry="8" fill="#00758F"/><path d="M10 16v14c0 4.4 9.8 8 22 8s22-3.6 22-8V16" fill="#00758F" opacity="0.88"/><path d="M10 30v16c0 4.4 9.8 8 22 8s22-3.6 22-8V30" fill="#F29111" opacity="0.9"/><ellipse cx="32" cy="16" rx="22" ry="8" fill="#38BDF8" opacity="0.35"/></svg>`,
  git: `<svg viewBox="0 0 64 64" xmlns="http://www.w3.org/2000/svg"><rect x="13" y="13" width="38" height="38" rx="6" transform="rotate(45 32 32)" fill="#F05032"/><circle cx="32" cy="23" r="4" fill="#FFF"/><circle cx="32" cy="41" r="4" fill="#FFF"/><circle cx="42" cy="32" r="4" fill="#FFF"/><path d="M32 23v18M32 23l10 9" stroke="#FFF" stroke-width="3.5"/></svg>`,
  maven: `<svg viewBox="0 0 64 64" xmlns="http://www.w3.org/2000/svg"><rect x="6" y="10" width="52" height="44" rx="10" fill="#C71A36"/><path d="M16 44V20l16 14 16-14v24" fill="none" stroke="#FFFFFF" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/></svg>`,
  oracle: `<svg viewBox="0 0 64 64" xmlns="http://www.w3.org/2000/svg"><rect x="6" y="18" width="52" height="28" rx="14" fill="none" stroke="#F80000" stroke-width="8"/></svg>`
};

async function run() {
  const browser = await chromium.launch({ channel: 'chrome', headless: true });
  const page = await browser.newPage({ viewport: { width: 128, height: 128 }, deviceScaleFactor: 2 });
  for (const [name, svg] of Object.entries(LOGOS)) {
    await page.setContent(`<html><body style="margin:0;background:transparent;display:flex;align-items:center;justify-content:center;width:128px;height:128px;">${svg.replace('<svg ', '<svg width="112" height="112" ')}</body></html>`);
    await page.screenshot({ path: path.join(OUT, `${name}.png`), omitBackground: true });
  }
  await browser.close();
  console.log('Rendered', Object.keys(LOGOS).length, 'logos.');
}
run();
