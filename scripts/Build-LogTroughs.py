"""Native block models: stripped grain on every face, with debarked cross-cut rings."""
from pathlib import Path
from zipfile import ZipFile
import json,re,sys
R=Path(__file__).resolve().parents[1];RES=R/'src/main/resources';CHECK='--check' in sys.argv
jar=next(p for p in (R/'.gradle/loom-cache/minecraftMaven').rglob('*.jar') if 'clientOnly' in p.name and 'sources' not in p.name)
z=ZipFile(jar)
def read(n):
 p=RES/n
 if p.exists():return json.loads(p.read_text(encoding='utf8'))
 return json.loads(z.read(n))
def output(n,v):
 p=RES/n;s=json.dumps(v,ensure_ascii=False,indent=2)+'\n'
 if CHECK:assert p.read_text(encoding='utf8')==s,n
 elif not p.exists() or p.read_text(encoding='utf8')!=s:p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(s.encode('utf8'))
def path(ident,kind):
 ns,name=(ident if ':' in ident else 'minecraft:'+ident).split(':');return f'assets/{ns}/{kind}/{name}.json'
def model(ident):
 j=read(path(ident,'models'));d=model(j['parent']) if 'parent'in j and not j['parent'].startswith('builtin/') else {};return d|j.get('textures',{})
def texture(d,key):
 v=d.get(key,d.get('all',d.get('side')))
 while v.startswith('#'):v=d[v[1:]]
 return v
def element(a,b,faces):return {'from':a,'to':b,'faces':{f:{'texture':t} for f,t in faces.items()}}
def grain_uv(e):
 # One source texel per model unit, including two-unit rims and three-unit bases.
 # Grain runs along X; end grain keeps native automatic cross-cut coordinates.
 x,y,z=e['from'];X,Y,Z=e['to']
 crops={'up':[z,16-X,Z,16-x],'down':[16-Z,x,16-z,X],
        'north':[16-Y,16-X,16-y,16-x],'south':[16-Y,x,16-y,X]}
 for face,uv in crops.items():
  if face in e['faces']:e['faces'][face].update(uv=uv,rotation=90 if face in ['up','south'] else 270)
rows=[]
files=set(n for n in z.namelist() if n.startswith('assets/minecraft/blockstates/') and re.search(r'_(log|wood|stem|hyphae)\.json$',n))|{p.relative_to(RES).as_posix() for p in (RES/'assets/primitive_survival/blockstates').glob('*_log.json')}
for n in sorted(files):
 ns=n.split('/')[1];name=Path(n).stem;source=ns+':'+name;j=read(n);variants=j.get('variants',{});chosen=next((v for k,v in variants.items() if 'axis=y' in k),None)
 if chosen is None:continue
 if isinstance(chosen,list):chosen=chosen[0]
 d=model(chosen['model']);side=texture(d,'side');end=texture(d,'end')
 base=name.replace('_wood','_log').replace('_hyphae','_stem')
 if base!=name:
  q=read(f'assets/{ns}/blockstates/{base}.json');v=next(v for k,v in q['variants'].items() if 'axis=y'in k);end=texture(model(v['model']),'end')
 # Cut ends must use the stripped material too, rather than the bark-framed raw log top.
 stripped='stripped_'+base if not base.startswith('stripped_') else base
 if ns=='primitive_survival' and name=='willow_log':side='primitive_survival:block/willow_stripped'
 else:
  q=read(f'assets/{ns}/blockstates/{stripped}.json');v=next(v for k,v in q['variants'].items() if 'axis=y'in k);sd=model(v['model']);side=texture(sd,'side');end=texture(sd,'end')
 if ns=='primitive_survival':end='primitive_survival:block/trough_debarked_'+base.removeprefix('stripped_').removesuffix('_log')+'_end'
 key=name+'_trough';rows.append({'source':source,'id':'primitive_survival:'+key,'side':side,'end':end})
 for part,span in [('single',1),('left',3),('middle',3),('right',3),('left',2),('right',2)]:
  low=part in ['single','left'];high=part in ['single','right']
  faces={f:'#side' for f in ['up','down','north','south','west','east']}
  elems=[element([0,0,0],[16,3,16],faces),element([0,3,0],[16,16,2],faces),element([0,3,14],[16,16,16],faces)]
  for e in elems:
   if low:e['faces']['west']['texture']='#end'
   else:e['faces'].pop('west')
   if high:e['faces']['east']['texture']='#end'
   else:e['faces'].pop('east')
  if low:elems.append(element([0,3,2],[2,16,14],faces|{'west':'#end','east':'#end'}))
  if high:elems.append(element([14,3,2],[16,16,14],faces|{'east':'#end','west':'#end'}))
  elems[0]['faces']['up']['texture']='#inside';elems[1]['faces']['south']['texture']='#inside';elems[2]['faces']['north']['texture']='#inside'
  for e in elems:grain_uv(e)
  suffix=part+('_2' if span==2 else '')
  output(f'assets/primitive_survival/models/block/{key}_{suffix}.json',{'parent':'minecraft:block/block','ambientocclusion':False,'textures':{'particle':side,'side':side,'end':end,'inside':side},'elements':elems})
 multipart=[]
 for axis,rot in [('x',0),('z',90)]:
  for part in ['single','left','middle','right']:
   for span in [1,2,3]:
    suffix=part+('_2' if span==2 and part in ['left','right'] else '')
    multipart.append({'when':{'axis':axis,'part':part,'span':str(span)},'apply':{'model':f'primitive_survival:block/{key}_{suffix}','y':rot}})
   for level in [1,2,3]:multipart.append({'when':{'axis':axis,'part':part,'level':str(level)},'apply':{'model':f'primitive_survival:block/trough_water_{part}_{level}','y':rot}})
 output(f'assets/primitive_survival/blockstates/{key}.json',{'multipart':multipart})
 output(f'assets/primitive_survival/models/item/{key}.json',{'parent':f'primitive_survival:block/{key}_single'})
 output(f'assets/primitive_survival/items/{key}.json',{'model':{'type':'minecraft:model','model':f'primitive_survival:item/{key}'}})
 output(f'data/primitive_survival/loot_table/blocks/{key}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'primitive_survival:'+key}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
for part in ['single','left','middle','right']:
 for level,y in [(1,6),(2,10),(3,14)]:
  a=2 if part in ['single','left'] else 0;b=14 if part in ['single','right'] else 16
  output(f'assets/primitive_survival/models/block/trough_water_{part}_{level}.json',{'textures':{'water':'minecraft:block/water_still','particle':'minecraft:block/water_still'},'elements':[{'from':[a,y,2],'to':[b,y,14],'faces':{'up':{'texture':'#water','tintindex':0}}}]})
output('data/primitive_survival/world/log_troughs.json',rows)
output('data/primitive_survival/tags/block/log_troughs.json',{'replace':False,'values':[r['id'] for r in rows]})
# Append only the new block IDs to the existing mining tag; all older entries stay in order.
for kind in ['mineable/axe']:
 n='data/minecraft/tags/block/'+kind+'.json';p=RES/n;j=json.loads(p.read_text()) if p.exists() else {'replace':False,'values':[]};output(n,j|{'values':j['values']+[r['id'] for r in rows if r['id'] not in j['values']]})
for lang in ['ko_kr','en_us']:
 n='assets/primitive_survival/lang/'+lang+'.json';j=read(n)
 for row in rows:j['block.'+row['id'].replace(':','.')]='통나무 급수통' if lang=='ko_kr' else 'Log Water Trough'
 j['primitive.trough.carve']='가로 통나무: 금속 도끼로 우클릭 · 아무 망치 필요' if lang=='ko_kr' else 'Right-click a horizontal log with a metal axe; any hammer is required'
 j['primitive.trough.need_hammer']='망치가 필요합니다' if lang=='ko_kr' else 'A hammer is required'
 output(n,j)
print('LOG_TROUGHS_MODELS_OK',len(rows),'wood variants; debarked sides inside/out; unit-scale cropped grain UVs and no internal end faces')
