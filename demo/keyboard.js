"use strict";

const panel = document.querySelector("#keyboard");
const rows = document.querySelector("#keys");
const languageName = document.querySelector("#language-name");
const sample = document.querySelector("#sample");
const canvas = document.querySelector("#cat");
const ctx = canvas.getContext("2d");
const reducedMotion = matchMedia("(prefers-reduced-motion: reduce)");
const ink = "#20212b";
const reaches = [null, null];
const stamps = [];
const keys = new Map();
const textLayers = [
  ["q w e r t y u i o p", "a s d f g h j k l", "z x c v b n m"],
  ["1 2 3 4 5 6 7 8 9 0", "@ # ₫ % & - + ( )", "* \" ' : ; ! ?"],
  ["[ ] { } < > = / \\ |", "~ ` ^ _ € £ ¥ • …", "© ® ° § “ ” ’"]
];
let layer = 0;
let vietnamese = true;
let shifted = false;
let capsLock = false;
let lastShift = -500;
let lastHit = -1000;
let lastPaw = 1;
let animation = 0;
let blinkUntil = -1000;
let lastBlink = -3900;
let runVersion = 0;

function drawEllipse(x, y, width, height, fill) {
  ctx.beginPath();
  ctx.ellipse(x, y, width / 2, height / 2, 0, 0, Math.PI * 2);
  ctx.fillStyle = fill;
  ctx.fill();
}

function line(sx, sy, ex, ey, width, stroke) {
  ctx.beginPath();
  ctx.moveTo(sx, sy);
  ctx.quadraticCurveTo(sx + (ex - sx) * .25, ey - 4, ex, ey);
  ctx.lineCap = "round";
  ctx.lineWidth = width;
  ctx.strokeStyle = stroke;
  ctx.stroke();
}

function renderCat(now) {
  animation = 0;
  const width = panel.clientWidth;
  const height = panel.clientHeight;
  const center = width * .79;
  const headY = 23;
  ctx.clearRect(0, 0, width, height);
  for (let i = stamps.length - 1; i >= 0; i--) {
    const mark = stamps[i];
    const age = now - mark.start;
    if (age >= 420) { stamps.splice(i, 1); continue; }
    if (age < 0) continue;
    const tint = `rgba(91, 39, 66, ${.45 * (1 - age / 420)})`;
    drawEllipse(mark.x, mark.y + 6, 9, 6, tint);
    for (const toe of [-1, 0, 1]) drawEllipse(mark.x + toe * 4, mark.y + (toe ? 2 : 0), 3, 4, tint);
  }
  for (const [paw, reach] of reaches.entries()) {
    const sx = center + (paw ? 8 : -8), sy = headY + 8;
    const age = reach ? now - reach.start : 0;
    const phase = !reach ? 0 : age < reach.travel ? age / reach.travel
      : Math.max(0, 1 - Math.max(0, age - reach.travel - 22) / 124);
    const amount = Math.sin(Math.PI / 2 * phase);
    line(sx, sy, sx + ((reach?.x ?? sx) - sx) * amount,
      sy + 17 + ((reach?.y ?? sy + 17) - sy - 17) * amount, 7, ink);
  }

  ctx.save();
  ctx.translate(center, headY);
  ctx.beginPath();
  ctx.moveTo(-19, 1);
  ctx.lineTo(-16, -17);
  ctx.quadraticCurveTo(-15, -21, -12, -17);
  ctx.lineTo(-5, -10);
  ctx.quadraticCurveTo(0, -12, 6, -10);
  ctx.lineTo(14, -18);
  ctx.quadraticCurveTo(17, -20, 17, -16);
  ctx.lineTo(20, 1);
  ctx.bezierCurveTo(24, 21, -23, 21, -19, 1);
  ctx.fillStyle = ink;
  ctx.fill();
  const blinking = now < blinkUntil;
  const gaze = now - lastHit < 240 ? ((reaches[lastPaw]?.x ?? center) < center ? -1.4 : 1.4) : 0;
  for (const side of [-1, 1]) {
    drawEllipse(side * 8, 2, 10, blinking ? 1.6 : 7, "#fff");
    if (!blinking) drawEllipse(side * 8 + gaze, 2.4, 3, 5, ink);
    line(side * 11, 8, side * 22, 7, 1, "#777681");
    line(side * 12, 10, side * 20, 11, 1, "#777681");
  }
  drawEllipse(0, 7, 4, 2.5, "#f1a0bf");
  ctx.restore();
  if (stamps.length || now - lastHit < 320 || blinking) requestFrame();
}

function requestFrame() {
  if (!animation && !document.hidden) animation = requestAnimationFrame(renderCat);
}

function resizeCanvas() {
  const dpr = window.devicePixelRatio || 1;
  canvas.width = panel.clientWidth * dpr;
  canvas.height = panel.clientHeight * dpr;
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  requestFrame();
}
new ResizeObserver(resizeCanvas).observe(panel);
document.addEventListener("visibilitychange", () => {
  if (!document.hidden) { requestFrame(); return; }
  cancelAnimationFrame(animation);
  animation = 0;
  reaches.fill(null);
  stamps.length = 0;
  lastHit = blinkUntil = -1000;
});

function hit(button) {
  const box = button.getBoundingClientRect();
  const origin = panel.getBoundingClientRect();
  const x = box.left + box.width / 2 - origin.left;
  const y = box.top + box.height / 2 - origin.top;
  const now = performance.now();
  const preferred = x < panel.clientWidth * .79 ? 0 : 1;
  const paw = now - (reaches[preferred]?.start ?? -1000) < 155 ? 1 - lastPaw : preferred;
  const travel = now - lastHit < 110 ? 43 : 77;
  lastHit = now;
  lastPaw = paw;
  if (!reducedMotion.matches) {
    reaches[paw] = { x, y, start: now, travel };
    if (now - lastBlink >= 3900) {
      lastBlink = now;
      blinkUntil = now + 125;
    }
    if (stamps.length >= 12) stamps.shift();
    stamps.push({ x, y, start: now + travel });
    requestFrame();
  }
  button.classList.add("hit");
  clearTimeout(button.hitTimer);
  button.hitTimer = setTimeout(() => button.classList.remove("hit"), 120);
}

function build() {
  rows.replaceChildren();
  keys.clear();
  languageName.textContent = vietnamese ? "TELEX" : "ENGLISH";
  const key = (id, title = id, label = title, weight = 1, kind = "") => ({ id, title, label, weight, kind });
  const letters = row => (shifted && layer === 0 ? row.toUpperCase() : row).split(" ").map(value => key(value));
  const layout = textLayers[layer];
  const modifier = layer === 0
    ? key("shift", capsLock ? "⇪" : "⇧", "Chữ hoa", 1.5, "fn")
    : key("page", layer === 1 ? "#+=" : "123", "Đổi trang ký hiệu", 1.5, "fn small");
  const specs = [
    letters(layout[0]),
    letters(layout[1]),
    [modifier, ...letters(layout[2]), key("delete", "⌫", "Xóa", 1.65, "fn")],
    [key("mode", layer ? "ABC" : "123", "Chuyển chữ và số", 1.1, "fn small"),
      key("language", vietnamese ? "VI" : "EN", "Đổi tiếng Việt hoặc tiếng Anh", .82, "lang small"),
      key(",", ",", "Dấu phẩy", .65), key("space", "dấu cách", "Dấu cách", 2.5, "small"),
      key(".", ".", "Dấu chấm", .65), key("enter", "↵", "Xuống dòng", 1.35, "enter")]
  ];
  for (const spec of specs) {
    const row = document.createElement("div");
    row.className = "row";
    row.style.gridTemplateColumns = spec.map(item => `minmax(0,${item.weight}fr)`).join(" ");
    for (const item of spec) {
      const button = document.createElement("button");
      button.type = "button";
      button.className = `key ${item.kind}`;
      button.dataset.key = item.id.toLowerCase();
      button.textContent = item.title;
      button.setAttribute("aria-label", item.label);
      if (item.id === "shift") button.setAttribute("aria-pressed", shifted);
      button.addEventListener("pointerdown", event => { if (item.id !== "delete") event.preventDefault(); });
      if (item.id === "delete") bindDelete(button);
      button.addEventListener("click", event => {
        if (item.id === "delete" && event.detail) return;
        runVersion++;
        press(item.id, button);
      });
      keys.set(item.id.toLowerCase(), button);
      row.append(button);
    }
    rows.append(row);
  }
}

function bindDelete(button) {
  let start;
  let timer;
  function stop() { clearTimeout(start); clearInterval(timer); }
  button.addEventListener("pointerdown", event => {
    if (event.button !== 0) return;
    event.preventDefault();
    runVersion++;
    button.setPointerCapture(event.pointerId);
    press("delete", button);
    start = setTimeout(() => {
      press("delete", button);
      timer = setInterval(() => press("delete", button), 65);
    }, 380);
  });
  button.addEventListener("pointermove", event => {
    const rect = button.getBoundingClientRect();
    if (event.clientX < rect.left || event.clientX > rect.right
        || event.clientY < rect.top || event.clientY > rect.bottom) stop();
  });
  for (const event of ["pointerup", "pointercancel", "lostpointercapture"]) button.addEventListener(event, stop);
}

function insert(id) {
  const start = sample.selectionStart, end = sample.selectionEnd;
  if (id === "delete") {
    let from = start;
    if (start === end && start > 0) {
      const previous = sample.value.slice(0, start);
      for (const part of new Intl.Segmenter().segment(previous)) from = part.index;
    }
    sample.setRangeText("", from, end, "end");
    return;
  }
  const value = id === "space" ? " " : id === "enter" ? "\n" : id;
  const convert = vietnamese && layer === 0 && start === end && !/^[\p{Letter}\p{Mark}]/u.test(sample.value.slice(end));
  const edit = convert ? telexEdit(sample.value.slice(Math.max(0, start - 64), start), value)
    : { delete: 0, insert: value };
  sample.setRangeText(edit.insert, start - edit.delete, end, "end");
}

function press(id, button) {
  if (button) hit(button);
  switch (id) {
    case "mode": layer = layer ? 0 : 1; break;
    case "page": layer = layer === 1 ? 2 : 1; break;
    case "language": vietnamese = !vietnamese; break;
    case "shift": {
      const now = performance.now();
      capsLock = !capsLock && shifted && now - lastShift < 300;
      shifted = capsLock || !shifted;
      lastShift = now;
      break;
    }
    default:
      insert(id);
      if (id.length !== 1 || !shifted || capsLock) return;
      shifted = false;
  }
  build();
}

function physicalKey(value) {
  if (value === " ") return "space";
  if (value === "Enter") return "enter";
  if (value === "Backspace") return "delete";
  if (value === "Shift") return "shift";
  return value;
}
sample.addEventListener("keydown", event => {
  if (event.metaKey || event.ctrlKey || event.altKey || event.isComposing) return;
  const id = physicalKey(event.key);
  if (id === "shift") { if (layer === 0) hit(keys.get("shift")); return; }
  if (id.length !== 1 && !["space", "enter", "delete"].includes(id)) return;
  event.preventDefault();
  runVersion++;
  press(id, keys.get(id.toLowerCase()));
});

document.querySelector("#clear").addEventListener("click", () => {
  runVersion++;
  sample.value = "";
  sample.focus({ preventScroll: true });
});
document.querySelector("#run").addEventListener("click", async () => {
  const version = ++runVersion;
  sample.value = "";
  vietnamese = true;
  layer = 0;
  shifted = capsLock = false;
  build();
  sample.focus({ preventScroll: true });
  for (const value of "Chaof banj! Meof ddang gox nhanhh⌫.") {
    await new Promise(resolve => setTimeout(resolve, value === " " ? 135 : 68));
    if (version !== runVersion) return;
    const id = value === "⌫" ? "delete" : physicalKey(value);
    const button = keys.get(id.toLowerCase());
    if (value === "!" && !button) {
      press("mode", keys.get("mode"));
      press("!", keys.get("!"));
      press("mode", keys.get("mode"));
    } else press(id, button);
  }
});
build();
