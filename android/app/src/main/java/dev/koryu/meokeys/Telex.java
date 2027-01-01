package dev.koryu.meokeys;

import java.text.Normalizer;
import java.util.Locale;

final class Telex {
    private static final String[] VOWELS = {
        "aáàảãạ", "ăắằẳẵặ", "âấầẩẫậ", "eéèẻẽẹ", "êếềểễệ",
        "iíìỉĩị", "oóòỏõọ", "ôốồổỗộ", "ơớờởỡợ", "uúùủũụ", "ưứừửữự", "yýỳỷỹỵ"
    };
    private static final byte[] VOWEL_CODES = buildVowelCodes();
    private static final String MARKS = "\u0300\u0301\u0302\u0303\u0306\u0309\u031B\u0323";
    record Edit(int delete, String insert) {}
    private record Nucleus(int first, int end, boolean closed) {}

    private static boolean wordLetter(char value) {
        char lower = Character.toLowerCase(value);
        return (lower >= 'a' && lower <= 'z') || lower == 'đ' || vowelCode(lower) > 0;
    }

    private static byte[] buildVowelCodes() {
        byte[] codes = new byte['ỹ' + 1];
        for (int family = 0; family < VOWELS.length; family++) {
            String row = VOWELS[family];
            for (int tone = 0; tone < row.length(); tone++) {
                codes[row.charAt(tone)] = (byte) (family * 6 + tone + 1);
            }
        }
        return codes;
    }

    private static int vowelCode(char lower) {
        return lower < VOWEL_CODES.length ? VOWEL_CODES[lower] : 0;
    }

    private static void set(StringBuilder word, int index, char value) {
        word.setCharAt(index, Character.isUpperCase(word.charAt(index)) ? Character.toUpperCase(value) : value);
    }

    private static Edit difference(String original, String normalized, String result, String input) {
        if (result.equals(normalized + input)) return new Edit(0, input);
        int shared = 0;
        while (shared < original.length() && shared < result.length()
                && original.charAt(shared) == result.charAt(shared)) shared++;
        return new Edit(original.length() - shared, result.substring(shared));
    }

    static Edit apply(String context, String next) {
        if (next.length() != 1) return new Edit(0, next);
        char key = Character.toLowerCase(next.charAt(0));
        if (key < 'a' || key > 'z') return new Edit(0, next);

        int start = context.length();
        boolean needsNormalization = false;
        while (start > 0) {
            char value = context.charAt(start - 1);
            if (!wordLetter(value)) {
                if (MARKS.indexOf(value) < 0) break;
                needsNormalization = true;
            }
            start--;
        }
        String original = context.substring(start);
        String word = needsNormalization ? Normalizer.normalize(original, Normalizer.Form.NFC) : original;
        if (word.isEmpty()) return new Edit(0, next);
        if (needsNormalization) {
            for (int index = 0; index < word.length(); index++) {
                if (!wordLetter(word.charAt(index))) return new Edit(0, next);
            }
        }

        StringBuilder base = new StringBuilder(word);
        int tone = 0;
        for (int index = 0; index < base.length(); index++) {
            int code = vowelCode(Character.toLowerCase(base.charAt(index))) - 1;
            if (code < 0 || code % 6 == 0) continue;
            if (tone != 0) return new Edit(0, next);
            tone = code % 6;
            set(base, index, VOWELS[code / 6].charAt(0));
        }

        String lower = base.toString().toLowerCase(Locale.ROOT);
        Nucleus nucleus = nucleus(lower);
        int newTone = "sfrxj".indexOf(key) + 1;
        if (newTone > 0 && nucleus != null) {
            if (tone == newTone) base.append(next);
            else restoreTone(base, nucleus, newTone);
            return difference(original, word, base.toString(), next);
        }

        if (key == 'z' && (nucleus != null || lower.equals("đ"))) {
            for (int index = 0; index < base.length(); index++) {
                int shape = "ăâêôơưđ".indexOf(lower.charAt(index));
                if (shape >= 0) set(base, index, "aaeooud".charAt(shape));
            }
            if (!word.contentEquals(base)) return difference(original, word, base.toString(), next);
        }

        boolean changed = false;
        boolean escaped = false;
        if (key == 'd' && (base.length() == 1 || nucleus != null)) {
            char first = lower.charAt(0);
            if (first == 'd' || first == 'đ') {
                set(base, 0, first == 'd' ? 'đ' : 'd');
                changed = true;
                escaped = first == 'đ';
            }
        }
        if (nucleus != null && !changed) {
            int shape = shape(base, lower, nucleus, key);
            changed = shape != 0;
            escaped = shape < 0;
        }

        if (!changed || escaped) base.append(next);
        if (nucleus != null && !changed && nucleus.end() == lower.length()) {
            String tail = lower.substring(nucleus.first());
            Nucleus extended = nucleus(base.toString().toLowerCase(Locale.ROOT));
            if (extended != null) {
                if (tail.equals("uơ")) set(base, nucleus.first(), 'ư');
                if (tail.equals("ưo")) set(base, nucleus.first() + 1, 'ơ');
            }
        }
        if (tone != 0) {
            Nucleus nextNucleus = nucleus(base.toString().toLowerCase(Locale.ROOT));
            if (nextNucleus != null) restoreTone(base, nextNucleus, tone);
            else if (changed && nucleus != null) restoreTone(base, nucleus, tone);
            else return new Edit(0, next);
        }
        return difference(original, word, base.toString(), next);
    }

    // 1 applies a shape, -1 escapes a repeated shape, and 0 leaves the key literal.
    private static int shape(StringBuilder word, String lower, Nucleus nucleus, char key) {
        if (key == 'w') {
            for (int index = nucleus.end() - 2; index >= nucleus.first(); index--) {
                String pair = lower.substring(index, index + 2);
                boolean openUo = index == nucleus.first() && index + 2 == lower.length()
                        && switch (lower.substring(0, index)) {
                            case "h", "kh", "th" -> true;
                            default -> false;
                        };
                if (openUo && pair.equals("uơ")) {
                    set(word, index + 1, 'o');
                    return -1;
                }
                switch (pair) {
                    case "ua", "ưa", "uu", "ưu" -> {
                        boolean repeated = pair.charAt(0) == 'ư';
                        set(word, index, repeated ? 'u' : 'ư');
                        return repeated ? -1 : 1;
                    }
                    case "uo", "uô", "uơ", "ưo" -> {
                        if (!openUo || pair.charAt(0) == 'ư') set(word, index, 'ư');
                        set(word, index + 1, 'ơ');
                        return 1;
                    }
                    case "ươ" -> {
                        set(word, index, 'u');
                        set(word, index + 1, 'o');
                        return -1;
                    }
                    default -> { }
                }
            }
        }

        String plain;
        String shaped;
        switch (key) {
            case 'a' -> { plain = "a"; shaped = "â"; }
            case 'e' -> { plain = "e"; shaped = "ê"; }
            case 'o' -> { plain = "o"; shaped = "ô"; }
            case 'w' -> { plain = "aou"; shaped = "ăơư"; }
            default -> { return 0; }
        }
        char last = lower.charAt(nucleus.end() - 1);
        String tails = switch (key) {
            case 'a' -> "uy";
            case 'e' -> "u";
            case 'o' -> "i";
            default -> "ioy";
        };
        int first = Math.max(nucleus.first(), nucleus.end() - (tails.indexOf(last) >= 0 ? 2 : 1));
        for (int index = nucleus.end() - 1; index >= first; index--) {
            char value = lower.charAt(index);
            int from = plain.indexOf(value);
            if (from >= 0) {
                set(word, index, shaped.charAt(from));
                return 1;
            }
            int to = shaped.indexOf(value);
            if (to >= 0) {
                set(word, index, plain.charAt(to));
                return -1;
            }
        }
        return 0;
    }

    private static Nucleus nucleus(String lower) {
        int first = 0;
        while (first < lower.length() && vowelCode(lower.charAt(first)) == 0) first++;
        int end = first;
        while (end < lower.length() && vowelCode(lower.charAt(end)) > 0) end++;
        if (first == end) return null;
        switch (lower.substring(end)) {
            case "", "c", "ch", "m", "n", "ng", "nh", "p", "t" -> { }
            default -> { return null; }
        }
        if (first == 1 && (lower.startsWith("qu") || (lower.startsWith("gi") && end - first > 1))) first++;
        if (first == end || end - first > 3) return null;
        return new Nucleus(first, end, end < lower.length());
    }

    private static void restoreTone(StringBuilder word, Nucleus nucleus, int tone) {
        int index = nucleus.first();
        int count = nucleus.end() - index;
        if (count == 3) index++;
        if (count == 2 && nucleus.closed()) index++;
        for (int at = nucleus.end() - 1; at >= nucleus.first(); at--) {
            if ("ăâêôơ".indexOf(Character.toLowerCase(word.charAt(at))) < 0) continue;
            index = at;
            break;
        }
        int family = (vowelCode(Character.toLowerCase(word.charAt(index))) - 1) / 6;
        set(word, index, VOWELS[family].charAt(tone));
    }
}
