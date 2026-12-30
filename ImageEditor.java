import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Locale;
import java.util.Scanner;
import javax.imageio.ImageIO;

/*
 * Command Line Image Editor - IPS Session 16, Q1.
 * Loads one image, edits it through the menu, and saves it when asked.
 *
 *   javac ImageEditor.java
 *   java ImageEditor              (asks for the path)
 *   java ImageEditor photo.jpg    (loads that path)
 */
public class ImageEditor {

    static Scanner sc = new Scanner(System.in);
    static BufferedImage image;
    static String imageName = "image";
    static boolean unsaved = false;

    public static void main(String[] args) {
        boolean loaded;
        if (args.length > 0) {
            loaded = load(args[0].trim());
        } else {
            loaded = askPath();
        }
        if (!loaded) {
            System.out.println("No image loaded. Bye.");
            return;
        }
        menu();
    }

    // keeps asking until a path works or the user types exit
    static boolean askPath() {
        while (true) {
            System.out.print("Enter the path of the image to edit (or exit): ");
            if (!sc.hasNextLine()) {
                return false;
            }
            String path = sc.nextLine().trim();
            if (path.equalsIgnoreCase("exit") || path.equalsIgnoreCase("quit")) {
                return false;
            }
            if (path.isEmpty()) {
                continue;
            }
            if (load(path)) {
                return true;
            }
        }
    }

    static boolean load(String path) {
        File file = new File(path);
        if (!file.exists()) {
            System.out.println("No file at \"" + path + "\". Try another path.");
            return false;
        }
        try {
            image = ImageIO.read(file);
        } catch (Exception e) {
            System.out.println("Could not read \"" + path + "\".");
            return false;
        }
        if (image == null) {
            System.out.println("\"" + file.getName() + "\" is not an image this program can read.");
            return false;
        }
        imageName = baseName(file.getName());
        System.out.println("Loaded \"" + file.getName() + "\" ("
                + image.getWidth() + " x " + image.getHeight() + ").");
        return true;
    }

    static void menu() {
        while (true) {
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

            int choice = readInt("Choose an option (1-12): ", 1, 12);

            switch (choice) {
                case 1:
                    image = grayscale(image);
                    changed("Converted to grayscale");
                    break;
                case 2:
                    image = rotateClockwise(image);
                    changed("Rotated 90 degrees clockwise");
                    break;
                case 3:
                    image = rotateAntiClockwise(image);
                    changed("Rotated 90 degrees anti-clockwise");
                    break;
                case 4: {
                    int value = readInt("Brightness value (-255 to 255): ", -255, 255);
                    image = brightness(image, value);
                    changed("Brightness " + value + " applied");
                    break;
                }
                case 5: {
                    System.out.println("Flip direction: 1 horizontal, 2 vertical");
                    if (readInt("Direction: ", 1, 2) == 1) {
                        image = horizontalFlip(image);
                        changed("Flipped horizontally");
                    } else {
                        image = verticalFlip(image);
                        changed("Flipped vertically");
                    }
                    break;
                }
                case 6:
                    image = blur(image);
                    changed("Blurred");
                    break;
                case 7: {
                    System.out.println("Image is " + image.getWidth() + " x " + image.getHeight() + ".");
                    int x = readInt("Start x: ", 0, image.getWidth() - 1);
                    int y = readInt("Start y: ", 0, image.getHeight() - 1);
                    int w = readInt("Width: ", 1, image.getWidth() - x);
                    int h = readInt("Height: ", 1, image.getHeight() - y);
                    image = crop(image, x, y, w, h);
                    changed("Cropped to " + w + " x " + h);
                    break;
                }
                case 8: {
                    int threshold = readInt("Edge threshold (0 to 255): ", 0, 255);
                    image = boundaryDetection(image, threshold);
                    changed("Boundary detection applied");
                    break;
                }
                case 9:
                    image = invertColors(image);
                    changed("Colours inverted");
                    break;
                case 10: {
                    System.out.println("Choose a custom filter:");
                    System.out.println("  1. Red filter");
                    System.out.println("  2. Warm filter (red +40, green +10, blue -20)");
                    System.out.println("  3. Cool filter (red -20, blue +40)");
                    System.out.println("  4. Black and white threshold (128)");
                    int filter = readInt("Filter: ", 1, 4);
                    if (filter == 1) {
                        image = redFilter(image);
                        changed("Red filter applied");
                    } else if (filter == 2) {
                        image = warmFilter(image);
                        changed("Warm filter applied");
                    } else if (filter == 3) {
                        image = coolFilter(image);
                        changed("Cool filter applied");
                    } else {
                        image = blackAndWhiteThreshold(image);
                        changed("Black and white threshold applied");
                    }
                    break;
                }
                case 11:
                    save();
                    break;
                default:
                    if (unsaved) {
                        System.out.print("You have unsaved changes. Save before exiting? (y/n): ");
                        String answer = sc.hasNextLine() ? sc.nextLine().trim() : "n";
                        if (answer.equalsIgnoreCase("y")) {
                            save();
                        }
                    }
                    System.out.println("Bye.");
                    return;
            }
        }
    }

    static void changed(String what) {
        unsaved = true;
        System.out.println(what + ". Image is now "
                + image.getWidth() + " x " + image.getHeight() + ".");
    }

    // grayscale: all three channels become their average
    static BufferedImage grayscale(BufferedImage img) {
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                Color c = new Color(img.getRGB(x, y));
                int gray = (c.getRed() + c.getGreen() + c.getBlue()) / 3;
                img.setRGB(x, y, new Color(gray, gray, gray).getRGB());
            }
        }
        return img;
    }

    // brightness: add the same value to every channel, keep it inside 0..255
    static BufferedImage brightness(BufferedImage img, int value) {
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                Color c = new Color(img.getRGB(x, y));
                int r = clamp(c.getRed() + value);
                int g = clamp(c.getGreen() + value);
                int b = clamp(c.getBlue() + value);
                img.setRGB(x, y, new Color(r, g, b).getRGB());
            }
        }
        return img;
    }

    static int clamp(int value) {
        if (value < 0) {
            return 0;
        }
        if (value > 255) {
            return 255;
        }
        return value;
    }

    // invert colors: 255 - channel
    static BufferedImage invertColors(BufferedImage img) {
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                Color c = new Color(img.getRGB(x, y));
                img.setRGB(x, y, new Color(255 - c.getRed(), 255 - c.getGreen(), 255 - c.getBlue()).getRGB());
            }
        }
        return img;
    }

    // rotate clockwise: newX = height - 1 - y, newY = x
    static BufferedImage rotateClockwise(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        BufferedImage out = new BufferedImage(h, w, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                out.setRGB(h - 1 - y, x, img.getRGB(x, y));
            }
        }
        return out;
    }

    // rotate anti-clockwise: newX = y, newY = width - 1 - x
    static BufferedImage rotateAntiClockwise(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        BufferedImage out = new BufferedImage(h, w, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                out.setRGB(y, w - 1 - x, img.getRGB(x, y));
            }
        }
        return out;
    }

    // horizontal flip: newX = width - 1 - x
    static BufferedImage horizontalFlip(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                out.setRGB(w - 1 - x, y, img.getRGB(x, y));
            }
        }
        return out;
    }

    // vertical flip: newY = height - 1 - y
    static BufferedImage verticalFlip(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                out.setRGB(x, h - 1 - y, img.getRGB(x, y));
            }
        }
        return out;
    }

    // blur: average of the 3x3 neighbours that actually exist (9, 6 or 4)
    static BufferedImage blur(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int sumR = 0, sumG = 0, sumB = 0, count = 0;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx;
                        int ny = y + dy;
                        if (nx < 0 || ny < 0 || nx >= w || ny >= h) {
                            continue;
                        }
                        Color c = new Color(img.getRGB(nx, ny));
                        sumR += c.getRed();
                        sumG += c.getGreen();
                        sumB += c.getBlue();
                        count++;
                    }
                }
                out.setRGB(x, y, new Color(sumR / count, sumG / count, sumB / count).getRGB());
            }
        }
        return out;
    }

    // boundary detection: white where the neighbour's intensity differs by more than the threshold
    static BufferedImage boundaryDetection(BufferedImage img, int threshold) {
        int w = img.getWidth();
        int h = img.getHeight();
        int[][] gray = new int[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                Color c = new Color(img.getRGB(x, y));
                gray[y][x] = (c.getRed() + c.getGreen() + c.getBlue()) / 3;
            }
        }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int diffRight = 0;
                int diffDown = 0;
                if (x + 1 < w) {
                    diffRight = Math.abs(gray[y][x] - gray[y][x + 1]);
                }
                if (y + 1 < h) {
                    diffDown = Math.abs(gray[y][x] - gray[y + 1][x]);
                }
                int shade = (diffRight > threshold || diffDown > threshold) ? 255 : 0;
                out.setRGB(x, y, new Color(shade, shade, shade).getRGB());
            }
        }
        return out;
    }

    // crop: copy the rectangle out of the image
    static BufferedImage crop(BufferedImage img, int x, int y, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int row = 0; row < h; row++) {
            for (int col = 0; col < w; col++) {
                out.setRGB(col, row, img.getRGB(x + col, y + row));
            }
        }
        return out;
    }

    static BufferedImage redFilter(BufferedImage img) {
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                Color c = new Color(img.getRGB(x, y));
                img.setRGB(x, y, new Color(c.getRed(), 0, 0).getRGB());
            }
        }
        return img;
    }

    static BufferedImage warmFilter(BufferedImage img) {
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                Color c = new Color(img.getRGB(x, y));
                img.setRGB(x, y, new Color(clamp(c.getRed() + 40), clamp(c.getGreen() + 10), clamp(c.getBlue() - 20)).getRGB());
            }
        }
        return img;
    }

    static BufferedImage coolFilter(BufferedImage img) {
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                Color c = new Color(img.getRGB(x, y));
                img.setRGB(x, y, new Color(clamp(c.getRed() - 20), c.getGreen(), clamp(c.getBlue() + 40)).getRGB());
            }
        }
        return img;
    }

    // black and white: white when the average of the three channels is 128 or more
    static BufferedImage blackAndWhiteThreshold(BufferedImage img) {
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                Color c = new Color(img.getRGB(x, y));
                int average = (c.getRed() + c.getGreen() + c.getBlue()) / 3;
                int shade = average >= 128 ? 255 : 0;
                img.setRGB(x, y, new Color(shade, shade, shade).getRGB());
            }
        }
        return img;
    }

    static void save() {
        String suggested = imageName + "_out.png";
        System.out.print("Save as (Enter for " + suggested + "): ");
        String path = sc.hasNextLine() ? sc.nextLine().trim() : suggested;
        if (path.isEmpty()) {
            path = suggested;
        }
        String lower = path.toLowerCase(Locale.ROOT);
        String format = "png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            format = "jpg";
        } else if (lower.endsWith(".bmp")) {
            format = "bmp";
        } else if (lower.endsWith(".gif")) {
            format = "gif";
        } else if (!lower.endsWith(".png")) {
            path = path + ".png";
        }
        try {
            ImageIO.write(image, format, new File(path));
            unsaved = false;
            System.out.println("Saved to \"" + path + "\".");
        } catch (Exception e) {
            System.out.println("Could not save: " + e.getMessage());
        }
    }

    // reads a number inside min..max, and asks again for anything else
    static int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            if (!sc.hasNextLine()) {
                System.exit(0);
            }
            String line = sc.nextLine().trim();
            if (line.isEmpty()) {
                System.out.println("Enter a number between " + min + " and " + max + ".");
                continue;
            }
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("Value must be between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("\"" + line + "\" is not a number.");
            }
        }
    }

    static String baseName(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }
}
