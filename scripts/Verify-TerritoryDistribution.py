"""0.15.1 territorial pursuit/foliage/ledge and crop soil/5x grass scope; existing art stays frozen."""
from pathlib import Path
from zipfile import ZipFile
import json,hashlib,os
root=Path(__file__).resolve().parents[1];version='0.15.1';previous='0.15.0'
jar=root/f'dist/mods/primitive-survival-{version}.jar';old=root/f'dist/previous-mods/primitive-survival-{previous}.jar'
families=['dev/primitivesurvival/entities/AnimalBrain','dev/primitivesurvival/entities/AnimalAIConfig','dev/primitivesurvival/mixin/AnimalBrainMixin']
added={'dev/primitivesurvival/entities/AnimalSight.class','dev/primitivesurvival/entities/AnimalSight$1.class','dev/primitivesurvival/mixin/AnimalSensingMixin.class','dev/primitivesurvival/mixin/GrassSpreadMixin.class','data/primitive_survival/tags/block/protects_soil_from_grass.json'}
metadata={'fabric.mod.json','primitive_survival.mixins.json','data/primitive_survival/animal_ai/default.json'}
with ZipFile(old) as a,ZipFile(jar) as b:
 before,after=set(a.namelist()),set(b.namelist());assert not before-after
 assert {n for n in after-before if not n.endswith('/')}==added
 changed={n for n in before if a.read(n)!=b.read(n)}
 assert all(n in metadata or any(n==f+'.class' or n.startswith(f+'$') and n.endswith('.class') for f in families) for n in changed),changed
 x,y=json.loads(a.read('data/primitive_survival/animal_ai/default.json')),json.loads(b.read('data/primitive_survival/animal_ai/default.json'))
 assert y['primitive_survival:aurochs'].pop('step_height')==1 and x==y,'Only aurochs step height data changes'
 x,y=json.loads(a.read('primitive_survival.mixins.json')),json.loads(b.read('primitive_survival.mixins.json'));y['mixins'].remove('AnimalSensingMixin');y['mixins'].remove('GrassSpreadMixin');assert x==y
 x,y=json.loads(a.read('fabric.mod.json')),json.loads(b.read('fabric.mod.json'));assert x.pop('version')==previous and y.pop('version')==version and x==y
 frozen_classes=sum(n.endswith('.class') and n not in changed for n in before)
 frozen_pngs=sum(n.endswith('.png') for n in before)
 assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
pack=root/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(root/f'dist/PrimitiveSurvival-{previous}.mrpack') as a,ZipFile(pack) as b:
 x,y=json.loads(a.read('modrinth.index.json')),json.loads(b.read('modrinth.index.json'));assert x['files']==y['files'] and x['dependencies']==y['dependencies']
 an=set(a.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{previous}.jar'}
 bn=set(b.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{version}.jar'}
 assert an==bn and all(a.read(n)==b.read(n) for n in an)
 assert b.read('overrides/mods/'+jar.name)==jar.read_bytes()
build=root/os.environ.get('PRIMITIVE_BUILD_DIRECTORY','build');assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,changedPreviousRuntimeClasses=sorted(n for n in changed if n.endswith('.class')),addedRuntimeClasses=sorted(n for n in added if n.endswith('.class')),addedData=sorted(n for n in added if not n.endswith('.class')),unchangedRuntimeClasses=frozen_classes,allPNGsExact=frozen_pngs,allOtherRecipesWorldgenEffectsAndJarPayloadsExact=True,externalPackFilesExact=True,jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
(root/'reports/territory-distribution-0.15.1.json').write_text(json.dumps(report,indent=2)+'\n');print('TERRITORY_DISTRIBUTION_OK',json.dumps(report))
