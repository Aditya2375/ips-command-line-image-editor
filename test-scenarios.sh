#!/usr/bin/env bash
# Runs the eight test scenarios from the assignment plus the error cases,
# writing every result and transcript into output/.
#
#   ./test-scenarios.sh          (expects classes in build/, images in test-images/input/)
set -u
JAVA=${JAVA:-java}
IN=test-images/input
OUT=test-images/output
mkdir -p "$OUT"

run_session() {
  local name="$1"
  local input="$2"
  local choices="$3"
  printf "%b" "$choices" | "$JAVA" -cp build ImageEditor "$input" > "$OUT/$name.log" 2>&1
  echo "=== $name  (input: $input)"
  grep -E "Loaded|applied|Rotated|Cropped|inverted|ms\.|Saved|Error|Invalid|Bye" "$OUT/$name.log" | sed 's/^/    /'
  echo
}

echo "############ 1. Square image, all ten features ############"
run_session "01-square-grayscale"   "$IN/square-600.png"      "1\n12\n$OUT/square-grayscale.png\n11\n"
run_session "02-square-rotate"      "$IN/square-600.png"      "2\n12\n$OUT/square-rotate-cw.png\n11\n"
run_session "03-square-rotate-ccw"  "$IN/square-600.png"      "3\n12\n$OUT/square-rotate-ccw.png\n11\n"
run_session "04-square-brightness"  "$IN/square-600.png"      "4\n45\n12\n$OUT/square-brightness.png\n11\n"
run_session "05-square-invert"      "$IN/square-600.png"      "5\n12\n$OUT/square-invert.png\n11\n"
run_session "06-square-blur"        "$IN/square-600.png"      "6\n12\n$OUT/square-blur.png\n11\n"
run_session "07-square-crop"        "$IN/square-600.png"      "7\n150\n150\n300\n300\n12\n$OUT/square-crop.png\n11\n"
run_session "08-square-boundary"    "$IN/square-600.png"      "8\n40\n12\n$OUT/square-boundary.png\n11\n"
run_session "09-square-invert-colours" "$IN/square-600.png"   "9\n12\n$OUT/square-invert-colours.png\n11\n"
run_session "10-square-custom-warm" "$IN/square-600.png"      "10\n1\n12\n$OUT/square-custom-warm.png\n11\n"
run_session "11-square-custom-sepia" "$IN/square-600.png"     "10\n2\n12\n$OUT/square-custom-sepia.png\n11\n"
run_session "12-square-custom-nocturne" "$IN/square-600.png"  "10\n3\n12\n$OUT/square-custom-nocturne.png\n11\n"
run_session "13-square-flip"        "$IN/square-600.png"      "13\n14\n12\n$OUT/square-flip-both.png\n11\n"

echo "############ 2. Rectangular image ############"
run_session "20-rect-grayscale"     "$IN/rectangle-800x600.jpg" "1\n12\n$OUT/rect-grayscale.png\n11\n"
run_session "21-rect-rotate"        "$IN/rectangle-800x600.jpg" "2\n12\n$OUT/rect-rotate.png\n11\n"

echo "############ 3. 1 x 1 image ############"
run_session "30-onepixel"           "$IN/one-pixel.png"       "1\n6\n8\n0\n5\n12\n$OUT/onepixel-edits.png\n11\n"

echo "############ 4. All black ############"
run_session "40-black"              "$IN/black-400x300.png"   "5\n8\n20\n12\n$OUT/black-invert-boundary.png\n11\n"

echo "############ 5. All white ############"
run_session "50-white"              "$IN/white-400x300.png"   "5\n4\n-100\n12\n$OUT/white-invert-dark.png\n11\n"

echo "############ 6. Large image ############"
run_session "60-large-blur"         "$IN/large-2400x1600.jpg" "6\n12\n$OUT/large-blur.jpg\n11\n"
run_session "61-large-boundary"     "$IN/large-2400x1600.jpg" "8\n40\n12\n$OUT/large-boundary.png\n11\n"

echo "############ 7. Invalid path ############"
run_session "70-invalid-path"       "$IN/does-not-exist.jpg"  ""
echo "    exit status: $?"

echo "############ 8. Several edits one after another (photo) ############"
run_session "80-photo-chain" "$IN/photo.jpg" "1\n4\n20\n6\n7\n80\n60\n900\n600\n10\n3\n12\n$OUT/photo-chain.png\n11\n"

echo "############ Error cases ############"
printf 'not an image' > "$OUT/notes.txt"
run_session "90-unsupported-format" "$OUT/notes.txt" ""
run_session "91-non-numeric-and-out-of-range" "$IN/square-600.png" "hello\n99\n4\n400\n40\n11\nn\n"
run_session "92-invalid-crop" "$IN/square-600.png" "7\n500\n300\n400\n300\n100\n100\n11\nn\n"
run_session "93-save-failure" "$IN/square-600.png" "1\n12\n/proc/denied/out.png\n11\nn\n"

echo "############ Output files ############"
ls -la "$OUT"/*.png 2>/dev/null | awk '{print "    " $5, $9}'
