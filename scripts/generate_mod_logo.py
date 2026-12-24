"""Build the mod-list logo from the existing ME Surpass Interface cube texture."""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
TEXTURE = ROOT / "src/main/resources/assets/ae2ts/textures/block/me_surpass_interface.png"
OUTPUT = ROOT / "src/main/resources/ae2ts.png"


def main():
    texture = Image.open(TEXTURE).convert("RGBA")
    scale = 4
    canvas = Image.new("RGBA", (256 * scale, 256 * scale))
    draw = ImageDraw.Draw(canvas)
    # Isometric cube: top, left and right. All faces use the registered cube_all texture.
    faces = [
        ((128, 16), (240, 72), (16, 72), 1.0),
        ((16, 72), (128, 128), (16, 184), 0.80),
        ((128, 128), (240, 72), (128, 240), 0.60),
    ]
    for origin, across, down, light in faces:
        def point(u, v):
            return tuple(round((origin[i] + (across[i] - origin[i]) * u
                                + (down[i] - origin[i]) * v) * scale) for i in (0, 1))
        for y in range(texture.height):
            for x in range(texture.width):
                r, g, b, a = texture.getpixel((x, y))
                color = (round(r * light), round(g * light), round(b * light), a)
                draw.polygon([point(x / texture.width, y / texture.height),
                              point((x + 1) / texture.width, y / texture.height),
                              point((x + 1) / texture.width, (y + 1) / texture.height),
                              point(x / texture.width, (y + 1) / texture.height)], fill=color)
    canvas.resize((256, 256), Image.Resampling.LANCZOS).save(OUTPUT)


if __name__ == "__main__":
    main()
