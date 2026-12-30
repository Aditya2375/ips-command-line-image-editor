import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Scanner;
import javax.imageio.ImageIO;

/**
 * Command Line Image Editor - IPS Session 16, Q1.
 *
 * A menu driven editor that works on one image at a time. The image is loaded
 * once from a path the user types, every feature edits the current image, and
 * the result of one edit becomes the input of the next one. Nothing is written
 * to disk until the user chooses "Save Image".
 *
 * The menu, the function names, the formulas and the error handling follow the
 * class material for Session 16: the numbered menu is the one shown on the
 * "Menu-Driven Programming" slide, and the functions carry the names listed in
 * the "Final Revision" function glossary (grayscale, brightness, clamp,
 * invertColors, rotateClockwise, rotateAntiClockwise, horizontalFlip,
 * verticalFlip, blur, boundaryDetection, crop).
 *
 * Compile:  javac ImageEditor.java
 * Run:      java ImageEditor              (asks for the path)
 *           java ImageEditor photo.jpg    (loads that path straight away)
 */
public class ImageEditor {

    /** Reads every line the user types. */
    private static final Scanner INPUT = new Scanner(System.in);

    /** Every colour channel stays inside this range. */
    private static final int MIN_CHANNEL = 0;
    private static final int MAX_CHANNEL = 255;

    /** Formats ImageIO can decode with the standard Java runtime. */
    private static final String[] SUPPORTED_EXTENSIONS = {
        "jpg", "jpeg", "png", "bmp", "gif", "tif", "tiff"
    };

    /** The one image being edited. Each feature replaces it. */
    private static BufferedImage image;

    /** Base name of the loaded file, used to suggest an output name. */
    private static String imageName = "image";

    /** How many times this image has been saved, used to suggest a name. */
    private static int saveCount = 0;

    /** True when the image in memory has changes that are not on disk yet. */
    private static boolean unsavedChanges = false;

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("==============================");
        System.out.println("   Command Line Image Editor");
        System.out.println("==============================");

        if (!loadImage(args)) {
            System.out.println("No image loaded. Bye.");
            return;
        }
        menuLoop();
    }

    /**
     * Loads the image the user names.
     *
     * A path typed at the prompt is retried until it works or the user types
     * "exit"; a path passed on the command line is tried once. ImageIO.read
     * returns null (rather than throwing) when the file is not a readable
     * image, and throws IOException when the file cannot be read at all, so
     * both cases are handled and both allow a retry.
     *
     * @return true when an image is in memory
     */
    private static boolean loadImage(String[] args) {
        String path = args.length > 0 ? stripQuotes(args[0].trim()) : null;
        boolean fromCommandLine = path != null;

        while (true) {
            if (path == null) {
                System.out.print("Enter the path of the image to edit (or \"exit\"): ");
                if (!INPUT.hasNextLine()) {
                    System.out.println();
                    return false;
                }
                String typed = stripQuotes(INPUT.nextLine().trim());
                if (typed.isEmpty()) {
                    continue;
                }
                if (typed.equalsIgnoreCase("exit") || typed.equalsIgnoreCase("quit")) {
                    return false;
                }
                path = typed;
            }

            File file = new File(path);
            if (!file.exists()) {
                System.out.println("Error: there is no file at \"" + path + "\". Try another path.");
            } else if (file.isDirectory()) {
                System.out.println("Error: \"" + path + "\" is a folder, not an image file. Try another path.");
            } else {
                try {
                    BufferedImage loaded = ImageIO.read(file);
                    if (loaded == null) {
                        System.out.println("Error: \"" + file.getName()
                                + "\" is not an image this program can read (unsupported format)."
                                + " Supported formats: " + String.join(", ", SUPPORTED_EXTENSIONS) + ".");
                    } else {
                        image = loaded;
                        imageName = baseName(file.getName());
                        saveCount = 0;
                        unsavedChanges = false;
                        System.out.println("Loaded \"" + file.getName() + "\".");
                        System.out.println("Width: " + image.getWidth());
                        System.out.println("Height: " + image.getHeight());
                        return true;
                    }
                } catch (IOException e) {
                    // A wrong path, a missing file or a permission problem lands here.
                    System.out.println("Error: could not read \"" + file.getName() + "\": " + e.getMessage());
                }
            }

            if (fromCommandLine) {
                return false;
            }
            path = null;   // ask again
        }
    }

    // ==================== MENU ====================

    /**
     * Shows the menu, reads a choice, calls the matching function and comes
     * back to the menu. The current image is updated in place, so the output of
     * one edit is the input of the next.
     */
    private static void menuLoop() {
        while (true) {
            printMenu();
            int choice = readChoice();
            switch (choice) {
                case 1:
                    image = grayscale(image);
                    announce("Converted to grayscale");
                    break;
                case 2:
                    image = rotateClockwise(image);
                    announce("Rotated 90 degrees clockwise");
                    break;
                case 3:
                    image = rotateAntiClockwise(image);
                    announce("Rotated 90 degrees anti-clockwise");
                    break;
                case 4:
                    applyBrightness();
                    break;
                case 5:
                    applyFlip();
                    break;
                case 6:
                    image = blur(image);
                    announce("Blurred");
                    break;
                case 7:
                    applyCrop();
                    break;
                case 8:
                    applyBoundaryDetection();
                    break;
                case 9:
                    image = invertColors(image);
                    announce("Colours inverted");
                    break;
                case 10:
                    applyCustomFilter();
                    break;
                case 11:
                    saveImage();
                    break;
                default:
                    if (confirmExit()) {
                        return;
                    }
                    break;
            }
        }
    }

    /** Prints the menu from the class slide, in its own order. */
    private static void printMenu() {
        System.out.println();
        System.out.println("Main menu");
        System.out.println("  1. Grayscale");
        System.out.println("  2. Rotate Clockwise");
        System.out.println("  3. Rotate Anti-clockwise");
        System.out.println("  4. Brightness");
        System.out.println("  5. Flip Image");
        System.out.println("  6. Blur");
        System.out.println("  7. Crop");
        System.out.println("  8. Boundary Detection");
        System.out.println("  9. Invert Colors");
        System.out.println(" 10. Custom Filter");
        System.out.println(" 11. Save Image");
        System.out.println(" 12. Exit");
    }

    /**
     * Reads the menu choice. Anything that is not a number on the menu is
     * rejected and asked for again (invalid choice, non-numeric input).
     */
    private static int readChoice() {
        while (true) {
            System.out.print("Choose an option (1-12): ");
            if (!INPUT.hasNextLine()) {
                System.out.println();
                System.out.println("Input closed. Bye.");
                System.exit(0);
            }
            String line = INPUT.nextLine().trim();
            if (line.isEmpty()) {
                continue;
            }
            try {
                int choice = Integer.parseInt(line);
                if (choice >= 1 && choice <= 12) {
                    return choice;
                }
                System.out.println("Error: " + choice + " is not on the menu. Enter a number from 1 to 12.");
            } catch (NumberFormatException e) {
                System.out.println("Error: \"" + line + "\" is not a number. Enter a number from 1 to 12.");
            }
        }
    }

    // ==================== FEATURES ====================

    /**
     * Grayscale. An image is a 2D array of pixels and each pixel is RGB, so the
     * gray value is the average of the three channels written back into all
     * three: R = G = B = (r + g + b) / 3. The work happens in place, so the
     * original colours are gone afterwards (that is why the class calls it
     * lossy). Time O(H x W), extra space O(1).
     */
    static BufferedImage grayscale(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(source.getRGB(x, y));
                int gray = (c.getRed() + c.getGreen() + c.getBlue()) / 3;
                source.setRGB(x, y, new Color(gray, gray, gray).getRGB());
            }
        }
        return source;
    }

    /**
     * Brightness. Adds the same value to every channel of every pixel, so a
     * positive value brightens and a negative value darkens. A channel that
     * leaves 0..255 is clamped back into range instead of wrapping.
     * Time O(H x W), extra space O(1).
     */
    static BufferedImage brightness(BufferedImage source, int value) {
        int width = source.getWidth();
        int height = source.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(source.getRGB(x, y));
                int r = clamp(c.getRed() + value);
                int g = clamp(c.getGreen() + value);
                int b = clamp(c.getBlue() + value);
                source.setRGB(x, y, new Color(r, g, b).getRGB());
            }
        }
        return source;
    }

    /** Keeps a channel inside 0..255: below 0 becomes 0, above 255 becomes 255. */
    static int clamp(int value) {
        if (value < MIN_CHANNEL) {
            return MIN_CHANNEL;
        }
        if (value > MAX_CHANNEL) {
            return MAX_CHANNEL;
        }
        return value;
    }

    /**
     * Invert colors. Every channel becomes 255 - channel, so black turns white
     * and red turns cyan. Applying it twice restores the original values.
     * Time O(H x W), extra space O(1).
     */
    static BufferedImage invertColors(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(source.getRGB(x, y));
                int r = MAX_CHANNEL - c.getRed();
                int g = MAX_CHANNEL - c.getGreen();
                int b = MAX_CHANNEL - c.getBlue();
                source.setRGB(x, y, new Color(r, g, b).getRGB());
            }
        }
        return source;
    }

    /**
     * Rotate 90 degrees clockwise. Rotation is the same coordinate change as
     * rotating a matrix: the top-left pixel ends up top-right, and width and
     * height swap. A new image is needed because the dimensions change and
     * writing into the source would overwrite pixels not read yet.
     * newX = height - 1 - y, newY = x. Time O(H x W), extra space O(H x W).
     */
    static BufferedImage rotateClockwise(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage result = new BufferedImage(height, width, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int newX = height - 1 - y;
                int newY = x;
                result.setRGB(newX, newY, source.getRGB(x, y));
            }
        }
        return result;
    }

    /**
     * Rotate 90 degrees anti-clockwise, the mirror of the clockwise case.
     * newX = y, newY = width - 1 - x. Clockwise then anti-clockwise gives back
     * the original image. Time O(H x W), extra space O(H x W).
     */
    static BufferedImage rotateAntiClockwise(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage result = new BufferedImage(height, width, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int newX = y;
                int newY = width - 1 - x;
                result.setRGB(newX, newY, source.getRGB(x, y));
            }
        }
        return result;
    }

    /**
     * Horizontal flip (left to right): every row is reversed, so the colours
     * stay where they are and only the positions change. newX = width - 1 - x,
     * newY = y. Time O(H x W), extra space O(H x W).
     */
    static BufferedImage horizontalFlip(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int newX = width - 1 - x;
                result.setRGB(newX, y, source.getRGB(x, y));
            }
        }
        return result;
    }

    /**
     * Vertical flip (top to bottom): the order of the rows is reversed.
     * newX = x, newY = height - 1 - y. Time O(H x W), extra space O(H x W).
     */
    static BufferedImage verticalFlip(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int newY = height - 1 - y;
                result.setRGB(x, newY, source.getRGB(x, y));
            }
        }
        return result;
    }

    /**
     * Blur, the box blur (mean filter). Each pixel becomes the average of its
     * 3x3 neighbourhood, counting only the pixels that exist: 9 inside, 6 on an
     * edge, 4 in a corner. The window is read from the source image and written
     * into a separate result image, because updating the source in place would
     * feed already blurred pixels into the next average.
     * Time O(H x W), extra space O(H x W).
     */
    static BufferedImage blur(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int sumR = 0;
                int sumG = 0;
                int sumB = 0;
                int count = 0;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx;
                        int ny = y + dy;
                        if (nx < 0 || ny < 0 || nx >= width || ny >= height) {
                            continue;   // outside the image: not a valid neighbour
                        }
                        Color c = new Color(source.getRGB(nx, ny));
                        sumR += c.getRed();
                        sumG += c.getGreen();
                        sumB += c.getBlue();
                        count++;
                    }
                }
                int r = sumR / count;
                int g = sumG / count;
                int b = sumB / count;
                result.setRGB(x, y, new Color(r, g, b).getRGB());
            }
        }
        return result;
    }

    /**
     * Boundary detection. Boundaries are where the intensity changes sharply,
     * so the image is first reduced to grayscale intensity, then each pixel is
     * compared with its right neighbour and its bottom neighbour. If either
     * difference is greater than the threshold the pixel becomes white (255),
     * otherwise black (0). A missing neighbour (last row, last column) counts
     * as a difference of 0. Time O(H x W), extra space O(H x W).
     */
    static BufferedImage boundaryDetection(BufferedImage source, int threshold) {
        int width = source.getWidth();
        int height = source.getHeight();
        int[][] intensity = new int[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(source.getRGB(x, y));
                intensity[y][x] = (c.getRed() + c.getGreen() + c.getBlue()) / 3;
            }
        }

        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int current = intensity[y][x];
                int rightDifference = (x + 1 < width) ? Math.abs(current - intensity[y][x + 1]) : 0;
                int bottomDifference = (y + 1 < height) ? Math.abs(current - intensity[y + 1][x]) : 0;
                boolean edge = rightDifference > threshold || bottomDifference > threshold;
                int shade = edge ? 255 : 0;
                result.setRGB(x, y, new Color(shade, shade, shade).getRGB());
            }
        }
        return result;
    }

    /**
     * Crop. Extracts a rectangular region, like a submatrix. The coordinates are
     * validated first: x and y at least 0, width and height at least 1, and the
     * rectangle has to fit inside the image. Returns null when the rectangle is
     * invalid, and the caller rejects the operation.
     * Time O(w x h), extra space O(w x h).
     */
    static BufferedImage crop(BufferedImage source, int x, int y, int width, int height) {
        if (!isValidCrop(source, x, y, width, height)) {
            return null;
        }
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                result.setRGB(column, row, source.getRGB(x + column, y + row));
            }
        }
        return result;
    }

    /** True when the crop rectangle fits inside the image. */
    static boolean isValidCrop(BufferedImage source, int x, int y, int width, int height) {
        return x >= 0
                && y >= 0
                && width > 0
                && height > 0
                && x + width <= source.getWidth()
                && y + height <= source.getHeight();
    }

    // ==================== CUSTOM FILTERS ====================

    /**
     * Red filter: keeps the red light and removes green and blue, which leaves a
     * red and black image. Channels are clamped, so no value can wrap.
     */
    static BufferedImage redFilter(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(source.getRGB(x, y));
                source.setRGB(x, y, new Color(c.getRed(), 0, 0).getRGB());
            }
        }
        return source;
    }

    /**
     * Warm filter: boosts red by 40 and green by 10 and reduces blue by 20, which
     * shifts the image towards red, orange and yellow. Every result is clamped.
     */
    static BufferedImage warmFilter(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(source.getRGB(x, y));
                int r = clamp(c.getRed() + 40);
                int g = clamp(c.getGreen() + 10);
                int b = clamp(c.getBlue() - 20);
                source.setRGB(x, y, new Color(r, g, b).getRGB());
            }
        }
        return source;
    }

    /**
     * Cool filter: reduces red by 20 and boosts blue by 40, which shifts the
     * image towards blue and cyan. Every result is clamped.
     */
    static BufferedImage coolFilter(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(source.getRGB(x, y));
                int r = clamp(c.getRed() - 20);
                int g = clamp(c.getGreen());
                int b = clamp(c.getBlue() + 40);
                source.setRGB(x, y, new Color(r, g, b).getRGB());
            }
        }
        return source;
    }

    /**
     * Black and white threshold: measures the brightness of each pixel as the
     * average of its three channels and keeps only black or white, white when
     * the average is 128 or more. Unlike grayscale this keeps two shades, not
     * 256.
     */
    static BufferedImage blackAndWhiteThreshold(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = new Color(source.getRGB(x, y));
                int average = (c.getRed() + c.getGreen() + c.getBlue()) / 3;
                int shade = average >= 128 ? 255 : 0;
                source.setRGB(x, y, new Color(shade, shade, shade).getRGB());
            }
        }
        return source;
    }

    // ==================== INTERACTION ====================

    /**
     * Brightness asks for the value first. A value outside -255..255 is
     * rejected, and the operation is cancelled rather than applied with a
     * wrong amount.
     */
    private static void applyBrightness() {
        int value = readInt("Brightness value (-255 to 255, positive is brighter): ", -255, 255);
        if (value == CANCELLED) {
            System.out.println("Brightness cancelled.");
            return;
        }
        image = brightness(image, value);
        announce("Brightness " + (value >= 0 ? "+" : "") + value + " applied");
    }

    /**
     * Flip asks for the direction, because the class lists one "Flip Image"
     * entry and the deck defines both a horizontal (left to right) and a
     * vertical (top to bottom) flip.
     */
    private static void applyFlip() {
        System.out.println("Flip direction:");
        System.out.println("  1. Horizontal (left to right)");
        System.out.println("  2. Vertical (top to bottom)");
        int direction = readInt("Direction: ", 1, 2);
        if (direction == CANCELLED) {
            System.out.println("Flip cancelled.");
            return;
        }
        if (direction == 1) {
            image = horizontalFlip(image);
            announce("Flipped horizontally");
        } else {
            image = verticalFlip(image);
            announce("Flipped vertically");
        }
    }

    /**
     * Crop asks for the rectangle, then validates it. An invalid rectangle is
     * rejected and the image is left untouched.
     */
    private static void applyCrop() {
        System.out.println("Current image is " + image.getWidth() + " x " + image.getHeight()
                + " pixels. The crop is measured from the top-left corner (0, 0).");
        int x = readInt("Start x (0 to " + (image.getWidth() - 1) + "): ", 0, image.getWidth() - 1);
        if (x == CANCELLED) {
            System.out.println("Crop cancelled.");
            return;
        }
        int y = readInt("Start y (0 to " + (image.getHeight() - 1) + "): ", 0, image.getHeight() - 1);
        if (y == CANCELLED) {
            System.out.println("Crop cancelled.");
            return;
        }
        int width = readInt("Crop width (1 to " + (image.getWidth() - x) + "): ", 1, image.getWidth() - x);
        if (width == CANCELLED) {
            System.out.println("Crop cancelled.");
            return;
        }
        int height = readInt("Crop height (1 to " + (image.getHeight() - y) + "): ", 1, image.getHeight() - y);
        if (height == CANCELLED) {
            System.out.println("Crop cancelled.");
            return;
        }

        BufferedImage cropped = crop(image, x, y, width, height);
        if (cropped == null) {
            System.out.println("Error: the crop rectangle does not fit inside the image. Operation rejected.");
            return;
        }
        image = cropped;
        announce("Cropped to " + width + " x " + height + " at (" + x + ", " + y + ")");
    }

    /** Boundary detection asks for the threshold, then marks the edges. */
    private static void applyBoundaryDetection() {
        int threshold = readInt("Edge threshold (0 to 255, lower finds more edges): ", 0, 255);
        if (threshold == CANCELLED) {
            System.out.println("Boundary detection cancelled.");
            return;
        }
        image = boundaryDetection(image, threshold);
        announce("Boundary detection applied with threshold " + threshold);
    }

    /** Custom filter offers the four filters from the class slides. */
    private static void applyCustomFilter() {
        System.out.println("Choose a custom filter:");
        System.out.println("  1. Red filter              (keep red, remove green and blue)");
        System.out.println("  2. Warm filter             (red +40, green +10, blue -20)");
        System.out.println("  3. Cool filter             (red -20, blue +40)");
        System.out.println("  4. Black and white threshold (white when brightness is 128 or more)");
        int choice = readInt("Filter: ", 1, 4);
        if (choice == CANCELLED) {
            System.out.println("Custom filter cancelled.");
            return;
        }
        switch (choice) {
            case 1:
                image = redFilter(image);
                announce("Red filter applied");
                break;
            case 2:
                image = warmFilter(image);
                announce("Warm filter applied");
                break;
            case 3:
                image = coolFilter(image);
                announce("Cool filter applied");
                break;
            default:
                image = blackAndWhiteThreshold(image);
                announce("Black and white threshold applied");
                break;
        }
    }

    /** Prints what the edit did, and the size the image has now. */
    private static void announce(String what) {
        unsavedChanges = true;
        System.out.println(what + ". Image is now " + image.getWidth() + " x "
                + image.getHeight() + " pixels.");
    }

    // ==================== SAVING ====================

    /**
     * Writes the current image to a path the user types. The format follows the
     * extension; when no known extension is given the file is saved as PNG. A
     * folder that does not exist yet is created. A failed write is reported and
     * the menu comes back, so nothing is lost from memory.
     */
    private static void saveImage() {
        String suggested = imageName + (saveCount == 0 ? "" : "_" + (saveCount + 1)) + ".png";
        System.out.print("Save as (press Enter for " + suggested + "): ");
        String typed = INPUT.hasNextLine() ? stripQuotes(INPUT.nextLine().trim()) : "";
        String path = typed.isEmpty() ? suggested : typed;

        String lower = path.toLowerCase(Locale.ROOT);
        String format;
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            format = "jpg";
        } else if (lower.endsWith(".png")) {
            format = "png";
        } else if (lower.endsWith(".bmp")) {
            format = "bmp";
        } else if (lower.endsWith(".gif")) {
            format = "gif";
        } else {
            path = path + ".png";
            format = "png";
        }

        try {
            File outputFile = new File(path);
            File folder = outputFile.getParentFile();
            if (folder != null && !folder.exists() && !folder.mkdirs()) {
                System.out.println("Error: could not create the folder \"" + folder.getPath() + "\".");
                return;
            }
            boolean written = ImageIO.write(image, format, outputFile);
            if (!written) {
                System.out.println("Error: this Java runtime has no writer for "
                        + format.toUpperCase(Locale.ROOT) + " files.");
                return;
            }
            saveCount++;
            unsavedChanges = false;
            long kilobytes = Math.max(1, outputFile.length() / 1024);
            System.out.println("Saved to \"" + outputFile.getPath() + "\" (" + kilobytes + " KB).");
        } catch (IOException e) {
            System.out.println("Error: the image could not be saved: " + e.getMessage());
        }
    }

    /** Asks before throwing away unsaved edits. */
    private static boolean confirmExit() {
        if (!unsavedChanges) {
            System.out.println("Bye.");
            return true;
        }
        System.out.print("You have unsaved edits. Save before exiting? (y/n): ");
        if (!INPUT.hasNextLine()) {
            return true;
        }
        String answer = INPUT.nextLine().trim();
        if (answer.equalsIgnoreCase("y") || answer.equalsIgnoreCase("yes")) {
            saveImage();
        }
        System.out.println("Bye.");
        return true;
    }

    // ==================== INPUT HELPERS ====================

    /** Returned by readInt when the user types "cancel" or the input ends. */
    private static final int CANCELLED = Integer.MIN_VALUE;

    /**
     * Reads a whole number inside a range. Empty input, non-numeric input and
     * values outside the range are rejected and asked for again, so a wrong
     * value never reaches a feature.
     */
    private static int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            if (!INPUT.hasNextLine()) {
                return CANCELLED;
            }
            String line = INPUT.nextLine().trim();
            if (line.equalsIgnoreCase("cancel")) {
                return CANCELLED;
            }
            if (line.isEmpty()) {
                System.out.println("Nothing entered. A number from " + min + " to " + max + " is needed.");
                continue;
            }
            try {
                int value = Integer.parseInt(line);
                if (value < min || value > max) {
                    System.out.println("Error: " + value + " is outside " + min + " to " + max + ". Try again.");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("Error: \"" + line + "\" is not a whole number. Try again.");
            }
        }
    }

    /** Removes the quotes a terminal adds when a path is dropped in. */
    private static String stripQuotes(String text) {
        if (text.length() >= 2
                && ((text.startsWith("\"") && text.endsWith("\""))
                    || (text.startsWith("'") && text.endsWith("'")))) {
            return text.substring(1, text.length() - 1);
        }
        return text;
    }

    /** The file name without its folder and extension. */
    private static String baseName(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }
}
