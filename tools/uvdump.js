// Dumps the texture boxes of Ice and Fire's dragon models (one line per cube: name parent u v w h d mirror)
// so TexGen can paint patterns onto the right body parts. Usage: node tools/uvdump.js <model.json> > tools/dragon_uv/<family>.txt
const m = JSON.parse(require('fs').readFileSync(process.argv[2], 'utf8'));
const out = [`# texture ${m.textureWidth} ${m.textureHeight}`];
(function walk(cubes, parent) {
  for (const c of cubes) {
    out.push([c.name.replace(/\s+/g, '_'), parent, c.txOffset[0], c.txOffset[1], ...c.dimensions.map(v => Math.round(v)), c.txMirror ? 1 : 0].join(' '));
    walk(c.children || [], c.name.replace(/\s+/g, '_'));
  }
})(m.cubes, '-');
console.log(out.join('\n'));
