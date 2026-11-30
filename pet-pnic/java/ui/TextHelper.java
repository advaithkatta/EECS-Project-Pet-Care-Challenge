package ui;

import java.util.ArrayList;
import java.util.List;

/** String helpers that keep on-screen messages inside their boxes. */
public class TextHelper {

    /**
     * Splits text into lines of at most maxChars characters, breaking at spaces.
     * A single word longer than maxChars is cut in the middle.
     */
    public static List<String> wrap(String text, int maxChars) {
        List<String> lines = new ArrayList<>();
        String rest = text.trim();
        while (rest.length() > maxChars) {
            // Break at the last space that still fits on this line
            int cut = rest.lastIndexOf(' ', maxChars);
            if (cut <= 0) cut = maxChars;
            lines.add(rest.substring(0, cut).trim());
            rest = rest.substring(cut).trim();
        }
        if (!rest.isEmpty()) lines.add(rest);
        return lines;
    }

    /** Returns text unchanged if it fits in maxChars, otherwise cuts it and ends it with "...". */
    public static String shorten(String text, int maxChars) {
        if (text.length() <= maxChars) return text;
        return text.substring(0, maxChars - 3) + "...";
    }
}
