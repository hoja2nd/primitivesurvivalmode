"""0.10.3 native-coordinate detail passes; fixed tree silhouettes and distinct foliage icons."""
from pixel_art.brewing import Pixel
from pixel_art.brewing_revision import TEA,COCA,WILLOW,WOOD,timber,tea,coca

SPECIES={'tea':TEA,'coca':COCA,'willow':WILLOW}
BARK={'tea':['#333329','#53513e','#777254','#a1956a','#c4b483'],
      'coca':['#49382b','#70543c','#96734e','#b99061','#d2b581'],
      'willow':['#343128','#534c3b','#776b50','#9e8a65','#c4ad7b']}

def within(p,x,y,color):
    if 0<=x<p.im.width and 0<=y<p.im.height and p.im.getpixel((x,y))[3]:p.dot(x,y,color)

def foliage(kind):
    p=Pixel('Mature '+kind+' foliage cluster with overlapping leaves and fine petiole veins; no sapling trunk or roots.')
    c=SPECIES[kind]
    p.line([(9,25),(17,17),(25,12)],WOOD[1]);p.line([(13,21),(5,17)],WOOD[2]);p.line([(17,17),(12,7)],WOOD[2])
    for x,y in [(4,12),(9,4),(17,2),(24,6),(24,15),(16,15),(9,20),(2,21)]:
        if kind=='willow':
            p.poly([(x,y),(x+3,y+1),(x+4,y+7),(x+2,y+10),(x,y+5)],c[0]);p.line([(x+1,y+1),(x+2,y+6),(x+2,y+8)],c[3]);p.line([(x+2,y+2),(x+3,y+5)],c[2])
        else:
            pts=[(x,y+3),(x+1,y),(x+4,y-1),(x+7,y+1),(x+7,y+4),(x+4,y+7),(x+1,y+7)]
            p.poly(pts,c[0]);p.poly([(x+1,y+3),(x+3,y+1),(x+6,y+2),(x+5,y+5),(x+2,y+6)],c[2]);p.line([(x+1,y+6),(x+5,y+1)],c[4])
            for dx,dy in [(2,4),(3,3),(4,2)]:p.dot(x+dx-1,y+dy-1,c[1]);p.dot(x+dx+1,y+dy+1,c[3])
            if kind=='tea':
                for dx,dy in [(0,2),(2,0),(7,2),(6,5),(2,7)]:p.dot(x+dx,y+dy,c[1])
    return p

def detailed_timber(kind):
    p=timber(kind);silhouette=p.im.copy();c=BARK[kind]
    p.note='Same trunk-section silhouette, refined split bark, pores, oblique end-grain rings and radial checks: '+kind
    for pts,tone in [([(6,14),(7,17),(6,20),(8,23)],0), ([(10,16),(10,19),(12,22),(12,26)],0), ([(18,17),(19,19),(18,22),(17,24)],0), ([(22,15),(23,17),(22,19)],3), ([(25,12),(25,16),(26,18),(24,22)],0)]:
        for (x,y) in pts:within(p,x,y,c[tone]);within(p,x+1,y,c[2])
    for x,y in [(6,12),(9,17),(7,24),(11,25),(18,27),(21,22),(25,20),(23,13)]:within(p,x,y,c[3]);within(p,x,y+1,c[0])
    for pts,tone in [([(9,10),(12,7),(17,5),(23,8),(20,10),(15,13),(9,10)],2), ([(13,9),(17,7),(20,8),(16,10),(13,9)],1), ([(8,10),(10,11)],0), ([(19,5),(18,7)],0), ([(22,10),(21,9)],0)]:p.line(pts,c[tone])
    for y in range(32):
        for x in range(32):
            if silhouette.getpixel((x,y))[3]==0:p.im.putpixel((x,y),(0,0,0,0))
    return p

def item_overrides():
    result={kind+'_log':detailed_timber(kind) for kind in SPECIES}
    for kind in SPECIES:result[kind+'_leaf_block' if kind!='willow' else 'willow_leaves']=foliage(kind)
    for kind,make in [('tea',tea),('coca',coca)]:
        p=make();c=SPECIES[kind]
        for x,y in [(7,20),(11,17),(19,13),(24,9),(8,24),(20,19)]:within(p,x,y,c[3]);within(p,x+1,y-1,c[1])
        result[kind+'_leaves']=p
    for p in result.values():p.pixel_source='scripts/pixel_art/foliage_revision.py'
    return result

def refine_blocks(result):
    # Coordinates inside the existing leaf alpha preserve every open gap and overall leaf shape.
    for kind,c in SPECIES.items():
        name=kind+'_leaf_block' if kind!='willow' else 'willow_leaves';p=result[name]
        for x,y in [(1,0),(7,1),(13,0),(3,7),(10,8),(15,9),(0,13),(7,14)]:
            marks=[(1,1,4),(1,3,1),(0,4,3),(2,2,2)] if kind=='willow' else [(0,1,3),(1,2,1),(2,1,3),(0,3,4),(1,4,1)]
            for dx,dy,tone in marks:within(p,x+dx,y+dy,c[tone])
        p.note+=' Fine midribs and restrained folded-leaf light, identical silhouette/air gaps.';p.pixel_source='scripts/pixel_art/foliage_revision.py'
        for part in ['log','top']:
            p=result[kind+'_'+part];c=BARK[kind]
            if part=='log':
                for x,y in [(3,2),(8,3),(13,7),(3,10),(8,12),(12,2)]:
                    p.line([(x,y),(x-1,y+1),(x,y+2)],c[0]);p.dot(x+1,y,c[3]);p.dot(x+1,y+2,c[2])
                if kind=='willow':p.line([(6,6),(5,7),(6,9),(7,8),(6,6)],c[0]);p.dot(6,7,c[4])
                elif kind=='coca':
                    for x,y in [(3,5),(8,9),(12,12)]:p.line([(x,y),(x+2,y)],c[3]);p.dot(x+1,y+1,c[0])
                else:p.line([(10,5),(9,6),(10,8)],c[0]);p.dot(10,6,c[3])
            else:
                for pts,tone in [([(3,2),(4,3)],0), ([(11,2),(10,4)],0), ([(2,11),(4,10)],0), ([(10,13),(10,11)],0), ([(5,6),(6,5),(9,5)],2), ([(10,7),(10,9),(9,10)],4), ([(6,10),(5,9)],0)]:p.line(pts,c[tone])
            p.note+=' Small bark fissures, lenticels and growth-ring checks; original tiling edges retained.';p.pixel_source='scripts/pixel_art/foliage_revision.py'
    p=result['willow_stripped']
    for x,y in [(3,2),(7,5),(11,2),(4,10),(10,11)]:p.line([(x,y),(x,y+1),(x+1,y+2)],'#927655');p.dot(x+1,y,'#c5a87a')
    p.note+=' Fine exposed wood fibers; fixed silhouette and tiling edges.';p.pixel_source='scripts/pixel_art/foliage_revision.py'
    return result
