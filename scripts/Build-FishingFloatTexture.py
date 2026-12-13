"""Draw the two-tone bobber and its float-only variant on the native 8px canvas."""
from argparse import ArgumentParser
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile
from PIL import Image


ROOT = Path(__file__).resolve().parent.parent
OUTPUT = ROOT / 'src/main/resources/assets/primitive_survival/textures/entity/fishing/fishing_float.png'
FLOAT_ONLY = OUTPUT.with_name('fishing_float_only.png')
NATIVE = 'assets/minecraft/textures/entity/fishing/fishing_hook.png'
NATIVE_GRID = (
    '........',
    '...LLS..',
    '...RRD..',
    '...LSS..',
    '....K...',
    '....K...',
    '..K.K...',
    '...KK...',
)
FLOAT_GRID = (
    '........',
    '...LLS..',
    '...LLS..',
    '...RRD..',
    '...RRD..',
)
HOOK_TAIL = ('....K...', '..K.K...', '...KK...')
ORIGINAL = dict(zip('LSRDK', ('d3d3d3', '919191', 'd32a2a', '891414', '000000')))
RECOLORED = dict(zip('LSRDK', ('d0ad61', '8e7036', 'c1432b', '81271d', '000000')))


def sprite(grid, palette):
    result = Image.new('RGBA', (8, 8))
    for y, row in enumerate(grid):
        for x, pixel in enumerate(row):
            if pixel != '.':
                result.putpixel((x, y), tuple(bytes.fromhex(palette[pixel] + 'ff')))
    return result


def main():
    parser = ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true')
    parser.add_argument('--native-jar', type=Path)
    args = parser.parse_args()
    if args.native_jar:
        with ZipFile(args.native_jar) as jar, Image.open(BytesIO(jar.read(NATIVE))) as source:
            assert source.size == (8, 8) and source.convert('RGBA').tobytes() == sprite(NATIVE_GRID, ORIGINAL).tobytes()
    for path, grid in ((OUTPUT, FLOAT_GRID + HOOK_TAIL), (FLOAT_ONLY, FLOAT_GRID)):
        expected = sprite(grid, RECOLORED)
        if args.check:
            with Image.open(path) as actual:
                assert actual.size == expected.size and actual.convert('RGBA').tobytes() == expected.tobytes()
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            expected.save(path)
    print('FISHING_FLOAT_TEXTURE_OK native8x8=true ochreRows=2 redRows=2 hiddenHookWhenWeighted=true')


if __name__ == '__main__':
    main()
