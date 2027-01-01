"use strict";

let state = 0x23b7;
function pick(values) {
  state = (Math.imul(state, 1664525) + 1013904223) >>> 0;
  return values[(state >>> 10) % values.length];
}

const fragments = [
  "", "", "a", "A", "w", "d", "ch", "nh", "ng", "qu", "gi", "h", "kh", "tr", "th",
  "u", "o", "y", "ă", "Ơ", "ư", "uơ", "ươ", "uô", "ưo", "á", "ụ", "i", "ia",
  "uou", "uyê", "iêu", "ey", "ui", "ao", "n", "t", "nh", "ch", "ng", "c", "Z", "f", "áá",
  "á".normalize("NFD"), "ậ".normalize("NFD"), "ỡ".normalize("NFD"), "-", "!", " ", "2", "🙂"
];
const commands = ["a", "e", "o", "s", "f", "r", "x", "j", "z", "w", "d", "i", "u", "n", "G", "c", " ", "🙂"];
for (let run = 0; run < 4096; run++) {
  const context = Array.from({ length: pick([1, 2, 2, 3, 4, 6]) }, () => pick(fragments)).join("");
  process.stdout.write(`${context}\t${pick(commands)}\n`);
}
