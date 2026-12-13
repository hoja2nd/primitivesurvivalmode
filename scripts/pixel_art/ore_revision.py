"""0.9.1: frozen pre-update rock pixels plus irregular native-sized inclusions.

The user explicitly wants the pre-existing shale/sandstone/etc. as backgrounds.
Their legacy palettes are inherited exactly, never quantized or redrawn. New
mineral marks and the two aggregate blocks are authored on the final 16px grid.
"""
from pathlib import Path
import json,hashlib
from pixel_art.realistic_items import Pixel
from pixel_art.minerals import PALETTES

ROOT=Path(__file__).resolve().parents[2]
ROCKS=['chert','shale','hornfels','obsidian','quartzite','granite','basalt','limestone','sandstone','stone']
HOSTS={
 'cassiterite_ore':['granite','hornfels'],
 'galena_ore':['limestone'],'sphalerite_ore':['limestone'],
 'cinnabar_ore':['basalt','hornfels'],
 'quartz_vein':['granite','hornfels'],
 'ruby_ore':['hornfels'],'sapphire_ore':['basalt'],'garnet_ore':['hornfels'],'opal_ore':['sandstone'],
}
NATIVE={'coal_ore':'shale','copper_ore':'basalt','gold_ore':'quartzite','lapis_ore':'limestone','diamond_ore':'kimberlite','emerald_ore':'hornfels','nether_quartz_ore':'basalt','nether_gold_ore':'basalt'}
COAL_RECOLOR={'#5c5c5cff':'#303233ff','#494b3fff':'#252721ff','#393c36ff':'#1b1e1aff','#363636ff':'#18191aff','#2e2e2eff':'#111315ff','#252525ff':'#0a0c0eff'}

def frozen(name):return json.loads((ROOT/'art/pixels/restored-blocks.json').read_text(encoding='utf-8'))[name]

def background(name,note):
    data=frozen(name);p=Pixel(note,16)
    colors={symbol:tuple(bytes.fromhex(value[1:])) for symbol,value in data['palette'].items()}
    for y,row in enumerate(data['rows']):
        for x,symbol in enumerate(row):p.dot(x,y,colors[symbol])
    p.composition={'background':name,'backgroundSHA256':data['preserved_sha256'],'foreground':[]}
    p.pixel_source='scripts/pixel_art/ore_revision.py';return p

def record_overlay(p,before):
    p.composition['foreground']=[[x,y,'#'+bytes(p.im.getpixel((x,y))).hex()] for y in range(16) for x in range(16) if p.im.getpixel((x,y))!=before.getpixel((x,y))]
    return p

# Different hand-placed, asymmetric groups. Sizes and spacing vary; these are not noise.
CLUSTERS=[(1,2,3,2),(6,1,2,3),(11,1,3,2),(3,6,2,2),(9,5,3,3),(0,10,3,2),(6,10,2,2),(12,9,3,3),(3,13,3,2),(10,13,2,2)]
ALT=[(2,0,3,2),(9,1,2,3),(13,4,2,2),(0,5,3,3),(5,5,2,2),(8,8,3,2),(2,10,2,3),(13,11,2,3),(6,13,3,2)]

def ore(name,host):
    if name=='quartz_vein':return quartz_veins(host)
    mineral=name.removesuffix('_ore').removesuffix('_vein');c=PALETTES[mineral]
    p=background(host,f'{name}: many irregular mineral fragments embedded in the unchanged pre-update {host} pixels.')
    before=p.im.copy();layout=ALT if mineral in ('galena','ruby','cinnabar','quartz') else CLUSTERS
    for i,(x,y,w,h) in enumerate(layout):
        if mineral=='galena':
            p.rect((x,y,x+w-1,y+h-1),c[0]);p.line([(x,y),(x+w-2,y)],c[5]);p.line([(x,y+1),(x,y+h-1)],c[3]);p.dot(x+w-1,y+h-1,c[1])
        else:
            p.poly([(x+1,y),(x+w-1,y),(x+w-1,y+h-1),(x,y+h-1),(x,y+1)],c[0])
            p.line([(x+1,y),(x+w-1,y)],c[4 if i%3 else 5]);p.dot(x,y+1,c[2]);p.dot(x+w-1,y+h-1,c[1])
            if h>=3:p.dot(x+1,y+1,c[3]);p.dot(x+1,y+2,c[2])
        if i in (1,4,8):p.dot(x+1,y,c[6])
        if mineral=='opal':p.dot(x+1,y+1,['#90c4bb','#c8a4bc','#b1bf81'][i%3])
    return record_overlay(p,before)

def quartz_veins(host):
    p=background(host,f'Quartz: one-pixel white core beside one-pixel {host}-colored shading; preserved two-pixel paths and branches.')
    before=p.im.copy()
    # Preserve all three authored paths and branches; trim only their lower margins.
    paths=[[2,2,2,3,3,3,2,2,2,1,1,1,2,2,2,2],
           [8,8,7,7,7,8,8,8,9,9,8,8,7,7,8,8],
           [14,14,13,13,12,12,13,13,14,14,14,13,13,14,14,14]]
    # Only the core is white. Its adjacent relief uses the host rock's own hue.
    shades={'granite':['#704b43','#95675b','#ad8070'],
            'hornfels':['#292327','#453832','#635046']}[host]
    c=[shades[0],shades[1],shades[2],'#f2f1e7','#ffffef']
    for centres in paths:
        for x,mid in enumerate(centres):
            p.dot(x,mid-1,shades[[1,1,2,2,1,0,1,2,2,1,0,1,2,2,1,1][x]])
            p.dot(x,mid,c[4 if x in (0,1,4,5,8,9,12,13,15) else 3])
    p.line([(4,4),(5,5),(5,6),(6,7)],c[2]);p.line([(5,4),(6,5),(6,6)],c[3])
    p.line([(10,10),(11,11),(12,11),(13,12)],c[2]);p.line([(11,10),(12,11)],c[3])
    p.dot(3,4,c[0]);p.dot(9,10,c[0]);p.dot(14,12,c[1])
    p.composition['quartzCorePalette']=c[3:]
    p.composition['quartzHostShadePalette']=shades
    return record_overlay(p,before)

def kimberlite_matrix():
    # Direct 16px breccia: angular olive olivine grains and grey xenoliths in a dark altered matrix.
    # This is an internal pixel design only; no plain kimberlite texture/block/item is exported.
    c=['#303a35','#424b40','#555b49','#686c54','#7d7e60','#929174','#a3a18a','#656b64','#7c8278']
    p=Pixel('Diamond-bearing kimberlite: grey-green fractured matrix, olive crystal fragments and grey xenoliths; native diamond grains retained.',16,True)
    p.rect((0,0,15,15),c[1])
    for shape,color in [([(0,0),(4,0),(5,3),(3,5),(0,4)],c[2]),([(6,0),(10,0),(11,2),(9,4),(6,3)],c[0]),
        ([(12,0),(15,0),(15,5),(13,4),(11,2)],c[3]),([(1,7),(4,5),(7,7),(6,11),(3,12),(0,10)],c[0]),
        ([(8,5),(11,4),(14,7),(12,10),(8,9)],c[2]),([(0,13),(3,11),(6,13),(5,15),(0,15)],c[3]),
        ([(8,12),(11,10),(15,12),(15,15),(10,15)],c[0])]:p.poly(shape,color)
    for shape,color in [([(1,1),(3,1),(4,3),(2,4)],c[4]),([(12,1),(14,2),(14,4),(12,3)],c[5]),
        ([(2,7),(4,6),(5,8),(3,10)],c[3]),([(9,6),(11,6),(12,8),(9,8)],c[5]),
        ([(1,13),(3,12),(4,14),(2,15)],c[4]),([(10,12),(12,12),(13,14),(11,14)],c[3]),
        ([(5,1),(7,2),(7,4),(5,3)],c[7]),([(13,8),(15,7),(15,10),(14,11),(12,10)],c[7]),
        ([(6,11),(8,10),(9,12),(8,14),(6,13)],c[8])]:p.poly(shape,color)
    for path,color in [([(1,1),(3,1)],c[6]),([(12,1),(13,2)],c[6]),([(2,7),(3,6)],c[4]),
        ([(9,6),(11,6)],c[6]),([(1,13),(3,12)],c[5]),([(10,12),(12,12)],c[4]),
        ([(5,1),(6,2)],c[8]),([(13,8),(15,7)],c[8]),([(6,11),(8,10)],c[6])]:p.line(path,color)
    # Shared border values make repeat continuity deliberate, without generated noise.
    for y in range(16):p.dot(15,y,p.im.getpixel((0,y)))
    for x in range(16):p.dot(x,15,p.im.getpixel((x,0)))
    symbols='012345678';palette={s:color+'ff' for s,color in zip(symbols,c)}
    reverse={tuple(bytes.fromhex(color[1:])):s for s,color in palette.items()}
    p.composition={'background':'diamond_kimberlite_matrix','matrix':{'palette':palette,'rows':[''.join(reverse[p.im.getpixel((x,y))] for x in range(16)) for y in range(16)]},'foreground':[]}
    return p

# User-authorized five-colour substitution; keep grey inclusion relief and all positions.
DIAMOND_RECOLOR={'#239698ff':'#a9b5aeff','#8dadb1ff':'#c1c9bfff','#1ed0d6ff':'#d5dbceff','#77e7d1ff':'#e5e6d4ff','#d5fff6ff':'#fff9e9ff'}

def vanilla(name):
    data=json.loads((ROOT/'art/pixels/vanilla-ore-inclusions-26.3.json').read_text())[name]
    p=kimberlite_matrix() if name=='diamond_ore' else background(NATIVE[name],f'Vanilla {name}: every native inclusion/shadow pixel preserved; only background changed to existing {NATIVE[name]}.')
    if name=='diamond_ore':p.tileable=False  # Native inclusion texels on opposite edges are intentionally different.
    p.composition.update(native=name,nativeSourceSHA256=data['sourceSHA256'])
    recolor=COAL_RECOLOR if name=='coal_ore' else DIAMOND_RECOLOR if name=='diamond_ore' else {}
    pixels=[[x,y,recolor.get(color,color)] for x,y,color in data['pixels']]
    if recolor:
        p.composition['nativeRecolor']=recolor;p.note='Coal: original native mineral silhouette and relief recolored to near-black; unchanged shale background.' if name=='coal_ore' else 'Diamond-bearing kimberlite: only the57 blue inclusion texels use the rough diamond item palette; original36 grey shadows,93 detail positions and entire matrix are unchanged.'
    for x,y,color in pixels:p.dot(x,y,tuple(bytes.fromhex(color[1:])))
    p.composition['foreground']=pixels;return p

def halite():
    c=['#9b6557','#b8816b','#d7a18a','#e6b8a3','#f0cdb8','#f6dfcd','#fff1df']
    p=Pixel('Himalayan halite aggregate: intergrown warm pink-orange translucent cleavage planes, milky white seams and darker inclusions; no stone backing or brick stripes.',16,True)
    p.rect((0,0,15,15),c[3])
    for polygon,color in [([(0,1),(5,0),(7,3),(5,7),(0,6)],c[2]),([(8,0),(14,0),(15,4),(12,6),(7,4)],c[4]),
        ([(1,8),(5,6),(9,8),(8,13),(3,15),(0,12)],c[4]),([(10,7),(15,5),(15,12),(12,15),(9,12)],c[1]),
        ([(3,2),(6,3),(4,6),(1,5)],c[4]),([(9,1),(13,1),(14,3),(11,4),(8,3)],c[5]),
        ([(3,9),(7,8),(7,12),(4,14),(2,12)],c[5]),([(11,8),(14,7),(14,11),(12,13),(10,11)],c[3])]:p.poly(polygon,color)
    p.line([(0,7),(4,7),(7,5),(10,6),(12,5),(15,5)],c[5]);p.line([(1,7),(4,7),(6,6)],c[6]);p.line([(8,7),(9,10),(8,13),(10,15)],c[2]);p.line([(9,8),(9,10),(8,13)],c[6])
    p.line([(1,2),(3,1),(5,1)],c[5]);p.line([(11,9),(13,8)],c[5]);p.dot(6,11,c[6]);p.dot(13,3,c[6]);p.dot(12,14,c[0]);p.dot(2,4,c[1])
    # Explicit shared border cells keep repeated crystalline faces continuous.
    for y in range(16):p.dot(15,y,p.im.getpixel((0,y)))
    for x in range(16):p.dot(x,15,p.im.getpixel((x,0)))
    return p

def fine_sandstone():
    # Same warm quartz-sand family as the existing sandstone, with much shallower relief.
    c=['#9d8261','#ad9270','#b99f7c','#c3ab87','#ccb591','#d5bf9b','#decba9']
    p=Pixel('Fine sandstone: same warm buff family as the existing sandstone, fine coherent grain bands and subtle short laminae; no coarse pits or dressed-brick joints.',16,True)
    p.rect((0,0,15,15),c[3])
    p.poly([(0,1),(5,2),(10,1),(15,2),(15,4),(10,3),(5,4),(0,3)],c[4]);p.poly([(0,7),(4,6),(9,7),(15,6),(15,8),(9,9),(4,8),(0,9)],c[2]);p.poly([(0,12),(5,11),(11,12),(15,11),(15,13),(10,14),(5,13),(0,14)],c[4])
    for points in [[(1,5),(4,5)],[(8,4),(11,4)],[(12,10),(14,10)],[(2,10),(5,10)],[(7,14),(9,14)],[(6,0),(8,0)]]:p.line(points,c[2])
    for points in [[(1,2),(3,2)],[(8,2),(9,2)],[(6,7),(8,7)],[(11,12),(13,12)],[(3,13),(5,13)],[(12,5),(13,5)]]:p.line(points,c[5])
    for x,y in [(2,4),(7,5),(12,2),(5,9),(10,10),(1,12),(14,14),(8,12),(11,7),(4,1)]:p.dot(x,y,c[4])
    p.dot(5,5,c[1]);p.dot(13,9,c[1]);p.dot(3,11,c[5])
    for y in range(16):p.dot(15,y,p.im.getpixel((0,y)))
    for x in range(16):p.dot(x,15,p.im.getpixel((x,0)))
    return p

def texture_names(name):return [name]+[name+'_'+host for host in HOSTS[name][1:]]
def block_designs():
    result={'halite_ore':halite(),'fine_sandstone':fine_sandstone()}
    for name,hosts in HOSTS.items():
        for index,host in enumerate(hosts):result[name if index==0 else name+'_'+host]=ore(name,host)
    result.update({'vanilla_'+name:vanilla(name) for name in NATIVE})
    for p in result.values():p.pixel_source='scripts/pixel_art/ore_revision.py'
    return result
