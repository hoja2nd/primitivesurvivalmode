"""0.10.2 botanic studies, authored directly at32/16px with integer marks only."""
from pixel_art.realistic_items import Pixel,vessel as clay_vessel,WOOD,FIRED
from pixel_art.brewing import empty_glass
TEA=['#142c29','#23483b','#32634a','#487e51','#6c985b','#9eb77a']
COCA=['#263522','#3b5530','#57743d','#7b9650','#a6b16b','#c6c587']
WILLOW=['#263a29','#3c5435','#587244','#79925a','#a7ad73']
KERNEL=['#493323','#705030','#96703e','#ba9253','#d6b675','#ebd4a3']
ROOT=['#4d3e2a','#786344','#a58a5d','#c5ad7c','#e0cea2','#eee0ba']

def emmer(malt=False,sprouted=False):
    p=Pixel('Dried sprouted malt: separated amber kernels, open husks and pale broken radicles.' if malt else 'Emmer paired hulled spikelets, pointed glumes, central furrows and long awns.');c=KERNEL
    if malt or sprouted:
        for x,y,k in [(3,17,0),(10,11,1),(19,9,0),(22,19,1),(11,23,0),(4,7,1)]:
            p.poly([(x,y+2),(x+2,y-1),(x+5,y),(x+6,y+3),(x+3,y+7),(x+1,y+6)],c[0]);p.poly([(x+1,y+2),(x+3,y),(x+4,y+1),(x+4,y+3),(x+2,y+5)],c[3] if k else c[2]);p.line([(x+3,y+1),(x+2,y+4)],c[1]);p.dot(x+4,y+1,c[5])
            p.line([(x+3,y+6),(x+4,y+8),(x+6,y+8)],ROOT[3]);p.dot(x+6,y+7,ROOT[5])
        p.line([(16,18),(17,16),(19,17)],c[4]);p.line([(17,27),(20,27),(22,25)],ROOT[2]);p.line([(2,27),(4,26)],c[4])
        if sprouted:p.line([(16,18),(16,14),(17,12)],TEA[4]);p.line([(28,17),(29,14)],TEA[4])
    else:
        for x,y in [(4,17),(11,7),(21,16)]:
            p.line([(x+2,y+8),(x+5,y-3)],c[1]);p.line([(x+4,y),(x+7,y-7)],c[3]);p.line([(x+1,y+1),(x+2,y-6)],c[2])
            p.poly([(x,y+2),(x+2,y-2),(x+4,y),(x+4,y+7),(x+2,y+9),(x,y+6)],c[0]);p.poly([(x+1,y+1),(x+2,y-1),(x+3,y+1),(x+2,y+6),(x+1,y+5)],c[3]);p.line([(x+2,y+1),(x+1,y+4)],c[5])
            p.poly([(x+4,y),(x+7,y-2),(x+8,y+2),(x+7,y+6),(x+4,y+8)],c[1]);p.poly([(x+5,y+1),(x+7,y-1),(x+7,y+3),(x+5,y+6)],c[4]);p.line([(x+6,y),(x+5,y+4)],c[2])
    return p

def tea_leaf(p,poly,vein):
    c=TEA;p.poly(poly,c[0]);p.poly(poly[1:-1],c[2]);p.line(vein,c[4])

def tea():
    p=Pixel('Camellia sinensis plucking: a folded terminal bud and two pointed, finely serrated glossy leaves.');c=TEA
    p.line([(11,30),(15,19),(19,10),(21,4)],WOOD[1],2);p.line([(12,29),(16,19),(20,10)],c[3])
    left=[(15,22),(10,23),(6,20),(3,17),(3,15),(1,13),(3,12),(2,10),(5,10),(5,8),(9,10),(12,13),(14,17)]
    right=[(17,18),(18,13),(21,10),(25,8),(29,7),(28,10),(30,10),(28,13),(29,14),(26,15),(26,17),(22,19)]
    tea_leaf(p,left,[(4,12),(9,16),(14,21)]);tea_leaf(p,right,[(18,18),(22,14),(28,9)])
    for line in [[(6,12),(8,15)],[(7,19),(10,18)],[(10,12),(11,17)],[(24,11),(22,14)],[(26,15),(23,15)]]:p.line(line,c[3])
    p.line([(5,11),(8,12)],c[5]);p.line([(23,12),(25,10)],c[5]);p.poly([(20,9),(18,6),(19,2),(22,0),(23,3),(22,7)],c[1]);p.line([(20,7),(20,3),(22,1)],c[4]);p.dot(21,2,c[5]);return p

def coca():
    p=Pixel('Erythroxylum smooth elliptic leaves: rounded shoulders, short taper, midrib and two subtle curved longitudinal veins.');c=COCA
    p.line([(8,30),(14,18),(19,9),(24,3)],WOOD[1],2);p.line([(9,29),(15,18),(20,9)],c[3])
    for poly,vein in [([(13,22),(8,24),(3,22),(1,18),(2,15),(5,14),(9,15),(12,18)],[(3,17),(7,19),(12,22)]), ([(16,17),(20,15),(25,15),(29,18),(29,21),(26,24),(22,23),(18,20)],[(17,18),(22,20),(28,20)]), ([(19,10),(17,6),(18,2),(21,1),(25,2),(27,5),(26,8),(22,10)],[(20,9),(22,6),(23,2)])]:
        p.poly(poly,c[0]);p.poly(poly[1:-1],c[2]);p.line(vein,c[4])
    p.line([(4,16),(7,16),(11,20)],c[3]);p.line([(3,20),(7,22),(10,22)],c[1]);p.line([(21,17),(25,17),(27,19)],c[3]);p.line([(20,21),(24,22),(27,21)],c[1]);p.line([(19,4),(19,6),(20,8)],c[3]);p.line([(25,4),(25,7),(23,8)],c[5]);return p

def ginseng():
    p=Pixel('Mature Panax root: ringed crown, thick tapering body, forked legs and fine lateral rootlets.');c=ROOT
    p.poly([(13,5),(18,4),(21,7),(21,12),(19,17),(19,21),(24,27),(23,30),(20,29),(15,23),(13,27),(8,30),(6,29),(8,25),(11,18),(9,14),(10,8)],c[0]);p.poly([(13,7),(18,6),(19,9),(18,15),(16,19),(16,22),(12,25),(9,28),(12,19),(11,14)],c[3]);p.poly([(17,18),(18,21),(22,27),(22,28),(18,24),(15,21)],c[2]);p.line([(13,8),(12,12),(14,17)],c[5]);p.line([(14,6),(15,3),(18,2)],c[2],2)
    for y in [9,12,15]:p.line([(12,y),(17,y-1)],c[1]);p.dot(18,y,c[4])
    for pts in [[(10,15),(6,16),(4,20)],[(11,19),(6,22),(3,23)],[(20,13),(24,15),(27,15)],[(22,26),(27,27),(29,25)],[(9,27),(5,28),(4,31)]]:p.line(pts,c[2])
    p.dot(25,14,c[4]);return p

def chili():
    p=Pixel('Wild bird peppers: three small curved ripe fruits with green calyces, thin pedicels and restrained glossy highlights.');r=['#3c211d','#6c2925','#9c3a2a','#c65a34','#e08248']
    for x,y,dx in [(3,15,0),(12,7,1),(22,15,-1)]:
        p.line([(x+3,y),(x+4,y-4),(x+7,y-6)],TEA[2]);p.poly([(x+1,y+1),(x+3,y),(x+6,y+2),(x+6,y+6),(x+4+dx,y+11),(x+1+dx,y+13),(x+2,y+8),(x,y+4)],r[0]);p.poly([(x+2,y+2),(x+4,y+2),(x+5,y+4),(x+4,y+8),(x+2,y+10),(x+3,y+6)],r[2]);p.line([(x+2,y+3),(x+3,y+5)],r[4]);p.line([(x+1,y+1),(x+3,y),(x+5,y+1)],TEA[3])
    return p

def bark():
    p=Pixel('Salix bark: curling fissured grey-brown strips exposing a thin pale ochre inner layer.');c=['#302b25','#4c4434','#70614a','#968264','#b7a27d','#d4c39c']
    for x,y in [(2,8),(15,3)]:
        p.poly([(x,y+2),(x+5,y),(x+10,y+2),(x+11,y+16),(x+8,y+21),(x+2,y+21),(x,y+17)],c[0]);p.poly([(x+2,y+3),(x+5,y+2),(x+8,y+3),(x+9,y+16),(x+6,y+19),(x+3,y+18)],c[2]);p.poly([(x+8,y+3),(x+9,y+4),(x+10,y+16),(x+7,y+20),(x+4,y+21),(x+4,y+19),(x+7,y+17)],c[4]);p.line([(x+3,y+5),(x+4,y+10),(x+3,y+16)],c[0]);p.line([(x+6,y+4),(x+5,y+8),(x+7,y+13),(x+6,y+16)],c[1]);p.line([(x+8,y+16),(x+6,y+18),(x+4,y+19)],c[5]);p.dot(x+2,y+8,c[3]);p.line([(x+4,y+10),(x+6,y+9)],c[3])
    return p

def apothecary(kind):
    p=empty_glass();p.note='Corked apothecary flask: subtle glass rim, low liquid meniscus and a small material-specific neck seal.'
    tones={'neutral_spirit':['#607c83','#8ea5a5','#c4d2ce'], 'stimulant_liquor':['#50312a','#84513a','#b67f51'], 'restorative_liquor':['#344332','#5c724a','#91a16b'], 'ultimate_potion':['#453c49','#746177','#aa94a8']};c=tones[kind]
    p.poly([(8,20),(24,20),(24,25),(21,28),(11,28),(8,25)],c[0]);p.poly([(10,22),(22,22),(22,25),(20,27),(12,27),(10,25)],c[1]);p.line([(9,20),(23,20)],c[2]);p.line([(10,17),(10,20)],'#d6e4dd');p.dot(13,22,c[2]);p.line([(19,28),(22,26)],'#607c83')
    if kind!='neutral_spirit':p.rect((12,8,20,9),c[0]);p.line([(13,8),(18,8)],c[2]);p.dot(16,10,c[1])
    if kind=='ultimate_potion':p.line([(15,13),(17,13)],'#b1ab87');p.line([(16,12),(16,14)],'#d2c89f')
    p.pixel_source='scripts/pixel_art/brewing_revision.py';return p

def alembic():
    p=Pixel('Hammered copper pot still: bulbous boiler, domed helmet, sloping lyne arm and submerged condenser in a separate wooden cooling tub.');c=['#30251e','#533b29','#7c4c31','#a96e43','#cb925e','#e0b782','#f0d0a0']
    p.poly([(3,17),(6,12),(8,11),(8,8),(6,7),(7,4),(10,2),(14,2),(17,5),(17,8),(15,10),(16,12),(19,17),(19,24),(16,28),(6,29),(2,25),(1,21)],c[0]);p.poly([(4,17),(8,13),(15,13),(17,17),(17,23),(14,26),(7,27),(4,24)],c[3]);p.poly([(14,14),(17,17),(18,22),(15,26),(12,27),(13,23)],c[1]);p.line([(5,17),(7,15),(10,14)],c[5]);p.line([(4,20),(5,24),(8,26)],c[4]);p.line([(6,28),(14,27),(17,24)],c[2]);p.oval((7,4,17,10),c[2]);p.line([(9,5),(12,3),(15,5)],c[5]);p.line([(8,10),(15,10)],c[4]);p.line([(9,12),(15,12)],c[1]);p.dot(9,17,c[6]);p.dot(6,22,c[2]);p.dot(14,19,c[4])
    p.line([(16,6),(21,7),(26,11),(28,17),(28,23)],c[0],4);p.line([(16,6),(21,7),(26,11),(27,17),(27,22)],c[3],2);p.line([(17,5),(21,6),(25,10)],c[5])
    p.poly([(21,19),(24,17),(30,18),(31,21),(30,28),(27,30),(22,28)],WOOD[0]);p.poly([(22,21),(29,21),(29,27),(27,28),(23,27)],WOOD[2]);p.line([(24,22),(24,26)],WOOD[4]);p.line([(28,22),(28,26)],WOOD[1]);p.oval((21,17,31,22),WOOD[4]);p.oval((23,18,30,20),'#394c4d');p.line([(22,23),(30,23)],c[1]);p.line([(23,27),(29,27)],c[2]);p.line([(27,16),(27,19)],c[4]);return p

def leaf_spray(kind):
    p=Pixel('Young woody sapling with branching stems and species-specific leaf silhouette.');c=TEA if kind=='tea' else COCA if kind=='coca' else WILLOW
    p.line([(15,30),(15,14),(18,4)],WOOD[1],2);p.line([(15,24),(8,17),(5,8)],WOOD[2]);p.line([(16,19),(24,12),(27,4)],WOOD[2]);p.line([(15,30),(11,31)],WOOD[0]);p.line([(16,29),(21,31)],WOOD[2])
    for x,y in [(5,7),(9,15),(17,6),(20,14),(25,6),(13,12)]:
        if kind=='willow':p.poly([(x,y),(x+2,y+1),(x+3,y+6),(x+1,y+10),(x,y+4)],c[1]);p.line([(x+1,y+2),(x+2,y+7)],c[3])
        elif kind=='tea':p.poly([(x-3,y+1),(x-1,y-2),(x+2,y-1),(x+4,y-3),(x+3,y+1),(x+1,y+4),(x-1,y+3)],c[1]);p.line([(x-2,y+2),(x+3,y-2)],c[4])
        else:p.oval((x-3,y-2,x+3,y+4),c[1]);p.oval((x-2,y-1,x+2,y+2),c[2]);p.line([(x-2,y+2),(x+2,y-1)],c[4])
    return p

def timber(kind):
    p=Pixel('Woody trunk section with an oblique end, growth rings and species-specific longitudinal bark.');c={'willow':['#332e28','#554d3c','#786c50','#9d8965','#c4ad7b'], 'tea':['#302d26','#4b493a','#706b50','#9a9067','#c4b483'], 'coca':['#403329','#67503a','#8e6c49','#b49060','#d2b581']}[kind]
    p.poly([(4,10),(17,2),(28,8),(28,23),(15,31),(4,24)],c[0]);p.poly([(5,11),(14,16),(14,29),(5,23)],c[2]);p.poly([(16,16),(27,9),(27,22),(16,29)],c[1]);p.poly([(6,10),(17,4),(26,8),(15,14)],c[4]);p.line([(10,9),(17,6),(22,8),(15,11),(12,10)],c[2]);p.line([(8,14),(9,19),(7,22)],c[0]);p.line([(12,16),(11,20),(12,26)],c[3]);p.line([(19,16),(20,20),(18,25)],c[0]);p.line([(24,14),(23,17),(25,20)],c[2]);return p

def item_overrides():
    d=dict(emmer_grain=emmer(),emmer_malt=emmer(True),sprouted_emmer=emmer(False,True),tea_leaves=tea(),coca_leaves=coca(),ginseng=ginseng(),chili=chili(),willow_bark=bark(),copper_still=alembic())
    for n in ['neutral_spirit','stimulant_liquor','restorative_liquor','ultimate_potion']:d[n]=apothecary(n)
    d['wild_emmer']=Pixel('Wild emmer ears: tall paired spikelets with long diverging awns and slender straw.')
    p=d['wild_emmer']
    for x,y in [(5,30),(15,31),(25,29)]:
        p.line([(x,y),(x,y-21)],KERNEL[1]);p.line([(x,y-8),(x-4,y-14)],TEA[2]);p.line([(x,y-13),(x+4,y-18)],TEA[3])
        for k in range(4):p.line([(x-1,y-21+k*2),(x-3,y-23+k*2)],KERNEL[3],2);p.line([(x+1,y-22+k*2),(x+3,y-24+k*2)],KERNEL[4]);p.line([(x-2,y-23+k*2),(x-3,y-27+k*2)],KERNEL[2])
    d['wild_chili']=leaf_spray('coca');d['wild_chili'].note='Wild pepper shrub: fine woody branching, small leaves and three red ripe fruits.'
    for x,y in [(7,15),(19,9),(23,20)]:d['wild_chili'].oval((x,y,x+3,y+5),'#9c3a2a');d['wild_chili'].dot(x+1,y+1,'#e08248')
    p=d['wild_ginseng']=Pixel('Panax ginseng woodland plant: five palmate leaflets on petioles, a central red berry umbel and a thin root crown.')
    p.line([(15,29),(16,15),(15,7)],TEA[1],2)
    for x,y in [(2,13),(9,5),(19,4),(25,13),(16,19)]:p.line([(16,16),(x+2,y+3)],TEA[2]);p.poly([(x,y+3),(x+1,y),(x+4,y-1),(x+5,y+3),(x+3,y+6)],TEA[1]);p.line([(x+1,y+4),(x+3,y)],TEA[4])
    for x,y in [(13,10),(16,9),(18,11)]:p.oval((x,y,x+2,y+2),'#a84732');p.dot(x,y,'#d57e4c')
    for kind in ['tea','coca']:d[kind+'_bush']=leaf_spray(kind);d[kind+'_leaves']=tea() if kind=='tea' else coca();d[kind+'_log']=timber(kind);d[kind+'_leaf_block']=leaf_spray(kind)
    d['willow_log']=timber('willow');d['willow_leaves']=leaf_spray('willow');d['willow_sapling']=leaf_spray('willow')
    # Filled and fermented pots intentionally share every fired-pot pixel, including the mouth.
    for kind in ['water','mash','beer','mead']:d['pot_'+kind]=clay_vessel('fired')
    for name in ['emmer_beer','mead','emmer_wort','fermentation_vat']:d[name]=clay_vessel('fired')
    d['emmer_seeds']=emmer()
    for p in d.values():p.pixel_source='scripts/pixel_art/brewing_revision.py'
    return d

def block_overrides():
    d={};p=d['emmer_stage_0']=Pixel('Kernels broadcast across all four soil quadrants, with alternating long axes.',16)
    for x,y,dx,dy in [(2,2,1,1),(11,2,1,0),(6,5,0,1),(13,7,-1,1),(2,9,1,0),(8,11,1,-1),(3,14,1,-1),(13,13,0,1)]:p.line([(x,y),(x+dx,y+dy)],KERNEL[2]);p.dot(x,y,KERNEL[4])
    for kind,c in [('tea',TEA),('coca',COCA),('willow',WILLOW)]:
        name=kind+'_leaf_block' if kind!='willow' else 'willow_leaves';p=d[name]=Pixel('Species-specific native leaves with hand-placed open sky gaps and restrained central veins.',16)
        for x,y in [(1,0),(7,1),(13,0),(3,7),(10,8),(15,9),(0,13),(7,14)]:
            if kind=='willow':p.line([(x,y),(x+1,y+6)],c[0]);p.poly([(x,y),(x+2,y+2),(x+1,y+6),(x,y+4)],c[2]);p.dot(x+1,y+2,c[4])
            else:p.poly([(x-2,y+1),(x,y-1),(x+3,y),(x+3,y+2),(x,y+5),(x-2,y+3)],c[0]);p.poly([(x-1,y+1),(x+1,y),(x+2,y+2),(x,y+3)],c[2]);p.line([(x-1,y+3),(x+2,y)],c[4])
        p=d[kind+'_bush' if kind!='willow' else 'willow_sapling']=Pixel('Small native sapling with a woody stem and distinct species leaves.',16)
        p.line([(7,15),(7,7),(9,2)],WOOD[1]);p.line([(7,11),(3,5)],WOOD[2]);p.line([(7,9),(12,5)],WOOD[2])
        for x,y in [(3,3),(7,5),(10,1),(12,6),(4,8)]:
            if kind=='willow':p.line([(x,y),(x+1,y+5)],c[1]);p.line([(x+1,y+1),(x+1,y+4)],c[3])
            elif kind=='tea':p.poly([(x-2,y+1),(x,y-1),(x+2,y),(x+1,y+2),(x-1,y+3)],c[1]);p.dot(x,y,c[4])
            else:p.oval((x-2,y-1,x+2,y+2),c[1]);p.line([(x-1,y+1),(x+1,y)],c[3])
        shades={'tea':['#333329','#53513e','#777254','#a1956a','#c4b483'],'coca':['#49382b','#70543c','#96734e','#b99061','#d2b581'],'willow':['#343128','#534c3b','#776b50','#9e8a65','#c4ad7b']}[kind]
        for part in ['log','top']:
            p=d[kind+'_'+part]=Pixel('Native bark grain and cut growth rings, authored in a small species-specific palette.',16,True);p.rect((0,0,15,15),shades[1])
            if part=='top':
                for a,b,tone in [(1,14,3),(3,12,1),(4,11,3),(6,9,2)]:p.rect((a,a,b,b),shades[tone])
                p.line([(7,7),(8,8)],shades[4]);p.line([(2,2),(4,3)],shades[0])
            else:
                for x,y in [(1,1),(6,1),(11,1)]:p.line([(x,y),(x+1,y+4),(x,y+8),(x+1,14)],shades[0]);p.line([(x+2,y+1),(x+3,y+7),(x+2,14)],shades[2]);p.dot(x+2,4,shades[3])
    p=d['ginseng_crown']=Pixel('Warm ivory root-crown skin with restrained horizontal growth wrinkles, on the persistent small soil-owned nub.',16)
    p.rect((0,0,15,15),ROOT[2]);p.rect((2,0,8,15),ROOT[3])
    for y in [2,6,10,14]:p.line([(0,y),(4,y),(6,y-1),(11,y-1),(15,y)],ROOT[1]);p.line([(2,y+1),(7,y+1),(10,y)],ROOT[4])
    for age in range(4):
        p=d[f'ginseng_stage_{age}']=Pixel('Ginseng growth above buried soil: exposed root crown, unfolding palmate leaves, then red mature berry/flower-like cluster.',16)
        if age==0:p.dot(8,12,TEA[2]);p.dot(7,12,TEA[3])
        if age:
            p.line([(7,14),(8,11-age*2)],TEA[1])
            for x,y in ([(5,12),(9,10)] if age==1 else [(4,10),(7,8),(10,10)] if age==2 else [(2,9),(5,5),(10,5),(13,9),(8,11)]):p.line([(8,12),(x,y+1)],TEA[2]);p.poly([(x-1,y+1),(x,y-1),(x+2,y),(x+1,y+3)],TEA[2]);p.dot(x,y,TEA[4])
        if age==3:
            p.line([(8,8),(8,4)],TEA[3])
            for x,y in [(6,3),(8,2),(10,3),(8,4)]:p.dot(x,y,'#a84732');p.dot(x,y+1,'#d57e4c')
    for p in d.values():p.pixel_source='scripts/pixel_art/brewing_revision.py'
    return d
