"use strict";

const telexEdit = (() => {
  const families = ["aáàảãạ", "ăắằẳẵặ", "âấầẩẫậ", "eéèẻẽẹ", "êếềểễệ", "iíìỉĩị",
    "oóòỏõọ", "ôốồổỗộ", "ơớờởỡợ", "uúùủũụ", "ưứừửữự", "yýỳỷỹỵ"];
  const vowels = new Map(families.flatMap((row, family) =>
    [...row].map((value, tone) => [value, { family, tone }])));
  const codas = new Set(["", "c", "ch", "m", "n", "ng", "nh", "p", "t"]);
  const choices = { a: ["a", "â", "uy"], e: ["e", "ê", "u"], o: ["o", "ô", "i"], w: ["aou", "ăơư", "ioy"] };
  const marks = "\u0300\u0301\u0302\u0303\u0306\u0309\u031B\u0323";
  const isLetter = value => /^[a-zđ]$/iu.test(value) || vowels.has(value.toLowerCase());

  function nucleus(lower) {
    let first = [...lower].findIndex(value => vowels.has(value));
    if (first < 0) return null;
    let end = first;
    while (end < lower.length && vowels.has(lower[end])) end++;
    if (!codas.has(lower.slice(end))) return null;
    if (first === 1 && (lower.startsWith("qu") || (lower.startsWith("gi") && end - first > 1))) first++;
    return first < end && end - first <= 3 ? { first, end, closed: end < lower.length } : null;
  }

  function set(word, index, value) {
    word[index] = word[index] === word[index].toUpperCase() ? value.toUpperCase() : value;
  }

  function restore(word, {first, end, closed}, tone) {
    const count = end - first;
    let index = first + Number(count === 3 || (closed && count === 2));
    for (let at = end - 1; at >= first; at--) {
      if (!"ăâêôơ".includes(word[at].toLowerCase())) continue;
      index = at;
      break;
    }
    const family = vowels.get(word[index].toLowerCase()).family;
    set(word, index, families[family][tone]);
  }

  function difference(original, normalized, after, input) {
    const result = after.join("");
    if (result === normalized + input) return { delete: 0, insert: input };
    let common = 0;
    while (common < original.length && common < result.length && original[common] === result[common]) common++;
    return { delete: original.length - common, insert: result.slice(common) };
  }

  // 1 applies a shape, -1 escapes a repeated shape, and 0 leaves the key literal.
  function shape(word, lower, {first, end}, key) {
    if (key === "w") {
      for (let index = end - 2; index >= first; index--) {
        const pair = lower.slice(index, index + 2);
        const openUo = index === first && index + 2 === lower.length && ["h", "kh", "th"].includes(lower.slice(0, index));
        if (openUo && pair === "uơ") {
          set(word, index + 1, "o");
          return -1;
        }
        switch (pair) {
          case "ua":
          case "ưa":
          case "uu":
          case "ưu":
            set(word, index, pair.startsWith("ư") ? "u" : "ư");
            return pair.startsWith("ư") ? -1 : 1;
          case "uo":
          case "uô":
          case "uơ":
          case "ưo":
            if (!openUo || pair.startsWith("ư")) set(word, index, "ư");
            set(word, index + 1, "ơ");
            return 1;
          case "ươ":
            set(word, index, "u");
            set(word, index + 1, "o");
            return -1;
        }
      }
    }

    const options = choices[key];
    if (!options) return 0;
    const [plain, shaped, tails] = options;
    const boundary = Math.max(first, end - (tails.includes(lower[end - 1]) ? 2 : 1));
    for (let index = end - 1; index >= boundary; index--) {
      const from = plain.indexOf(lower[index]);
      if (from >= 0) { set(word, index, shaped[from]); return 1; }
      const to = shaped.indexOf(lower[index]);
      if (to >= 0) { set(word, index, plain[to]); return -1; }
    }
    return 0;
  }

  return function edit(context, input) {
    const literal = { delete: 0, insert: input };
    if (!/^[a-z]$/i.test(input)) return literal;
    const key = input.toLowerCase();
    let start = context.length;
    while (start > 0 && (isLetter(context[start - 1]) || marks.includes(context[start - 1]))) start--;
    const original = context.slice(start);
    const before = original.normalize("NFC");
    const word = [...before];
    if (!word.length || !word.every(isLetter)) return literal;

    let tone = 0;
    for (const [index, value] of word.entries()) {
      const vowel = vowels.get(value.toLowerCase());
      if (!vowel?.tone) continue;
      if (tone) return literal;
      tone = vowel.tone;
      set(word, index, families[vowel.family][0]);
    }

    const lower = word.join("").toLowerCase();
    const current = nucleus(lower);
    const newTone = "sfrxj".indexOf(key) + 1;
    if (newTone && current) {
      if (newTone === tone) word.push(input);
      else restore(word, current, newTone);
      return difference(original, before, word, input);
    }
    if (key === "z" && (current || lower === "đ")) {
      for (const [index, value] of [...lower].entries()) {
        const letter = "ăâêôơưđ".indexOf(value);
        if (letter >= 0) set(word, index, "aaeooud"[letter]);
      }
      if (before !== word.join("")) return difference(original, before, word, input);
    }

    let change = 0;
    if (key === "d" && (word.length === 1 || current) && /^[dđ]/.test(lower)) {
      change = lower[0] === "d" ? 1 : -1;
      set(word, 0, change === 1 ? "đ" : "d");
    } else if (current) {
      change = shape(word, lower, current, key);
    }
    if (change <= 0) word.push(input);
    if (change === 0 && current?.end === lower.length && nucleus(word.join("").toLowerCase())) {
      const tail = lower.slice(current.first);
      if (tail === "uơ") set(word, current.first, "ư");
      if (tail === "ưo") set(word, current.first + 1, "ơ");
    }
    if (tone) {
      const updated = nucleus(word.join("").toLowerCase());
      if (updated) restore(word, updated, tone);
      else if (change && current) restore(word, current, tone);
      else return literal;
    }
    return difference(original, before, word, input);
  };
})();
