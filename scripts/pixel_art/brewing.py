"""Final-coordinate pixel art: wild botanical structures, clay and hammered copper.
No imported images, noise, scaling, interpolation or generated image input.
"""
from pixel_art.realistic_items import Pixel,FIRED,WOOD,CORD
GREEN=['#192c20','#2d4830','#456537','#648148','#91a465','#bcc388']
GOLD=['#544029','#7a5c32','#a17b40','#c39d59','#dfc27f','#f0dfab']
COPPER=['#392820','#62402d','#905635','#b87649','#d89a63','#efc08b']
GLASS=['#263b3a','#466460','#73958b','#a5c6b7','#e0ece1']
LIQUID={'emmer_wort':['#785029','#a87c39','#cfac60'],'emmer_beer':['#765027','#b17d33','#dfb45c'],
 'mead':['#8c642f','#c59b47','#e8cc78'],'neutral_spirit':['#76938a','#a4bdb0','#d3e0d4'],
 'stimulant_liquor':['#60362b','#984e35','#c7814c'],'restorative_liquor':['#343f2c','#657746','#9fa45f'],
 'ultimate_potion':['#44344e','#735571','#ae879e']}
def bottle(name):
    p=Pixel('Glass flask with narrow mouth, cork, liquid meniscus and small discrete reflections.');c=GLASS;l=LIQUID[name]
    p.poly([(11,3),(20,3),(20,11),(25,15),(27,22),(25,29),(7,29),(5,22),(7,15),(11,11)],c[0])
    p.poly([(12,5),(19,5),(19,12),(23,16),(25,22),(23,27),(9,27),(7,22),(9,16),(12,12)],c[1])
    p.poly([(9,17),(23,17),(25,22),(23,27),(9,27),(7,22)],l[0]);p.poly([(10,18),(22,18),(23,22),(21,25),(10,25),(9,22)],l[1])
    p.line([(10,17),(21,17)],l[2]);p.line([(9,19),(9,22),(10,24)],c[3]);p.line([(7,22),(8,25),(10,27)],c[2]);p.line([(13,6),(13,11)],c[4]);p.dot(10,16,c[4]);p.line([(22,20),(23,23)],l[2])
    p.rect((11,2,20,5),WOOD[1]);p.rect((12,2,18,3),WOOD[4]);p.line([(13,4),(17,4)],WOOD[2]);return p
def leaves(name,kind):
    p=Pixel('Hand-authored botanical sprig: arranged leaves, branching stems and central veins.');g=GREEN
    p.line([(9,29),(16,15),(20,4)],WOOD[1],2);p.line([(9,28),(16,14),(20,4)],g[3])
    pairs=[([(15,18),(7,16),(3,11),(9,10),(16,15)],[(16,20),(22,20),(29,14),(23,12),(17,16)]),
           ([(18,11),(10,9),(7,4),(14,4),(19,8)],[(19,12),(26,11),(29,7),(24,6),(20,8)])]
    for left,right in pairs:
        for poly in [left,right]:p.poly(poly,g[0]);p.poly([(x,y-1) for x,y in poly[1:-1]],g[2])
    p.line([(5,12),(10,13),(15,16)],g[4]);p.line([(19,17),(24,15),(27,15)],g[3]);p.line([(10,5),(14,6),(18,9)],g[4]);p.line([(21,9),(25,8)],g[3])
    if kind=='tea':
        p.line([(18,5),(18,1),(21,0),(23,3),(20,6)],g[4]);p.dot(19,2,g[5]);p.dot(7,11,g[3])
    if kind=='coca':p.line([(5,13),(9,15),(13,16)],g[1]);p.line([(20,18),(24,17),(27,15)],g[4])
    return p
def grain(name):
    p=Pixel('Emmer glumes and elongated paired kernels, with authored crease and sprout radicle.');g=GOLD
    if name=='emmer_seeds':points=[(4,19),(11,11),(20,18),(21,6)]
    else:points=[(4,19),(10,11),(18,18),(20,6),(11,23)]
    for x,y in points:
        p.poly([(x,y+3),(x+1,y),(x+4,y-2),(x+7,y),(x+6,y+5),(x+3,y+8),(x,y+6)],g[0]);p.poly([(x+1,y+3),(x+2,y),(x+4,y-1),(x+5,y),(x+4,y+5),(x+2,y+6)],g[3]);p.line([(x+3,y+1),(x+2,y+4)],g[1]);p.dot(x+4,y,g[5])
    if name=='sprouted_emmer':
        for x,y in [(6,27),(16,19),(25,13)]:p.line([(x,y),(x-1,y+2),(x+2,y+3)],'#d4d2ad');p.dot(x+2,y+3,GREEN[3])
    if name=='emmer_malt':
        p.line([(5,23),(7,20),(9,20)],g[1]);p.line([(20,24),(22,21)],g[1]);p.line([(22,9),(24,8)],g[2])
    return p
def ginseng():
    p=Pixel('Branched pale ginseng root with fine rootlets and cut crown.');c=['#4a3a27','#786040','#a98c5d','#c7af7d','#e3cfa0','#f2e5bd']
    p.poly([(12,6),(18,4),(22,8),(21,17),(19,20),(25,27),(23,29),(18,25),(16,20),(12,28),(8,30),(7,28),(11,19),(8,14),(9,9)],c[0]);p.poly([(13,7),(18,6),(20,9),(18,18),(15,20),(12,26),(10,27),(13,17),(11,13)],c[3]);p.line([(13,9),(13,14),(15,17)],c[5]);p.line([(18,19),(22,26)],c[2]);p.line([(10,25),(6,26),(4,29)],c[2]);p.line([(23,26),(28,28),(29,27)],c[2]);p.line([(11,11),(17,11)],c[2]);p.line([(11,14),(17,14)],c[2]);p.line([(14,6),(15,2),(19,1)],GREEN[2],2);return p
def bark():
    p=Pixel('Two curling strips of willow bark with longitudinal fissures and pale inner cambium.');c=WOOD
    for dx,dy in [(0,0),(11,-4)]:
        p.poly([(3+dx,10+dy),(8+dx,6+dy),(15+dx,8+dy),(16+dx,23+dy),(11+dx,29+dy),(4+dx,27+dy)],c[0]);p.poly([(5+dx,11+dy),(9+dx,8+dy),(13+dx,9+dy),(14+dx,22+dy),(10+dx,26+dy),(6+dx,25+dy)],c[3]);p.line([(6+dx,12+dy),(8+dx,17+dy),(7+dx,24+dy)],c[1]);p.line([(11+dx,11+dy),(10+dx,17+dy),(12+dx,21+dy)],c[5]);p.poly([(11+dx,26+dy),(14+dx,23+dy),(14+dx,26+dy),(11+dx,28+dy)],CORD[3])
    return p
def chili():
    p=Pixel('Small wild red chili fruits with calyces and branching stems.');r=['#421f1b','#762d24','#a6472e','#cc6b3b','#e8985a'];g=GREEN
    for x,y in [(4,14),(14,6),(21,16)]:
        p.poly([(x,y+2),(x+3,y),(x+6,y+1),(x+7,y+6),(x+5,y+11),(x+2,y+13),(x+2,y+8),(x,y+5)],r[0]);p.poly([(x+1,y+3),(x+3,y+1),(x+5,y+2),(x+5,y+7),(x+3,y+10),(x+3,y+6)],r[2]);p.line([(x+2,y+3),(x+3,y+5)],r[4]);p.line([(x+1,y+1),(x+3,y),(x+6,y+1)],g[2]);p.line([(x+3,y),(x+4,y-4)],g[3])
    return p
def plant(name,size=16):
    p=Pixel('Native-size wild botanical silhouette and explicit leaf/stem/fruit pixels.',size);g=GREEN;n=size
    if name in ('wild_emmer',) or name.startswith('emmer_stage_'):
        age=int(name[-1]) if name.startswith('emmer_stage_') else 7;c=GOLD if age>=5 else g
        for x,y in [(3,n-3),(7,n-1),(12,n-2)]:
            height=3+age;p.line([(x,y),(x+1,max(1,y-height))],c[1]);p.line([(x,y-3),(x-2,y-6)],g[2]);p.line([(x,y-2),(x+3,y-5)],g[3])
            if age>=3:
                top=max(1,y-height)
                for k in range(3):p.line([(x,top+k*2),(x-1,top+k*2-1)],c[3]);p.dot(x+1,top+k*2,c[4])
        return p
    for x,y in [(4,n-3),(8,n-1),(11,n-4)]:
        p.line([(x,y),(8,3)],g[1]);p.line([(x,y-3),(x-3,y-5),(x-2,y-6),(x+1,y-4)],g[2]);p.line([(x,y-5),(x+3,y-7),(x+4,y-6)],g[3]);p.dot(x+2,y-6,g[4])
    if name=='wild_chili':
        for x,y in [(4,7),(10,8),(7,11)]:p.line([(x,y),(x,y+2)],'#a6472e');p.dot(x,y,'#dd8350')
    if name=='wild_ginseng':
        for x,y in [(6,3),(8,2),(10,3)]:p.dot(x,y,'#aa4938')
    return p
def vessel(name,size=32):
    p=Pixel('Native 32px ceramic vessel or copper alembic, with enclosed boiler, pipe and cooling tub.');c=COPPER if name=='copper_still' else FIRED
    if name=='fermentation_vat':
        p.poly([(4,8),(9,4),(24,4),(29,8),(27,25),(23,29),(9,29),(5,25)],c[0]);p.poly([(6,10),(10,7),(23,7),(27,10),(25,24),(21,27),(11,27),(7,24)],c[3]);p.poly([(20,10),(26,9),(24,24),(21,26),(18,26)],c[1]);p.oval((3,5,29,13),c[1]);p.oval((4,5,28,11),c[4]);p.line([(8,7),(23,7)],c[5]);p.rect((13,2,20,6),c[0]);p.rect((14,2,19,4),c[3]);p.line([(8,16),(25,16)],CORD[0],2);p.line([(8,15),(24,15)],CORD[2]);p.line([(7,20),(8,24),(11,25)],c[4])
    else:
        p.poly([(2,17),(5,12),(8,10),(8,5),(14,5),(14,10),(18,14),(19,24),(15,29),(5,29),(1,24)],c[0]);p.poly([(4,17),(8,13),(10,11),(10,7),(12,7),(12,12),(16,15),(17,23),(14,27),(6,27),(3,23)],c[3]);p.poly([(14,15),(17,18),(17,24),(13,27),(10,27),(12,22)],c[1]);p.line([(5,17),(7,15),(9,15)],c[5]);p.line([(14,8),(20,9),(24,14),(25,22)],c[0],4);p.line([(14,7),(20,8),(25,14),(25,22)],c[3],2);p.line([(15,7),(20,8),(23,12)],c[5]);p.oval((20,22,31,30),c[0]);p.oval((21,22,30,27),c[2]);p.oval((23,23,28,25),GLASS[1]);p.line([(21,27),(24,29),(29,28)],c[3])
    return p
def tree_icon(name):
    p=Pixel('Willow branch with narrow hanging leaflets, or textured timber.');g=GREEN
    if name=='willow_log':
        p.poly([(5,9),(18,2),(28,8),(28,23),(15,30),(5,24)],WOOD[0]);p.poly([(6,10),(15,15),(15,28),(6,23)],WOOD[2]);p.poly([(16,15),(27,9),(27,22),(16,28)],WOOD[1]);p.poly([(7,9),(18,4),(26,8),(15,13)],WOOD[5]);p.line([(8,13),(10,19),(9,23)],WOOD[4]);p.line([(20,15),(21,20),(19,24)],WOOD[3]);p.line([(11,9),(18,6),(22,8),(16,11),(13,10)],WOOD[2])
    else:
        p.line([(4,4),(13,8),(22,9),(29,13)],WOOD[2],2)
        for x,y in [(7,6),(12,8),(18,9),(24,10)]:
            p.line([(x,y),(x+1,y+12)],g[1]);p.poly([(x,y+2),(x-3,y+6),(x-2,y+11),(x,y+8)],g[2]);p.poly([(x+1,y+5),(x+4,y+9),(x+2,y+15),(x,y+10)],g[3]);p.line([(x+2,y+8),(x+2,y+12)],g[4])
    return p
def block(name):
    if name in ['wild_emmer','wild_chili','tea_bush','coca_bush','wild_ginseng'] or name.startswith('emmer_stage_'):return plant(name)
    p=Pixel('Tile edges and grain are directly authored at integer coordinates.',16,True)
    if name=='willow_leaves':
        p.tileable=False
        for x,y in [(1,0),(6,1),(11,0),(2,8),(8,9),(13,8)]:
            p.line([(x,y),(x+1,y+6)],GREEN[0]);p.poly([(x+1,y),(x+3,y+2),(x+1,y+6),(x,y+3)],GREEN[2]);p.line([(x+1,y+1),(x+1,y+4)],GREEN[3])
        return p
    c=COPPER if name.startswith('still_') else WOOD if name.startswith('willow_') else FIRED
    p.rect((0,0,15,15),c[1])
    if name=='willow_top':
        p.rect((1,1,14,14),c[4]);p.rect((3,3,12,12),c[2]);p.rect((4,4,11,11),c[4]);p.rect((6,6,9,9),c[2]);p.dot(8,8,c[5])
    elif name in ('willow_log','willow_stripped'):
        if name=='willow_stripped':p.rect((1,1,14,14),c[4])
        for x in [2,6,11]:p.line([(x,1),(x+1,5),(x,9),(x+1,14)],c[0] if name=='willow_log' else c[2]);p.line([(x+2,2),(x+2,7),(x+3,12)],c[3] if name=='willow_log' else c[5])
    elif name=='vat_lid':
        p.rect((1,1,14,14),c[3]);p.rect((3,3,12,12),c[1]);p.rect((4,4,11,11),c[3]);p.line([(4,7),(11,7)],c[4]);p.line([(5,10),(10,10)],c[2])
    elif name=='still_dark':
        p.rect((1,1,14,14),c[0]);p.line([(1,4),(14,4)],c[2]);p.line([(2,12),(13,12)],c[2]);p.line([(5,7),(9,7)],c[1])
    else:
        p.rect((1,1,14,14),c[2]);p.rect((1,3,14,4),c[3]);p.line([(2,11),(7,10),(13,11)],c[1]);p.line([(3,6),(6,5),(9,6)],c[4]);p.line([(10,7),(12,8),(11,10)],c[0]);p.dot(4,5,c[5])
    return p
def item_designs():
    result={n:bottle(n) for n in LIQUID}
    result.update({n:grain(n) for n in ['emmer_seeds','emmer_grain','sprouted_emmer','emmer_malt']})
    result.update(tea_leaves=leaves('tea','tea'),coca_leaves=leaves('coca','coca'),ginseng=ginseng(),willow_bark=bark(),chili=chili())
    for n in ['fermentation_vat','copper_still']:result[n]=vessel(n)
    for name in ['wild_emmer','wild_chili','tea_bush','coca_bush','wild_ginseng']:
        if name=='wild_emmer':
            p=Pixel('Mature wild emmer stalks and paired awned spikelets.');c=GOLD
            for x,y in [(6,28),(15,31),(24,27)]:
                p.line([(x,y),(x+1,y-23)],c[1],2);p.line([(x,y-8),(x-4,y-14)],GREEN[3]);p.line([(x,y-11),(x+5,y-18)],GREEN[2])
                for k in range(5):p.line([(x,y-23+k*2),(x-2,y-24+k*2)],c[3],2);p.line([(x+1,y-23+k*2),(x+3,y-25+k*2)],c[4])
            result[name]=p
        else:result[name]=ginseng() if name=='wild_ginseng' else chili() if name=='wild_chili' else leaves(name,'tea' if name=='tea_bush' else 'coca')
    result.update({n:tree_icon(n) for n in ['willow_log','willow_leaves']})
    for kind in ['water','mash','beer','mead']:result['pot_'+kind]=filled_pot(kind)
    result['glass_bottle']=empty_glass()
    from pixel_art.brewing_revision import item_overrides
    result.update(item_overrides())
    for p in result.values():p.pixel_source='scripts/pixel_art/brewing.py'
    for name in item_overrides():result[name].pixel_source='scripts/pixel_art/brewing_revision.py'
    from pixel_art.foliage_revision import item_overrides as foliage_items
    result.update(foliage_items())
    from pixel_art.bark_revision import item_overrides as bark_items
    result.update(bark_items())
    return result
def block_designs():
    names=['wild_emmer','wild_chili','tea_bush','coca_bush','wild_ginseng']+[f'emmer_stage_{i}' for i in range(8)]+['willow_log','willow_stripped','willow_top','willow_leaves','vat_clay','vat_lid','still_copper','still_dark']
    result={n:block(n) for n in names}
    p=result['emmer_stage_0']=Pixel('Whole emmer kernels broadcast directly over the soil, before germination.',16)
    for x,y in [(2,13),(5,11),(9,14),(12,11),(7,13),(11,15)]:p.line([(x,y),(x+1,y-1)],GOLD[2]);p.dot(x,y-1,GOLD[4])
    for kind in ['beer','mead']:
        c=LIQUID['emmer_beer' if kind=='beer' else 'mead'];p=Pixel('Static liquor surface and window, without flowing fluid.',16,True);p.rect((0,0,15,15),c[0]);p.rect((1,3,14,11),c[1]);p.line([(3,5),(7,4),(11,5)],c[2]);result['liquor_'+kind]=p
    from pixel_art.brewing_revision import block_overrides
    result.update(block_overrides())
    from pixel_art.foliage_revision import refine_blocks
    refine_blocks(result)
    from pixel_art.bark_revision import block_overrides as bark_blocks
    result.update(bark_blocks())
    for p in result.values():
        if not hasattr(p,'pixel_source'):p.pixel_source='scripts/pixel_art/brewing.py'
    return result

def empty_glass():
    # Exactly the mercury bottle's glass/cork coordinate drawing, omitting only its three metal fill planes.
    p=Pixel('Existing mercury bottle shell, with the mercury removed.');g=['#344e58','#607c83','#a5c2c4','#d6e4dd']
    p.rect((12,3,20,8),g[0]);p.rect((14,4,18,9),g[2]);p.rect((11,2,21,4),'#6d4e31');p.line([(12,2),(20,2)],'#c29d63')
    p.poly([(12,9),(20,9),(21,12),(26,16),(26,26),(22,30),(10,30),(6,26),(6,16),(11,12)],g[0]);p.poly([(12,11),(20,11),(21,14),(24,17),(24,25),(21,28),(11,28),(8,25),(8,17),(11,14)],g[1])
    p.line([(10,16),(10,19)],g[3]);p.dot(14,12,g[3]);return p

def filled_pot(kind):
    p=Pixel('Fired clay pot and exposed water, crushed malt or fermented liquor.');c=FIRED
    p.poly([(5,10),(8,6),(24,6),(28,11),(26,25),(22,29),(10,29),(6,25)],c[0]);p.poly([(7,12),(10,9),(23,9),(26,12),(24,24),(21,27),(11,27),(8,24)],c[3]);p.poly([(21,11),(26,11),(24,25),(20,27),(17,26)],c[1])
    p.oval((4,5,28,14),c[4]);p.oval((6,7,26,12),c[0]);liquid=['#2f535a','#527d83','#9bbaba'] if kind=='water' else GOLD[1:4] if kind=='mash' else LIQUID['emmer_beer' if kind=='beer' else 'mead']
    p.oval((7,8,25,11),liquid[0]);p.line([(9,9),(22,9)],liquid[1]);p.line([(11,8),(17,8)],liquid[2]);p.line([(8,17),(9,23),(12,25)],c[4]);p.line([(8,12),(25,12)],c[5])
    if kind=='mash':
        for x,y in [(10,9),(14,10),(18,9),(22,10)]:p.dot(x,y,GOLD[5])
    return p

def effect_designs():
    """Native 18px HUD status sprites; distinct from 32px items and16px block tiles."""
    result={};dark='#345947';light='#d4ddaf';shade='#819968'
    p=Pixel('Attack cadence: two curved arrows and three short strike marks.',18)
    p.line([(2,8),(3,4),(6,2),(12,2),(15,5)],dark,3);p.line([(2,8),(3,4),(6,2),(12,2),(15,5)],light)
    p.poly([(12,5),(16,2),(16,7)],light);p.line([(15,10),(14,14),(11,16),(5,16),(2,13)],shade,2);p.poly([(1,10),(1,15),(5,12)],light)
    for x in [6,9,12]:p.line([(x,7),(x-1,11)],light)
    result['herbal_attack_speed']=p
    p=Pixel('Movement: bent running leg with short trailing strokes.',18)
    p.poly([(8,2),(12,2),(13,7),(10,10),(15,13),(16,16),(12,16),(8,12),(5,16),(1,16),(6,9),(7,6)],dark)
    p.poly([(9,3),(11,3),(11,7),(8,10),(13,14),(14,15),(12,15),(8,11),(4,15),(3,15),(7,9),(8,6)],light)
    for y in [3,6,9]:p.line([(1,y),(5,y)],shade)
    result['herbal_speed']=p
    p=Pixel('Strength: clenched fist and a wrapped wrist.',18)
    p.poly([(3,5),(5,2),(8,2),(9,4),(12,3),(15,5),(16,10),(13,13),(13,16),(6,16),(5,12),(2,9)],dark)
    p.poly([(4,5),(6,3),(7,3),(8,6),(10,4),(12,4),(14,6),(14,10),(11,12),(11,14),(7,14),(6,10),(4,9)],light)
    p.line([(7,7),(12,7)],shade);p.line([(7,10),(11,10)],shade);p.line([(6,15),(12,15)],shade)
    result['herbal_strength']=p
    p=Pixel('Deferred harm: hourglass with narrowing sand and a final lower deposit.',18)
    p.rect((3,1,14,3),dark);p.rect((3,14,14,16),dark);p.line([(4,3),(5,6),(8,9),(5,12),(4,14)],light);p.line([(13,3),(12,6),(9,9),(12,12),(13,14)],light)
    p.line([(6,5),(11,5)],shade);p.line([(7,6),(10,6)],light);p.line([(8,7),(9,7)],light);p.line([(8,10),(9,10)],light);p.line([(7,12),(10,12)],shade);p.line([(5,14),(12,14)],light)
    result['damage_delay']=p
    return result

def verify_effect_art(root):
    import json
    from PIL import Image
    grids=json.loads((root/'art/pixels/brewing-effects.json').read_text(encoding='utf-8'))
    for name,p in effect_designs().items():
        path=root/f'src/main/resources/assets/primitive_survival/textures/mob_effect/{name}.png'
        with Image.open(path) as im:
            assert im.size==(18,18) and im.tobytes()==p.im.tobytes(),name
            assert len(set(im.getdata()))<=8 and all(c[3] in (0,255) for c in im.getdata())
            assert path.read_bytes()==(root/f'art/effect-source/{name}.png').read_bytes()
            grid=grids[name]
            palette={s:tuple(bytes.fromhex(c[1:])) for s,c in grid['palette'].items()}
            assert all(im.getpixel((x,y))==palette[grid['rows'][y][x]] for y in range(18) for x in range(18))
