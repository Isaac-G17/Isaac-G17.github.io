import { cpSync, mkdirSync } from 'node:fs';

const root = new URL('../', import.meta.url);
const output = new URL('dist/vercel/', root);
const siteEntries = ['index.html', 'robots.txt', 'sitemap.xml', 'public', 'src'];

mkdirSync(output, { recursive: true });

for (const entry of siteEntries) {
  cpSync(new URL(entry, root), new URL(entry, output), { recursive: true });
}
