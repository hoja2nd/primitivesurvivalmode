"""Final32px rounded cast ingots/native nuggets with preserved metal reflections and16px worked-copper surfaces. No image input/resizer."""
from pixel_art.realistic_items import Pixel
from pixel_art.minerals import powder
# Hand-authored final32 rounded casting contour. Only this silhouette changes:
# the accepted 0.14.4 plane and reflection coordinates below stay fixed.
INGOT=[(5,5,20,22),(6,6,17,24),(7,7,14,25),(8,8,11,26),
       (9,9,8,27),(10,10,5,28),(11,11,3,29),(12,12,2,30),
       (13,18,1,30),(19,19,1,29),(20,20,1,28),(21,21,2,26),
       (22,22,3,23),(23,23,4,21),(24,24,5,18),(25,25,6,16),
       (26,26,7,13),(27,27,9,10)]
# Nugget silhouette remains exactly as previously approved.
NUGGET=[(10,11,16,19),(12,13,14,21),(14,15,12,21),(16,17,10,21),(18,19,8,21),(20,21,8,19),(22,23,10,15)]
PALETTES={
'copper':['#6d3421','#8a4129','#9c4529','#9c4e31','#c15a36','#e77c56','#fc9982','#fbc3b6'],
'gold':['#805324','#986324','#ac792c','#b78735','#c5973e','#d7ab4b','#f0cd70','#fff1b5'],
'iron':['#62696b','#7a8385','#919a9c','#9ea7a7','#b2babc','#cad1cd','#e0e3db','#f7f6e9'],
'tin':['#737b7a','#8a9490','#a0aaa4','#adb7b0','#c0cac1','#d4dcd1','#e7ecdf','#faf8e9'],
'lead':['#3d414b','#4d5360','#5a6272','#687383','#7c8798','#949faf','#b0b8c6','#cdd1db'],
'zinc':['#52656d','#657d85','#79939a','#89a4aa','#9fbac0','#b9cfd1','#d7e4e1','#f1f4eb'],
'bronze':['#644120','#81562a','#936332','#a16f38','#b78746','#cba562','#e4c78a','#f6e4b4'],
'brass':['#71602b','#8c7734','#a18b3f','#b39f4e','#c8b765','#d9cd8a','#ece3ad','#fff5d1'],
'netherite':['#111111','#271c1d','#31292a','#3c3232','#3b393b','#4d494d','#5a575a','#737173']}

def metal(kind,nugget=False):
    if not nugget:return ingot(kind)
    c=PALETTES[kind];spans=NUGGET
    p=Pixel('Native copper '+('nugget' if nugget else 'ingot')+' final32-coordinate silhouette and upper/side planes, shared exactly by every metal; '+kind+' material palette.')
    for y0,y1,x0,x1 in spans:p.rect((x0,y0,x1,y1),c[2])
    if nugget:
        p.poly([(10,18),(16,12),(19,12),(20,15),(17,19),(12,21),(9,20)],c[4]);p.poly([(13,17),(17,13),(20,13),(20,16),(16,19)],c[5]);p.poly([(11,21),(17,20),(20,18),(19,21),(15,23),(10,23),(8,21)],c[0]);p.poly([(13,20),(17,18),(18,20),(14,21)],c[3]);p.rect((14,14,15,17),c[6]);p.rect((16,16,17,17),c[7]);p.line([(10,18),(11,18)],c[6]);p.line([(18,12),(19,13)],c[6])
    # Paint is clipped only to this authored final-coordinate outline; no image is scaled.
    inside={(x,y) for y0,y1,x0,x1 in spans for y in range(y0,y1+1) for x in range(x0,x1+1)}
    for y in range(32):
        for x in range(32):
            if (x,y) not in inside:p.dot(x,y,(0,0,0,0))
    return p

def ingot(kind):
    c=PALETTES[kind]
    p=Pixel('Rounded tapered cast-ingot silhouette; accepted 0.14.4 plane and reflection positions unchanged, with only the outer rim following the new contour. '+kind+' palette.')
    for y0,y1,x0,x1 in INGOT:p.rect((x0,y0,x1,y1),c[2])
    # Keep every accepted plane/reflection coordinate below unchanged. Only
    # the casting contour and its exterior rim are revised.
    p.poly([(0,12),(21,4),(31,12),(9,21)],c[4])
    p.poly([(0,13),(9,21),(11,27),(0,21)],c[3])
    p.poly([(9,21),(31,12),(31,19),(11,27)],c[2])
    p.poly([(10,24),(30,16),(31,21),(11,28)],c[1])
    # Restrained top-plane reflections follow its long axis, not an inset outline.
    p.poly([(2,13),(20,6),(25,9),(8,18)],c[5])
    p.poly([(3,14),(21,7),(23,8),(5,16)],c[6])
    p.line([(8,12),(15,9)],c[7])
    p.line([(4,15),(6,16),(10,14)],c[5])
    # Native cast top bevel and a small dim reflection on the long side.
    p.line([(1,13),(9,21),(30,12)],c[5])
    p.line([(12,20),(25,14)],c[6])
    p.line([(22,17),(24,16)],c[3])
    p.line([(1,15),(1,18)],c[4]);p.dot(2,19,c[4])
    p.line([(9,22),(11,26)],c[2])
    # Top edges catch light along the new rounded rim; the bottom edge
    # stays dark, rather than adding the same heavy border around every face.
    inside={(x,y) for y0,y1,x0,x1 in INGOT for y in range(y0,y1+1) for x in range(x0,x1+1)}
    for x,y in inside:
        if (x,y+1) not in inside:p.dot(x,y,c[0] if y>=18 else c[2])
        elif (x,y-1) not in inside:p.dot(x,y,c[3] if x<=22 else c[2])
    for y in range(32):
        for x in range(32):
            if (x,y) not in inside:p.dot(x,y,(0,0,0,0))
    return p

def item_designs():
    d={name+'_ingot':metal(name) for name in PALETTES}
    d.update({name+'_nugget':metal(name,True) for name in ['copper','iron','gold','tin','lead','zinc','bronze']});d['iron_piece']=metal('iron',True)
    d['halite']=powder('limestone_powder',['#8d7470','#b09a8d','#d6c3b3','#ecdfce','#fff4e1']);d['halite'].note='Halite powder uses the exact common ash/limestone/glass-batch mound, grains and ridges with pale salt colors.'
    for design in d.values():design.pixel_source='scripts/pixel_art/distillation_revision.py'
    return d

def copper(dark=False):
    c=PALETTES['copper'];p=Pixel('Worked copper sheet: hand-placed planished facets, rolled seams, hammer dents, narrow polished ridges and rivet heads.',16)
    p.rect((0,0,15,15),c[2] if dark else c[4]);p.rect((0,0,15,1),c[1]);p.rect((0,2,15,3),c[5]);p.rect((0,14,15,15),c[0]);p.line([(0,13),(15,13)],c[3]);p.line([(1,4),(1,12)],c[1]);p.line([(2,4),(2,11)],c[6]);p.rect((4,5,8,6),c[5]);p.rect((9,9,13,10),c[3]);p.line([(5,10),(7,10),(8,9)],c[2]);p.line([(9,4),(12,4),(13,5)],c[6]);
    for x,y in [(3,2),(12,2),(3,13),(12,13)]:p.dot(x,y,c[7]);p.dot(x,y+1,c[0])
    return p

def block_designs():
    d={'still_copper':copper(),'distiller_clay':copper(),'still_dark':copper(True),'distiller_inner':copper(True)}
    p=Pixel('Clear open receiving bottle: thin hand-drawn rim/edge and restrained white-green reflections; binary-alpha clear windows.',16);p.line([(0,0),(15,0)],'#c7dcd7');p.line([(0,15),(15,15)],'#698c8e');p.line([(0,1),(0,14)],'#9ab8b8');p.line([(15,1),(15,14)],'#506c76');p.line([(2,3),(2,10)],'#e7f0e8');p.line([(3,2),(6,2)],'#c7dcd7');p.line([(12,9),(12,13)],'#8cacab');d['distillation_glass']=p
    p=Pixel('Neutral16px liquid lighting map, tinted only by the actual distillation product color.',16);p.rect((0,0,15,15),'#ffffff');p.rect((0,12,15,15),'#ced8d4');p.line([(0,4),(15,4)],'#e1e8e3');d['distillation_liquid']=p
    for design in d.values():design.pixel_source='scripts/pixel_art/distillation_revision.py'
    return d
