"""0.14.0: hand-drawn final-coordinate metal, mineral and gemstone planes. No image inputs/scaling."""
from pixel_art.realistic_items import Pixel
from pixel_art.coinage import METALS

METAL={**METALS,
 'copper':['#563021','#814128','#ac5835','#d8784d','#ef9c70','#ffc39b'],
 'iron':['#30363a','#555e62','#828e91','#abb7b7','#d0d7cf','#f0f0df'],
 'zinc':['#303e46','#52636c','#7b9299','#a6babd','#d2dfdd','#f0f4eb'],
 'netherite':['#111111','#271c1d','#31292a','#3b393b','#5a575a','#737173']}
GEMS={
 'ruby':['#2c0c18','#580e2a','#8d1639','#bf294e','#e75472','#ff9ea7','#ffe1d7'],
 'sapphire':['#10172b','#192857','#25428a','#3767bb','#6096df','#a6ccf2','#e2f3ff'],
 'garnet':['#220c13','#49101f','#701a2b','#983146','#bd5361','#dc8c93','#f7c6be'],
 'opal':['#424e50','#758b8a','#a1bab2','#c3d4c2','#e1e8d8','#f5f1df','#fff8e9'],
 'diamond':['#263e4b','#4d7080','#82a5af','#b9d2d2','#dce9e2','#f4f6eb','#ffffff'],
 'emerald':['#0c2c25','#13533b','#1e8054','#38aa69','#6cd28b','#b7edbb','#edffdf'],
 'quartz':['#55505b','#807985','#a49caa','#c6c0c5','#e0d9db','#f2ebe5','#fff9ef'],
 'amethyst':['#261c3e','#493469','#70518e','#9b74bc','#c39bd8','#e6c8ec','#fff0ff'],
 'lapis':['#111d37','#1c305d','#294b88','#3e6bac','#6c94ca','#a4bde0','#dddceb']}

def metal(kind,nugget=False):
    c=METAL[kind];p=Pixel(kind+' '+('nugget' if nugget else 'ingot')+': common native-copper-style outline and identical upper/side plane layout, hand-authored directly at32px.')
    if nugget:
        p.poly([(5,24),(8,18),(12,16),(13,11),(18,7),(24,7),(27,10),(27,19),(24,23),(18,26),(9,28),(5,27)],c[0])
        p.poly([(9,19),(14,16),(15,12),(19,9),(24,9),(25,13),(21,18),(16,20),(11,24),(7,24)],c[3])
        p.poly([(12,24),(17,21),(23,19),(25,14),(25,19),(22,22),(16,25),(10,26)],c[1])
        p.poly([(15,14),(19,11),(23,11),(22,15),(18,18),(14,19)],c[4])
        p.line([(18,9),(23,9),(25,11)],c[5]);p.line([(9,20),(12,18)],c[4]);p.line([(8,25),(12,25)],c[2]);p.dot(20,12,c[5])
    else:
        p.poly([(2,12),(4,9),(14,9),(14,5),(24,5),(24,9),(28,9),(28,13),(30,13),(30,21),(26,23),(26,25),(22,25),(22,27),(14,27),(14,29),(8,29),(8,25),(4,25),(4,22),(2,22)],c[0])
        p.poly([(4,12),(7,10),(15,10),(16,7),(23,7),(23,10),(26,11),(28,14),(23,17),(15,21),(9,19),(5,16)],c[3])
        p.poly([(5,18),(9,21),(14,23),(14,27),(10,27),(9,23),(5,22)],c[2])
        p.poly([(16,22),(23,19),(28,16),(28,20),(24,22),(24,24),(20,24),(20,26),(16,26)],c[1])
        p.poly([(6,12),(12,11),(14,12),(12,17),(8,16),(5,14)],c[4]);p.poly([(17,8),(22,8),(22,12),(20,15),(16,17),(14,16)],c[4])
        p.line([(5,13),(8,14),(9,17),(14,19),(19,17),(23,16)],c[5]);p.line([(17,8),(21,8)],c[5]);p.line([(18,23),(22,21),(26,19)],c[2])
    return p

def salt():
    p=Pixel('Finely crushed pink halite: low powder mound, small authored crystalline grains and pale sheltered ridges.');c=['#765c57','#a57b73','#c59c90','#dfb9aa','#efd7c7','#fff0dc']
    p.poly([(3,25),(7,20),(12,18),(15,14),(19,16),(22,20),(27,22),(30,26),(25,29),(9,29)],c[0])
    p.poly([(5,25),(10,21),(14,20),(16,16),(19,18),(20,21),(26,24),(27,27),(12,27)],c[2])
    p.poly([(10,23),(15,20),(17,17),(19,20),(16,22),(12,25)],c[4]);p.poly([(18,24),(22,23),(26,26),(20,27)],c[1])
    for x,y,w,col in [(6,25,3,3),(11,21,2,3),(15,18,2,5),(20,22,3,3),(24,25,2,4),(9,26,2,4),(15,25,2,3),(5,28,1,2),(28,28,1,3),(3,29,1,3),(23,20,1,4)]:p.rect((x,y,x+w-1,y),c[col])
    return p

def galena():
    p=Pixel('Galena: intergrown lead-grey cubic cleavage with square terraces, bright metallic edges, dark parallel cracks and a joined basal matrix.');c=['#1e242c','#343d49','#515e6b','#7b8994','#a7b6bf','#d0dadb','#f0f0df']
    p.poly([(3,22),(7,17),(17,18),(25,22),(28,28),(17,30),(6,28)],c[0]);p.poly([(5,23),(10,20),(19,21),(25,26),(17,28),(7,26)],c[2])
    for x,y,w,h in [(4,13,12,12),(14,6,13,14),(17,19,10,9)]:
        p.poly([(x,y),(x+5,y-3),(x+w,y),(x+w,y+h-3),(x+w-5,y+h),(x,y+h-3)],c[0])
        p.poly([(x+1,y),(x+5,y-2),(x+w-1,y),(x+w-5,y+3)],c[4])
        p.poly([(x+1,y+1),(x+w-5,y+4),(x+w-5,y+h-1),(x+1,y+h-4)],c[2])
        p.poly([(x+w-4,y+4),(x+w-1,y+1),(x+w-1,y+h-4),(x+w-4,y+h-1)],c[1])
        p.line([(x+2,y),(x+5,y-1),(x+w-2,y)],c[6]);p.line([(x+w-5,y+4),(x+w-5,y+h-2)],c[5])
        p.line([(x+2,y+5),(x+w-7,y+7)],c[1]);p.line([(x+2,y+7),(x+w-7,y+9)],c[3]);p.dot(x+3,y+2,c[5])
    return p

def cassiterite():
    p=Pixel('Cassiterite: black-brown tetragonal twinned crystals, steep pyramidal terminations, longitudinal striations and restrained resinous reflections.');c=['#171616','#292221','#45302a','#664334','#8f6749','#b99461','#ddc59a']
    p.poly([(3,24),(8,18),(20,19),(29,25),(25,29),(11,30),(4,28)],c[0]);p.poly([(5,24),(12,21),(20,22),(26,26),(17,28),(7,27)],c[2])
    for x,y,w,h in [(5,11,10,15),(14,4,10,20),(21,15,8,12)]:
        p.poly([(x,y+4),(x+3,y),(x+w-3,y+1),(x+w,y+5),(x+w-1,y+h-2),(x+4,y+h),(x,y+h-3)],c[0])
        p.poly([(x+1,y+5),(x+3,y+1),(x+5,y+5),(x+4,y+h-1),(x+1,y+h-4)],c[3])
        p.poly([(x+6,y+5),(x+w-3,y+2),(x+w-1,y+6),(x+w-2,y+h-3),(x+5,y+h-1)],c[1])
        p.line([(x+2,y+6),(x+2,y+h-5)],c[4]);p.line([(x+4,y+7),(x+4,y+h-3)],c[2]);p.line([(x+3,y+2),(x+4,y+4)],c[5]);p.dot(x+3,y+3,c[6])
    return p

def crystal(name):
    c=GEMS[name];p=Pixel('Natural '+name+' crystal: deliberately placed growth faces, broken base and narrow reflected ridges.')
    if name=='lapis':
        p.poly([(3,20),(6,11),(13,7),(24,8),(29,17),(27,25),(17,29),(6,27)],c[0]);p.poly([(5,19),(8,12),(14,9),(22,10),(20,17),(12,23)],c[3]);p.poly([(13,24),(22,18),(26,14),(27,22),(18,27)],c[1]);p.line([(8,12),(13,10),(19,11)],c[4]);p.line([(7,23),(11,25),(15,25)],c[2]);p.rect((12,14,14,15),'#c3a25d');p.dot(21,22,'#e7cc85');p.line([(18,12),(20,13)],'#b19660');return p
    if name=='garnet':
        p.poly([(8,6),(20,4),(27,12),(28,21),(20,28),(10,29),(3,20),(3,12)],c[0]);p.poly([(9,8),(19,6),(23,12),(15,16),(7,13)],c[4]);p.poly([(5,15),(13,18),(12,26),(7,22)],c[2]);p.poly([(16,18),(25,14),(25,21),(19,26),(14,27)],c[1]);p.line([(9,8),(14,7),(18,7)],c[5]);p.line([(5,14),(7,13),(12,16)],c[3]);p.line([(21,8),(24,12)],c[3]);p.dot(11,8,c[6]);return p
    if name=='opal':
        p.poly([(5,12),(13,5),(23,7),(29,18),(26,26),(17,30),(7,27),(2,20)],c[0]);p.poly([(6,13),(14,7),(22,9),(26,18),(23,25),(16,27),(8,24),(4,19)],c[2]);p.poly([(8,13),(15,9),(21,11),(20,16),(11,20),(6,18)],c[4]);p.poly([(13,22),(23,16),(24,21),(19,25),(12,25)],c[1]);p.line([(9,12),(14,9),(18,10)],c[6]);opal_marks(p);return p
    # Corundum and quartz share prismatic growth, with distinct crystal habits/palettes.
    habit=[(5,14,9,13),(12,5,11,22),(21,13,8,14)] if name in ['quartz','amethyst'] else [(6,10,11,17),(15,4,11,23)]
    for x,y,w,h in habit:
        p.poly([(x,y+4),(x+w//2,y),(x+w-1,y+4),(x+w,y+h-3),(x+w//2,y+h),(x,y+h-3)],c[0]);p.poly([(x+1,y+5),(x+w//2,y+1),(x+w//2,y+h-2),(x+1,y+h-4)],c[3]);p.poly([(x+w//2+1,y+3),(x+w-2,y+5),(x+w-1,y+h-4),(x+w//2+1,y+h-1)],c[1]);p.line([(x+2,y+5),(x+w//2,y+2)],c[6]);p.line([(x+2,y+7),(x+2,y+h-5)],c[4]);p.line([(x+w//2,y+6),(x+w//2,y+h-3)],c[5])
    if name in ['ruby','sapphire']:p.poly([(7,23),(12,21),(17,25),(13,29),(8,27)],c[2]);p.line([(10,24),(13,25)],c[4])
    return p

def opal_marks(p):
    for marks,col in [([[(10,15),(14,13)],[(17,22),(21,20)]],'#63b9b0'),([[(16,12),(19,13)],[(10,22),(12,23)]],'#9abc69'),([[(20,16),(23,17)],[(14,19),(16,18)]],'#cf8c92')]:
        for points in marks:p.line(points,col,2)

def cut(name):
    c=GEMS[name];p=Pixel('Cut '+name+': distinct jeweller cut, aligned facet junctions and sparse high-value reflections at native32px.')
    if name=='opal':
        p.poly([(10,4),(21,4),(27,10),(29,19),(25,26),(18,30),(9,28),(3,21),(3,13)],c[0]);p.poly([(10,6),(20,6),(25,11),(27,18),(23,25),(17,28),(10,26),(5,20),(5,14)],c[2]);p.poly([(10,8),(17,7),(22,10),(21,14),(12,18),(6,18),(7,12)],c[4]);p.poly([(12,22),(24,17),(24,22),(18,26),(12,25)],c[1]);p.line([(9,10),(12,8),(17,8)],c[6]);opal_marks(p);return p
    if name=='emerald':
        p.poly([(10,3),(22,3),(28,9),(27,24),(21,30),(8,28),(3,21),(4,9)],c[0]);p.poly([(10,5),(21,5),(25,9),(24,23),(20,27),(9,25),(6,20),(7,10)],c[3]);p.poly([(11,9),(20,8),(21,12),(20,22),(11,21),(9,17)],c[2]);p.line([(10,6),(21,6),(24,9)],c[6]);p.line([(7,11),(7,20),(10,24),(20,26)],c[4]);p.line([(11,10),(19,10),(19,20)],c[5]);p.line([(25,10),(24,22),(21,25)],c[1]);return p
    if name=='sapphire':points=[(9,4),(22,4),(28,11),(28,22),(21,29),(9,28),(3,21),(3,11)]
    elif name=='ruby':points=[(11,3),(21,4),(28,12),(28,21),(20,29),(11,29),(4,22),(3,13)]
    else:points=[(8,6),(23,6),(29,14),(25,24),(17,30),(7,25),(2,15)]
    p.poly(points,c[0]);p.poly([(9,8),(21,8),(25,13),(22,17),(10,17),(6,13)],c[4]);p.poly([(11,10),(20,10),(22,13),(19,15),(12,15),(9,13)],c[2]);p.poly([(4,15),(10,19),(15,27),(7,23)],c[3]);p.poly([(12,19),(21,19),(17,27)],c[1]);p.poly([(23,18),(27,14),(23,23),(19,27)],c[2]);p.line([(8,9),(11,7),(21,7),(24,10)],c[6]);p.line([(6,14),(10,17),(21,17),(25,13)],c[5]);p.line([(11,18),(16,28)],c[5]);p.line([(21,19),(18,25)],c[3]);p.dot(10,9,c[6])
    return p

def whetstone():
    p=Pixel('Straight honed sandstone whetstone: clean parallel long edges, flat smooth upper face and a single restrained wear track.');c=['#514b40','#756b58','#9d9277','#bfb293','#dfd2b1','#f4e7c6']
    p.poly([(3,23),(20,6),(28,10),(28,14),(11,31),(3,27)],c[0]);p.poly([(4,23),(20,8),(26,11),(10,27)],c[3]);p.poly([(11,28),(27,13),(27,16),(11,29)],c[1]);p.poly([(4,24),(10,28),(10,29),(4,26)],c[2]);p.line([(5,23),(20,9),(24,11)],c[4]);p.line([(10,24),(21,14)],c[2]);p.line([(12,24),(23,14)],c[4]);p.dot(20,10,c[5]);return p

def item_designs():
    result={name+'_ingot':metal(name) for name in METAL}
    result.update({name+'_nugget':metal(name,True) for name in ['copper','iron','gold','tin','lead','zinc','bronze']})
    result['iron_piece']=metal('iron',True)
    for name in ['ruby','sapphire','garnet','opal']:result['rough_'+name]=crystal(name);result[name]=cut(name)
    result.update(diamond=cut('diamond'),emerald=cut('emerald'),lapis_lazuli=crystal('lapis'),quartz=crystal('quartz'),amethyst_shard=crystal('amethyst'),halite=salt(),galena=galena(),cassiterite=cassiterite(),whetstone=whetstone())
    for design in result.values():design.pixel_source='scripts/pixel_art/lighting_revision.py'
    return result

def block_designs():
    result={}
    p=Pixel('Bronze lamp plate/rim: aligned warm casting planes and narrow burnished edge.',16);c=METAL['bronze'];p.rect((0,0,15,15),c[2]);p.rect((0,0,15,1),c[5]);p.rect((0,2,15,4),c[3]);p.rect((0,11,15,13),c[1]);p.line([(0,14),(15,14)],c[0]);p.line([(1,5),(1,10)],c[4]);p.line([(14,5),(14,10)],c[0]);result['bronze_lantern_metal']=p
    p=Pixel('Glass chimney uses clear binary-alpha windows, narrow bottle rims and hand-placed white/blue reflections.',16);p.rect((0,0,15,0),'#d7e7e2');p.rect((0,15,15,15),'#728e94');p.line([(0,1),(0,14)],'#a4bfc1');p.line([(15,1),(15,14)],'#526c78');p.line([(2,2),(2,7)],'#edf4e9');p.line([(3,2),(5,2)],'#c3dad5');p.line([(12,9),(12,12)],'#9bbbc0');p.dot(11,13,'#c3dad5');result['bronze_lantern_glass']=p
    p=Pixel('Dark amber resin bed within the shallow bronze fuel dish.',16);p.rect((0,0,15,15),'#513321');p.rect((2,2,13,13),'#79502a');p.poly([(3,4),(8,2),(12,4),(10,6),(4,6)],'#b98942');p.line([(3,12),(11,12)],'#35231b');result['bronze_lantern_dish']=p
    p=Pixel('Braided plant-fiber wick with a charred upper tip.',16);p.rect((0,0,15,15),'#786245');p.rect((0,0,15,3),'#29241d');
    for y in [5,9,13]:p.line([(0,y),(7,y-2),(15,y)],'#c9b486',2);p.line([(0,y+1),(7,y-1),(15,y+1)],'#a28a62')
    result['bronze_lantern_wick']=p
    for design in result.values():design.pixel_source='scripts/pixel_art/lighting_revision.py'
    return result
