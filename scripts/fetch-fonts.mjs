import fs from 'node:fs';
import path from 'node:path';

const fontDir = path.resolve('cache/fonts');
fs.mkdirSync(fontDir, { recursive: true });

const ASSETS = [
  {
    file: 'GoogleSansFlex.ttf',
    minSize: 500_000,
    url: 'https://raw.githubusercontent.com/google/fonts/main/ofl/googlesansflex/GoogleSansFlex%5BROND%2Copsz%2Cslnt%2Cwdth%2Cwght%5D.ttf'
  },
  {
    file: 'RobotoFlex.ttf',
    minSize: 500_000,
    url: 'https://raw.githubusercontent.com/google/fonts/main/ofl/robotoflex/RobotoFlex%5BGRAD%2Copsz%2Cslnt%2Cwdth%2Cwght%5D.ttf'
  },
  {
    file: 'JetBrainsMono.ttf',
    minSize: 150_000,
    url: 'https://raw.githubusercontent.com/google/fonts/main/ofl/jetbrainsmono/JetBrainsMono%5Bwght%5D.ttf'
  },
  {
    file: 'MaterialSymbolsRounded.ttf',
    minSize: 1_000_000,
    url: 'https://raw.githubusercontent.com/google/material-design-icons/master/variablefont/MaterialSymbolsRounded%5BFILL%2CGRAD%2Copsz%2Cwght%5D.ttf'
  },
  {
    file: 'MaterialSymbolsRounded.codepoints',
    minSize: 10_000,
    url: 'https://raw.githubusercontent.com/google/material-design-icons/master/variablefont/MaterialSymbolsRounded%5BFILL%2CGRAD%2Copsz%2Cwght%5D.codepoints'
  }
];

for (const item of ASSETS) {
  const dest = path.join(fontDir, item.file);
  if (fs.existsSync(dest) && fs.statSync(dest).size >= item.minSize) {
    console.log(`CACHED ${item.file} (${fs.statSync(dest).size} bytes)`);
    continue;
  }
  const res = await fetch(item.url);
  if (!res.ok) throw new Error(`HTTP ${res.status} for ${item.url}`);
  const buf = Buffer.from(await res.arrayBuffer());
  fs.writeFileSync(dest, buf);
  console.log(`FETCHED ${item.file} (${buf.length} bytes)`);
}
