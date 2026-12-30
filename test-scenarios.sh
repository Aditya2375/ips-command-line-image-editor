#!/usr/bin/env bash
# Runs the editor on the eight scenarios the class asks for, plus the error
# cases and one run per feature, and writes the results into test-images/output/.
#
#   ./test-scenarios.sh
#
# Set JAVAC and JAVA to point at another JDK if needed.

set -u
cd "$(dirname "$0")"
JAVAC=${JAVAC:-javac}
JAVA=${JAVA:-java}
BUILD=build
OUT=test-images/output
IN=test-images/input

mkdir -p "$BUILD" "$OUT"
$JAVAC -d "$BUILD" ImageEditor.java ImageEditorTest.java || exit 1

# run <name> <input> [menu keys...]
run() {
    local name=$1
    local input=$2
    shift 2
    printf '%s\n' "$@" | $JAVA -cp "$BUILD" ImageEditor "$input" > "$OUT/$name.log" 2>&1
    local status=$?
    printf '%-28s exit %s  %s\n' "$name" "$status" "$(tail -n 1 "$OUT/$name.log")"
}

echo "Eight scenarios from the class"
run square-grayscale      "$IN/square-600.png"        1  11 "$OUT/square-grayscale.png" 12
run rectangular-rotate    "$IN/photo.jpg"             2  11 "$OUT/rect-rotate.png" 12
run one-pixel-invert      "$IN/one-pixel.png"         9  11 "$OUT/onepixel-invert.png" 12
run black-invert          "$IN/black-400x300.png"     9  11 "$OUT/black-invert.png" 12
run white-grayscale       "$IN/white-400x300.png"     1  11 "$OUT/white-grayscale.png" 12
run large-blur            "$IN/large-2400x1600.jpg"   6  11 "$OUT/large-blur.jpg" 12
run consecutive-edits     "$IN/photo.jpg"             1 2 6 11 "$OUT/photo-chain.png" 12
run invalid-path          "$IN/does-not-exist.jpg"    12

echo
echo "One run per feature"
run brightness            "$IN/photo.jpg"             4 30 11 "$OUT/photo-brightness.png" 12
run flip-horizontal       "$IN/photo.jpg"             5 1 11 "$OUT/photo-flip-horizontal.png" 12
run flip-vertical         "$IN/photo.jpg"             5 2 11 "$OUT/photo-flip-vertical.png" 12
run crop                  "$IN/photo.jpg"             7 300 200 500 400 11 "$OUT/photo-crop.png" 12
run boundary-detection    "$IN/photo.jpg"             8 50 11 "$OUT/photo-boundary.png" 12
run grayscale             "$IN/photo.jpg"             1  11 "$OUT/photo-grayscale.png" 12
run filter-red            "$IN/photo.jpg"             10 1 11 "$OUT/photo-filter-red.png" 12
run filter-warm           "$IN/photo.jpg"             10 2 11 "$OUT/photo-filter-warm.png" 12
run filter-cool           "$IN/photo.jpg"             10 3 11 "$OUT/photo-filter-cool.png" 12
run filter-threshold      "$IN/photo.jpg"             10 4 11 "$OUT/photo-filter-threshold.png" 12

echo
echo "Error handling"
printf '4\n999\n-300\n-40\n11\n%s/photo-brightness.png\n12\n' "$OUT" | \
    $JAVA -cp "$BUILD" ImageEditor "$IN/photo.jpg" > "$OUT/error-values.log" 2>&1
printf '%-28s %s\n' "out-of-range values" "$(grep -c 'Value must be between' "$OUT/error-values.log") rejections"
printf '13\nabc\n2\n12\nn\n' | \
    $JAVA -cp "$BUILD" ImageEditor "$IN/photo.jpg" > "$OUT/error-menu.log" 2>&1
printf '%-28s %s\n' "bad menu choices" "$(grep -cE 'Value must be between|is not a number' "$OUT/error-menu.log") rejections"
printf '7\nabc\n0\n0\n10\n10\n11\n%s/photo-crop.png\n12\n' "$OUT" | \
    $JAVA -cp "$BUILD" ImageEditor "$IN/photo.jpg" > "$OUT/error-crop.log" 2>&1
printf '%-28s %s\n' "non-numeric crop input" "$(grep -c 'is not a number' "$OUT/error-crop.log") rejection(s)"
