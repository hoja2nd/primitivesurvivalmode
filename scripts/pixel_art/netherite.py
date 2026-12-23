"""Metal palette substitutions on the mod's exact iron sprite and fitted armor grids."""
from pathlib import Path
import sys
from PIL import Image

if __name__ == '__main__':
    sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from pixel_art.realistic_items import Pixel, OXIDE, STEEL
from pixel_art.greek_armor import atlas, ARMOR_PALETTES

# Minecraft 26.3 uses different Netherite shades on armor icons and worn plate.
# Keep the iron coordinates and apply the corresponding dark-to-light ramps.
ARMOR_ICON = ['#171111','#241f20','#352d2d','#373537','#473e3f','#4d494d','#5d565d','#766a76']
WORN_UPPER = ['#111111','#241f20','#322727','#3f303b','#49393f','#51444e','#5d565d','#766a76']
WORN_LEGS = ARMOR_ICON
# Weapons and tool heads share the armor metal. Leave grips, bindings and launcher unchanged.
TOOL = [ARMOR_ICON[i] for i in (0,1,2,3,4,5,5,6,7)]
SWORD_METAL = [ARMOR_ICON[i] for i in (0,1,2,4,5,6,7)]
SWORD = ['#12171b','#242c30','#3b474b','#64777a','#91a5a5','#c3d0cb','#eff6e9']
PARTS = ('axe','axe_head','pickaxe','pickaxe_head','shovel','shovel_head','hammer','hammer_head',
         'knife','knife_blade','longsword','spear','spear_head','javelin','dart','helmet','chestplate','greaves')


def rgba(color):
    return (*bytes.fromhex(color[1:]),255)


def ramp(src, dst):
    return dict(zip(map(rgba,src),map(rgba,dst),strict=True))


def palette(part):
    if part in ('helmet','chestplate','greaves'):
        return ramp(ARMOR_PALETTES['iron'], ARMOR_ICON)
    if part == 'longsword':
        return ramp(SWORD, SWORD_METAL)
    return ramp(OXIDE+STEEL, TOOL)


def item_designs(items):
    result={}
    for part in PARTS:
        src=items['iron_'+part].im
        colors=palette(part)
        p=Pixel('Iron '+part+' geometry with vanilla Netherite armor colors on metal only.')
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
            if tone!='.':shell.putpixel((x,y),rgba(WORN_LEGS[int(tone)]))
    for y,row in enumerate(TIES,18):
        for x,tone in enumerate(row,10):
            if tone!='.':shell.putpixel((x,y),rgba(LEATHER[tone]))
    upper=Image.new('RGBA',(64,32))
    iron=atlas('iron')
    colors=ramp(ARMOR_PALETTES['iron'], WORN_UPPER)
    for y in range(32):
        for x in range(64):
            c=iron.getpixel((x,y))
            upper.putpixel((x,y),colors.get(c,c))
    # Native feet are separate from the mod's bracelet slot and use the unused lower left UV island.
    for x in range(16):
        for y,tone in enumerate((2,3,1,4,2),27):
            upper.putpixel((x,y),rgba(WORN_UPPER[tone]))
    for x in range(4,12):
        for y in range(16,20):
            upper.putpixel((x,y),rgba(WORN_UPPER[1]))
    for layer,im in [('humanoid',upper),('humanoid_leggings',shell)]:
        path=root/layer/'netherite.png'
        if check:
            with Image.open(path) as old:
                assert old.size==im.size and old.convert('RGBA').tobytes()==im.tobytes(),path
        else:
            path.parent.mkdir(parents=True,exist_ok=True)
            im.save(path)


def check_weapon_colors():
    root=Path(__file__).resolve().parents[2]/'src/main/resources/assets/primitive_survival/textures/item'
    armor=set(map(rgba,ARMOR_ICON))
    for part in PARTS:
        if part in ('helmet','chestplate','greaves'):
            continue
        metal=set(map(rgba,SWORD if part=='longsword' else OXIDE+STEEL))
        with Image.open(root/f'iron_{part}.png') as source, Image.open(root/f'netherite_{part}.png') as target:
            original=source.convert('RGBA')
            result=target.convert('RGBA')
            assert original.size==result.size,part
            for y in range(original.height):
                for x in range(original.width):
                    before=original.getpixel((x,y))
                    after=result.getpixel((x,y))
                    if before in metal:
                        assert after in armor,(part,x,y,'not armor metal')
                    else:
                        assert after==before,(part,x,y,'non-metal changed')


if __name__=='__main__':
    check='--check' in sys.argv
    equipment(check)
    if check:
        check_weapon_colors()
