package ru.neoncatrc.ofd.playground;

import android.content.Context;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** The archived RGB measurements on Meizu 16s. No device or screenshot access at runtime. */
final class FrameReport {
    private FrameReport() {}

    // Fixed numeric CSV in docs/parity-16s.csv. Each pair is (any difference, difference > 8).
    record Frame(int any, int over8) {
        static Frame read(String[] cells, int index) {
            if (cells[index].isEmpty()) return null;
            return new Frame(Integer.parseInt(cells[index]), Integer.parseInt(cells[index + 1]));
        }

        String label() {
            if (any == 0) return "совпадает";
            if (over8 == 0) return "разница в пределах 8";
            return java.text.NumberFormat.getIntegerInstance(java.util.Locale.forLanguageTag("ru"))
                    .format(over8) + " пикс.";
        }
    }

    record Result(boolean motion, Frame day, Frame night, Frame patchedDay, Frame patchedNight,
                  Frame delayedDay, Frame visualDay, Frame visualNight) {
        String description() {
            if (motion) return "Анимация · одного кадра для оценки мало";
            String text = "День · " + day.label() + "\nНочь · " + night.label();
            if (patchedDay != null) text += "\nПосле правки · день " + patchedDay.label()
                    + ", ночь " + patchedNight.label();
            if (delayedDay != null) text += "\nДень через 3,35 с · " + delayedDay.label();
            if (visualDay != null) {
                text += "\nПосле визуальных правок · день " + visualDay.label();
                if (visualNight != null) text += ", ночь " + visualNight.label();
            }
            return text;
        }

        int difference() {
            if (motion) return -1;
            return Math.max(day.over8(), night.over8());
        }
    }

    static Map<String, Result> load(Context context) {
        Map<String, Result> results = new LinkedHashMap<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                context.getAssets().open("parity-16s.csv"), StandardCharsets.UTF_8))) {
            reader.readLine(); // column names
            String line;
            while ((line = reader.readLine()) != null) {
                String[] row = line.split(",", -1);
                results.put(row[0], new Result(Boolean.parseBoolean(row[1]),
                        Frame.read(row, 2), Frame.read(row, 4), Frame.read(row, 6),
                        Frame.read(row, 8), Frame.read(row, 10), Frame.read(row, 12), Frame.read(row, 14)));
            }
        } catch (IOException e) {
            results.clear();
        }
        return results;
    }
}
