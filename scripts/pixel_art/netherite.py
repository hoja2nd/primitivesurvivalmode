"""Metal palette substitutions on the mod's exact iron sprite and fitted armor grids."""
from pathlib import Path
import sys
from PIL import Image

if __name__ == '__main__':
    sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from pixel_art.realistic_items import Pixel, OXIDE, STEEL
from pixel_art.greek_armor import atlas, ARMOR_PALETTES

# Corresponding plate shades match the luminance of unetched meteorite in the worn atlas.
VIOLET = ['#20142d','#2f1e42','#412b58','#593c75','#704e90','#9168b2','#b68dd6','#dbc0f3']
BLADE = ['#24172e','#412b51','#573d6c','#72528d','#885fa6','#a97dca','#c69ce4','#e1c6f6','#f6e8ff']
SWORD_VIOLET = ['#24172e','#422c53','#5a3d71','#825d9b','#c499e5','#e8d0fc','#f6e8ff']
SWORD = ['#12171b','#242c30','#3b474b','#64777a','#91a5a5','#c3d0cb','#eff6e9']
PARTS = ('axe','axe_head','pickaxe','pickaxe_head','shovel','shovel_head','hammer','hammer_head',
         'knife','knife_blade','longsword','spear','spear_head','javelin','dart','helmet','chestplate','greaves')


def rgba(color):
    return (*bytes.fromhex(color[1:]),255)


def palette(part):
    if part in ('helmet','chestplate','greaves'):
        src, dst = ARMOR_PALETTES['iron'], VIOLET
    elif part == 'longsword':
        src, dst = SWORD, SWORD_VIOLET
    else:
        src, dst = OXIDE+STEEL, BLADE
    return dict(zip(map(rgba,src),map(rgba,dst),strict=True))


def item_designs(items):
    result={}
    for part in PARTS:
        src=items['iron_'+part].im
        colors=palette(part)
        p=Pixel('Iron '+part+' geometry and grip with violet Netherite in the metal channels.')
        p.pixel_source='scripts/pixel_art/netherite.py'
        for y in range(32):
            for x in range(32):
                color=src.getpixel((x,y))
                p.dot(x,y,colors.get(color,color))
        assert p.im.getchannel('A').tobytes()==src.getchannel('A').tobytes()
        result['netherite_'+('leggings' if part=='greaves' else part)]=p
    return result


def equipment(check):
    from pixel_art.greaves import SHELL, TIES, LEATHER
    root=Path(__file__).resolve().parents[2]/'src/main/resources/assets/minecraft/textures/entity/equipment'
    shell=Image.new('RGBA',(16,32))
    for y,line in enumerate(SHELL.strip().splitlines()):
        for x,tone in enumerate(line):
            if tone!='.':shell.putpixel((x,y),rgba(VIOLET[int(tone)]))
    for y,row in enumerate(TIES,18):
        for x,tone in enumerate(row,10):
            if tone!='.':shell.putpixel((x,y),rgba(LEATHER[tone]))
    upper=Image.new('RGBA',(64,32))
    iron=atlas('iron')
    colors=palette('helmet')
    for y in range(32):
        for x in range(64):
            c=iron.getpixel((x,y))
            upper.putpixel((x,y),colors.get(c,c))
    # Native feet are separate from the mod's bracelet slot and use the unused lower left UV island.
    for x in range(16):
        for y,tone in enumerate((2,3,1,4,2),27):
            upper.putpixel((x,y),rgba(VIOLET[tone]))
    for x in range(4,12):
        for y in range(16,20):
            upper.putpixel((x,y),rgba(VIOLET[1]))
    for layer,im in [('humanoid',upper),('humanoid_leggings',shell)]:
        path=root/layer/'netherite.png'
        if check:
            with Image.open(path) as old:
                assert old.size==im.size and old.convert('RGBA').tobytes()==im.tobytes(),path
        else:
            path.parent.mkdir(parents=True,exist_ok=True)
            im.save(path)


if __name__=='__main__':
    equipment('--check' in sys.argv)
