const assert = require("node:assert/strict");
const path = require("node:path");
const { pathToFileURL } = require("node:url");
const { chromium } = require("playwright-core");

(async () => {
  const root = path.resolve(__dirname, "..");
  const browser = await chromium.launch({ executablePath: process.env.MEO_CHROME || undefined });
  try {
    const page = await browser.newPage({ viewport: { width: 1180, height: 780 } });
    const errors = [];
    page.on("pageerror", error => errors.push(error.message));
    await page.addInitScript(() => {
      const clear = CanvasRenderingContext2D.prototype.clearRect;
      window.mascotFrames = 0;
      CanvasRenderingContext2D.prototype.clearRect = function (...args) {
        if (this.canvas.id === "cat") window.mascotFrames++;
        return clear.apply(this, args);
      };
    });
    await page.goto(pathToFileURL(path.join(root, "demo/index.html")).href);
    const key = value => page.locator(`[data-key="${value}"]`);
    const sample = page.locator("#sample");
    await sample.focus();

    const alphaAtKey = (value, darkOnly = false) => page.evaluate(({ value, darkOnly }) => {
      const button = document.querySelector(`[data-key="${value}"]`);
      const rect = button.getBoundingClientRect();
      const canvas = document.querySelector("canvas");
      const origin = canvas.getBoundingClientRect();
      const x = Math.round(rect.x + rect.width / 2 - origin.x);
      const y = Math.round(rect.y + rect.height / 2 - origin.y);
      const bytes = canvas.getContext("2d").getImageData(x - 4, y - 4, 9, 15).data;
      for (let at = 0; at < bytes.length; at += 4) {
        if (bytes[at + 3] > (darkOnly ? 245 : 15) && (!darkOnly || bytes[at] < 50)) return true;
      }
      return false;
    }, { value, darkOnly });

    await key("q").click();
    await page.waitForFunction(() => stamps.length === 1);
    await page.waitForFunction(() => {
      const item = reaches.find(Boolean);
      return performance.now() > item.start + item.travel + 5;
    });
    assert(await alphaAtKey("q", true), "The paw reaches the center of Q");
    await page.waitForTimeout(190);
    assert(await alphaAtKey("q"), "A stamp remains after the paw retracts");
    assert.equal(await alphaAtKey("q", true), false, "The paw has retracted");
    await page.waitForTimeout(400);
    assert.equal(await alphaAtKey("q"), false, "The stamp faded");

    await sample.fill("Nguye\u0302n");
    await sample.evaluate(field => field.setSelectionRange(field.value.length, field.value.length));
    await page.keyboard.press("x");
    assert.equal(await sample.inputValue(), "Nguyễn", "Telex converts decomposed Vietnamese at the cursor");

    await sample.fill("hoaAnh");
    await sample.evaluate(field => field.setSelectionRange(3, 3));
    await page.keyboard.press("f");
    assert.equal(await sample.inputValue(), "hoafAnh", "Typing in the middle preserves both sides");

    await sample.fill("hoa\u0301");
    await sample.evaluate(field => field.setSelectionRange(3, 3));
    await page.keyboard.press("f");
    assert.equal(await sample.inputValue(), "hoaf\u0301", "Typing before a combining mark leaves the earlier word untouched");

    await sample.fill("Giữ vùng bôi đen");
    await sample.evaluate(field => field.setSelectionRange(4, field.value.length));
    await page.keyboard.press("s");
    assert.equal(await sample.inputValue(), "Giữ s", "A selected range is replaced without rewriting the previous word");

    await sample.fill("");
    await page.keyboard.type("Chaof banj. ".repeat(8), { delay: 28 });
    assert.equal(await sample.inputValue(), "Chào bạn. ".repeat(8));
    assert(await page.evaluate(() => reaches.every(reach => reach && reach.travel === 43)));
    assert(await page.evaluate(() => stamps.length <= 12));
    await page.keyboard.type("tieengs", { delay: 28 });
    assert((await sample.inputValue()).endsWith("tiếng"));
    // Capture the delete target in the same frame window as the reach.
    const point = await key("delete").boundingBox();
    await page.mouse.move(point.x + point.width / 2, point.y + point.height / 2);
    await page.mouse.down();
    await page.waitForFunction(() => performance.now() - lastHit > 51);
    assert(await alphaAtKey("delete", true), "The paw reaches the Delete key");
    await page.waitForTimeout(500);
    await page.mouse.up();
    const remaining = await sample.inputValue();
    await page.waitForTimeout(155);
    assert.equal(await sample.inputValue(), remaining, "Release cancels Delete repeat");
    assert(remaining.length < "Chào bạn. ".repeat(8).length + "tiếng".length - 3);

    await sample.fill("");
    await key("shift").click();
    await key("a").click();
    await key("language").click();
    await page.keyboard.type("as");
    await key("mode").click();
    await key("1").click();
    await key("page").click();
    await key("€").click();
    await key("enter").click();
    assert.equal(await sample.inputValue(), "Aas1€\n");

    await page.locator("#run").click();
    await page.waitForFunction(() => document.querySelector("#sample").value === "Chào bạn! Mèo đang gõ nhanh.");
    await page.waitForTimeout(510);
    await page.screenshot({ path: path.join(root, "artifacts/demo.png") });
    const idleFrames = await page.evaluate(() => window.mascotFrames);
    await page.waitForTimeout(4100);
    assert.equal(await page.evaluate(() => window.mascotFrames), idleFrames, "Idle canvas must not animate");

    const mobile = await browser.newPage({
      viewport: { width: 390, height: 730 }, isMobile: true, hasTouch: true, reducedMotion: "reduce"
    });
    await mobile.goto(pathToFileURL(path.join(root, "demo/index.html")).href);
    await mobile.locator('[data-key="j"]').tap();
    assert.equal(await mobile.locator("#sample").inputValue(), "j");
    assert(await mobile.evaluate(() => reaches.every(reach => reach === null) && stamps.length === 0));
    assert(await mobile.evaluate(() => document.documentElement.scrollWidth === innerWidth));
    assert.deepEqual(errors, []);
    console.log("Chromium: Telex at the cursor, Unicode, selection, and simulated 28 ms typing verified.");
    console.log("Chromium: key reach, stamp fade, Delete hold, Shift, EN, symbols, Enter, touch, and reduced motion verified.");
  } finally {
    await browser.close();
  }
})().catch(error => { console.error(error); process.exitCode = 1; });
