# Command Line Image Editor

IPS Session 16, Q1. A menu-driven image editor written in Java with
`BufferedImage`, no external libraries.

Load an image from a path you type, then pick a numbered operation. The result of
each edit becomes the input of the next one, and the image is only written to
disk when you choose Save.

## Requirements

- A JDK, version 8 or newer. Built and tested with JDK 17 (`javac 17.0.21`).
- Nothing else. No external libraries, no build tool.

## Build and run

```
javac -d build src/ImageEditor.java src/ImageFilters.java
java -cp build ImageEditor
```

You can also pass the image path straight away:

```
java -cp build ImageEditor test-images/input/photo.jpg
```

The program prints the loaded image size and then the menu:

```
   1  Convert to grayscale
   2  Rotate 90 degrees clockwise
   3  Rotate 90 degrees anticlockwise
   4  Adjust brightness
   5  Invert the image
   6  Blur
   7  Crop
   8  Boundary detection
   9  Invert colours
  10  Create your own filter
  11  Exit
  -- extra features, not in the assignment's list --
  12  Save the current image
  13  Flip horizontally
  14  Flip vertically
```

Items 1 to 11 are the assignment's menu in its own order. 12 to 14 are the extra
features the class's slide deck adds (Save, Flip horizontally, Flip vertically);
they sit after the assignment's list so the required numbering is untouched.

Custom filter (10) offers three: Warm film, Sepia and Amber Nocturne.

## Files

```
src/ImageEditor.java        menu, input validation, loading and saving
src/ImageFilters.java       one static method per feature (the pixel work)
tests/ImageEditorTest.java  63 checks over the operations and edge cases
test-scenarios.sh           runs the eight test scenarios and the error cases
test-images/input/          the input images
test-images/output/         results written by the scenarios
test-images/make_test_images.py  the script that generated the input images
Report.pdf                  the written report
```

## How the operations work

| Feature | Rule |
| --- | --- |
| Grayscale | `gray = (r + g + b) / 3`, written back into all three channels |
| Rotate clockwise | new image `height x width`; `newX = height - 1 - y`, `newY = x` |
| Rotate anticlockwise | new image `height x width`; `newX = y`, `newY = width - 1 - x` |
| Brightness | `channel + value`, clamped to 0..255 |
| Invert | `255 - channel` |
| Blur | average of the 3x3 neighbourhood, divided by the number of valid neighbours (9, 6 or 4) |
| Crop | copy the rectangle out, coordinates validated first |
| Boundary detection | grayscale, then white where the difference from the right or bottom neighbour exceeds the threshold |
| Invert colours | `255 - channel` (the assignment lists this separately from Invert) |
| Own filter | three: Warm film, Sepia, Amber Nocturne |

## Tests

```
javac -d build src/ImageEditor.java src/ImageFilters.java tests/ImageEditorTest.java
java -cp build ImageEditorTest
```

Every check prints PASS or FAIL and the program exits non-zero if anything
fails. `./test-scenarios.sh` runs the program itself on the eight test scenarios
(square, rectangular, 1x1, all black, all white, large, invalid path, several
edits in a row) plus the error cases, and writes every result into
`test-images/output/`.

## Notes

- Images are loaded with `ImageIO.read`, which returns `null` when the file is
  not a decodable image. That `null` check is the "invalid image" path.
- Nothing is saved until you choose 12, so several edits can be chained before
  anything is written.
- Results are saved as PNG by default (lossless, so a second edit does not
  re-compress the pixels); a `.jpg` path saves a JPEG instead.
