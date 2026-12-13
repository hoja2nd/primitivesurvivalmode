"""Detect overlapping, same-facing horizontal faces in the three native dish models."""
from pathlib import Path
from zipfile import ZipFile
import argparse,json,math
ROOT=Path(__file__).resolve().parents[1]
PREFIX='assets/primitive_survival/models/block/'
NAMES=('stone_lamp','stone_lamp_filled','stone_lamp_lit')
EPS=1e-7
def cross(a,b,p):return (b[0]-a[0])*(p[1]-a[1])-(b[1]-a[1])*(p[0]-a[0])
def intersect(subject,clip):
    result=subject
    for a,b in zip(clip,clip[1:]+clip[:1]):
        incoming=result;result=[]
        if not incoming:break
        previous=incoming[-1];ps=cross(a,b,previous)
        for current in incoming:
            cs=cross(a,b,current)
            if (cs>=-EPS)!=(ps>=-EPS):
                t=ps/(ps-cs);result.append((previous[0]+t*(current[0]-previous[0]),previous[1]+t*(current[1]-previous[1])))
            if cs>=-EPS:result.append(current)
            previous,ps=current,cs
    return result
def area(poly):return abs(sum(a[0]*b[1]-a[1]*b[0] for a,b in zip(poly,poly[1:]+poly[:1])))/2 if poly else 0
def overlaps(model):
    faces=[]
    for index,e in enumerate(model['elements']):
        if 'up' not in e['faces']:continue
        a,b=e['from'],e['to'];points=[(a[0],a[2]),(b[0],a[2]),(b[0],b[2]),(a[0],b[2])]
        if 'rotation' in e:
            rotation=e['rotation'];assert rotation['axis']=='y';ox,_,oz=rotation['origin'];angle=math.radians(rotation['angle']);c,s=math.cos(angle),math.sin(angle)
            points=[(ox+c*(x-ox)+s*(z-oz),oz-s*(x-ox)+c*(z-oz)) for x,z in points]
        faces.append((index,b[1],points))
    return [(a,b,area(intersect(p,q))) for i,(a,y,p) in enumerate(faces) for b,z,q in faces[i+1:] if abs(y-z)<EPS and area(intersect(p,q))>EPS]
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--baseline');args=parser.parse_args();result={}
    for name in NAMES:
        current=json.loads((ROOT/'src/main/resources'/PREFIX/(name+'.json')).read_text());found=overlaps(current);assert not found,(name,found);result[name]=len(found)
    if args.baseline:
        old=next(p for folder in ('mods','previous-mods') if (p:=ROOT/f'dist/{folder}/primitive-survival-{args.baseline}.jar').exists())
        with ZipFile(old) as z:
            prior={name:len(overlaps(json.loads(z.read(PREFIX+name+'.json')))) for name in NAMES};assert all(prior.values()),prior;print('OLD_STONE_LAMP_OVERLAPPING_FACES',json.dumps(prior))
    print('STONE_LAMP_SURFACES_OK',json.dumps(result))
if __name__=='__main__':main()
