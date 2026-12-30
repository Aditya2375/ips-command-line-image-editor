import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Checks for every feature in ImageEditor. The expected values are the ones
 * worked through in the class slides, so a failure here means the code has
 * drifted from the formulas the class gave.
 *
 * Run:
 *   javac -d build src/ImageEditor.java tests/ImageEditorTest.java
 *   java -cp build ImageEditorTest
 */
public class ImageEditorTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws IOException {
        grayscaleTests();
        brightnessTests();
        invertTests();
        rotationTests();
        flipTests();
        blurTests();
        boundaryTests();
        cropTests();
        customFilterTests();
        edgeCaseTests();
        roundTripTest();

        System.out.println();
        System.out.println("Passed: " + passed + ", Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ==================== FEATURE TESTS ====================

    private static void grayscaleTests() {
        System.out.println("Grayscale");
        BufferedImage image = solid(1, 1, new Color(120, 80, 200));
        ImageEditor.grayscale(image);
        Color result = new Color(image.getRGB(0, 0));
        check("pixel (120,80,200) becomes 133 on every channel", 133, result.getRed());
        check("red channel equals green channel", result.getRed(), result.getGreen());
        check("green channel equals blue channel", result.getGreen(), result.getBlue());

        BufferedImage mixed = new BufferedImage(2, 1, BufferedImage.TYPE_INT_RGB);
        mixed.setRGB(0, 0, new Color(255, 0, 0).getRGB());
        mixed.setRGB(1, 0, new Color(0, 0, 255).getRGB());
        ImageEditor.grayscale(mixed);
        check("red becomes 85", 85, new Color(mixed.getRGB(0, 0)).getRed());
        check("blue becomes 85", 85, new Color(mixed.getRGB(1, 0)).getRed());
        check("different colours can share one gray", new Color(mixed.getRGB(0, 0)).getRGB(),
                new Color(mixed.getRGB(1, 0)).getRGB());
    }

    private static void brightnessTests() {
        System.out.println("Brightness");
        BufferedImage image = solid(1, 1, new Color(100, 150, 200));
        ImageEditor.brightness(image, 30);
        Color result = new Color(image.getRGB(0, 0));
        check("100 + 30", 130, result.getRed());
        check("150 + 30", 180, result.getGreen());
        check("200 + 30", 230, result.getBlue());

        BufferedImage bright = solid(1, 1, new Color(240, 100, 220));
        ImageEditor.brightness(bright, 50);
        Color clamped = new Color(bright.getRGB(0, 0));
        check("240 + 50 clamps to 255", 255, clamped.getRed());
        check("100 + 50 stays 150", 150, clamped.getGreen());
        check("220 + 50 clamps to 255", 255, clamped.getBlue());

        BufferedImage dark = solid(1, 1, new Color(20, 60, 100));
        ImageEditor.brightness(dark, -50);
        Color darker = new Color(dark.getRGB(0, 0));
        check("20 - 50 clamps to 0", 0, darker.getRed());
        check("60 - 50 stays 10", 10, darker.getGreen());
        check("100 - 50 stays 50", 50, darker.getBlue());

        check("clamp(-30)", 0, ImageEditor.clamp(-30));
        check("clamp(150)", 150, ImageEditor.clamp(150));
        check("clamp(290)", 255, ImageEditor.clamp(290));
    }

    private static void invertTests() {
        System.out.println("Invert colors");
        BufferedImage image = solid(1, 1, new Color(100, 150, 200));
        ImageEditor.invertColors(image);
        Color result = new Color(image.getRGB(0, 0));
        check("255 - 100", 155, result.getRed());
        check("255 - 150", 105, result.getGreen());
        check("255 - 200", 55, result.getBlue());

        BufferedImage twice = solid(1, 1, new Color(100, 150, 200));
        ImageEditor.invertColors(twice);
        ImageEditor.invertColors(twice);
        Color restored = new Color(twice.getRGB(0, 0));
        check("inverting twice restores red", 100, restored.getRed());
        check("inverting twice restores green", 150, restored.getGreen());
        check("inverting twice restores blue", 200, restored.getBlue());

        BufferedImage black = solid(1, 1, Color.BLACK);
        ImageEditor.invertColors(black);
        check("black becomes white", 255, new Color(black.getRGB(0, 0)).getRed());
    }

    private static void rotationTests() {
        System.out.println("Rotation");
        BufferedImage source = labelled();      // 3 wide, 2 high, colours 1..6
        BufferedImage clockwise = ImageEditor.rotateClockwise(source);
        check("clockwise swaps width", 2, clockwise.getWidth());
        check("clockwise swaps height", 3, clockwise.getHeight());
        check("A (0,0) moves to (1,0)", 1, red(clockwise, 1, 0));
        check("C (2,0) moves to (1,2)", 3, red(clockwise, 1, 2));
        check("D (0,1) moves to (0,0)", 4, red(clockwise, 0, 0));
        check("F (2,1) moves to (0,2)", 6, red(clockwise, 0, 2));

        BufferedImage anticlockwise = ImageEditor.rotateAntiClockwise(source);
        check("anticlockwise swaps width", 2, anticlockwise.getWidth());
        check("anticlockwise swaps height", 3, anticlockwise.getHeight());
        check("C (2,0) moves to (0,0)", 3, red(anticlockwise, 0, 0));
        check("A (0,0) moves to (0,2)", 1, red(anticlockwise, 0, 2));
        check("F (2,1) moves to (1,0)", 6, red(anticlockwise, 1, 0));

        BufferedImage both = ImageEditor.rotateAntiClockwise(ImageEditor.rotateClockwise(labelled()));
        check("clockwise then anticlockwise keeps width", 3, both.getWidth());
        check("clockwise then anticlockwise keeps height", 2, both.getHeight());
        check("clockwise then anticlockwise restores A", 1, red(both, 0, 0));
        check("clockwise then anticlockwise restores F", 6, red(both, 2, 1));

        BufferedImage half = ImageEditor.rotateClockwise(ImageEditor.rotateClockwise(labelled()));
        check("two clockwise turns give 180 degrees at (0,0)", 6, red(half, 0, 0));
        check("two clockwise turns give 180 degrees at (2,1)", 1, red(half, 2, 1));
    }

    private static void flipTests() {
        System.out.println("Flip");
        BufferedImage horizontal = ImageEditor.horizontalFlip(labelled());
        check("horizontal flip keeps width", 3, horizontal.getWidth());
        check("horizontal flip keeps height", 2, horizontal.getHeight());
        check("left column becomes right column", 1, red(horizontal, 2, 0));
        check("right column becomes left column", 3, red(horizontal, 0, 0));
        check("horizontal flip keeps the row", 4, red(horizontal, 2, 1));

        BufferedImage vertical = ImageEditor.verticalFlip(labelled());
        check("vertical flip keeps the top row on the bottom", 1, red(vertical, 0, 1));
        check("vertical flip keeps the bottom row on the top", 4, red(vertical, 0, 0));
        check("vertical flip keeps the column", 3, red(vertical, 2, 1));

        BufferedImage flipped = ImageEditor.horizontalFlip(solid(1, 1, new Color(10, 200, 30)));
        check("flip is not invert colours: red", 10, new Color(flipped.getRGB(0, 0)).getRed());
        check("flip is not invert colours: blue", 30, new Color(flipped.getRGB(0, 0)).getBlue());
    }

    private static void blurTests() {
        System.out.println("Blur");
        BufferedImage centre = new BufferedImage(3, 3, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                centre.setRGB(x, y, new Color(10, 10, 10).getRGB());
            }
        }
        centre.setRGB(1, 1, new Color(250, 250, 250).getRGB());
        BufferedImage blurred = ImageEditor.blur(centre);
        check("centre 250 among eight 10s becomes 36", 36, new Color(blurred.getRGB(1, 1)).getRed());
        check("corner divides by 4 valid pixels", 70, new Color(blurred.getRGB(0, 0)).getRed());
        check("edge divides by 6 valid pixels", 50, new Color(blurred.getRGB(1, 0)).getRed());

        int[][] grid = {
            {10, 20, 30, 40, 50},
            {15, 25, 35, 45, 55},
            {20, 30, 200, 50, 60},
            {25, 35, 45, 55, 65},
            {30, 40, 50, 60, 70},
        };
        BufferedImage window = fromGrid(grid);
        BufferedImage windowBlurred = ImageEditor.blur(window);
        check("3x3 window 520/9 becomes 57", 57, new Color(windowBlurred.getRGB(2, 2)).getRed());

        BufferedImage row = new BufferedImage(5, 1, BufferedImage.TYPE_INT_RGB);
        int[] values = {10, 20, 90, 40, 50};
        for (int x = 0; x < 5; x++) {
            row.setRGB(x, 0, new Color(values[x], values[x], values[x]).getRGB());
        }
        BufferedImage rowBlurred = ImageEditor.blur(row);
        check("reads the source, not the edited row (40)", 40, new Color(rowBlurred.getRGB(1, 0)).getRed());
        check("reads the source, not the edited row (50)", 50, new Color(rowBlurred.getRGB(2, 0)).getRed());
        check("blur of a 1x1 image is the pixel itself", 7,
                new Color(ImageEditor.blur(solid(1, 1, new Color(7, 7, 7))).getRGB(0, 0)).getRed());
    }

    private static void boundaryTests() {
        System.out.println("Boundary detection");
        int[][] grid = {
            {10, 10, 200, 200, 200},
            {10, 10, 200, 200, 200},
            {10, 10, 200, 200, 200},
            {10, 10, 200, 200, 200},
        };
        BufferedImage edges = ImageEditor.boundaryDetection(fromGrid(grid), 50);
        check("the last pixel before the change is white", 255, new Color(edges.getRGB(1, 0)).getRed());
        check("the first dark pixel has no right difference", 0, new Color(edges.getRGB(2, 0)).getRed());
        check("flat area stays black", 0, new Color(edges.getRGB(0, 0)).getRed());
        check("right side stays black", 0, new Color(edges.getRGB(4, 0)).getRed());
        check("last column has no right neighbour", 0, new Color(edges.getRGB(4, 1)).getRed());

        BufferedImage uniform = solid(4, 4, new Color(10, 10, 10));
        BufferedImage noEdges = ImageEditor.boundaryDetection(uniform, 50);
        check("uniform image has no boundaries", 0, new Color(noEdges.getRGB(1, 1)).getRed());

        BufferedImage tiny = ImageEditor.boundaryDetection(solid(1, 1, new Color(200, 200, 200)), 50);
        check("1x1 image has no neighbour to compare", 0, new Color(tiny.getRGB(0, 0)).getRed());

        BufferedImage high = ImageEditor.boundaryDetection(fromGrid(grid), 255);
        check("a threshold above every difference finds nothing", 0, new Color(high.getRGB(2, 0)).getRed());
    }

    private static void cropTests() {
        System.out.println("Crop");
        BufferedImage grid = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        int value = 1;
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                grid.setRGB(x, y, new Color(value, value, value).getRGB());
                value++;
            }
        }
        BufferedImage cropped = ImageEditor.crop(grid, 1, 1, 2, 2);
        check("crop width", 2, cropped.getWidth());
        check("crop height", 2, cropped.getHeight());
        check("original (1,1) becomes new (0,0)", 6, red(cropped, 0, 0));
        check("original (2,1) becomes new (1,0)", 7, red(cropped, 1, 0));
        check("original (1,2) becomes new (0,1)", 10, red(cropped, 0, 1));
        check("original (2,2) becomes new (1,1)", 11, red(cropped, 1, 1));

        check("negative x is rejected", false, ImageEditor.isValidCrop(grid, -1, 0, 2, 2));
        check("zero width is rejected", false, ImageEditor.isValidCrop(grid, 0, 0, 0, 2));
        check("zero height is rejected", false, ImageEditor.isValidCrop(grid, 0, 0, 2, 0));
        check("a rectangle past the right edge is rejected", false, ImageEditor.isValidCrop(grid, 3, 0, 2, 2));
        check("a rectangle past the bottom edge is rejected", false, ImageEditor.isValidCrop(grid, 0, 3, 2, 2));
        check("the whole image is a valid crop", true, ImageEditor.isValidCrop(grid, 0, 0, 4, 4));
        check("an invalid crop returns null", null, ImageEditor.crop(grid, 0, 0, 9, 9));
    }

    private static void customFilterTests() {
        System.out.println("Custom filters");
        BufferedImage red = solid(1, 1, new Color(100, 150, 200));
        ImageEditor.redFilter(red);
        check("red filter keeps red", 100, new Color(red.getRGB(0, 0)).getRed());
        check("red filter removes green", 0, new Color(red.getRGB(0, 0)).getGreen());
        check("red filter removes blue", 0, new Color(red.getRGB(0, 0)).getBlue());

        BufferedImage warm = solid(1, 1, new Color(100, 150, 200));
        ImageEditor.warmFilter(warm);
        Color warmResult = new Color(warm.getRGB(0, 0));
        check("warm red +40", 140, warmResult.getRed());
        check("warm green +10", 160, warmResult.getGreen());
        check("warm blue -20", 180, warmResult.getBlue());

        BufferedImage cool = solid(1, 1, new Color(100, 150, 200));
        ImageEditor.coolFilter(cool);
        Color coolResult = new Color(cool.getRGB(0, 0));
        check("cool red -20", 80, coolResult.getRed());
        check("cool green unchanged", 150, coolResult.getGreen());
        check("cool blue +40", 240, coolResult.getBlue());

        BufferedImage light = solid(1, 1, new Color(100, 150, 200));
        ImageEditor.blackAndWhiteThreshold(light);
        check("average 150 becomes white", 255, new Color(light.getRGB(0, 0)).getRed());

        BufferedImage dark = solid(1, 1, new Color(30, 60, 90));
        ImageEditor.blackAndWhiteThreshold(dark);
        check("average 60 becomes black", 0, new Color(dark.getRGB(0, 0)).getRed());

        BufferedImage clamped = solid(1, 1, new Color(250, 5, 10));
        ImageEditor.warmFilter(clamped);
        Color clampedResult = new Color(clamped.getRGB(0, 0));
        check("warm filter clamps red at 255", 255, clampedResult.getRed());
        check("warm filter clamps blue at 0", 0, clampedResult.getBlue());
    }

    private static void edgeCaseTests() {
        System.out.println("Edge cases");
        BufferedImage onePixel = solid(1, 1, new Color(100, 150, 200));
        check("1x1 grayscale keeps one pixel", 1, ImageEditor.grayscale(onePixel).getWidth());
        check("1x1 rotate keeps one pixel", 1, ImageEditor.rotateClockwise(onePixel).getWidth());
        check("1x1 blur keeps the colour", 150,
                new Color(ImageEditor.blur(solid(1, 1, new Color(150, 150, 150))).getRGB(0, 0)).getRed());

        BufferedImage black = solid(6, 4, Color.BLACK);
        check("all black stays black in grayscale", 0, new Color(ImageEditor.grayscale(black).getRGB(2, 2)).getRed());

        BufferedImage white = solid(6, 4, Color.WHITE);
        ImageEditor.invertColors(white);
        check("all white inverts to black", 0, new Color(white.getRGB(2, 2)).getRed());

        BufferedImage big = solid(400, 300, new Color(90, 120, 150));
        long started = System.nanoTime();
        ImageEditor.blur(big);
        ImageEditor.rotateClockwise(big);
        long milliseconds = (System.nanoTime() - started) / 1_000_000;
        check("400x300 blur and rotate finish under 2 seconds", true, milliseconds < 2000);
    }

    private static void roundTripTest() throws IOException {
        System.out.println("Save and load");
        File file = File.createTempFile("image-editor-test", ".png");
        BufferedImage image = solid(8, 6, new Color(12, 34, 56));
        boolean written = ImageIO.write(image, "png", file);
        check("PNG write succeeds", true, written);
        BufferedImage read = ImageIO.read(file);
        check("PNG reads back with the same width", 8, read.getWidth());
        check("PNG reads back with the same colour", 34, new Color(read.getRGB(0, 0)).getGreen());
        check("a non-image file reads as null", null, readNull(file));
        file.delete();
    }

    private static BufferedImage readNull(File validFile) throws IOException {
        File notAnImage = File.createTempFile("image-editor-test", ".png");
        java.io.FileWriter writer = new java.io.FileWriter(notAnImage);
        writer.write("this is text, not an image");
        writer.close();
        BufferedImage result = ImageIO.read(notAnImage);
        notAnImage.delete();
        return result;
    }

    // ==================== HELPERS ====================

    private static BufferedImage solid(int width, int height, Color colour) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setRGB(x, y, colour.getRGB());
            }
        }
        return image;
    }

    /** 3 wide, 2 high; the red channel holds 1..6 so a pixel can be identified. */
    private static BufferedImage labelled() {
        BufferedImage image = new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB);
        int value = 1;
        for (int y = 0; y < 2; y++) {
            for (int x = 0; x < 3; x++) {
                image.setRGB(x, y, new Color(value, value, value).getRGB());
                value++;
            }
        }
        return image;
    }

    private static BufferedImage fromGrid(int[][] grid) {
        BufferedImage image = new BufferedImage(grid[0].length, grid.length, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < grid.length; y++) {
            for (int x = 0; x < grid[0].length; x++) {
                image.setRGB(x, y, new Color(grid[y][x], grid[y][x], grid[y][x]).getRGB());
            }
        }
        return image;
    }

    private static int red(BufferedImage image, int x, int y) {
        return new Color(image.getRGB(x, y)).getRed();
    }

    private static void check(String name, int expected, int actual) {
        report(name, expected == actual, expected + "", actual + "");
    }

    private static void check(String name, boolean expected, boolean actual) {
        report(name, expected == actual, expected + "", actual + "");
    }

    private static void check(String name, Object expected, Object actual) {
        boolean same = (expected == null) ? actual == null : expected.equals(actual);
        report(name, same, String.valueOf(expected), String.valueOf(actual));
    }

    private static void report(String name, boolean ok, String expected, String actual) {
        if (ok) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + name + " (expected " + expected + ", got " + actual + ")");
        }
    }
}
