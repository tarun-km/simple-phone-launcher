// Draws the illustrated family and album pictures used in screenshots, so no real person's
// photo is ever published. Writes SVG files to ./svg; render-demo-art.sh turns them into JPEGs.
import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const out = join(dirname(fileURLToPath(import.meta.url)), 'svg');
mkdirSync(out, { recursive: true });
const svg = (w, h, body) => `<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 ${w} ${h}">${body}</svg>`;

const face = ({ skin, shade, brow = '#2a1c18', glasses = false, beard = '', bindi = '', old = false }) => `
  <path d="M372 560 q38 60 88 60 q50 0 88 -60 l0 130 l-176 0z" fill="${shade}"/>
  <ellipse cx="318" cy="440" rx="26" ry="38" fill="${shade}"/><ellipse cx="602" cy="440" rx="26" ry="38" fill="${shade}"/>
  <path d="M320 380 q0 -170 140 -170 q140 0 140 170 q0 240 -140 240 q-140 0 -140 -240z" fill="${skin}"/>
  ${beard}
  <path d="M362 398 q28 -20 58 -4" stroke="${brow}" stroke-width="11" fill="none" stroke-linecap="round"/>
  <path d="M500 394 q30 -16 58 4" stroke="${brow}" stroke-width="11" fill="none" stroke-linecap="round"/>
  <path d="M368 446 q25 -26 50 0" stroke="#2a1c18" stroke-width="10" fill="none" stroke-linecap="round"/>
  <path d="M502 446 q25 -26 50 0" stroke="#2a1c18" stroke-width="10" fill="none" stroke-linecap="round"/>
  <path d="M460 452 q-16 44 4 48" stroke="${shade}" stroke-width="9" fill="none" stroke-linecap="round"/>
  <ellipse cx="376" cy="500" rx="28" ry="17" fill="#e8705a" opacity=".28"/><ellipse cx="546" cy="500" rx="28" ry="17" fill="#e8705a" opacity=".28"/>
  <path d="M402 526 q58 66 118 0 q-58 20 -118 0z" fill="#fff"/><path d="M402 526 q58 66 118 0" stroke="#9c3b30" stroke-width="9" fill="none" stroke-linecap="round"/>
  ${glasses ? `<g fill="none" stroke="#1b1d21" stroke-width="9"><rect x="342" y="412" width="98" height="72" rx="32"/><rect x="480" y="412" width="98" height="72" rx="32"/><path d="M440 440 q20 -10 40 0"/></g>` : ''}
  ${old ? `<path d="M350 520 q8 28 24 40 M570 520 q-8 28 -24 40" stroke="${shade}" stroke-width="6" fill="none" stroke-linecap="round"/>` : ''}
  ${bindi}`;

const portrait = (bg1, bg2, back, body, f, front) => svg(920, 920, `
  <defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="${bg1}"/><stop offset="1" stop-color="${bg2}"/></linearGradient></defs>
  <rect width="920" height="920" fill="url(#g)"/><circle cx="700" cy="210" r="150" fill="#fff" opacity=".18"/><circle cx="170" cy="640" r="220" fill="#fff" opacity=".12"/>
  ${back}${body}${f}${front}`);

const people = {
  priya: portrait('#f9b79a', '#f3d3b0',
    '<path d="M270 460 q-20 -310 190 -310 q210 0 190 310 q10 210 60 330 l-500 0 q50 -120 60 -330z" fill="#241815"/>',
    '<path d="M150 920 q10 -250 230 -270 q80 70 160 0 q220 20 230 270z" fill="#0e9762"/><path d="M380 650 q80 110 160 0 l26 8 q-104 160 -212 0z" fill="#ffd400"/>',
    face({ skin: '#c98a62', shade: '#b27651', bindi: '<circle cx="460" cy="360" r="11" fill="#c62828"/>' }),
    '<path d="M306 420 q-6 -236 154 -236 q160 0 154 236 q-40 -120 -150 -158 q-100 50 -158 158z" fill="#2f201b"/><circle cx="318" cy="492" r="11" fill="#ffd400"/><circle cx="602" cy="492" r="11" fill="#ffd400"/>'),
  ravi: portrait('#9fc9e8', '#cfe3ea', '',
    '<path d="M130 920 q10 -250 240 -272 q90 70 180 0 q230 22 240 272z" fill="#f2f3f5"/><path d="M370 648 l90 100 l90 -100 l34 14 l-86 126 l-38 -34 l-38 34 l-86 -126z" fill="#2f5d8c"/>',
    face({ skin: '#b87a52', shade: '#a06743', glasses: true, beard: '<path d="M322 440 q6 200 138 200 q132 0 138 -200 q-22 70 -60 72 q-78 -34 -156 0 q-38 -2 -60 -72z" fill="#1f1613"/>' }),
    '<path d="M304 400 q-26 -224 156 -230 q190 -4 156 230 q-14 -66 -44 -96 q-110 24 -200 -22 q-54 40 -68 118z" fill="#1f1613"/>'),
  meera: portrait('#ffe07a', '#ffc9a3',
    '<circle cx="268" cy="250" r="86" fill="#2b1b16"/><circle cx="652" cy="250" r="86" fill="#2b1b16"/><circle cx="300" cy="290" r="20" fill="#e8425a"/><circle cx="620" cy="290" r="20" fill="#e8425a"/>',
    '<path d="M190 920 q10 -220 200 -250 q70 50 140 0 q190 30 200 250z" fill="#e8425a"/><g fill="#fff" opacity=".85"><circle cx="330" cy="800" r="16"/><circle cx="460" cy="770" r="16"/><circle cx="590" cy="800" r="16"/><circle cx="395" cy="870" r="16"/><circle cx="525" cy="870" r="16"/></g>',
    face({ skin: '#d49a70', shade: '#bd845c' }),
    '<path d="M306 410 q-10 -226 154 -226 q164 0 154 226 q-30 -130 -154 -130 q-124 0 -154 130z" fill="#2b1b16"/>'),
  appa: portrait('#b9dcc6', '#e7ead2', '',
    '<path d="M130 920 q10 -250 240 -272 q90 60 180 0 q230 22 240 272z" fill="#fbf7ef"/><path d="M430 672 l30 34 l30 -34 l0 248 l-60 0z" fill="#ece5d6"/>',
    face({ skin: '#ad7250', shade: '#965f40', brow: '#d8d8d8', glasses: true, old: true, beard: '<path d="M396 510 q64 -34 128 0 q-20 22 -64 12 q-44 10 -64 -12z" fill="#e4e4e4"/>' }),
    '<path d="M304 420 q-22 -120 20 -168 q-6 100 -20 168z M616 420 q22 -120 -20 -168 q6 100 20 168z" fill="#dedede"/><path d="M330 268 q50 -96 130 -96 q84 0 130 96 q-130 -66 -260 0z" fill="#e8e8e8"/>'),
};

const scenes = {
  'album-1-hills': svg(1080, 1350, `<defs><linearGradient id="s" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#f7a072"/><stop offset=".6" stop-color="#fbe0c3"/></linearGradient></defs>
    <rect width="1080" height="1350" fill="url(#s)"/><circle cx="760" cy="430" r="120" fill="#ffd400"/>
    <path d="M0 760 q220 -240 470 -60 q240 -260 610 40 V1350 H0z" fill="#7fb69a"/><path d="M0 920 q300 -190 560 -30 q260 -140 520 20 V1350 H0z" fill="#3f8f6c"/>
    <path d="M0 1100 q380 -160 1080 -20 V1350 H0z" fill="#1f6b4c"/><g fill="#fff"><path d="M210 1010 h150 v110 h-150z"/></g><path d="M190 1015 l95 -80 l95 80z" fill="#c4502c"/><rect x="262" y="1060" width="44" height="60" fill="#1b1d21"/>`),
  'album-2-beach': svg(1080, 1350, `<rect width="1080" height="1350" fill="#bfe3f2"/><circle cx="260" cy="280" r="100" fill="#ffd400"/><rect y="640" width="1080" height="300" fill="#2e8fb5"/>
    <path d="M0 700 q90 -30 180 0 t180 0 t180 0 t180 0 t180 0 t180 0" stroke="#fff" stroke-width="10" fill="none" opacity=".7"/><path d="M0 900 q280 -60 560 0 t520 -10 V1350 H0z" fill="#f3d7a2"/>
    <path d="M620 1130 L760 760" stroke="#1b1d21" stroke-width="14"/><path d="M560 850 q90 -190 330 -90 q50 40 60 120z" fill="#e8425a"/><path d="M700 795 q40 -60 110 -60 l130 145z" fill="#fff" opacity=".7"/>
    <g fill="#1b1d21"><circle cx="330" cy="985" r="34"/><path d="M290 1140 q40 -140 80 0z"/><circle cx="440" cy="1030" r="26"/><path d="M412 1140 q28 -100 56 0z"/></g>`),
  'album-3-festival': svg(1080, 1350, `<defs><radialGradient id="n" cx=".5" cy=".6"><stop offset="0" stop-color="#7a2e5d"/><stop offset="1" stop-color="#23123a"/></radialGradient></defs><rect width="1080" height="1350" fill="url(#n)"/>
    ${[[180, 860], [400, 960], [660, 960], [890, 860], [540, 780]].map(([x, y]) => `<ellipse cx="${x}" cy="${y - 80}" rx="70" ry="110" fill="#ffd400" opacity=".22"/><path d="M${x} ${y - 150} q44 70 0 104 q-44 -34 0 -104z" fill="#ffd400"/><path d="M${x - 90} ${y - 46} q90 40 180 0 q-20 90 -90 90 q-70 0 -90 -90z" fill="#d2622a"/>`).join('')}
    ${[[250, 300, '#ffd400'], [800, 240, '#ff7d9c'], [560, 440, '#7fe0b5']].map(([x, y, c]) => Array.from({ length: 14 }, (_, i) => { const a = i / 14 * 6.283; return `<line x1="${x + 46 * Math.cos(a)}" y1="${y + 46 * Math.sin(a)}" x2="${x + 130 * Math.cos(a)}" y2="${y + 130 * Math.sin(a)}" stroke="${c}" stroke-width="11" stroke-linecap="round"/>`; }).join('')).join('')}`),
};
for (const [n, s] of Object.entries({ ...people, ...scenes })) writeFileSync(join(out, `${n}.svg`), s);
console.log('ok');
