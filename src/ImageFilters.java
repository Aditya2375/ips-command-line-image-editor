import java.awt.Color;
import java.awt.image.BufferedImage;

/**
 * Every pixel operation of the Command Line Image Editor.
 *
 * Each feature is one static method that takes a BufferedImage and returns a
 * BufferedImage, which is the shape the class used:
 *
 *     image = ImageFilters.grayscale(image);
 *
 * The formulas are the ones from the session: grayscale is the plain average of
 * the three channels, brightness adds a constant with clamping, invert is
 * 255 - channel, rotation builds a new image with width and height swapped,
 * blur is a 3x3 box average divided by the number of valid neighbours, and
 * boundary detection compares each pixel with its right and bottom neighbour.
 *
 * Coordinates: x is the column, y is the row, so image.getRGB(x, y).
 */
public class ImageFilters {

    /** Brightness values outside this range are rejected by the menu. */
    public static final int MIN_BRIGHTNESS = -255;
    public static final int MAX_BRIGHTNESS = 255;

    // ------------------------------------------------------------------
    // 1. Grayscale
    // ------------------------------------------------------------------
    /**
     * Grayscale: average the three channels and write the same value into all
     * three, so R = G = B.
     *
     *     gray = (r + g + b) / 3
     *
     * Worked in place, like the class version, because the image keeps its
     * size: every pixel is read and written at the same coordinates.
     * Time O(H x W), extra space O(1).
     */
    public static BufferedImage grayscale(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(image.getRGB(x, y));
                int gray = (c.getRed() + c.getGreen() + c.getBlue()) / 3;
                image.setRGB(x, y, new Color(gray, gray, gray).getRGB());
            }
        }
        return image;
    }

    // ------------------------------------------------------------------
    // 2. Rotate 90 degrees clockwise
    // ------------------------------------------------------------------
    /**
     * Rotate 90 degrees clockwise.
     *
     * Width and height swap, so the result needs a new image:
     *     new BufferedImage(height, width, TYPE_INT_RGB)
     * and each source pixel (x, y) moves to:
     *     newX = height - 1 - y
     *     newY = x
     *
     * Time O(H x W), extra space O(H x W) for the new image.
     */
    public static BufferedImage rotateClockwise(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        BufferedImage result = new BufferedImage(height, width, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int newX = height - 1 - y;
                int newY = x;
                result.setRGB(newX, newY, image.getRGB(x, y));
            }
        }
        return result;
    }

    // ------------------------------------------------------------------
    // 3. Rotate 90 degrees anticlockwise
    // ------------------------------------------------------------------
    /**
     * Rotate 90 degrees anticlockwise, the same idea with the other mapping:
     *     newX = y
     *     newY = width - 1 - x
     * and again a new image of size height x width.
     */
    public static BufferedImage rotateAnticlockwise(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        BufferedImage result = new BufferedImage(height, width, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int newX = y;
                int newY = width - 1 - x;
                result.setRGB(newX, newY, image.getRGB(x, y));
            }
        }
        return result;
    }

    // ------------------------------------------------------------------
    // 4. Brightness
    // ------------------------------------------------------------------
    /**
     * Brightness: add a constant to every channel, then clamp to 0..255.
     *
     *     channel = channel + value
     *     if (channel < 0)   channel = 0
     *     if (channel > 255) channel = 255
     *
     * The clamp is the whole point: without it 240 + 50 wraps round and the
     * colour changes hue instead of just getting brighter.
     */
    public static BufferedImage adjustBrightness(BufferedImage image, int value) {
        int width = image.getWidth();
        int height = image.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(image.getRGB(x, y));
                int r = clamp(c.getRed() + value);
                int g = clamp(c.getGreen() + value);
                int b = clamp(c.getBlue() + value);
                image.setRGB(x, y, new Color(r, g, b).getRGB());
            }
        }
        return image;
    }

    // ------------------------------------------------------------------
    // 5. Invert the image
    // ------------------------------------------------------------------
    /**
     * Invert: every channel becomes 255 - channel.
     *
     * Black becomes white, white becomes black, red (255, 0, 0) becomes cyan
     * (0, 255, 255). Doing it twice gives the original back.
     */
    public static BufferedImage invert(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(image.getRGB(x, y));
                int r = 255 - c.getRed();
                int g = 255 - c.getGreen();
                int b = 255 - c.getBlue();
                image.setRGB(x, y, new Color(r, g, b).getRGB());
            }
        }
        return image;
    }

    // ------------------------------------------------------------------
    // 6. Blur (3 x 3 box blur)
    // ------------------------------------------------------------------
    /**
     * Blur: each pixel becomes the average of its 3 x 3 neighbourhood.
     *
     * The divisor is the number of valid neighbours, not always 9:
     *   9 in the middle, 6 on an edge, 4 in a corner.
     * Pixels outside the image are skipped, which is why the count matters.
     *
     * The result is written into a new image while every read comes from the
     * original. Writing in place would feed already-blurred pixels back into
     * the next average and the blur would smear across the image.
     *
     * Time O(H x W x 9) = O(H x W), extra space O(H x W).
     */
    public static BufferedImage blur(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int redSum = 0;
                int greenSum = 0;
                int blueSum = 0;
                int count = 0;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx;
                        int ny = y + dy;
                        if (nx < 0 || ny < 0 || nx >= width || ny >= height) {
                            continue; // outside the image, so not a neighbour
                        }
                        Color c = new Color(image.getRGB(nx, ny));
                        redSum += c.getRed();
                        greenSum += c.getGreen();
                        blueSum += c.getBlue();
                        count++;
                    }
                }
                int r = redSum / count;
                int g = greenSum / count;
                int b = blueSum / count;
                result.setRGB(x, y, new Color(r, g, b).getRGB());
            }
        }
        return result;
    }

    // ------------------------------------------------------------------
    // 7. Crop
    // ------------------------------------------------------------------
    /**
     * Crop: copy a rectangle out into a new image, like taking a submatrix.
     *
     * The coordinates are validated by the caller before this runs:
     *   x >= 0, y >= 0, width > 0, height > 0,
     *   x + width <= image width, y + height <= image height
     *
     * Time O(width x height) of the crop, extra space O(width x height).
     */
    public static BufferedImage crop(BufferedImage image, int x, int y, int width, int height) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                result.setRGB(column, row, image.getRGB(x + column, y + row));
            }
        }
        return result;
    }

    // ------------------------------------------------------------------
    // 8. Boundary detection
    // ------------------------------------------------------------------
    /**
     * Boundary detection.
     *
     * First the image is reduced to grayscale, because an edge is a change in
     * brightness, not a change in colour. Then each pixel is compared with the
     * neighbour to its right and the neighbour below it:
     *
     *     difference = |gray(x, y) - gray(x + 1, y)|   (right)
     *     difference = |gray(x, y) - gray(x, y + 1)|   (bottom)
     *
     * If either difference is greater than the threshold the pixel becomes
     * white, otherwise black. The last row has no neighbour below and the last
     * column has no neighbour to the right, so those comparisons are skipped
     * instead of reading outside the image; the bottom-right pixel has neither
     * and stays black.
     *
     * Time O(H x W), extra space O(H x W) for the grayscale values.
     */
    public static BufferedImage boundaryDetect(BufferedImage image, int threshold) {
        int width = image.getWidth();
        int height = image.getHeight();

        // Grayscale first: one brightness value per pixel.
        int[] gray = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(image.getRGB(x, y));
                gray[y * width + x] = (c.getRed() + c.getGreen() + c.getBlue()) / 3;
            }
        }

        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int value = gray[y * width + x];
                boolean edge = false;

                if (x + 1 < width) {                       // has a right neighbour
                    int right = gray[y * width + (x + 1)];
                    if (Math.abs(value - right) > threshold) {
                        edge = true;
                    }
                }
                if (!edge && y + 1 < height) {             // has a bottom neighbour
                    int bottom = gray[(y + 1) * width + x];
                    if (Math.abs(value - bottom) > threshold) {
                        edge = true;
                    }
                }

                int shade = edge ? 255 : 0;
                result.setRGB(x, y, new Color(shade, shade, shade).getRGB());
            }
        }
        return result;
    }

    // ------------------------------------------------------------------
    // 9. Invert colours
    // ------------------------------------------------------------------
    /**
     * Invert colours: subtract every channel from 255.
     *
     * This is the same arithmetic as feature 5, which is what the assignment
     * and the class notes both define for this menu item (black becomes white,
     * red becomes cyan). It is kept as its own function so the menu item exists
     * exactly as the problem statement lists it.
     */
    public static BufferedImage invertColours(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(image.getRGB(x, y));
                int r = 255 - c.getRed();
                int g = 255 - c.getGreen();
                int b = 255 - c.getBlue();
                image.setRGB(x, y, new Color(r, g, b).getRGB());
            }
        }
        return image;
    }

    // ------------------------------------------------------------------
    // 10. Your own filter
    // ------------------------------------------------------------------
    // The class described custom filters as your own arithmetic on the
    // channels, clamped to 0..255. Three are provided, chosen from the menu.

    /**
     * Warm film: push red up, green up a little and blue down, then clamp.
     *     r = clamp(r + 40), g = clamp(g + 10), b = clamp(b - 20)
     */
    public static BufferedImage warmFilm(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(image.getRGB(x, y));
                int r = clamp(c.getRed() + 40);
                int g = clamp(c.getGreen() + 10);
                int b = clamp(c.getBlue() - 20);
                image.setRGB(x, y, new Color(r, g, b).getRGB());
            }
        }
        return image;
    }

    /**
     * Sepia: the standard weighted colour matrix, which mixes all three
     * channels into each output channel and then clamps.
     *
     *     r = 0.393 R + 0.769 G + 0.189 B
     *     g = 0.349 R + 0.686 G + 0.168 B
     *     b = 0.272 R + 0.534 G + 0.131 B
     */
    public static BufferedImage sepia(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(image.getRGB(x, y));
                int r = c.getRed();
                int g = c.getGreen();
                int b = c.getBlue();
                int outR = clamp((int) (0.393 * r + 0.769 * g + 0.189 * b));
                int outG = clamp((int) (0.349 * r + 0.686 * g + 0.168 * b));
                int outB = clamp((int) (0.272 * r + 0.534 * g + 0.131 * b));
                image.setRGB(x, y, new Color(outR, outG, outB).getRGB());
            }
        }
        return image;
    }

    /**
     * Amber Nocturne: a two-colour grade with a vignette.
     *
     * Each pixel's brightness (the same (r + g + b) / 3 average) picks a point
     * on a straight line between a navy shadow (24, 34, 64) and an amber
     * highlight (255, 176, 96):
     *
     *     t = gray / 255
     *     graded = shadow + (highlight - shadow) * t
     *
     * The graded colour is mixed 65 / 35 with the original so the picture keeps
     * some of its own colour, and the corners are then darkened by up to 35%
     * with a quadratic falloff from the centre. Every result is clamped.
     */
    public static BufferedImage amberNocturne(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int shadowR = 24;
        int shadowG = 34;
        int shadowB = 64;
        int highlightR = 255;
        int highlightG = 176;
        int highlightB = 96;

        double centreX = (width - 1) / 2.0;
        double centreY = (height - 1) / 2.0;
        double maxDistance = Math.sqrt(centreX * centreX + centreY * centreY);
        if (maxDistance == 0) {
            maxDistance = 1; // a 1 x 1 image has no corner to darken
        }

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(image.getRGB(x, y));
                int gray = (c.getRed() + c.getGreen() + c.getBlue()) / 3;
                double t = gray / 255.0;

                double gradedR = shadowR + (highlightR - shadowR) * t;
                double gradedG = shadowG + (highlightG - shadowG) * t;
                double gradedB = shadowB + (highlightB - shadowB) * t;

                double r = gradedR * 0.65 + c.getRed() * 0.35;
                double g = gradedG * 0.65 + c.getGreen() * 0.35;
                double b = gradedB * 0.65 + c.getBlue() * 0.35;

                double dx = x - centreX;
                double dy = y - centreY;
                double distance = Math.sqrt(dx * dx + dy * dy) / maxDistance;
                double vignette = 1.0 - 0.35 * distance * distance;
                r *= vignette;
                g *= vignette;
                b *= vignette;

                image.setRGB(x, y, new Color(clamp((int) Math.round(r)),
                        clamp((int) Math.round(g)),
                        clamp((int) Math.round(b))).getRGB());
            }
        }
        return image;
    }

    // ------------------------------------------------------------------
    // Extra features (from the slide deck, not in the assignment's list)
    // ------------------------------------------------------------------

    /** Flip horizontally: reverse the columns, so the mirror is left to right. */
    public static BufferedImage flipHorizontal(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width / 2; x++) {
                int left = image.getRGB(x, y);
                int right = image.getRGB(width - 1 - x, y);
                image.setRGB(x, y, right);
                image.setRGB(width - 1 - x, y, left);
            }
        }
        return image;
    }

    /** Flip vertically: reverse the rows, so the mirror is top to bottom. */
    public static BufferedImage flipVertical(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        for (int y = 0; y < height / 2; y++) {
            for (int x = 0; x < width; x++) {
                int top = image.getRGB(x, y);
                int bottom = image.getRGB(x, height - 1 - y);
                image.setRGB(x, y, bottom);
                image.setRGB(x, height - 1 - y, top);
            }
        }
        return image;
    }

    /** Keeps a channel inside 0..255. */
    private static int clamp(int value) {
        if (value < 0) {
            return 0;
        }
        if (value > 255) {
            return 255;
        }
        return value;
    }
}
