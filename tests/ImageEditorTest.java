import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/**
 * Tests for the pixel operations, plus a few checks on loading and saving.
 *
 * Plain Java with no test framework, so it compiles and runs with nothing but
 * the JDK:
 *
 *     javac ImageEditor.java ImageFilters.java ImageEditorTest.java
 *     java ImageEditorTest
 *
 * Every check prints PASS or FAIL. The program exits with status 1 if anything
 * failed, so it can be used in a script.
 */
public class ImageEditorTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("Image editor tests");
        System.out.println("------------------");

        grayscaleTests();
        rotationTests();
        brightnessTests();
        invertTests();
        blurTests();
        cropTests();
        boundaryTests();
        invertColoursTests();
        customFilterTests();
        flipTests();
        edgeCaseTests();
        inputOutputTests();

        System.out.println("------------------");
        System.out.println("Passed: " + passed + "   Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ------------------------------------------------------------------
    // 1. Grayscale
    // ------------------------------------------------------------------

    private static void grayscaleTests() {
        BufferedImage red = solid(4, 4, 255, 0, 0);
        BufferedImage gray = ImageFilters.grayscale(red);
        int[] rgb = channels(gray.getRGB(1, 1));
        check("grayscale: red (255,0,0) becomes (85,85,85)", rgb[0] == 85 && rgb[1] == 85 && rgb[2] == 85);
        check("grayscale: size unchanged", gray.getWidth() == 4 && gray.getHeight() == 4);

        int[] white = channels(ImageFilters.grayscale(solid(2, 2, 255, 255, 255)).getRGB(0, 0));
        check("grayscale: white stays white", white[0] == 255 && white[1] == 255 && white[2] == 255);

        int[] black = channels(ImageFilters.grayscale(solid(2, 2, 0, 0, 0)).getRGB(0, 0));
        check("grayscale: black stays black", black[0] == 0);

        int[] mixed = channels(ImageFilters.grayscale(solid(2, 2, 30, 60, 90)).getRGB(0, 0));
        check("grayscale: (30,60,90) averages to 60", mixed[0] == 60 && mixed[1] == 60 && mixed[2] == 60);
    }

    // ------------------------------------------------------------------
    // 2 and 3. Rotation
    // ------------------------------------------------------------------

    private static void rotationTests() {
        // 3 x 2 image: each pixel gets a unique red value so a wrong mapping shows.
        BufferedImage source = new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB);
        int value = 10;
        for (int y = 0; y < 2; y++) {
            for (int x = 0; x < 3; x++) {
                source.setRGB(x, y, value << 16);
                value += 10;
            }
        }

        BufferedImage clockwise = ImageFilters.rotateClockwise(source);
        check("rotate clockwise: width and height swap",
                clockwise.getWidth() == 2 && clockwise.getHeight() == 3);
        // newX = height - 1 - y, newY = x  =>  source (0,0) lands at (1,0)
        check("rotate clockwise: source (0,0) lands at (1,0)",
                clockwise.getRGB(1, 0) == source.getRGB(0, 0));
        check("rotate clockwise: source (2,1) lands at (0,2)",
                clockwise.getRGB(0, 2) == source.getRGB(2, 1));

        BufferedImage anticlockwise = ImageFilters.rotateAnticlockwise(source);
        check("rotate anticlockwise: width and height swap",
                anticlockwise.getWidth() == 2 && anticlockwise.getHeight() == 3);
        // newX = y, newY = width - 1 - x  =>  source (0,0) lands at (0,2)
        check("rotate anticlockwise: source (0,0) lands at (0,2)",
                anticlockwise.getRGB(0, 2) == source.getRGB(0, 0));

        BufferedImage roundTrip = ImageFilters.rotateAnticlockwise(ImageFilters.rotateClockwise(source));
        check("rotate: clockwise then anticlockwise is the original", same(source, roundTrip));

        BufferedImage four = source;
        for (int i = 0; i < 4; i++) {
            four = ImageFilters.rotateClockwise(four);
        }
        check("rotate: four clockwise turns is the original", same(source, four));
    }

    // ------------------------------------------------------------------
    // 4. Brightness
    // ------------------------------------------------------------------

    private static void brightnessTests() {
        BufferedImage source = solid(2, 2, 10, 20, 30);

        int[] brighter = channels(ImageFilters.adjustBrightness(copy(source), 40).getRGB(0, 0));
        check("brightness: +40 adds to each channel", brighter[0] == 50 && brighter[1] == 60 && brighter[2] == 70);

        int[] clipped = channels(ImageFilters.adjustBrightness(solid(2, 2, 240, 240, 240), 50).getRGB(0, 0));
        check("brightness: 240 + 50 clamps to 255", clipped[0] == 255 && clipped[1] == 255 && clipped[2] == 255);

        int[] dark = channels(ImageFilters.adjustBrightness(solid(2, 2, 5, 10, 15), -40).getRGB(0, 0));
        check("brightness: clamps at 0", dark[0] == 0 && dark[1] == 0 && dark[2] == 0);

        int[] minus = channels(ImageFilters.adjustBrightness(solid(2, 2, 200, 100, 50), -50).getRGB(0, 0));
        check("brightness: negative values subtract", minus[0] == 150 && minus[1] == 50 && minus[2] == 0);
    }

    // ------------------------------------------------------------------
    // 5. Invert
    // ------------------------------------------------------------------

    private static void invertTests() {
        int[] inverted = channels(ImageFilters.invert(solid(2, 2, 16, 32, 48)).getRGB(0, 0));
        check("invert: 16/32/48 become 239/223/207",
                inverted[0] == 239 && inverted[1] == 223 && inverted[2] == 207);

        BufferedImage source = solid(2, 2, 90, 120, 150);
        check("invert: twice gives the original", same(source, ImageFilters.invert(ImageFilters.invert(copy(source)))));
    }

    // ------------------------------------------------------------------
    // 6. Blur
    // ------------------------------------------------------------------

    private static void blurTests() {
        BufferedImage flat = solid(9, 9, 128, 128, 128);
        BufferedImage blurredFlat = ImageFilters.blur(flat);
        check("blur: a flat image stays flat",
                channels(blurredFlat.getRGB(4, 4))[0] == 128 && channels(blurredFlat.getRGB(0, 0))[0] == 128);

        // One white pixel in the top-left corner of a black image.
        BufferedImage corner = solid(9, 9, 0, 0, 0);
        corner.setRGB(0, 0, 0xffffff);
        BufferedImage blurredCorner = ImageFilters.blur(corner);
        check("blur: corner divides by 4 (255 / 4 = 63)",
                channels(blurredCorner.getRGB(0, 0))[0] == 63);
        check("blur: edge divides by 6 (255 / 6 = 42)",
                channels(blurredCorner.getRGB(1, 0))[0] == 42);
        check("blur: interior divides by 9 (255 / 9 = 28)",
                channels(blurredCorner.getRGB(1, 1))[0] == 28);
        check("blur: far pixel untouched", channels(blurredCorner.getRGB(8, 8))[0] == 0);

        // A single white pixel in the middle spreads to its neighbours only.
        BufferedImage spot = solid(9, 9, 0, 0, 0);
        spot.setRGB(4, 4, 0xffffff);
        BufferedImage blurredSpot = ImageFilters.blur(spot);
        check("blur: the centre pixel itself is diluted", channels(blurredSpot.getRGB(4, 4))[0] == 28);
        check("blur: a neighbour picks up some white", channels(blurredSpot.getRGB(3, 4))[0] == 28);
        check("blur: two pixels away is untouched", channels(blurredSpot.getRGB(2, 4))[0] == 0);
        check("blur: size unchanged", blurredSpot.getWidth() == 9 && blurredSpot.getHeight() == 9);
    }

    // ------------------------------------------------------------------
    // 7. Crop
    // ------------------------------------------------------------------

    private static void cropTests() {
        BufferedImage source = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                source.setRGB(x, y, (y * 4 + x) << 16);
            }
        }
        BufferedImage cropped = ImageFilters.crop(source, 1, 1, 2, 2);
        check("crop: dimensions are the requested rectangle",
                cropped.getWidth() == 2 && cropped.getHeight() == 2);
        check("crop: top-left pixel is source (1,1)", cropped.getRGB(0, 0) == source.getRGB(1, 1));
        check("crop: bottom-right pixel is source (2,2)", cropped.getRGB(1, 1) == source.getRGB(2, 2));

        BufferedImage whole = ImageFilters.crop(source, 0, 0, 4, 4);
        check("crop: the whole image is allowed", same(source, whole));
    }

    // ------------------------------------------------------------------
    // 8. Boundary detection
    // ------------------------------------------------------------------

    private static void boundaryTests() {
        // Left half black, right half white: one vertical edge at x = 10.
        BufferedImage source = new BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 20; x++) {
                source.setRGB(x, y, x < 10 ? 0x000000 : 0xffffff);
            }
        }
        BufferedImage edges = ImageFilters.boundaryDetect(source, 30);
        check("boundary: size unchanged", edges.getWidth() == 20 && edges.getHeight() == 10);
        check("boundary: flat black area stays black", channels(edges.getRGB(3, 5))[0] == 0);
        check("boundary: the edge pixel becomes white", channels(edges.getRGB(9, 5))[0] == 255);
        check("boundary: the white side of the edge stays black", channels(edges.getRGB(10, 5))[0] == 0);
        check("boundary: edge is one pixel wide", channels(edges.getRGB(11, 5))[0] == 0);

        BufferedImage flat = solid(6, 6, 90, 90, 90);
        BufferedImage noEdges = ImageFilters.boundaryDetect(flat, 10);
        check("boundary: a flat image has no edges", channels(noEdges.getRGB(3, 3))[0] == 0);

        // Last row and last column have no right or bottom neighbour.
        boolean handled;
        try {
            ImageFilters.boundaryDetect(source, 0);
            handled = true;
        } catch (RuntimeException e) {
            handled = false;
        }
        check("boundary: last row and column are handled", handled);
    }

    // ------------------------------------------------------------------
    // 9. Invert colours
    // ------------------------------------------------------------------

    private static void invertColoursTests() {
        BufferedImage source = solid(2, 2, 255, 0, 0);
        int[] inverted = channels(ImageFilters.invertColours(copy(source)).getRGB(0, 0));
        check("invert colours: red becomes cyan", inverted[0] == 0 && inverted[1] == 255 && inverted[2] == 255);
        check("invert colours: same arithmetic as invert",
                same(ImageFilters.invert(copy(source)), ImageFilters.invertColours(copy(source))));
    }

    // ------------------------------------------------------------------
    // 10. Custom filters
    // ------------------------------------------------------------------

    private static void customFilterTests() {
        int[] warm = channels(ImageFilters.warmFilm(solid(2, 2, 200, 100, 50)).getRGB(0, 0));
        check("warm film: +40 red, +10 green, -20 blue",
                warm[0] == 240 && warm[1] == 110 && warm[2] == 30);

        int[] warmClamped = channels(ImageFilters.warmFilm(solid(2, 2, 250, 250, 10)).getRGB(0, 0));
        check("warm film: clamps at 255 and 0",
                warmClamped[0] == 255 && warmClamped[1] == 255 && warmClamped[2] == 0);

        int[] sepia = channels(ImageFilters.sepia(solid(2, 2, 120, 90, 60)).getRGB(0, 0));
        check("sepia: output is in range", sepia[0] >= 0 && sepia[0] <= 255 && sepia[1] >= 0 && sepia[2] <= 255);
        check("sepia: warm tone, red above blue", sepia[0] > sepia[2]);

        BufferedImage nocturne = ImageFilters.amberNocturne(solid(16, 16, 90, 120, 160));
        int centre = channels(nocturne.getRGB(8, 8))[0];
        int corner = channels(nocturne.getRGB(0, 0))[0];
        check("amber nocturne: size unchanged", nocturne.getWidth() == 16 && nocturne.getHeight() == 16);
        check("amber nocturne: vignette darkens the corner", corner < centre);
        check("amber nocturne: output is in range", centre >= 0 && centre <= 255);
    }

    // ------------------------------------------------------------------
    // Extra features
    // ------------------------------------------------------------------

    private static void flipTests() {
        BufferedImage source = new BufferedImage(4, 2, BufferedImage.TYPE_INT_RGB);
        source.setRGB(0, 0, 0x110000);
        source.setRGB(3, 0, 0x220000);

        BufferedImage horizontal = ImageFilters.flipHorizontal(copy(source));
        check("flip horizontal: left and right swap",
                horizontal.getRGB(3, 0) == source.getRGB(0, 0) && horizontal.getRGB(0, 0) == source.getRGB(3, 0));
        check("flip horizontal: twice is the original",
                same(source, ImageFilters.flipHorizontal(copy(horizontal))));

        BufferedImage vertical = ImageFilters.flipVertical(copy(source));
        check("flip vertical: top and bottom swap",
                vertical.getRGB(0, 1) == source.getRGB(0, 0) && vertical.getRGB(0, 0) == source.getRGB(0, 1));
        check("flip vertical: twice is the original",
                same(source, ImageFilters.flipVertical(copy(vertical))));
    }

    // ------------------------------------------------------------------
    // Edge cases
    // ------------------------------------------------------------------

    private static void edgeCaseTests() {
        BufferedImage one = solid(1, 1, 127, 127, 127);
        boolean ok = true;
        try {
            ImageFilters.grayscale(copy(one));
            ImageFilters.rotateClockwise(one);
            ImageFilters.rotateAnticlockwise(one);
            ImageFilters.adjustBrightness(copy(one), 20);
            ImageFilters.invert(copy(one));
            ImageFilters.blur(one);
            ImageFilters.crop(one, 0, 0, 1, 1);
            ImageFilters.boundaryDetect(one, 0);
            ImageFilters.invertColours(copy(one));
            ImageFilters.warmFilm(copy(one));
            ImageFilters.sepia(copy(one));
            ImageFilters.amberNocturne(copy(one));
            ImageFilters.flipHorizontal(copy(one));
            ImageFilters.flipVertical(copy(one));
        } catch (RuntimeException e) {
            ok = false;
            System.out.println("    exception on a 1x1 image: " + e);
        }
        check("edge case: every operation survives a 1 x 1 image", ok);

        BufferedImage black = solid(20, 20, 0, 0, 0);
        check("edge case: an all-black image inverts to white",
                channels(ImageFilters.invert(copy(black)).getRGB(0, 0))[0] == 255);

        BufferedImage white = solid(20, 20, 255, 255, 255);
        check("edge case: an all-white image inverts to black",
                channels(ImageFilters.invert(copy(white)).getRGB(0, 0))[0] == 0);
        check("edge case: an all-white image has no boundaries",
                channels(ImageFilters.boundaryDetect(white, 5).getRGB(5, 5))[0] == 0);

        // Several edits one after another, each feeding the next.
        BufferedImage chained = copy(solid(8, 8, 200, 100, 50));
        chained = ImageFilters.grayscale(chained);
        chained = ImageFilters.adjustBrightness(chained, 20);
        chained = ImageFilters.invert(chained);
        chained = ImageFilters.flipHorizontal(chained);
        int[] value = channels(chained.getRGB(0, 0));
        check("edge case: four chained edits keep the size and stay in range",
                chained.getWidth() == 8 && value[0] >= 0 && value[0] <= 255);
        check("edge case: chained result matches the arithmetic",
                value[0] == 255 - (116 + 20));
    }

    // ------------------------------------------------------------------
    // Loading and saving
    // ------------------------------------------------------------------

    private static void inputOutputTests() throws Exception {
        Path work = Files.createTempDirectory("image-editor-test");

        BufferedImage source = new BufferedImage(32, 24, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 24; y++) {
            for (int x = 0; x < 32; x++) {
                source.setRGB(x, y, (x * 8 << 16) | (y * 10 << 8) | 0x40);
            }
        }

        File jpeg = work.resolve("sample.jpg").toFile();
        ImageIO.write(source, "jpg", jpeg);
        BufferedImage loaded = ImageIO.read(jpeg);
        check("io: a JPEG loads at the right size",
                loaded != null && loaded.getWidth() == 32 && loaded.getHeight() == 24);

        File png = work.resolve("result.png").toFile();
        ImageIO.write(ImageFilters.grayscale(copy(loaded)), "png", png);
        check("io: a PNG is written", png.exists() && png.length() > 0);
        BufferedImage reloaded = ImageIO.read(png);
        check("io: the PNG round trip is lossless",
                same(ImageFilters.grayscale(copy(loaded)), reloaded));

        File missing = work.resolve("missing.jpg").toFile();
        check("io: a missing file does not exist", !missing.exists());

        File text = work.resolve("notes.txt").toFile();
        Files.write(text.toPath(), "not an image".getBytes());
        check("io: a text file is not an image", ImageIO.read(text) == null);

        File fakeJpeg = work.resolve("fake.jpg").toFile();
        Files.write(fakeJpeg.toPath(), "still not an image".getBytes());
        check("io: a fake .jpg is rejected by ImageIO", ImageIO.read(fakeJpeg) == null);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static BufferedImage solid(int width, int height, int r, int g, int b) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        int rgb = (r << 16) | (g << 8) | b;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setRGB(x, y, rgb);
            }
        }
        return image;
    }

    private static BufferedImage copy(BufferedImage source) {
        BufferedImage result = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                result.setRGB(x, y, source.getRGB(x, y));
            }
        }
        return result;
    }

    private static boolean same(BufferedImage a, BufferedImage b) {
        if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) {
            return false;
        }
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static int[] channels(int rgb) {
        return new int[]{(rgb >> 16) & 0xff, (rgb >> 8) & 0xff, rgb & 0xff};
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + name);
        }
    }
}
