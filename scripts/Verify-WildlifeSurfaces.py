"""Inspect native baked quads, using convex polygon clipping rather than bounding boxes."""
from pathlib import Path
import argparse,json,hashlib

def dot(a,b):return sum(x*y for x,y in zip(a,b))
def sub(a,b):return [x-y for x,y in zip(a,b)]
def area(p):return sum(p[i][0]*p[(i+1)%len(p)][1]-p[(i+1)%len(p)][0]*p[i][1] for i in range(len(p)))*.5 if len(p)>2 else 0
def cross(a,b):return a[0]*b[1]-a[1]*b[0]
def overlap(a,b):
    normal=a['normal']
    if dot(normal,b['normal'])<.999999:return 0
    if any(abs(dot(normal,sub(v,a['vertices'][0])))>2e-5 for v in b['vertices']):return 0
    axis=max(range(3),key=lambda i:abs(normal[i]));project=lambda p:[v for i,v in enumerate(p) if i!=axis]
    subject=[project(v) for v in a['vertices']];clip=[project(v) for v in b['vertices']]
    if area(clip)<0:clip.reverse()
    for i,p in enumerate(clip):
        q=clip[(i+1)%len(clip)];edge=sub(q,p);before=subject;subject=[]
        if not before:break
        previous=before[-1];pd=cross(edge,sub(previous,p))
        for v in before:
            vd=cross(edge,sub(v,p))
            if (vd>=0)!=(pd>=0):
                fraction=pd/(pd-vd);subject.append([previous[j]+fraction*(v[j]-previous[j]) for j in range(2)])
            if vd>=0:subject.append(v)
            previous,pd=v,vd
    return abs(area(subject))/abs(normal[axis])

def inspect(data):
    results=[]
    for species,faces in data.items():
        for i,a in enumerate(faces):
            for b in faces[i+1:]:
                if a['part']==b['part'] and a['cube']==b['cube']:continue
                amount=overlap(a,b)
                if amount>1e-4:results.append(dict(species=species,a=a['part'],b=b['part'],normal=a['normal'],squarePixels=round(amount,5)))
    return results

def covered(point,normal,faces):
    for other in faces:
        denominator=dot(normal,other['normal'])
        if abs(denominator)<1e-6:continue
        distance=dot(sub(other['vertices'][0],point),other['normal'])/denominator
        if distance<1e-4:continue
        hit=[point[i]+normal[i]*distance for i in range(3)];poly=other['vertices'];signs=[]
        for i,a in enumerate(poly):
            edge=sub(poly[(i+1)%4],a);d=sub(hit,a);c=[edge[1]*d[2]-edge[2]*d[1],edge[2]*d[0]-edge[0]*d[2],edge[0]*d[1]-edge[1]*d[0]];signs.append(dot(c,other['normal']))
        if all(s>=-1e-6 for s in signs) or all(s<=1e-6 for s in signs):return other['part']
    return None

def texel_point(f,u,v):
    v0,v1,v2,v3=f['vertices'];uv0,uv1,uv2,uv3=f['uv'];tx=(u-uv1[0])/(uv0[0]-uv1[0]);ty=(v-uv1[1])/(uv2[1]-uv1[1]);return [v1[i]+tx*(v0[i]-v1[i])+ty*(v2[i]-v1[i]) for i in range(3)]

def eye_visibility(data,manifest_path=None):
    from PIL import Image
    root=Path(__file__).resolve().parents[1];manifest=json.loads((manifest_path or root/'art/pixels/wildlife-0.13.1/manifest.json').read_text())
    visible=0
    for species,faces in data.items():
        image=Image.open(root/f'src/main/resources/assets/primitive_survival/textures/entity/{species}.png').convert('RGBA')
        if 'eyeSamples' in manifest[species]:
            marks=[(x,y,1,1) for x,y,*rgba in manifest[species]['eyeSamples']]
            expected={(x,y):tuple(rgba) for x,y,*rgba in manifest[species]['eyeSamples']}
        else:marks=manifest[species]['eyeMarks'];expected=None
        for x,y,w,h in marks:
            for px in range(x,x+w):
                for py in range(y,y+h):
                    u,v=(px+.5)/128,(py+.5)/96
                    matches=[f for f in faces if f['part'] in ['/head','/head/brow'] and min(uv[0] for uv in f['uv'])<u<max(uv[0] for uv in f['uv']) and min(uv[1] for uv in f['uv'])<v<max(uv[1] for uv in f['uv'])]
                    assert len(matches)==1,(species,px,py,'native eye UV face')
                    f=matches[0];obstacle=covered(texel_point(f,u,v),f['normal'],faces)
                    assert obstacle is None,(species,f['part'],px,py,'eye covered by',obstacle)
                    if expected:assert image.getpixel((px,py))==expected[px,py]
                    else:assert image.getpixel((px,py)) in [(244,241,232,255),(8,11,12,255)]
                    visible+=1
    print(f'NATIVE_EYES_VISIBLE_OK {visible} white/pupil texel centers traced through the actual baked head/front/side surfaces; no covering cuboids')

def apply_mouflon_horns(data, snapshot):
    horns = json.loads(snapshot)['mouflon']
    parts = [face['part'] for face in horns]
    assert len(parts) == 100 and parts.count('/head/horns/horn_-1') == parts.count('/head/horns/horn_1') == 50
    body = [face for face in data['mouflon'] if not face['part'].startswith('/head/horns/')]
    data['mouflon'] = body + horns

def main():
    p=argparse.ArgumentParser();p.add_argument('faces',type=Path);p.add_argument('--baseline',type=Path);p.add_argument('--eyes',action='store_true');p.add_argument('--eye-manifest',type=Path);p.add_argument('--contract',action='store_true');p.add_argument('--check',action='store_true')
    p.add_argument('--mouflon-horns',type=Path,help='Neutral runtime horn faces to audit with the archived body')
    args=p.parse_args();data=json.loads(args.faces.read_text())
    horn_snapshot = args.mouflon_horns.read_text(encoding='utf-8') if args.mouflon_horns else None
    if args.contract:
        root=Path(__file__).resolve().parents[1];contract=json.loads((args.faces.parent/'geometry-contract.json').read_text())
        for name,sha in contract['sourceSHA256'].items():assert hashlib.sha256((root/name).read_text(encoding='utf-8').encode('utf-8')).hexdigest()==sha,'Native geometry export must be refreshed after source changes: '+name
        assert hashlib.sha256(args.faces.read_text(encoding='utf-8').encode('utf-8')).hexdigest()==contract['exportSHA256'][args.faces.name]
        if horn_snapshot is not None:
            assert hashlib.sha256(horn_snapshot.encode('utf-8')).hexdigest() == contract['mouflonHornExportSHA256']
    if args.baseline:
        old=json.loads(args.baseline.read_text());assert old.keys()==data.keys()
        largest=0
        for species,faces in data.items():
            assert len(faces)==len(old[species]),'Cube topology must remain identical'
            for a,b in zip(old[species],faces):
                assert a['part']==b['part'] and a['cube']==b['cube'] and a['uv']==b['uv'],'Rig and native UV topology must not change'
                for x,y in zip(a['vertices'],b['vertices']):largest=max(largest,max(abs(xx-yy) for xx,yy in zip(x,y)))
        assert largest<.025,('Silhouette changed',largest)
        print(f'FORM_PRESERVATION_OK max native vertex change {largest:.6f}px < 0.025px; rig, cuboids and UVs identical')
    if horn_snapshot is not None:
        apply_mouflon_horns(data, horn_snapshot)
    results=inspect(data)
    print(json.dumps(results,indent=2))
    if args.check:assert not results,'Coincident outward surfaces remain'
    if args.eyes:eye_visibility(data,args.eye_manifest)
    print(f'WILDLIFE_SURFACE_AUDIT co-oriented coplanar overlaps={len(results)}')

if __name__=='__main__':main()
