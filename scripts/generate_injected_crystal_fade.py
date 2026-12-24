"""Animate the existing crystal face with a reversible center-to-corner alpha wipe."""
import json
import math
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
TEXTURE = ROOT / 'src/main/resources/assets/ae2ts/textures/block/time_injected_crystal_block.png'
OUTPUT = ROOT / 'build/injected-crystal-fade'


def main():
    OUTPUT.mkdir(parents=True, exist_ok=True)
    # The first frame is always the original, fully restored face, so regeneration is stable.
    base = Image.open(TEXTURE).convert('RGBA').crop((0, 0, 16, 16))
    frames = []
    for index in range(128):
        progress = (1 - math.cos(2 * math.pi * index / 128)) / 2
        radius = -.18 + 1.36 * progress
        frame = base.copy()
        for y in range(16):
            for x in range(16):
                distance = math.hypot(x - 7.5, y - 7.5) / math.hypot(7.5, 7.5)
                visible = max(0., min(1., (distance - radius) / .18))
                visible = visible * visible * (3 - 2 * visible)
                r, g, b, alpha = base.getpixel((x, y))
                frame.putpixel((x, y), (r, g, b, round(alpha * visible)))
        frames.append(frame)
    atlas = Image.new('RGBA', (16, 16 * len(frames)))
    for index, frame in enumerate(frames):
        atlas.paste(frame, (0, index * 16))
    atlas.save(TEXTURE)
    TEXTURE.with_suffix('.png.mcmeta').write_text(json.dumps({
        # Vanilla interpolation blends RGB only; explicit alpha frames keep the wipe smooth.
        'animation': {'width': 16, 'height': 16, 'frametime': 1, 'interpolate': False}
    }, indent=2) + '\n', encoding='utf-8')

    previews = []
    for frame in frames:
        canvas = Image.new('RGBA', (256, 256), '#424956')
        draw = ImageDraw.Draw(canvas)
        for y in range(0, 256, 16):
            for x in range(0, 256, 16):
                if (x // 16 + y // 16) % 2:
                    draw.rectangle((x, y, x + 15, y + 15), fill='#535d6b')
        canvas.alpha_composite(frame.resize((256, 256), Image.Resampling.NEAREST))
        previews.append(canvas.convert('RGB'))
    previews[0].save(OUTPUT / 'animation.gif', save_all=True, append_images=previews[1:],
                     duration=50, loop=0)
    sheet = Image.new('RGB', (8 * 128, 2 * 148), '#252b34')
    draw = ImageDraw.Draw(sheet)
    for index, source in enumerate(range(0, 128, 8)):
        x, y = index % 8 * 128, index // 8 * 148
        sheet.paste(previews[source].resize((128, 128), Image.Resampling.NEAREST), (x, y))
        draw.text((x + 6, y + 131), f'{source / 20:.1f}s', fill='white')
    sheet.save(OUTPUT / 'frames.png')

    alpha = [[frame.getpixel((x, y))[3] for y in range(16) for x in range(16)] for frame in frames]
    assert frames[0].tobytes() == base.tobytes()
    assert max(alpha[64]) == 0
    for i in range(64):
        assert all(a >= b for a, b in zip(alpha[i], alpha[i + 1]))
    for i in range(64, 127):
        assert all(a <= b for a, b in zip(alpha[i], alpha[i + 1]))
    for frame in frames:
        assert frame.convert('RGB').tobytes() == base.convert('RGB').tobytes()
        for y in range(16):
            for x in range(16):
                assert frame.getpixel((x, y))[3] == frame.getpixel((15 - x, y))[3]
                assert frame.getpixel((x, y))[3] == frame.getpixel((y, x))[3]
    (OUTPUT / 'verification.json').write_text(json.dumps({
        'size': list(atlas.size), 'frames': 128, 'cycle_ticks': 128,
        'rgb_preserved': True, 'outward_alpha_monotonic': True,
        'reverse_restoration_monotonic': True, 'four_corner_symmetry': True,
        'fully_visible_frame': 0, 'fully_invisible_frame': 64,
        'loop_alpha_step_max': max(abs(a-b) for a,b in zip(alpha[-1], alpha[0]))
    }, indent=2) + '\n')


if __name__ == '__main__':
    main()
