import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Scanner;
import javax.imageio.ImageIO;

/**
 * Q1. Command Line Image Editor
 *
 * Loads an image from a path typed at the prompt, then offers the numbered menu
 * from the assignment. One image is held in memory at a time: the result of each
 * edit becomes the input of the next one, and nothing is written to disk until
 * the user chooses Save.
 *
 * The menu is the assignment's own list, in its order, with three extra entries
 * after it (Save, Flip horizontally, Flip vertically) taken from the class's
 * slide deck.
 *
 * Run it with:
 *     javac ImageEditor.java ImageFilters.java
 *     java ImageEditor                 (asks for the path)
 *     java ImageEditor photo.jpg       (loads that image straight away)
 */
public class ImageEditor {

    private static final Scanner INPUT = new Scanner(System.in);

    /** The one image being edited. Every feature replaces it. */
    private static BufferedImage image;

    /** Used to build the default file name when saving. */
    private static String imageName = "image";

    /** True when the image in memory has changes that are not on disk yet. */
    private static boolean unsavedChanges = false;

    /** How many times this image has been saved, for the default file name. */
    private static int saveCount = 0;

    /** Start time of the operation being applied, so the feedback can report it. */
    private static long operationStarted = 0;

    private static final String[] SUPPORTED_EXTENSIONS = {"jpg", "jpeg", "png", "bmp", "gif", "tif", "tiff"};

    public static void main(String[] args) throws IOException {
        printBanner();
        if (!loadImage(args)) {
            if (args.length > 0) {
                System.exit(1); // a path given on the command line that cannot be loaded
            }
            return;
        }
        menuLoop();
    }

    // ------------------------------------------------------------------
    // Loading
    // ------------------------------------------------------------------

    /**
     * Loads the image. A path given on the command line is tried once; a typed
     * path is retried until it works, the user types exit, or input ends.
     */
    private static boolean loadImage(String[] args) throws IOException {
        boolean fromCommandLine = args.length > 0;
        String path = fromCommandLine ? args[0] : null;

        while (true) {
            if (path == null) {
                System.out.print("Enter the path of the image to edit (or \"exit\"): ");
                if (!INPUT.hasNextLine()) {
                    System.out.println();
                    System.out.println("No input received. Bye.");
                    return false;
                }
                String typed = stripQuotes(INPUT.nextLine().trim());
                if (typed.isEmpty()) {
                    continue;
                }
                if (typed.equalsIgnoreCase("exit") || typed.equalsIgnoreCase("quit")) {
                    System.out.println("Nothing loaded. Bye.");
                    return false;
                }
                path = typed;
            }

            File file = new File(path);
            if (!file.exists()) {
                System.out.println("Error: there is no file at \"" + path + "\". Check the path and try again.");
            } else if (file.isDirectory()) {
                System.out.println("Error: \"" + path + "\" is a folder, not an image file.");
            } else if (!hasSupportedExtension(file.getName())) {
                System.out.println("Error: unsupported image format for \"" + file.getName()
                        + "\". Supported formats: " + String.join(", ", SUPPORTED_EXTENSIONS) + ".");
            } else {
                BufferedImage loaded = null;
                try {
                    loaded = ImageIO.read(file);
                } catch (IOException e) {
                    System.out.println("Error: could not read \"" + file.getName() + "\": " + e.getMessage());
                }
                if (loaded == null) {
                    System.out.println("Invalid image: \"" + file.getName()
                            + "\" could not be decoded. It may be corrupt or not really a "
                            + extensionOf(file.getName()) + " file.");
                } else {
                    image = loaded;
                    imageName = baseName(file.getName());
                    unsavedChanges = false;
                    saveCount = 0;
                    System.out.println("Loaded \"" + file.getName() + "\" (" + image.getWidth()
                            + " x " + image.getHeight() + " pixels).");
                    return true;
                }
            }

            if (fromCommandLine) {
                return false; // a path passed on the command line is not re-prompted
            }
            path = null;
        }
    }

    // ------------------------------------------------------------------
    // Menu
    // ------------------------------------------------------------------

    private static void menuLoop() {
        printMenu();
        while (true) {
            int choice = readChoice();
            if (choice == 0) {
                if (confirmExit()) {
                    return;
                }
                printMenu();
                continue;
            }

            operationStarted = System.nanoTime();
            switch (choice) {
                case 1:
                    image = ImageFilters.grayscale(image);
                    report("Grayscale applied");
                    break;
                case 2:
                    image = ImageFilters.rotateClockwise(image);
                    report("Rotated 90 degrees clockwise");
                    break;
                case 3:
                    image = ImageFilters.rotateAnticlockwise(image);
                    report("Rotated 90 degrees anticlockwise");
                    break;
                case 4:
                    applyBrightness();
                    break;
                case 5:
                    image = ImageFilters.invert(image);
                    report("Image inverted");
                    break;
                case 6:
                    image = ImageFilters.blur(image);
                    report("Blur applied");
                    break;
                case 7:
                    applyCrop();
                    break;
                case 8:
                    applyBoundaryDetection();
                    break;
                case 9:
                    image = ImageFilters.invertColours(image);
                    report("Colours inverted");
                    break;
                case 10:
                    applyCustomFilter();
                    break;
                case 11:
                    if (confirmExit()) {
                        return;
                    }
                    break;
                case 12:
                    saveImage();
                    break;
                case 13:
                    image = ImageFilters.flipHorizontal(image);
                    report("Flipped horizontally");
                    break;
                case 14:
                    image = ImageFilters.flipVertical(image);
                    report("Flipped vertically");
                    break;
                default:
                    System.out.println("Error: " + choice + " is not on the menu.");
                    break;
            }
            printMenu();
        }
    }

    private static void applyBrightness() {
        int value = readInt("Brightness value (" + ImageFilters.MIN_BRIGHTNESS + " to "
                + ImageFilters.MAX_BRIGHTNESS + ", positive is brighter): ",
                ImageFilters.MIN_BRIGHTNESS, ImageFilters.MAX_BRIGHTNESS);
        if (value == Integer.MIN_VALUE) {
            System.out.println("Brightness cancelled.");
            return;
        }
        image = ImageFilters.adjustBrightness(image, value);
        report("Brightness " + (value >= 0 ? "+" : "") + value + " applied");
    }

    private static void applyCrop() {
        System.out.println("Current image is " + image.getWidth() + " x " + image.getHeight()
                + " pixels. The crop is measured from the top-left corner (0, 0).");

        int x = readInt("Left edge x: ", 0, image.getWidth() - 1);
        if (x == Integer.MIN_VALUE) {
            System.out.println("Crop cancelled.");
            return;
        }
        int y = readInt("Top edge y: ", 0, image.getHeight() - 1);
        if (y == Integer.MIN_VALUE) {
            System.out.println("Crop cancelled.");
            return;
        }
        int width = readInt("Crop width (1 to " + (image.getWidth() - x) + "): ", 1, image.getWidth() - x);
        if (width == Integer.MIN_VALUE) {
            System.out.println("Crop cancelled.");
            return;
        }
        int height = readInt("Crop height (1 to " + (image.getHeight() - y) + "): ", 1, image.getHeight() - y);
        if (height == Integer.MIN_VALUE) {
            System.out.println("Crop cancelled.");
            return;
        }

        image = ImageFilters.crop(image, x, y, width, height);
        report("Cropped to " + width + " x " + height + " at (" + x + ", " + y + ")");
    }

    private static void applyBoundaryDetection() {
        int threshold = readInt("Edge threshold (0 to 255, lower finds more edges): ", 0, 255);
        if (threshold == Integer.MIN_VALUE) {
            System.out.println("Boundary detection cancelled.");
            return;
        }
        image = ImageFilters.boundaryDetect(image, threshold);
        report("Boundary detection applied with threshold " + threshold);
    }

    private static void applyCustomFilter() {
        System.out.println("Choose a custom filter:");
        System.out.println("  1  Warm film      (red +40, green +10, blue -20)");
        System.out.println("  2  Sepia          (weighted colour matrix)");
        System.out.println("  3  Amber Nocturne (brightness-mapped two-colour grade with vignette)");
        int choice = readInt("Filter: ", 1, 3);
        if (choice == Integer.MIN_VALUE) {
            System.out.println("Custom filter cancelled.");
            return;
        }
        switch (choice) {
            case 1:
                image = ImageFilters.warmFilm(image);
                report("Warm film applied");
                break;
            case 2:
                image = ImageFilters.sepia(image);
                report("Sepia applied");
                break;
            default:
                image = ImageFilters.amberNocturne(image);
                report("Amber Nocturne applied");
                break;
        }
    }

    /** Prints what the edit did, in the form the assignment asks for. */
    private static void report(String what) {
        unsavedChanges = true;
        long milliseconds = Math.max(0, (System.nanoTime() - operationStarted) / 1_000_000);
        System.out.println(what + " in " + milliseconds + " ms. Image is now " + image.getWidth() + " x "
                + image.getHeight() + " pixels. Choose 12 to save it.");
    }

    // ------------------------------------------------------------------
    // Saving
    // ------------------------------------------------------------------

    private static void saveImage() {
        String defaultPath = "output" + File.separator + imageName + "_edit" + (saveCount + 1) + ".png";
        System.out.print("Save as (press Enter for " + defaultPath + "): ");
        String typed = INPUT.hasNextLine() ? stripQuotes(INPUT.nextLine().trim()) : "";
        String path = typed.isEmpty() ? defaultPath : typed;

        String lower = path.toLowerCase(Locale.ROOT);
        String format;
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            format = "jpg";
        } else if (lower.endsWith(".png")) {
            format = "png";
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
                System.out.println("Error: this Java runtime has no writer for " + format.toUpperCase(Locale.ROOT) + ".");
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

    // ------------------------------------------------------------------
    // Input helpers
    // ------------------------------------------------------------------

    /**
     * Reads a menu choice. Returns 0 when the user asks to exit, and keeps
     * asking until the answer is a number on the menu.
     */
    private static int readChoice() {
        while (true) {
            System.out.print("\nChoose an option (1-14): ");
            if (!INPUT.hasNextLine()) {
                System.out.println();
                System.out.println("Input closed. Bye.");
                System.exit(0);
            }
            String line = INPUT.nextLine().trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.equalsIgnoreCase("exit") || line.equalsIgnoreCase("quit")) {
                return 0;
            }
            try {
                int choice = Integer.parseInt(line);
                if (choice >= 1 && choice <= 14) {
                    return choice;
                }
                System.out.println("Error: " + choice + " is not on the menu. Enter a number from 1 to 14.");
            } catch (NumberFormatException e) {
                System.out.println("Error: \"" + line + "\" is not a number. Enter a number from 1 to 14.");
            }
        }
    }

    /**
     * Reads an integer inside a range, asking again until it gets one.
     * Returns Integer.MIN_VALUE if the user types cancel or input ends.
     */
    private static int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            if (!INPUT.hasNextLine()) {
                return Integer.MIN_VALUE;
            }
            String line = INPUT.nextLine().trim();
            if (line.equalsIgnoreCase("cancel")) {
                return Integer.MIN_VALUE;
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

    // ------------------------------------------------------------------
    // Small helpers
    // ------------------------------------------------------------------

    private static void printBanner() {
        System.out.println("=========================================");
        System.out.println("   Command Line Image Editor");
        System.out.println("   IPS Session 16 - Q1 (Java)");
        System.out.println("=========================================");
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("Main menu");
        System.out.println("   1  Convert to grayscale");
        System.out.println("   2  Rotate 90 degrees clockwise");
        System.out.println("   3  Rotate 90 degrees anticlockwise");
        System.out.println("   4  Adjust brightness");
        System.out.println("   5  Invert the image");
        System.out.println("   6  Blur");
        System.out.println("   7  Crop");
        System.out.println("   8  Boundary detection");
        System.out.println("   9  Invert colours");
        System.out.println("  10  Create your own filter");
        System.out.println("  11  Exit");
        System.out.println("  -- extra features, not in the assignment's list --");
        System.out.println("  12  Save the current image");
        System.out.println("  13  Flip horizontally");
        System.out.println("  14  Flip vertically");
    }

    /** Removes the quotes a terminal adds when a path is dropped in. */
    private static String stripQuotes(String text) {
        if (text.length() >= 2
                && ((text.startsWith("\"") && text.endsWith("\"")) || (text.startsWith("'") && text.endsWith("'")))) {
            return text.substring(1, text.length() - 1);
        }
        return text;
    }

    private static boolean hasSupportedExtension(String fileName) {
        String extension = extensionOf(fileName);
        for (String supported : SUPPORTED_EXTENSIONS) {
            if (supported.equals(extension)) {
                return true;
            }
        }
        return false;
    }

    private static String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String baseName(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }
}
