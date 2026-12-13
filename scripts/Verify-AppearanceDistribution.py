"""Audit the first-join character feature while preserving every prior artwork/data/other runtime file."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,os
ROOT=Path(__file__).resolve().parents[1];VERSION='0.16.0';PREVIOUS='0.15.6'
jar=ROOT/f'dist/mods/primitive-survival-{VERSION}.jar';pack=ROOT/f'dist/PrimitiveSurvival-{VERSION}.mrpack'
existing={'dev/primitivesurvival/PrimitiveSurvival.class','dev/primitivesurvival/client/PrimitiveSurvivalClient.class','primitive_survival.client.mixins.json','fabric.mod.json','META-INF/MANIFEST.MF','assets/primitive_survival/lang/ko_kr.json','assets/primitive_survival/lang/en_us.json'}
with ZipFile(ROOT/f'dist/previous-mods/primitive-survival-{PREVIOUS}.jar') as a,ZipFile(jar) as b:
    before=set(a.namelist());after=set(b.namelist());assert not before-after
    added=after-before
    assert all(n.endswith('/') or n.startswith(('dev/primitivesurvival/appearance/','dev/primitivesurvival/client/appearance/','assets/primitive_survival/textures/appearance/')) or n in {'dev/primitivesurvival/client/mixin/AppearancePlayerMixin.class','dev/primitivesurvival/client/mixin/AppearancePlayerInfoMixin.class','data/primitive_survival/appearance/presets.json'} for n in added),sorted(added)
    changed={n for n in before if a.read(n)!=b.read(n)};assert changed==existing,sorted(changed)
    for lang in ['ko_kr','en_us']:
        name=f'assets/primitive_survival/lang/{lang}.json';x,y=json.loads(a.read(name)),json.loads(b.read(name));assert all(y[k]==v for k,v in x.items());assert all(k.startswith('primitive.appearance.') for k in set(y)-set(x))
    x,y=json.loads(a.read('fabric.mod.json')),json.loads(b.read('fabric.mod.json'));assert x.pop('version')==PREVIOUS and y.pop('version')==VERSION and x==y
    x,y=json.loads(a.read('primitive_survival.client.mixins.json')),json.loads(b.read('primitive_survival.client.mixins.json'))
    for mixin in ['AppearancePlayerMixin','AppearancePlayerInfoMixin']:y['client'].remove(mixin)
    assert x==y
    def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r\n ','').splitlines() if ': ' in line)
    x,y=manifest(a),manifest(b);key='Fabric-Loom-Client-Only-Entries'
    for name in added:
        if name.startswith('dev/primitivesurvival/client/') and name.endswith('.class'):
            assert name+';' in y[key];y[key]=y[key].replace(name+';','')
    assert x==y, 'Unrelated distribution manifest fields changed'
    assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
    frozen_classes=sum(n.endswith('.class') and n not in changed for n in before);frozen_pngs=sum(n.endswith('.png') for n in before)
with ZipFile(ROOT/f'dist/PrimitiveSurvival-{PREVIOUS}.mrpack') as a,ZipFile(pack) as b:
    x,y=json.loads(a.read('modrinth.index.json')),json.loads(b.read('modrinth.index.json'));assert x['files']==y['files'] and x['dependencies']==y['dependencies']
    an=set(a.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{PREVIOUS}.jar'};bn=set(b.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{VERSION}.jar'}
    assert an==bn and all(a.read(n)==b.read(n) for n in an);assert b.read('overrides/mods/'+jar.name)==jar.read_bytes()
build=ROOT/os.environ.get('PRIMITIVE_BUILD_DIRECTORY','build');assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=VERSION,allPreviousPNGsByteExact=frozen_pngs,unchangedOtherRuntimeClasses=frozen_classes,allPriorDataRecipesWorldgenEquipmentExact=True,allExternalPackPayloadsExact=True,changedPreviousEntries=sorted(changed),addedEntries=sorted(added),jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
(ROOT/f'reports/appearance-distribution-{VERSION}.json').write_text(json.dumps(report,indent=2)+'\n');print('APPEARANCE_DISTRIBUTION_OK',json.dumps(report))
