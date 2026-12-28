"""0.24 native-coordinate wood and archery art. Native plank shade positions are exact."""
from pathlib import Path
import json
from pixel_art.realistic_items import Pixel,CORD,ROCK,WOOD
ROOT=Path(__file__).resolve().parents[2]
NATIVE=json.loads((ROOT/'art/pixels/wood-archery-0.24.0/native-planks.json').read_text())
PINE=['#99602c','#b97e40','#c28a47','#c68f49','#dfad5e','#e3b164','#eaba6b']
YEW=['#936944','#9a7048','#a37750','#ac7f52','#ba8a56','#c8925e','#cc9c66']
GREEN=['#10251b','#1d3c28','#2c5334','#406b43','#608655','#8aa36b']
BARK=['#332d27','#43362e','#49382f','#694a3b','#765340','#88634d','#ad8162','#ba8e6b','#c09b75']
def rgb(s):return tuple(bytes.fromhex(s[1:7]))
def midpoint(a,b):return '#'+''.join(f'{(x+y)//2:02x}' for x,y in zip(rgb(a),rgb(b)))
def planks(kind):
    p=Pixel('Exact vanilla oak board joints, nails and shade positions; only the palette changes: '+kind,16)
    if kind in ('tea','coca'):
        from pixel_art.records_2838 import WOOD_PALETTES
        pal=WOOD_PALETTES[kind]
    else:
        pal=PINE if kind=='pine' else YEW if kind=='yew' else [midpoint(a,b) for a,b in zip(NATIVE['birch_planks']['palette'],NATIVE['pale_oak_planks']['palette'])]
    for y,row in enumerate(NATIVE['oak_planks']['rows']):
        for x,n in enumerate(row):p.dot(x,y,pal[int(n)])
    return p
def bow(horn,stage):
    p=Pixel(('Photo-directed three-curve horn recurve, bent limbs and reverse tips' if horn else 'Tall English yew longbow, continuous tapered wooden limbs')+'; draw stage '+str(stage));wood=YEW
    grip=(24,16)
    if horn:
        profiles=[[(16,1),(18,3),(19,6),(18,9),(19,12),(21,14),(24,16)],[(15,1),(17,3),(18,6),(18,9),(20,12),(22,14),(24,16)],[(13,1),(15,3),(17,5),(19,8),(22,12),(24,16)],[(10,1),(12,3),(16,4),(20,5),(23,8),(25,12),(24,16)]]
        upper=profiles[stage];lower=[(x,32-y) for x,y in reversed(upper)]
    else:
        tip=18-stage*2;upper=[(tip,1),(tip+2,5),(22,10),grip];lower=[grip,(22,22),(tip+2,27),(tip,31)]
    points=upper+lower[1:];p.line(points,wood[0],3);p.line([(x-1,y) for x,y in points],wood[4],2);p.line([(x-1,y) for x,y in points],wood[6])
    if horn:
        p.line([(x,y) for x,y in upper[1:-1]],'#544738');p.line([(x,y) for x,y in lower[1:-1]],'#544738')
    top=upper[0];bottom=lower[-1]
    if horn:top=(top[0]-2,top[1]);bottom=(bottom[0]-2,bottom[1])
    pull=(top[0],16) if horn and stage==0 else (max(0,17-stage*5-(2 if horn else 0)),16)
    p.line([top,pull,bottom],CORD[1]);p.line([(top[0]+1,top[1]),(pull[0]+1,16),(bottom[0]+1,bottom[1])],CORD[4])
    p.line([(24,13),(24,19)],CORD[0],3)
    for y in range(13,20,2):p.line([(23,y),(25,y+1)],CORD[3])
    if stage>0:
        p.line([(pull[0],16),(30,16)],wood[1]);p.line([(pull[0],15),(29,15)],wood[5]);p.poly([(31,15),(28,13),(28,17)],ROCK['stone'][3]);p.line([(pull[0]+1,14),(pull[0]+4,16),(pull[0]+1,18)],'#d5d0bd')
    return p
def arrow(poisoned=False):
    p=Pixel('Stone dart without an atlatl: thinner straight shaft, three feather bindings and a compact flaked point.')
    p.line([(3,29),(27,5)],YEW[0],2);p.line([(3,28),(26,5)],YEW[5])
    p.poly([(2,30),(0,27),(4,22),(6,24),(4,29)],'#57584f');p.line([(1,27),(4,23),(5,24)],'#e2dfcc')
    p.poly([(4,30),(7,31),(12,26),(9,25),(5,28)],'#57584f');p.line([(6,30),(10,26),(9,26)],'#e2dfcc')
    p.line([(3,29),(6,25),(8,23)],'#e2dfcc');p.line([(3,28),(5,30)],CORD[3])
    c=ROCK['stone']
    edge, face, glisten = ('#282a20', '#687245', '#a0a762') if poisoned else (c[0], c[3], c[5])
    p.poly([(25,8),(24,5),(29,0),(31,2),(29,7)],edge);p.poly([(25,5),(29,1),(29,4),(27,7)],face);p.line([(25,5),(28,2)],glisten)
    if poisoned:p.note='Stone arrow with olive poison coating on the preserved flaked point.'
    for x,y in [(23,7),(24,6)]:p.line([(x-1,y-1),(x+1,y+1)],CORD[3])
    return p
def twig(yew=False):
    if not yew:
        from pixel_art.realistic_items import branch
        return branch('small')
    p=Pixel(('Long yew branch: medium thickness, full upright length' if yew else 'Small twig: original narrow thickness, full upright32px length; no diagonal shortening.'))
    c=BARK;w=4
    p.line([(16,31),(15,22),(16,13),(15,0)],c[0],w);p.line([(15,31),(14,22),(15,13),(14,0)],c[3],max(1,w-1))
    p.line([(15,20),(11,16),(11,10)],c[0],2);p.line([(15,19),(12,16),(12,13)],c[4]);p.line([(15,12),(20,8),(21,3)],c[2],2)
    for pts in [[(15,2),(16,5),(15,8)],[(14,14),(15,17),(14,21)],[(15,24),(16,27),(15,30)],[(11,11),(12,15)],[(19,9),(21,5)]]:p.line(pts,c[6])
    for x,y in [(16,3),(15,7),(16,15),(14,22),(17,27),(20,6)]:p.dot(x,y,c[1])
    p.line([(15,10),(16,11),(15,12)],c[0]);p.dot(16,10,c[7]);p.dot(14,0,YEW[6])
    return p
def horn():
    p=Pixel('One aurochs horn: broad keratin base, ridged warm grey surface and a swept dark pointed tip.')
    p.poly([(3,29),(2,23),(6,18),(13,15),(19,12),(24,7),(26,1),(29,3),(29,10),(26,18),(21,24),(12,28)],'#342f29');p.poly([(4,25),(7,20),(14,18),(21,14),(26,9),(27,4),(27,12),(24,19),(18,24),(10,27)],'#81755d');p.line([(5,24),(11,20),(19,17),(24,12)],'#c6b794',3);p.line([(6,22),(11,20),(18,17)],'#e5d5ac')
    for x,y in [(8,21),(13,19),(18,16),(23,12)]:p.line([(x,y),(x+2,y+3)],'#5b5244')
    p.line([(25,8),(27,2)],'#181a18',2);return p
def block_designs():
    out={n+'_planks':planks(n) for n in ['pine','willow','yew','tea','coca']}
    bark=Pixel('Yew reddish-grey peeling bark, vertical plates and deep irregular fissures.',16)
    bark.rect((0,0,15,15),'#694a3b')
    for x,width,col in [(0,2,'#49382f'),(3,3,'#88634d'),(7,2,'#ad8162'),(10,3,'#765340'),(14,2,'#43362e')]:
        bark.rect((x,0,min(15,x+width-1),15),col)
    for pts in [[(2,0),(1,4),(2,8),(1,13),(2,15)],[(6,0),(5,5),(6,9),(5,15)],[(12,0),(13,5),(12,10),(13,15)]]:bark.line(pts,'#332d27');bark.line([(x+1,y) for x,y in pts],'#ba8e6b')
    # Deliberate short peeling plates, split fibres and knots at native16px.
    for x,y in [(3,3),(8,6),(11,12),(4,13)]:bark.line([(x,y),(x+1,y+1),(x,y+3)],'#c09b75')
    for pts in [[(3,0),(3,2),(4,3)],[(8,0),(9,2),(9,4)],[(10,5),(11,7),(11,9)],[(3,6),(4,8),(3,10)],[(7,11),(8,13),(8,15)],[(14,3),(15,4)],[(0,8),(0,11)]]:bark.line(pts,BARK[2])
    for pts in [[(4,0),(4,1)],[(8,2),(8,4)],[(10,7),(10,8)],[(4,7),(5,8)],[(7,12),(7,14)],[(14,4),(14,6)],[(0,9),(0,10)]]:bark.line(pts,BARK[7])
    for x,y in [(3,5),(4,11),(7,4),(8,9),(10,2),(11,10),(14,8),(0,14),(9,14)]:bark.dot(x,y,BARK[5])
    bark.line([(10,11),(9,12),(10,13),(11,12),(10,11)],BARK[1]);bark.dot(10,12,BARK[8]);bark.dot(9,11,BARK[6])
    # Small peeling islands break the long plates; the original tile border stays exact.
    for pts,col in [([(3,2),(5,3),(5,5)],BARK[1]), ([(4,2),(5,3),(4,4)],BARK[7]),
                    ([(7,5),(9,6),(9,8)],BARK[3]), ([(8,5),(9,6),(8,7)],BARK[8]),
                    ([(11,3),(12,4),(11,6)],BARK[0]), ([(10,3),(11,4),(10,5)],BARK[6]),
                    ([(2,9),(3,10),(4,10)],BARK[0]), ([(2,10),(3,11),(4,11)],BARK[6]),
                    ([(5,11),(6,12),(5,14)],BARK[2]), ([(6,11),(7,12),(6,13)],BARK[7]),
                    ([(12,9),(14,10),(13,12)],BARK[2]), ([(12,10),(13,11),(12,12)],BARK[5])]:bark.line(pts,col)
    bark.line([(4,6),(3,7),(4,8),(5,7),(4,6)],BARK[0]);bark.dot(4,7,BARK[6])
    bark.line([(9,9),(8,10),(9,11)],BARK[1]);bark.dot(9,10,BARK[8])
    out['yew_log']=bark;end=Pixel('Warm yew heartwood and pale sapwood rings within an irregular bark rim.',16);end.rect((0,0,15,15),'#49382f')
    for a,b,col in [(1,14,YEW[5]),(3,12,YEW[1]),(4,11,YEW[4]),(6,9,YEW[2]),(7,8,YEW[6])]:end.rect((a,a,b,b),col)
    end.line([(1,2),(5,5),(7,6)],YEW[0]);end.line([(13,13),(10,11)],YEW[0])
    for pts in [[(2,3),(2,10),(3,12)],[(4,3),(10,3),(12,5)],[(5,10),(6,11),(10,11)],[(6,6),(9,6),(10,7)],[(8,8),(9,9)]]:end.line(pts,YEW[3])
    for x,y in [(0,2),(0,9),(3,15),(9,0),(15,5),(15,12),(11,15)]:end.dot(x,y,BARK[5])
    out['yew_log_top']=end
    leaves=Pixel('Dark evergreen yew sprays with short flat paired needles and real open gaps.',16)
    for cx,cy,dx in [(1,2,1),(8,1,1),(5,8,1),(13,6,-1),(0,13,1),(12,13,-1)]:
        for i in range(7):
            x=cx+dx*i;y=cy+i//2
            if 0<=x<16 and 0<=y<16:leaves.dot(x,y,GREEN[1]);leaves.line([(x,y),(max(0,min(15,x-dx)),max(0,y-2))],GREEN[3]);leaves.line([(x,y),(max(0,min(15,x+dx)),min(15,y+2))],GREEN[2])
    out['yew_leaves']=leaves;plant=Pixel('A young yew sapling with upright stem and tiered evergreen needle fans.',16);plant.line([(8,15),(8,2)],YEW[1],2)
    for y,width in [(4,3),(7,5),(10,6)]:plant.line([(8-width,y+2),(8,y),(8+width,y+2)],GREEN[1],3);plant.line([(8-width,y+1),(8,y-1),(8+width,y+1)],GREEN[4])
    out['yew_sapling']=plant
    for p in out.values():p.pixel_source='scripts/pixel_art/wood_archery.py'
    return out
def item_designs():
    out={'longbow':bow(False,0),'horn_bow':bow(True,0),'stone_arrow':arrow(),'poison_arrow':arrow(True),'aurochs_horn':horn(),'yew_branch':twig(True),'small_branch':twig()}
    for name,horned in [('longbow',False),('horn_bow',True)]:
        for n in range(3):out[name+'_pulling_'+str(n)]=bow(horned,n+1)
    for p in out.values():p.pixel_source='scripts/pixel_art/wood_archery.py'
    return out
