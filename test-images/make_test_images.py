import numpy as np
from PIL import Image, ImageDraw, ImageFilter
import os

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "input")
os.makedirs(OUT, exist_ok=True)


def save(image, name, quality=92):
    path = os.path.join(OUT, name)
    if name.lower().endswith((".jpg", ".jpeg")):
        image.convert("RGB").save(path, quality=quality, subsampling=0)
    else:
        image.save(path)
    print(f"{name}: {image.size[0]}x{image.size[1]}")


def landscape(width=1200, height=800):
    """A synthetic photograph: sky gradient, sun, hills, water, texture."""
    y = np.linspace(0, 1, height)[:, None]
    x = np.linspace(0, 1, width)[None, :]
    sky = np.zeros((height, width, 3), dtype=np.float64)
    sky[:, :, 0] = 255 * (0.25 + 0.55 * (1 - y))          # red
    sky[:, :, 1] = 255 * (0.45 + 0.45 * (1 - y))          # green
    sky[:, :, 2] = 255 * (0.65 + 0.30 * (1 - y))          # blue

    horizon = 0.55
    hills = (np.sin(x * 9 + 1.2) * 0.05 + np.sin(x * 21) * 0.02)   # shape (1, width)
    hill_mask = (y > (horizon + hills))[:, :, None]                 # shape (height, width, 1)
    sky = np.where(hill_mask, np.array([60.0, 90.0, 70.0]), sky)

    water = np.zeros((height, width, 3), dtype=np.float64)
    water[:, :, 0] = 30 + 40 * (1 - y)
    water[:, :, 1] = 70 + 50 * (1 - y)
    water[:, :, 2] = 110 + 60 * (1 - y)
    water = water + (np.sin(y * 240) * 8)[:, :, None]
    water_mask = (y > 0.72)[:, :, None]
    sky = np.where(water_mask, water, sky)

    img = Image.fromarray(np.clip(sky, 0, 255).astype(np.uint8))
    draw = ImageDraw.Draw(img)

    # sun with a soft glow
    glow = Image.new("RGB", (width, height), (0, 0, 0))
    gdraw = ImageDraw.Draw(glow)
    gdraw.ellipse([820, 90, 980, 250], fill=(255, 235, 180))
    glow = glow.filter(ImageFilter.GaussianBlur(40))
    img = Image.fromarray(np.clip(np.asarray(img, dtype=np.int16) + np.asarray(glow, dtype=np.int16), 0, 255).astype(np.uint8))
    draw = ImageDraw.Draw(img)
    draw.ellipse([860, 130, 940, 210], fill=(255, 244, 210))

    # a boat and some detail for the edge and blur tests
    draw.polygon([(300, 640), (380, 640), (365, 668), (315, 668)], fill=(180, 60, 50))
    draw.line([(340, 640), (340, 560)], fill=(40, 40, 40), width=3)
    draw.polygon([(340, 560), (400, 610), (340, 612)], fill=(240, 240, 235))
    for i in range(0, width, 37):
        draw.line([(i, 700 + (i % 23)), (i + 18, 700 + (i % 23))], fill=(210, 220, 230), width=1)

    # fine grain so the blur and boundary results are visible
    arr = np.asarray(img).astype(np.int16)
    noise = np.random.default_rng(7).integers(-6, 7, arr.shape)
    img = Image.fromarray(np.clip(arr + noise, 0, 255).astype(np.uint8))
    return img


def square(width=600, height=600):
    img = Image.new("RGB", (width, height), (245, 245, 240))
    draw = ImageDraw.Draw(img)
    colours = [(220, 70, 60), (240, 160, 50), (250, 220, 70), (90, 180, 110),
               (70, 130, 200), (110, 90, 180), (230, 120, 190), (40, 40, 40), (200, 200, 200)]
    size = width // 3
    for i, colour in enumerate(colours):
        cx = (i % 3) * size
        cy = (i // 3) * size
        draw.rectangle([cx + 6, cy + 6, cx + size - 6, cy + size - 6], fill=colour)
    draw.ellipse([40, 40, 180, 180], outline=(20, 20, 20), width=5)
    return img


def rectangle(width=800, height=600):
    x = np.linspace(0, 1, width)[None, :]
    y = np.linspace(0, 1, height)[:, None]
    arr = np.zeros((height, width, 3), dtype=np.float64)
    arr[:, :, 0] = 255 * x
    arr[:, :, 1] = 255 * y
    arr[:, :, 2] = 255 * (1 - 0.5 * (x + y))
    img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8))
    draw = ImageDraw.Draw(img)
    for i in range(6):
        r = 40 + i * 45
        draw.ellipse([100 + i * 90, 150 + i * 30, 100 + i * 90 + r, 150 + i * 30 + r],
                     outline=(255, 255, 255), width=4)
    draw.rectangle([520, 380, 720, 520], outline=(0, 0, 0), width=3)
    return img


def large(width=2400, height=1600):
    y = np.linspace(0, 1, height)[:, None]
    x = np.linspace(0, 1, width)[None, :]
    arr = np.zeros((height, width, 3), dtype=np.float64)
    arr[:, :, 0] = 255 * (0.5 + 0.5 * np.sin(x * 12))
    arr[:, :, 1] = 255 * (0.5 + 0.5 * np.sin(y * 10 + 1.0))
    arr[:, :, 2] = 255 * (0.5 + 0.5 * np.sin((x + y) * 8 + 2.0))
    grid = ((np.floor(x * 60) + np.floor(y * 40)) % 2) * 40
    arr += grid[:, :, None]
    img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8))
    draw = ImageDraw.Draw(img)
    for i in range(0, width, 200):
        draw.line([(i, 0), (i, height)], fill=(255, 255, 255), width=2)
    for j in range(0, height, 200):
        draw.line([(0, j), (width, j)], fill=(255, 255, 255), width=2)
    return img


if __name__ == "__main__":
    save(landscape(), "photo.jpg")
    save(square(), "square-600.png")
    save(rectangle(), "rectangle-800x600.jpg")
    save(large(), "large-2400x1600.jpg", quality=85)
    save(Image.new("RGB", (1, 1), (200, 30, 60)), "one-pixel.png")
    save(Image.new("RGB", (400, 300), (0, 0, 0)), "black-400x300.png")
    save(Image.new("RGB", (400, 300), (255, 255, 255)), "white-400x300.png")
