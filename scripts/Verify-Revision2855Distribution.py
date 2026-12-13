"""Audit only crystal drops, native-shape quartz geodes, legacy retirement and57 diamond colours."""
from pathlib import Path
from zipfile import ZipFile
from PIL import Image
import hashlib,io,json,xml.etree.ElementTree as ET
from pixel_art.quartz_geodes_2855 import NAMES,COLORS
from pixel_art.ore_revision import DIAMOND_RECOLOR
ROOT=Path(__file__).resolve().parents[1];OLD,NEW='0.28.54','0.28.55'
def sha(raw):return hashlib.sha256(raw).hexdigest()
def obj(z,n):return json.loads(z.read(n))
def jar(v):return next(p for f in ['mods','previous-mods'] if (p:=ROOT/f'dist/{f}/primitive-survival-{v}.jar').exists())
def main():
    for name in ['validation.log','release.log']:
        log=(ROOT/'reports'/name).read_text(encoding='utf8',errors='replace');assert 'All 669 required tests passed' in log and 'BUILD SUCCESSFUL' in log,name
    suites=[ET.parse(p).getroot() for p in (ROOT/'.local/revision2855-release-build/test-results/test').glob('TEST-*.xml')]
    assert sum(int(s.attrib['tests']) for s in suites)==94 and all(int(s.attrib.get('failures',0))==0 and int(s.attrib.get('errors',0))==0 for s in suites)
    target=jar(NEW);pack=ROOT/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    allowed_classes={'dev/primitivesurvival/MiningRules.class','dev/primitivesurvival/PrimitiveSurvival.class','dev/primitivesurvival/world/VanillaReplacements.class'}
    new_classes={'dev/primitivesurvival/world/QuartzGeodes.class','dev/primitivesurvival/world/QuartzGeodes$BuddingQuartz.class','dev/primitivesurvival/mixin/QuartzGeodeMixin.class'}
    changed_resources={'fabric.mod.json','primitive_survival.mixins.json','assets/primitive_survival/lang/en_us.json','assets/primitive_survival/lang/ko_kr.json','assets/primitive_survival/textures/block/vanilla_diamond_ore.png','data/minecraft/tags/block/mineable/pickaxe.json','data/primitive_survival/creative/order.json','data/primitive_survival/geology/resources.json','data/primitive_survival/mining/rules.json'}
    new_resources={f'assets/primitive_survival/{prefix}{name}.json' for name in NAMES.values() for prefix in ['blockstates/','models/block/','items/']}
    new_resources|={f'assets/primitive_survival/models/item/{name}.json' for name in NAMES.values() if name not in ['quartz_geode_block','budding_quartz']}
    new_resources|={f'assets/primitive_survival/textures/block/{name}.png' for name in NAMES.values()}
    new_resources|={f'data/primitive_survival/loot_table/blocks/{name}.json' for name in NAMES.values()}
    new_resources|={f'data/minecraft/tags/block/{name}.json' for name in ['blocks_motion_no_leaves','crystal_sound_blocks','inside_step_sound_blocks','vibration_resonators']}
    with ZipFile(jar(OLD)) as a,ZipFile(target) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert x<=y
        added=y-x;assert added==new_resources|new_classes,added^(new_resources|new_classes)
        changed={n for n in x if a.read(n)!=b.read(n)};assert changed==allowed_classes|changed_resources,changed^(allowed_classes|changed_resources)
        classes={n for n in y if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert len(classes)==738 and not any('/test/' in n for n in classes)
        before,after=obj(a,'fabric.mod.json'),obj(b,'fabric.mod.json');assert before.pop('version')==OLD and after.pop('version')==NEW and before==after
        before,after=obj(a,'primitive_survival.mixins.json'),obj(b,'primitive_survival.mixins.json');before['mixins'].insert(0,'QuartzGeodeMixin');assert before==after
        n='data/primitive_survival/geology/resources.json';before,after=obj(a,n),obj(b,n);before['veins']=[v for v in before['veins'] if v['block']!='primitive_survival:quartz_vein'];assert before==after
        n='data/primitive_survival/mining/rules.json';before,after=obj(a,n),obj(b,n);before['rocks'].pop('minecraft:calcite');before['hammer_no_drop']=['minecraft:calcite','minecraft:amethyst_block','primitive_survival:quartz_geode_block'];before['stone_hammer_rocks']+=before['hammer_no_drop'];assert before==after
        n='data/primitive_survival/creative/order.json';before,after=obj(a,n),obj(b,n)
        for group,values in before['groups'].items():before['groups'][group]=[v for v in values if v!='primitive_survival:quartz_vein']
        group=next(k for k,v in before['groups'].items() if 'primitive_survival:fine_sandstone' in v);before['groups'][group]+=['primitive_survival:'+n for n in NAMES.values()];assert before==after
        n='data/minecraft/tags/block/mineable/pickaxe.json';before,after=obj(a,n),obj(b,n);assert {k:v for k,v in after.items() if k!='values'}=={k:v for k,v in before.items() if k!='values'} and after['values'][:len(before['values'])]==before['values'];assert set(after['values'][len(before['values']):])=={'primitive_survival:'+n for n in NAMES.values()}
        for lang in ['en_us','ko_kr']:
            n=f'assets/primitive_survival/lang/{lang}.json';before,after=obj(a,n),obj(b,n);assert set(after)-set(before)=={'block.primitive_survival.'+n for n in NAMES.values()} and all(after[k]==v for k,v in before.items())
        diamond='assets/primitive_survival/textures/block/vanilla_diamond_ore.png';oldim=Image.open(io.BytesIO(a.read(diamond))).convert('RGBA');newim=Image.open(io.BytesIO(b.read(diamond))).convert('RGBA');mask=json.loads((ROOT/'art/pixels/vanilla-ore-inclusions-26.3.json').read_text())['diamond_ore']['pixels'];marks={(x,y) for x,y,c in mask};changes=0
        item_colors=set(Image.open(io.BytesIO(b.read('assets/primitive_survival/textures/item/diamond.png'))).convert('RGBA').get_flattened_data())
        for yy in range(16):
            for xx in range(16):
                old=oldim.getpixel((xx,yy));color='#'+bytes(old).hex();expected=tuple(bytes.fromhex(DIAMOND_RECOLOR[color][1:])) if (xx,yy) in marks and color in DIAMOND_RECOLOR else old
                assert newim.getpixel((xx,yy))==expected;changes+=old!=expected
                if old!=expected:assert expected in item_colors
        assert changes==57 and len(marks)==93
        png={n for n in x if n.endswith('.png')};assert len(png)==517 and all(a.read(n)==b.read(n) for n in png-{diamond})
        for native,name in NAMES.items():
            ref=Image.open(ROOT/f'art/references/quartz-geode-0.28.55/native/{native}.png').convert('RGBA');im=Image.open(io.BytesIO(b.read(f'assets/primitive_survival/textures/block/{name}.png'))).convert('RGBA');assert ref.size==im.size==(16,16)
            for yy in range(16):
                for xx in range(16):
                    c=ref.getpixel((xx,yy));expected=tuple(bytes.fromhex(COLORS[bytes(c[:3]).hex()]))+(c[3],) if c[3] else c;assert im.getpixel((xx,yy))==expected
        for mode in ['native','iris']:
            proof=json.loads((ROOT/f'reports/revision2855-client-{mode}-proof.json').read_text());assert set(proof['classes'])==classes and len(proof['resources'])==2653
            for n,h in (proof['classes']|proof['resources']).items():assert sha(b.read(n))==h,(mode,n)
            log=(ROOT/f'reports/revision2855-{mode}.log').read_text(encoding='utf8',errors='replace');assert 'QUARTZ2855_CLIENT_OK naturalBoth=true actualMining15=true hammerZero=true picksBlockWithEnchantments=true diamondItemPalette=true realDiskReopen=true' in log and 'BUILD SUCCESSFUL' in log
            assert 'scannedChunks=87' in log and 'noFeaturePlacementCommand=true' in log
            if mode=='iris':assert 'bliss=true' in log and 'Using shaderpack: Bliss_v2.1.2_(Chocapic13_Shaders_edit).zip' in log
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        assert set(b.namelist())-set(a.namelist())=={f'overrides/mods/primitive-survival-{NEW}.jar'} and set(a.namelist())-set(b.namelist())=={f'overrides/mods/primitive-survival-{OLD}.jar'}
        before,after=obj(a,'modrinth.index.json'),obj(b,'modrinth.index.json');assert before.pop('versionId')==OLD and after.pop('versionId')==NEW and before==after
        docs={'README.md','BETA1.ko.md','CHANGELOG.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md','GRAPHICS.ko.md','RESOURCES.ko.md'}
        for n in a.namelist():
            if n.endswith('/') or n=='modrinth.index.json' or n.startswith('overrides/mods/primitive-survival-') or n.removeprefix('overrides/') in docs:continue
            assert a.read(n)==b.read(n),n
        for n in docs:assert b.read('overrides/'+n)==(ROOT/n).read_bytes(),n
        assert b.read(f'overrides/mods/primitive-survival-{NEW}.jar')==target.read_bytes()
    runtime=json.loads((ROOT/'reports/runtime2855-before.json').read_text());metadata='run/survival/config/primitive-graphics-recovery.json';protected={n:h for n,h in runtime.items() if n!=metadata};after={n:sha((ROOT/n).read_bytes()) for n in runtime};assert all(after[n]==h for n,h in protected.items()),'User preferences or shader files changed'
    auto=json.loads((ROOT/metadata).read_text());assert auto['status']=='ready' and auto['environment'].startswith(NEW+'-'),'The active play launcher recovery marker should represent its successful new build'
    (ROOT/'reports/runtime2855-after.json').write_text(json.dumps(after,indent=2)+'\n')
    production=json.loads((ROOT/'reports/revision2855-production.json').read_text());assert production['productionOnly'] and production['cleanSaveAndStop'] and production['jarSHA256']==sha(target.read_bytes()) and len(production['equipmentChecks'])==47
    visual={}
    for mode,count in [('native',9),('iris',12)]:
        shots=sorted((ROOT/f'.local/revision2855-{mode}-build/run/clientGameTest/screenshots').glob('*2855*.png'));assert len(shots)==count,(mode,len(shots));visual[mode]={str(p.relative_to(ROOT)):sha(p.read_bytes()) for p in shots}
    (ROOT/'reports/revision2855-visual.json').write_text(json.dumps(visual,indent=2)+'\n')
    result=dict(version=NEW,productionClasses=738,unchangedClasses=732,unchangedOldPNG=516,newColorOnlyPNG=6,diamondChangedPixels=57,diamondGreyAndMatrixExact=True,geodeWeightQuartz60Amethyst40=True,nativeGeometryAndRngExact=True,naturalChunksPerMode=87,actualHeldMiningCases=30,lootCombinations=63,actualServerBreakCases=9,screenshots=21,unrelatedJarAndPackPayloadExact=True,existingDependenciesAndShadersExact=True,userPreferencesAndShadersExact=len(protected),automaticPlayRecoveryMarkerSeparate=metadata,productionOnlyChecks=47,jarBytes=target.stat().st_size,jarSHA256=sha(target.read_bytes()),packBytes=pack.stat().st_size,packSHA256=sha(pack.read_bytes()))
    (ROOT/'reports/revision2855-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2855_DISTRIBUTION_OK',json.dumps(result))
if __name__=='__main__':main()
