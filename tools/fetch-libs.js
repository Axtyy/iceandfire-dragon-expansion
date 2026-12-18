// Downloads the third-party mod jars the build needs into libs/ (they are not ours to redistribute, so they are not in git).
// Usage: node tools/fetch-libs.js   (Node.js 18+; used by the GitHub build, works locally too)
// Every file is checked against its SHA-256. To update a mod: change its entry here and its version in build.gradle.
const crypto = require('crypto');
const fs = require('fs');
const path = require('path');

const LIBS = path.join(__dirname, '..', 'libs');
const MODRINTH = 'https://cdn.modrinth.com/data';

const JARS = [
  { file: 'iceandfire-2.1.13-1.20.1-beta-5.jar', from: 'LVnvHVBp/versions/EzN8KQYF',
    sha256: '2b80245fc9b7d6fdc61d71f9892f4c6114eb7f303f65634845aaab25f84d1e82' },
  { file: 'citadel-2.6.3-1.20.1.jar', from: 'jJfV67b1/versions/lTAAe4sZ',
    sha256: '56c7ab87348a5292583aac787b6cf11b5193e77f02af1d17ea75a96f8640b3ce' },
  { file: 'jei-1.20.1-forge-15.75.0.244.jar', from: 'u6dRKJwZ/versions/8v3RFqan',
    sha256: '55bcbee33cae77741b98f5a62a9e2085bf12a76565f0b4d035cab635fd01445c' },
  { file: 'Jade-1.20.1-Forge-11.13.3.jar', from: 'nvQzSEkH/versions/xJQHCmWJ',
    sha256: 'a632c77975e5aedff6322b0072f8b0db3f5d4bf914df6bdcc87d1aea4d5f55f4' },
  { file: 'BiomesOPlenty-1.20.1-18.0.0.592.jar', from: 'HXF82T3G/versions/zAvWfIlG',
    sha256: 'c587b49931e62f89c2673936a5e7269c6daabb713dbcc30813cb0f76da37e01d' },
  { file: 'TerraBlender-forge-1.20.1-3.0.1.11.jar', from: 'kkmrDlKT/versions/IfcgopfA',
    sha256: '63da472e55998162159ef3038ee9561bf5c23a4430e4155301cbecbf65d1e80a' },
];

const sha256 = data => crypto.createHash('sha256').update(data).digest('hex');
const sleep = ms => new Promise(resolve => setTimeout(resolve, ms));

async function download(url, attempts = 4) {
  for (let i = 1; ; i++) {
    try {
      const response = await fetch(url, { signal: AbortSignal.timeout(120000) });
      if (!response.ok) throw new Error(`HTTP ${response.status}`);
      return Buffer.from(await response.arrayBuffer());
    } catch (e) {
      if (i >= attempts) throw new Error(`could not download ${url}: ${e.message}`);
      console.log(`  attempt ${i} failed (${e.message}), retrying`);
      await sleep(i * 3000);
    }
  }
}

async function main() {
  fs.mkdirSync(LIBS, { recursive: true });
  for (const jar of JARS) {
    const target = path.join(LIBS, jar.file);
    if (fs.existsSync(target)) {
      // Never replace a jar somebody put there on purpose.
      if (sha256(fs.readFileSync(target)) !== jar.sha256) {
        throw new Error(`${target} is not the expected file. Delete it to download the right one.`);
      }
      console.log(`ok          ${jar.file}`);
      continue;
    }
    const data = await download(`${MODRINTH}/${jar.from}/${jar.file}`);
    const got = sha256(data);
    if (got !== jar.sha256) {
      throw new Error(`${jar.file} has the wrong checksum: expected ${jar.sha256}, got ${got}`);
    }
    fs.writeFileSync(target, data);
    console.log(`downloaded  ${jar.file}`);
  }
}

main().catch(e => {
  console.error(`error: ${e.message}`);
  process.exitCode = 1;
});
