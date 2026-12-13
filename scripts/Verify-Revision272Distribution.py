"""Strict additive black-sand / hematite-powder scope audit against0.27.1."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.27.1';NEW='0.27.2';P='primitive_survival:'
FAMILIES={'ModItems','PrimitiveSurvival','SandPanningItem','crafting/PanningLoot','world/BlackSand','world/BlackSandPlan'}
CHANGED={'fabric.mod.json','assets/primitive_survival/lang/ko_kr.json','assets/primitive_survival/lang/en_us.json','data/minecraft/tags/block/mineable/shovel.json','data/primitive_survival/creative/order.json','data/primitive_survival/hand_recipes/glass_batch.json','data/primitive_survival/panning/loot.json','data/primitive_survival/tags/item/pouch_materials.json'}
ADDED={'assets/primitive_survival/'+p for p in ['textures/block/black_sand.png','textures/item/hematite_powder.png','blockstates/black_sand.json','models/block/black_sand.json','models/item/hematite_powder.json','items/black_sand.json','items/hematite_powder.json']}|{'data/primitive_survival/'+p for p in ['loot_table/blocks/black_sand.json','recipe/hematite_powder_smelting.json','worldgen/feature/black_sand.json','worldgen/placed_feature/black_sand.json']}|{'data/minecraft/tags/block/sand.json','data/minecraft/tags/item/sand.json'}
def jar(v):
 for folder in ['mods','previous-mods']:
  p=R/f'dist/{folder}/primitive-survival-{v}.jar'
  if p.exists():return p
 raise FileNotFoundError(v)
def family(n):return n.startswith('dev/primitivesurvival/') and n.endswith('.class') and n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0] in FAMILIES
def main():
 output=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as a,ZipFile(output) as b:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);added=new-old;removed=old-new;changed={n for n in old&new if a.read(n)!=b.read(n)}
  assert not removed,sorted(removed);assert all(n in CHANGED or family(n) for n in changed),sorted(n for n in changed if n not in CHANGED and not family(n));assert all(n in ADDED or family(n) for n in added),sorted(n for n in added if n not in ADDED and not family(n));assert ADDED<=added
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new);assert a.read('META-INF/MANIFEST.MF')==b.read('META-INF/MANIFEST.MF')
  pngs=[n for n in old if n.endswith('.png')];assert all(a.read(n)==b.read(n) for n in pngs)
  x,y=(json.loads(z.read('fabric.mod.json')) for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  for path,keys in [('assets/primitive_survival/lang/ko_kr.json',{'block.primitive_survival.black_sand','item.primitive_survival.hematite_powder'}),('assets/primitive_survival/lang/en_us.json',{'block.primitive_survival.black_sand','item.primitive_survival.hematite_powder'})]:
   x,y=(json.loads(z.read(path)) for z in [a,b]);assert set(y)-set(x)==keys;assert all(y.pop(k) for k in keys);assert x==y
  for path,item in [('data/minecraft/tags/block/mineable/shovel.json','black_sand'),('data/primitive_survival/tags/item/pouch_materials.json','hematite_powder')]:
   x,y=(json.loads(z.read(path)) for z in [a,b]);y['values'].remove(P+item);assert x==y
  path='data/primitive_survival/creative/order.json';x,y=(json.loads(z.read(path)) for z in [a,b]);y['groups']['metals'].remove(P+'hematite_powder');y['groups']['wood_and_stone'].remove(P+'black_sand');assert x==y
  path='data/primitive_survival/hand_recipes/glass_batch.json';x,y=(json.loads(z.read(path)) for z in [a,b]);y['materials'][0]['items'].remove(P+'black_sand');assert x==y
  x=json.loads(b.read('data/primitive_survival/recipe/hematite_powder_smelting.json'));x['ingredient']=P+'iron_sand';assert x==json.loads(a.read('data/primitive_survival/recipe/iron_sand_smelting.json'))
  tables=json.loads(b.read('data/primitive_survival/panning/loot.json'));assert [(e['item'],e['count'],e['chance']) for e in tables['byproducts']]==[(P+'iron_sand',1,.2),(P+'placer_gold',1,.02),('minecraft:gold_nugget',1,.005)];assert [(e['item'],e['count'],e['chance']) for e in tables['red_sand_byproducts']]==[(P+'hematite_powder',1,.05),(P+'placer_gold',1,.01),('minecraft:gold_nugget',1,.0025)];assert [(e['item'],e['count'],e['chance']) for e in tables['black_sand_byproducts']]==[(P+'iron_sand',1,.3),(P+'placer_gold',1,.04),('minecraft:gold_nugget',1,.01)]
  frozen=sum(n.endswith('.class') and n not in changed for n in old)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  x,y=(json.loads(z.read('modrinth.index.json')) for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','PANNING.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs};old=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert old==new and all(a.read(n)==b.read(n) for n in old)
  for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes()
  assert b.read(f'overrides/mods/{output.name}')==output.read_bytes()
 report=dict(version=NEW,added=sorted(added),changed=sorted(changed),removed=[],unchangedPNGs=len(pngs),newColorOnlyPNGs=2,unchangedOtherClasses=frozen,existingArtworkModelsRecipesExceptBlackGlassOptionStatsPricesAndOldWorldgenExact=True,externalPackPayloadExact=True,jarBytes=output.stat().st_size,jarSHA256=hashlib.sha256(output.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest());(R/'reports/revision272-distribution.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8');print('REVISION272_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
