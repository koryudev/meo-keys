package dev.koryu.meokeys;

import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;

public class TelexCheck {
    public static void main(String[] args) throws Exception {
        int count = 0;
        boolean contexts = args.length > 1;
        boolean trace = args.length > 2 && args[2].equals("trace");
        for (String row : Files.readAllLines(Path.of(args[0]))) {
            String[] columns = row.split("\t", -1);
            String word = contexts ? insert(columns[0], columns[1]) : sequence(columns[0]);
            if (trace) {
                System.out.println(Normalizer.normalize(word, Normalizer.Form.NFC));
            } else if (!word.equals(columns[contexts ? 2 : 1])) {
                throw new AssertionError(row + ": got " + word);
            }
            count++;
        }
        if (!trace) System.out.println("Android/Java: " + count + " cases verified.");
    }

    private static String sequence(String keys) {
        String text = "";
        for (int start = 0; start < keys.length();) {
            int end = keys.offsetByCodePoints(start, 1);
            text = insert(text, keys.substring(start, end));
            start = end;
        }
        return text;
    }

    private static String insert(String text, String key) {
        String context = text.substring(Math.max(0, text.length() - 64));
        Telex.Edit edit = Telex.apply(context, key);
        if (edit.delete() < 0 || edit.delete() > context.length()) throw new AssertionError("Edit exceeds document context");
        return text.substring(0, text.length() - edit.delete()) + edit.insert();
    }
}
