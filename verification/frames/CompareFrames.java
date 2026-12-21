import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.TreeSet;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/**
 * Run with a JDK 17+ source launcher. Each input is a PNG or a directory of named PNGs.
 * Exit 0 means no channel exceeded 8, 1 means a difference exceeded 8, 2 means invalid
 * or incomplete input. Coordinates are absolute, with exclusive right and bottom edges.
 * Optional --offset-y N also compares reference (x,y) with candidate (x,y+N) inside
 * the same crop. Its bounding box uses reference coordinates and never affects exit 0/1.
 */
public final class CompareFrames {
    private record Region(int left, int top, int right, int bottom) {
        Region {
            if (left < 0 || top < 0 || right <= left || bottom <= top) {
                throw new IllegalArgumentException("Expected 0 <= left < right and 0 <= top < bottom");
            }
        }

        Region overlap(int offsetY) {
            if (Math.abs((long) offsetY) >= bottom - top) {
                throw new IllegalArgumentException("--offset-y " + offsetY + " leaves no overlap in " + this);
            }
            return new Region(left, top - Math.min(0, offsetY), right, bottom - Math.max(0, offsetY));
        }

        @Override public String toString() {
            return "[" + left + "," + right + ")x[" + top + "," + bottom + ")";
        }
    }

    public static void main(String[] args) {
        ImageIO.setUseCache(false);
        try {
            int count = args.length;
            Integer offsetY = null;
            if ((count == 4 || count == 8) && "--offset-y".equals(args[count - 2])) {
                offsetY = Integer.parseInt(args[count - 1]);
                count -= 2;
            }
            if (count != 2 && count != 6) {
                throw new IllegalArgumentException(
                        "Usage: java CompareFrames.java reference candidate [left top right bottom] [--offset-y N]");
            }
            Path reference = Path.of(args[0]);
            Path candidate = Path.of(args[1]);
            Region crop = count == 2 ? null : new Region(Integer.parseInt(args[2]),
                    Integer.parseInt(args[3]), Integer.parseInt(args[4]), Integer.parseInt(args[5]));
            if (Files.isDirectory(reference) && Files.isDirectory(candidate)) {
                System.exit(compareDirectories(reference, candidate, crop, offsetY));
            } else {
                System.exit(compare(reference, candidate, crop, offsetY));
            }
        } catch (NumberFormatException e) {
            System.err.println("Crop coordinates and --offset-y must be integers.");
            System.exit(2);
        } catch (IOException | UncheckedIOException | IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(2);
        }
    }

    private static boolean png(Path path) {
        return Files.isRegularFile(path) && path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png");
    }

    private static TreeSet<String> names(Path directory) throws IOException {
        var result = new TreeSet<String>();
        try (var files = Files.list(directory)) {
            files.filter(CompareFrames::png).forEach(path -> result.add(path.getFileName().toString()));
        }
        return result;
    }

    private static int compareDirectories(Path reference, Path candidate, Region crop, Integer offsetY) throws IOException {
        var left = names(reference);
        var right = names(candidate);
        var all = new TreeSet<>(left);
        all.addAll(right);
        if (all.isEmpty()) throw new IOException("Neither directory contains PNG files.");
        int compared = 0, changed = 0, errors = 0;
        for (String file : all) {
            if (!left.contains(file) || !right.contains(file)) {
                System.err.println("Missing " + (left.contains(file) ? candidate : reference).resolve(file));
                errors++;
                continue;
            }
            try {
                changed += compare(reference.resolve(file), candidate.resolve(file), crop, offsetY);
                compared++;
            } catch (IOException | IllegalArgumentException e) {
                System.err.println(e.getMessage());
                errors++;
            }
        }
        System.out.printf("compared=%d pairsOver8=%d errors=%d%n", compared, changed, errors);
        return errors > 0 ? 2 : changed > 0 ? 1 : 0;
    }

    private static BufferedImage read(Path path) throws IOException {
        if (!png(path)) throw new IOException("Expected an existing PNG file at " + path);
        ImageReader reader = ImageIO.getImageReadersByFormatName("png").next();
        try (ImageInputStream input = ImageIO.createImageInputStream(path.toFile())) {
            if (input == null) throw new IOException("Unable to open file");
            reader.setInput(input);
            return reader.read(0);
        } catch (IOException e) {
            throw new IOException("Cannot read " + path + " (" + e.getMessage() + ")", e);
        } finally {
            reader.dispose();
        }
    }

    private static int compare(Path reference, Path candidate, Region crop, Integer offsetY) throws IOException {
        BufferedImage a = read(reference), b = read(candidate);
        int width = a.getWidth(), height = a.getHeight();
        if (width != b.getWidth() || height != b.getHeight()) {
            throw new IOException("Different sizes for " + reference + " (" + width + "x" + height
                    + ") and " + candidate + " (" + b.getWidth() + "x" + b.getHeight() + ")");
        }
        if (crop == null) crop = new Region(0, 0, width, height);
        if (crop.right > width || crop.bottom > height) {
            throw new IOException("Crop " + crop + " exceeds " + width + "x" + height + " for " + reference);
        }

        Region aligned = offsetY == null ? null : crop.overlap(offsetY);
        String pair = reference.getFileName() + " -> " + candidate.getFileName();
        int result = measure(pair, a, b, crop, 0);
        if (aligned != null) {
            measure(pair + "  aligned offsetY=" + offsetY, a, b, aligned, offsetY);
        }
        return result;
    }

    private static int measure(String label, BufferedImage a, BufferedImage b, Region crop, int offsetY) {
        int span = crop.right - crop.left;
        int[] rowA = new int[span], rowB = new int[span];
        long pixels = (long) span * (crop.bottom - crop.top), mismatches = 0, over8 = 0;
        int max = 0, left = crop.right, top = crop.bottom, right = 0, bottom = 0;
        for (int y = crop.top; y < crop.bottom; y++) {
            a.getRGB(crop.left, y, span, 1, rowA, 0, span);
            b.getRGB(crop.left, y + offsetY, span, 1, rowB, 0, span);
            for (int i = 0; i < span; i++) {
                int delta = 0;
                for (int shift = 0; shift <= 16; shift += 8) {
                    delta = Math.max(delta, Math.abs(((rowA[i] >> shift) & 255) - ((rowB[i] >> shift) & 255)));
                }
                if (delta == 0) continue;
                mismatches++;
                max = Math.max(max, delta);
                if (delta <= 8) continue;
                over8++;
                int x = crop.left + i;
                left = Math.min(left, x);
                top = Math.min(top, y);
                right = Math.max(right, x + 1);
                bottom = y + 1;
            }
        }
        String box = over8 == 0 ? "none" : new Region(left, top, right, bottom).toString();
        System.out.printf(Locale.ROOT, "%s  roi=%s pixels=%d mismatches=%d over8=%d"
                        + " over8Percent=%.6f%% maxDeltaRGB=%d bboxOver8=%s%n",
                label, crop, pixels, mismatches,
                over8, 100.0 * over8 / pixels, max, box);
        return over8 == 0 ? 0 : 1;
    }
}
