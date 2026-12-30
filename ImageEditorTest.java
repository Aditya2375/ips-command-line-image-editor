import java.awt.Color;
import java.awt.image.BufferedImage;

/*
 * Checks for ImageEditor. The expected values are the ones worked out in class,
 * so a failure means the code no longer follows the formulas.
 *
 *   javac ImageEditor.java ImageEditorTest.java
 *   java ImageEditorTest
 */
public class ImageEditorTest {

    static int passed = 0;
    static int failed = 0;

    public static void main(String[] args) {
        grayscale();
        brightness();
        invert();
        rotate();
        flip();
        blur();
        boundary();
        crop();
        filters();

        System.out.println();
        System.out.println("Passed: " + passed + ", Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    static void grayscale() {
        System.out.println("Grayscale");
        BufferedImage img = solid(1, 1, 255, 100, 45);
        ImageEditor.grayscale(img);
        check("(255,100,45) becomes 133", 133, red(img, 0, 0));
        check("green is the same", 133, green(img, 0, 0));
        check("blue is the same", 133, blue(img, 0, 0));

        img = solid(2, 1, 30, 60, 90);
        ImageEditor.grayscale(img);
        check("second pixel is also 60", 60, red(img, 1, 0));
    }

    static void brightness() {
        System.out.println("Brightness");
        BufferedImage img = solid(1, 1, 240, 100, 20);
        ImageEditor.brightness(img, 50);
        check("240 + 50 clamps to 255", 255, red(img, 0, 0));
        check("100 + 50 is 150", 150, green(img, 0, 0));
        check("20 + 50 is 70", 70, blue(img, 0, 0));

        img = solid(1, 1, 20, 60, 200);
        ImageEditor.brightness(img, -50);
        check("20 - 50 clamps to 0", 0, red(img, 0, 0));
        check("60 - 50 is 10", 10, green(img, 0, 0));
        check("200 - 50 is 150", 150, blue(img, 0, 0));

        check("clamp(-30)", 0, ImageEditor.clamp(-30));
        check("clamp(150)", 150, ImageEditor.clamp(150));
        check("clamp(290)", 255, ImageEditor.clamp(290));
    }

    static void invert() {
        System.out.println("Invert colors");
        BufferedImage img = solid(1, 1, 100, 150, 200);
        ImageEditor.invertColors(img);
        check("100 becomes 155", 155, red(img, 0, 0));
        check("150 becomes 105", 105, green(img, 0, 0));
        check("200 becomes 55", 55, blue(img, 0, 0));

        img = solid(1, 1, 37, 200, 128);
        ImageEditor.invertColors(ImageEditor.invertColors(img));
        check("inverting twice gives the colour back", red(img, 0, 0) == 37 && green(img, 0, 0) == 200 && blue(img, 0, 0) == 128);
    }

    static void rotate() {
        System.out.println("Rotate");
        BufferedImage img = numbered(3, 2);

        BufferedImage cw = ImageEditor.rotateClockwise(img);
        check("clockwise swaps the sides", cw.getWidth() == 2 && cw.getHeight() == 3);
        check("top left goes to top right", 1, red(cw, 1, 0));
        check("top right goes to bottom right", 3, red(cw, 1, 2));

        BufferedImage ccw = ImageEditor.rotateAntiClockwise(img);
        check("anti-clockwise swaps the sides", ccw.getWidth() == 2 && ccw.getHeight() == 3);
        check("top left goes to bottom left", 1, red(ccw, 0, 2));
        check("top right goes to top left", 3, red(ccw, 0, 0));

        BufferedImage back = ImageEditor.rotateAntiClockwise(ImageEditor.rotateClockwise(img));
        check("clockwise then anti-clockwise is the original", same(img, back));
    }

    static void flip() {
        System.out.println("Flip");
        BufferedImage img = numbered(3, 2);

        BufferedImage h = ImageEditor.horizontalFlip(img);
        check("horizontal flip keeps the width", 3, h.getWidth());
        check("left column moves to the right", 1, red(h, 2, 0));
        check("right column moves to the left", 3, red(h, 0, 0));

        BufferedImage v = ImageEditor.verticalFlip(img);
        check("vertical flip keeps the height", 2, v.getHeight());
        check("top row moves to the bottom", 1, red(v, 0, 1));
        check("bottom row moves to the top", 4, red(v, 0, 0));

        check("flipping twice is the original", same(img, ImageEditor.verticalFlip(v)));
    }

    static void blur() {
        System.out.println("Blur");
        BufferedImage img = solid(3, 3, 100, 150, 200);
        BufferedImage same = ImageEditor.blur(img);
        check("one flat colour stays that colour", 100, red(same, 1, 1));

        // one white pixel in the middle of a 5x5 black image
        img = solid(5, 5, 0, 0, 0);
        img.setRGB(2, 2, new Color(255, 255, 255).getRGB());
        BufferedImage blurred = ImageEditor.blur(img);
        check("255 spread over 9 pixels is 28", 28, red(blurred, 2, 2));
        check("its neighbour gets the same average", 28, red(blurred, 1, 1));
        check("a corner far from it stays black", 0, red(blurred, 0, 0));
        check("the other corner stays black", 0, red(blurred, 4, 4));
    }

    static void boundary() {
        System.out.println("Boundary detection");
        BufferedImage img = solid(4, 1, 0, 0, 0);
        img.setRGB(1, 0, new Color(200, 200, 200).getRGB());
        img.setRGB(2, 0, new Color(200, 200, 200).getRGB());
        BufferedImage edges = ImageEditor.boundaryDetection(img, 50);
        check("the step up is an edge", 255, red(edges, 0, 0));
        check("inside the flat part is not", 0, red(edges, 1, 0));
        check("the step down is an edge", 255, red(edges, 2, 0));
        check("the last pixel has no right neighbour", 0, red(edges, 3, 0));

        BufferedImage flat = ImageEditor.boundaryDetection(solid(3, 3, 90, 90, 90), 50);
        check("a flat image has no edges", 0, red(flat, 1, 1));
    }

    static void crop() {
        System.out.println("Crop");
        BufferedImage img = numbered(4, 4);
        BufferedImage out = ImageEditor.crop(img, 1, 1, 2, 2);
        check("width of the crop", 2, out.getWidth());
        check("height of the crop", 2, out.getHeight());
        check("(1,1) of the original is 6", 6, red(out, 0, 0));
        check("(2,1) of the original is 7", 7, red(out, 1, 0));
        check("(1,2) of the original is 10", 10, red(out, 0, 1));
        check("(2,2) of the original is 11", 11, red(out, 1, 1));
    }

    static void filters() {
        System.out.println("Custom filters");

        BufferedImage img = solid(1, 1, 100, 150, 200);
        ImageEditor.redFilter(img);
        check("red filter keeps red", 100, red(img, 0, 0));
        check("red filter drops green", 0, green(img, 0, 0));
        check("red filter drops blue", 0, blue(img, 0, 0));

        img = solid(1, 1, 100, 150, 200);
        ImageEditor.warmFilter(img);
        check("warm red + 40", 140, red(img, 0, 0));
        check("warm green + 10", 160, green(img, 0, 0));
        check("warm blue - 20", 180, blue(img, 0, 0));

        img = solid(1, 1, 240, 10, 10);
        ImageEditor.warmFilter(img);
        check("warm red stops at 255", 255, red(img, 0, 0));
        check("warm blue stops at 0", 0, blue(img, 0, 0));

        img = solid(1, 1, 100, 150, 200);
        ImageEditor.coolFilter(img);
        check("cool red - 20", 80, red(img, 0, 0));
        check("cool green stays", 150, green(img, 0, 0));
        check("cool blue + 40", 240, blue(img, 0, 0));

        img = solid(1, 1, 10, 150, 240);
        ImageEditor.coolFilter(img);
        check("cool red stops at 0", 0, red(img, 0, 0));
        check("cool blue stops at 255", 255, blue(img, 0, 0));

        img = solid(1, 1, 127, 127, 127);
        ImageEditor.blackAndWhiteThreshold(img);
        check("127 is black", 0, red(img, 0, 0));

        img = solid(1, 1, 128, 128, 128);
        ImageEditor.blackAndWhiteThreshold(img);
        check("128 is white", 255, red(img, 0, 0));
    }

    // an image where the red channel counts 1, 2, 3, ... left to right, top to bottom
    static BufferedImage numbered(int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int value = x + y * width + 1;
                img.setRGB(x, y, new Color(value, value, value).getRGB());
            }
        }
        return img;
    }

    static BufferedImage solid(int width, int height, int r, int g, int b) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                img.setRGB(x, y, new Color(r, g, b).getRGB());
            }
        }
        return img;
    }

    static boolean same(BufferedImage a, BufferedImage b) {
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

    static int red(BufferedImage img, int x, int y) {
        return new Color(img.getRGB(x, y)).getRed();
    }

    static int green(BufferedImage img, int x, int y) {
        return new Color(img.getRGB(x, y)).getGreen();
    }

    static int blue(BufferedImage img, int x, int y) {
        return new Color(img.getRGB(x, y)).getBlue();
    }

    static void check(String what, int expected, int actual) {
        report(what, expected == actual, expected + "", actual + "");
    }

    static void check(String what, boolean ok) {
        report(what, ok, "true", "false");
    }

    static void report(String what, boolean ok, String expected, String actual) {
        if (ok) {
            passed++;
            System.out.println("PASS  " + what);
        } else {
            failed++;
            System.out.println("FAIL  " + what + " (expected " + expected + ", got " + actual + ")");
        }
    }
}
