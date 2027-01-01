const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");
const root = path.resolve(__dirname, "..");
const apply = vm.runInNewContext(fs.readFileSync(path.join(root, "demo/telex.js"), "utf8") + "\ntelexEdit;");
const contexts = process.argv[3] === "context";
const trace = process.argv[4] === "trace";
const cases = fs.readFileSync(process.argv[2], "utf8").replace(/\n$/, "").split("\n");

function insert(text, key) {
  const context = text.slice(-64);
  const edit = apply(context, key);
  if (!Number.isInteger(edit.delete) || edit.delete < 0 || edit.delete > context.length) {
    throw new Error("Edit exceeds document context");
  }
  return text.slice(0, text.length - edit.delete) + edit.insert;
}

for (const row of cases) {
  const columns = row.split("\t");
  const text = contexts ? insert(columns[0], columns[1]) : [...columns[0]].reduce(insert, "");
  if (trace) console.log(text.normalize("NFC"));
  else if (text !== columns[contexts ? 2 : 1]) throw new Error(`${row}: got ${text}`);
}
if (!trace) console.log(`Demo/JS: ${cases.length} cases verified.`);
