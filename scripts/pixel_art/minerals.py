"""Native-coordinate 32px mineral specimens and 16px geological textures.

All planes, cleavage edges, veins and bedding are deliberately placed. No noise,
resampling, filters, image input or generated-image conversion is used.
"""
from pixel_art.realistic_items import Pixel,CLAY,FIRED

PALETTES={
 'cassiterite':['#211b19','#382a24','#554031','#775c41','#9f8053','#c2aa79','#e0cfa2'],
 'galena':['#20252b','#363d49','#535c6b','#737e8c','#939eaa','#bac5cd','#e4e9e7'],
 'sphalerite':['#251c17','#443025','#68462b','#906134','#b88743','#d5b16b','#edd7a1'],
 'halite':['#7c6059','#a7847c','#c6a39a','#ddc0b6','#ecd5ca','#f5e8dc','#fff9ee'],
 'cinnabar':['#321d20','#562326','#802d2c','#a93d33','#ca5844','#e58b62','#f2c59b'],
 'ruby':['#321820','#571d2b','#85283d','#b23b55','#d9637a','#ec9ba4','#f9d1c9'],
 'sapphire':['#142137','#203457','#2f5085','#3d70ab','#659bc7','#a0c5df','#dfedf0'],
 'garnet':['#291a1c','#4b2425','#72312d','#984734','#b86b4b','#d69a70','#edd0a7'],
 'opal':['#454a4b','#6b7777','#93a9a6','#b4c7bd','#d0dbcd','#e7e9d8','#fff8e7'],
 'quartz':['#514a4a','#787071','#9e9694','#bbb6b0','#d8d4ca','#eae7dc','#fbf8ec'],
}

def specimen(name):
    c=PALETTES[name];p=Pixel(name+': authored crystal cleavage, shadow planes and small mineral highlights.')
    if name in ('galena','halite'):
        # Three intergrown cubes; metallic lead-grey or pale pink transparent salt.
        for x,y,w in [(4,12,13),(15,7,12),(15,20,10)]:
            p.poly([(x,y),(x+5,y-4),(x+w,y-2),(x+w,y+9),(x+7,y+13),(x,y+10)],c[0])
            p.poly([(x+1,y),(x+5,y-3),(x+w-1,y-2),(x+7,y+2)],c[4])
            p.poly([(x+1,y+1),(x+7,y+3),(x+7,y+11),(x+1,y+9)],c[2])
            p.poly([(x+8,y+3),(x+w-1,y),(x+w-1,y+8),(x+8,y+10)],c[1])
            p.line([(x+2,y),(x+6,y-2),(x+w-2,y-1)],c[6]);p.line([(x+7,y+3),(x+7,y+9)],c[5])
            if name=='galena':p.line([(x+2,y+4),(x+5,y+5)],c[3]);p.line([(x+9,y+3),(x+9,y+7)],c[3])
            else:p.line([(x+3,y+3),(x+5,y+4),(x+5,y+8)],c[5]);p.dot(x+4,y+5,c[6])
    elif name=='cassiterite':
        for x,y in [(5,12),(13,5),(19,15)]:
            p.poly([(x,y+4),(x+3,y),(x+8,y+2),(x+9,y+11),(x+5,y+14),(x,y+11)],c[0])
            p.poly([(x+1,y+4),(x+3,y+1),(x+5,y+4),(x+5,y+12),(x+1,y+10)],c[3])
            p.poly([(x+6,y+4),(x+8,y+3),(x+8,y+10),(x+6,y+12)],c[1])
            p.line([(x+2,y+4),(x+3,y+2),(x+4,y+4)],c[5]);p.line([(x+2,y+6),(x+2,y+10)],c[4])
        p.line([(16,7),(17,9),(17,14)],c[6])
    else:
        p.poly([(3,21),(4,13),(11,7),(18,4),(26,9),(29,17),(25,27),(14,29),(6,26)],c[0])
        p.poly([(5,20),(6,14),(12,9),(17,7),(23,10),(20,17),(12,22)],c[3])
        p.poly([(12,23),(21,17),(25,11),(27,17),(23,25),(15,27)],c[1])
        p.poly([(7,14),(12,10),(15,10),(12,16),(6,20)],c[4])
        p.poly([(15,10),(18,6),(23,10),(20,14)],c[2])
        p.line([(7,14),(11,11),(14,11)],c[5]);p.line([(12,23),(16,20),(19,19)],c[4]);p.dot(11,12,c[6])
        p.line([(5,22),(10,25),(14,27)],c[2]);p.line([(21,21),(24,18),(25,15)],c[3])
        if name=='cinnabar':
            p.poly([(4,21),(8,24),(14,24),(17,28),(12,29),(6,26)],'#716e65');p.line([(6,24),(10,25)],'#aba18a')
        else:
            p.line([(17,9),(19,10),(18,14)],c[5]);p.line([(22,20),(24,17)],c[6])
    return p

def gem(name,cut=False):
    c=PALETTES[name];p=Pixel(('Cut ' if cut else 'Rough ')+name+': distinct natural habit, authored light planes; no automatic dithering.')
    if cut:
        p.poly([(7,7),(22,5),(28,12),(25,23),(15,29),(5,21),(3,13)],c[0])
        p.poly([(8,8),(21,7),(25,12),(21,16),(11,16),(6,13)],c[4])
        p.poly([(10,10),(20,9),(22,12),(19,14),(12,14),(8,12)],c[3])
        p.poly([(5,14),(11,18),(15,26),(7,21)],c[2]);p.poly([(12,18),(21,18),(16,26)],c[1])
        p.poly([(23,15),(26,13),(23,22),(18,26)],c[3]);p.line([(7,9),(11,7),(20,6)],c[6]);p.line([(6,14),(10,16)],c[5]);p.line([(23,9),(25,12)],c[5])
        p.line([(11,17),(21,17)],c[5]);p.dot(7,9,c[6])
    elif name in ('ruby','sapphire'):
        p.poly([(7,8),(16,3),(24,7),(26,23),(18,29),(8,25),(5,14)],c[0])
        p.poly([(8,9),(16,5),(22,8),(17,12),(9,12)],c[4]);p.poly([(8,13),(17,14),(18,26),(10,23)],c[2])
        p.poly([(18,13),(23,9),(24,22),(19,26)],c[1]);p.line([(9,10),(16,6),(20,8)],c[5]);p.line([(10,14),(11,21)],c[3]);p.line([(20,15),(22,14)],c[4]);p.dot(15,7,c[6])
        # Broken base/cleavage distinguishes this from the polished counterpart.
        p.poly([(7,22),(11,20),(16,24),(13,27),(8,25)],c[3]);p.line([(11,21),(13,23)],c[5])
    elif name=='garnet':
        p.poly([(8,6),(20,4),(27,13),(25,24),(14,29),(5,22),(3,12)],c[0]);p.poly([(9,7),(19,6),(22,12),(15,16),(8,12)],c[4])
        p.poly([(6,14),(14,18),(14,26),(7,21)],c[2]);p.poly([(16,18),(24,14),(23,22),(16,26)],c[1]);p.poly([(20,6),(25,13),(23,12)],c[3]);p.line([(9,8),(14,6),(18,7)],c[5]);p.line([(6,14),(8,17),(11,18)],c[3]);p.dot(10,8,c[6])
    else:
        p.poly([(7,9),(16,4),(24,7),(28,17),(25,25),(16,29),(7,26),(3,18)],c[0]);p.poly([(8,10),(16,6),(23,9),(25,18),(21,25),(13,26),(6,20),(5,15)],c[3])
        p.poly([(9,10),(16,7),(21,10),(18,14),(9,17),(6,16)],c[5]);p.poly([(15,18),(24,14),(25,19),(21,24),(14,25)],c[2]);p.line([(9,11),(13,8),(17,8)],c[6])
    if name=='opal':
        # Discrete play-of-colour patches, confined inside the silica planes.
        for a,b,col in [((10,12),(13,11),'#7bafb5'),((16,20),(19,19),'#a6b77a'),((20,12),(22,13),'#bd9ba4'),((10,21),(12,22),'#a6b77a')]:p.line([a,b],col)
    return p

def powder(name,colors=None):
    colors=colors or {'ash':['#383936','#55584f','#76796b','#9b9d8c','#bec0ab'],
            'limestone_powder':['#736b56','#a59b80','#c9bea2','#e1d8bf','#f5edda'],
            'glass_batch':['#827859','#aaa078','#ccc499','#e1d9b6','#f7eed0']}[name]
    p=Pixel(name+': fine overlapping powder banks, grouped grains and sheltered troughs.')
    p.poly([(2,25),(6,19),(13,13),(18,12),(23,18),(29,24),(28,27),(18,29),(6,28)],colors[0]);p.poly([(4,24),(9,19),(14,15),(18,14),(21,19),(26,24),(17,27),(7,26)],colors[2])
    p.poly([(9,20),(15,15),(18,15),(19,18),(15,21),(9,23)],colors[3]);p.poly([(17,24),(21,20),(25,24),(20,26)],colors[1]);p.line([(11,19),(15,16),(17,16)],colors[4]);p.line([(5,25),(9,26)],colors[1])
    for x,y in [(5,21),(7,24),(12,23),(20,23),(25,26),(29,28),(3,28)]:p.dot(x,y,colors[3])
    return p

def extra(name):
    if name in ('ash','limestone_powder','glass_batch'):return powder(name)
    c=['#34434b','#53666f','#7b9298','#a4b8b8','#d1ded7','#eef4e7'];p=Pixel(name+': manually shaded material planes at final 32px resolution.')
    if name=='zinc_nugget':
        p.poly([(5,20),(8,11),(17,7),(25,11),(28,21),(22,27),(12,28)],c[0]);p.poly([(8,19),(10,13),(18,9),(23,12),(19,18),(11,22)],c[2]);p.poly([(12,23),(21,18),(25,14),(26,20),(21,25),(14,26)],c[1]);p.line([(11,13),(18,10),(21,12)],c[4]);p.line([(10,15),(10,18)],c[3]);p.dot(17,11,c[5])
    elif name=='zinc_ingot':
        p.poly([(3,18),(10,8),(25,6),(29,12),(27,23),(11,28),(3,24)],c[0]);p.poly([(5,18),(11,10),(24,8),(27,12),(12,23)],c[3]);p.poly([(5,20),(12,25),(26,16),(25,22),(12,26),(5,23)],c[1]);p.poly([(14,20),(27,13),(26,19),(14,25)],c[2]);p.line([(9,15),(12,11),(23,9)],c[4]);p.line([(12,24),(23,18)],c[3]);p.dot(13,11,c[5])
    elif name=='mercury_bottle':
        glass=['#344e58','#607c83','#a5c2c4','#d6e4dd']
        p.rect((12,3,20,8),glass[0]);p.rect((14,4,18,9),glass[2]);p.rect((11,2,21,4),'#6d4e31');p.line([(12,2),(20,2)],'#c29d63')
        p.poly([(12,9),(20,9),(21,12),(26,16),(26,26),(22,30),(10,30),(6,26),(6,16),(11,12)],glass[0]);p.poly([(12,11),(20,11),(21,14),(24,17),(24,25),(21,28),(11,28),(8,25),(8,17),(11,14)],glass[1])
        p.poly([(9,20),(14,18),(22,19),(24,21),(24,25),(21,28),(11,28),(9,25)],c[1]);p.poly([(9,21),(14,19),(22,20),(23,22),(15,23)],c[4]);p.line([(10,25),(14,27),(21,27)],c[2]);p.line([(10,16),(10,19)],glass[3]);p.dot(14,12,glass[3]);p.line([(16,20),(21,20)],c[5])
    elif name=='whetstone':
        c=['#514b3f','#766e5a','#9b9175','#b9ae8d','#d8cba5','#e8ddbc']
        p.poly([(3,22),(19,6),(27,9),(29,16),(12,31),(4,28)],c[0]);p.poly([(4,22),(20,8),(26,10),(26,15),(11,28),(5,26)],c[3]);p.poly([(12,28),(27,14),(27,17),(13,30)],c[1]);p.line([(5,22),(20,9),(24,10)],c[4]);p.line([(10,23),(21,13)],c[2]);p.line([(12,24),(24,14)],c[2]);p.dot(20,10,c[5])
    elif name=='metal_distiller':
        c=FIRED
        p.poly([(1,17),(4,12),(6,11),(6,7),(12,7),(12,11),(16,14),(18,21),(15,28),(5,28),(1,24)],c[0]);p.poly([(3,17),(6,13),(8,12),(8,9),(10,9),(10,13),(14,15),(16,21),(13,26),(6,26),(3,23)],c[3]);p.poly([(12,15),(15,18),(16,23),(13,26),(10,26),(12,22)],c[1]);p.line([(4,17),(7,14),(9,14)],c[5]);p.line([(4,22),(6,24),(9,25)],c[4])
        p.poly([(13,11),(20,12),(25,17),(26,22),(23,24),(22,19),(18,16),(13,15)],c[0]);p.line([(14,12),(19,13),(23,17),(24,21)],c[4],2);p.line([(15,12),(19,13),(22,16)],c[6])
        p.oval((19,21,31,30),c[0]);p.oval((20,21,30,27),c[4]);p.oval((22,23,28,26),c[0]);p.line([(21,27),(24,29),(28,28)],c[2])
    else:raise ValueError(name)
    return p

HOST={
 'granite':['#665952','#81716a','#a38f7e','#b9a58d'],
 'limestone':['#8f846c','#ac9e81','#c9b99a','#dccdac'],
 'hornfels':['#403a39','#595150','#726865','#918177'],
 'basalt':['#30373a','#454e52','#5c6669','#788184'],
 'sandstone':['#9b7d55','#b7996a','#ceb38a','#e2caa2'],
}

def block(name):
    if name.startswith('distiller_'):
        p=Pixel('Continuous fired ceramic bands, hand-placed fissures and clay glaze.',16,True);c=FIRED
        p.rect((0,0,15,15),c[2] if name.endswith('clay') else c[0]);p.rect((1,2,14,4),c[3] if name.endswith('clay') else c[1]);p.rect((1,10,14,12),c[1] if name.endswith('clay') else c[0]);p.line([(2,7),(4,6),(8,7)],c[4] if name.endswith('clay') else c[2]);p.line([(12,6),(11,8),(12,10)],c[0]);return p
    mineral=name.removesuffix('_ore').removesuffix('_vein')
    host={'cassiterite':'granite','quartz':'granite','galena':'limestone','sphalerite':'limestone','halite':'limestone','cinnabar':'basalt','ruby':'hornfels','garnet':'hornfels','sapphire':'basalt','opal':'sandstone','fine_sandstone':'sandstone'}[mineral]
    c=HOST[host];p=Pixel(name+': coherent host-rock bedding and authored mineral clusters; matching tile edges.',16,True)
    p.rect((0,0,15,15),c[1]);p.poly([(1,3),(6,1),(13,2),(14,5),(8,6),(2,5)],c[2]);p.poly([(1,10),(6,8),(14,9),(14,13),(7,14),(1,13)],c[0]);p.line([(2,12),(7,11),(12,12)],c[1]);p.line([(3,3),(7,2),(11,3)],c[3])
    if name=='fine_sandstone':
        for pts in [[(1,5),(7,6),(14,5)],[(1,8),(6,9),(14,8)],[(1,12),(7,13),(14,12)]]:p.line(pts,c[2])
        for x,y in [(3,7),(8,4),(11,10),(5,11),(12,6)]:p.dot(x,y,c[3])
        return p
    m=PALETTES[mineral]
    if mineral=='halite':
        for y in [4,10]:p.rect((1,y,14,y+2),m[3]);p.line([(1,y),(14,y)],m[5]);p.line([(5,y+1),(7,y+2)],m[1])
    elif mineral in ('galena','sphalerite'):
        p.line([(2,13),(6,9),(9,7),(13,2)],m[0],3)
        for x,y in [(3,10),(7,7),(10,3)]:
            p.rect((x,y,x+3,y+3),m[1]);p.rect((x,y,x+2,y+1),m[4]);p.line([(x,y),(x+2,y)],m[6]);p.dot(x+2,y+2,m[3])
    elif mineral in ('ruby','sapphire','garnet','opal'):
        for x,y in [(3,8),(10,3)]:
            p.poly([(x,y+1),(x+2,y),(x+4,y+2),(x+3,y+5),(x,y+4)],m[0]);p.poly([(x+1,y+1),(x+2,y+1),(x+3,y+2),(x+1,y+3)],m[4]);p.line([(x+1,y+1),(x+2,y+1)],m[6]);p.dot(x+2,y+4,m[2])
        if mineral=='opal':p.dot(5,10,'#7bafb5');p.dot(12,5,'#bd9ba4')
    else:
        p.line([(2,12),(5,10),(7,6),(10,5),(13,2)],m[0],3);p.line([(2,12),(5,10),(7,6),(10,5),(13,2)],m[3])
        for x,y in [(4,9),(7,5),(10,3)]:p.line([(x,y+2),(x,y),(x+2,y-1)],m[5]);p.dot(x+1,y,m[2])
    return p

def item_designs():
    result={name:specimen(name) for name in ['cassiterite','galena','sphalerite','halite','cinnabar']}
    for name in ['ruby','sapphire','garnet','opal']:result.update({name:gem(name,True),'rough_'+name:gem(name)})
    for name in ['zinc_nugget','zinc_ingot','mercury_bottle','ash','limestone_powder','glass_batch','whetstone','metal_distiller']:result[name]=extra(name)
    result['sugar'] = powder('sugar', ['#352419','#503324','#6c452d','#8c5e39','#ac7849'])
    return result

def block_designs():return {name:block(name) for name in [*[k+'_ore' for k in ['cassiterite','galena','sphalerite','halite','cinnabar','ruby','sapphire','garnet','opal']],'quartz_vein','fine_sandstone','distiller_clay','distiller_inner']}
