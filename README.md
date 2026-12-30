# Command Line Image Editor

IPS Q1 project (Image Processing, Session 16). A menu-driven image editor
written in Java with `BufferedImage`. No external libraries.

You type the path of an image, then pick a numbered operation. Each edit becomes
the input of the next one, and nothing is written to disk until you choose Save.

## Requirements

- A JDK, version 8 or newer. Built and tested with JDK 17 (`javac 17.0.21`).
- Nothing else. No external libraries, no build tool.

## Build and run

```
javac -d build ImageEditor.java
java -cp build ImageEditor
```

You can also pass the image path straight away:

```
java -cp build ImageEditor input.jpg
```

The program asks for a path, prints the image size, then shows the menu:

```
Main menu
  1. Grayscale
  2. Rotate Clockwise
  3. Rotate Anti-clockwise
  4. Brightness
  5. Flip Image
  6. Blur
  7. Crop
  8. Boundary Detection
  9. Invert Colors
 10. Custom Filter
 11. Save Image
 12. Exit
```

These are the twelve operations in the class's own order and wording. Flip
Image (5) asks for a direction, horizontal or vertical.

## What each operation does

| # | Feature | Rule |
| --- | --- | --- |
| 1 | Grayscale | `gray = (r + g + b) / 3`, written back into all three channels |
| 2 | Rotate Clockwise | new image `height x width`; `newX = height - 1 - y`, `newY = x` |
| 3 | Rotate Anti-clockwise | new image `height x width`; `newX = y`, `newY = width - 1 - x` |
| 4 | Brightness | `channel + value`, clamped to 0..255 |
| 5 | Flip Image | horizontal: `newX = width - 1 - x`; vertical: `newY = height - 1 - y` |
| 6 | Blur | average of the 3x3 neighbourhood, divided by the number of valid neighbours (9, 6 or 4) |
| 7 | Crop | copy the rectangle out; the rectangle is checked against the image before anything is copied |
| 8 | Boundary Detection | grayscale first, then white where the difference from the right or bottom neighbour is above the threshold, black elsewhere |
| 9 | Invert Colors | `channel = 255 - channel` |
| 10 | Custom Filter | four: red only, warm (red +40, green +10, blue -20), cool (red -20, blue +40), black and white threshold at 128 |
| 11 | Save Image | writes the current image; PNG by default, JPEG/BMP/GIF if the path says so |
| 12 | Exit | asks before dropping unsaved edits |

Every colour channel result goes through `clamp(value, 0, 255)`.

## Files

```
ImageEditor.java                 the whole editor: menu, validation, operations, saving
ImageEditorTest.java             62 checks over the operations
test-scenarios.sh                runs the class's test scenarios and the error cases
test-images/input/               the input images used by the tests
test-images/output/              results and console logs written by the scenarios
test-images/make_test_images.py  the script that generated the input images
input.jpg                        the sample input image
output.jpg                       grayscale, then rotate clockwise, then blur
Report.pdf                       the project report
```

## Tests

```
javac -d build ImageEditor.java ImageEditorTest.java
java -cp build ImageEditorTest
```

Each check prints PASS or FAIL and the program exits non-zero if anything fails.
The checks include the values worked out in class: grayscale of `(255,100,45)` is
133, `240 + 50` clamps to 255 and `20 - 50` clamps to 0, invert of `(100,150,200)`
is `(155,105,55)`, a crop of `(1,1)` size `2x2` gives 6 / 7 / 10 / 11, and a
single white pixel blurred over its nine neighbours is 28.

`./test-scenarios.sh` drives the real program through the scenarios the class
lists (square image, rectangular image, 1x1 image, all black, all white, large
image, invalid path, several edits in a row), one run per feature, and the error
cases. It writes each result and its console log into `test-images/output/` and
exits non-zero if any run fails. Set `JAVAC` and `JAVA` to use another JDK.

## Notes

- Images are loaded with `ImageIO.read`, which returns `null` for a file that is
  not a decodable image. That `null` check is the invalid-image path, and a path
  that is missing or is a folder is reported before reading.
- Bad input never ends the program: a non-number or an out-of-range value is
  reported and asked for again. The crop prompts only accept coordinates that
  are inside the image, and brightness is limited to -255..255.
- Saving to PNG is the default because it is lossless, so a second edit does not
  re-compress the pixels.

## Licence

MIT. See `LICENSE`.
